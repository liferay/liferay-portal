/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.antivirus.async.store.internal.retry;

import com.liferay.antivirus.async.store.retry.AntivirusAsyncRetryScheduler;
import com.liferay.antivirus.async.store.util.AntivirusAsyncUtil;
import com.liferay.petra.function.UnsafeRunnable;
import com.liferay.petra.string.StringBundler;
import com.liferay.portal.kernel.log.Log;
import com.liferay.portal.kernel.log.LogFactoryUtil;
import com.liferay.portal.kernel.messaging.Message;
import com.liferay.portal.kernel.scheduler.SchedulerJobConfiguration;
import com.liferay.portal.kernel.scheduler.TimeUnit;
import com.liferay.portal.kernel.scheduler.TriggerConfiguration;
import com.liferay.portal.kernel.util.Time;
import com.liferay.portal.kernel.util.TransientValue;

import java.io.Closeable;

import java.util.Date;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;

import org.osgi.framework.BundleContext;
import org.osgi.framework.ServiceRegistration;

/**
 * @author Raymond Augé
 */
public class AntivirusAsyncRetrySchedulerImpl
	implements AntivirusAsyncRetryScheduler, Closeable {

	public AntivirusAsyncRetrySchedulerImpl(
		BundleContext bundleContext, Consumer<Message> messageConsumer,
		String retryCronExpression) {

		_messageConsumer = messageConsumer;

		TriggerConfiguration triggerConfiguration =
			TriggerConfiguration.createTriggerConfiguration(
				retryCronExpression);

		triggerConfiguration.setStartDate(
			new Date(
				System.currentTimeMillis() + TimeUnit.SECOND.toMillis(10)));

		_serviceRegistration = bundleContext.registerService(
			SchedulerJobConfiguration.class,
			new AntivirusAsyncRetrySchedulerJobConfiguration(
				triggerConfiguration),
			null);
	}

	@Override
	public void close() {
		_serviceRegistration.unregister();
	}

	@Override
	public void schedule(Message message) {
		Message retryMessage = _createRetryMessage(message);

		int retriesCount = retryMessage.getInteger("retriesCount");

		if (retriesCount >= _RETRY_DELAYS.length) {
			if (_log.isWarnEnabled()) {
				_log.warn(
					StringBundler.concat(
						"Stop retrying the antivirus scan of ",
						AntivirusAsyncUtil.getFileIdentifier(retryMessage),
						" after ", retriesCount, " retries"));
			}

			return;
		}

		retryMessage.put("retriesCount", retriesCount + 1);
		retryMessage.put(
			"retryTime",
			System.currentTimeMillis() + _RETRY_DELAYS[retriesCount]);

		_messages.putIfAbsent(retryMessage.getString("jobName"), retryMessage);
	}

	public void scheduleOverflow(Message message) {
		Message retryMessage = _createRetryMessage(message);

		retryMessage.put(
			"retryTime", System.currentTimeMillis() + _RETRY_DELAYS[0]);

		_messages.putIfAbsent(retryMessage.getString("jobName"), retryMessage);
	}

	@Override
	public void unschedule(Message message) {
		_messages.remove(message.getString("jobName"));
	}

	private Message _createRetryMessage(Message message) {
		Message retryMessage = message.clone();

		Map<String, Object> map = retryMessage.getValues();

		Set<Map.Entry<String, Object>> entrySet = map.entrySet();

		Iterator<Map.Entry<String, Object>> iterator = entrySet.iterator();

		while (iterator.hasNext()) {
			Map.Entry<String, Object> entry = iterator.next();

			if (!(entry.getValue() instanceof TransientValue)) {
				continue;
			}

			iterator.remove();
		}

		retryMessage.remove("antivirusAsyncEvent");
		retryMessage.remove("exception");

		return retryMessage;
	}

	private static final long[] _RETRY_DELAYS = {
		Time.MINUTE * 5, Time.MINUTE * 10, Time.MINUTE * 20, Time.MINUTE * 40,
		Time.MINUTE * 80
	};

	private static final Log _log = LogFactoryUtil.getLog(
		AntivirusAsyncRetrySchedulerImpl.class);

	private final Consumer<Message> _messageConsumer;
	private final Map<String, Message> _messages = new ConcurrentHashMap<>();
	private final AtomicBoolean _running = new AtomicBoolean();
	private final ServiceRegistration<SchedulerJobConfiguration>
		_serviceRegistration;

	private class AntivirusAsyncRetrySchedulerJobConfiguration
		implements SchedulerJobConfiguration {

		@Override
		public UnsafeRunnable<Exception> getJobExecutorUnsafeRunnable() {
			return () -> {
				if (!_running.compareAndSet(false, true)) {
					return;
				}

				try {
					for (Map.Entry<String, Message> entry :
							_messages.entrySet()) {

						Message message = entry.getValue();

						if ((message.getLong("retryTime") >
								System.currentTimeMillis()) ||
							!_messages.remove(entry.getKey(), message)) {

							continue;
						}

						_messageConsumer.accept(message);

						if (_messages.containsKey(entry.getKey())) {
							break;
						}
					}
				}
				finally {
					_running.set(false);
				}
			};
		}

		@Override
		public TriggerConfiguration getTriggerConfiguration() {
			return _triggerConfiguration;
		}

		private AntivirusAsyncRetrySchedulerJobConfiguration(
			TriggerConfiguration triggerConfiguration) {

			_triggerConfiguration = triggerConfiguration;
		}

		private final TriggerConfiguration _triggerConfiguration;

	}

}