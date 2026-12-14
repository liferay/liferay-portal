/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.antivirus.async.store.internal.jmx;

import com.liferay.antivirus.async.store.internal.constants.AntivirusAsyncConstants;
import com.liferay.antivirus.async.store.internal.constants.AntivirusAsyncDestinationNames;
import com.liferay.portal.kernel.log.Log;
import com.liferay.portal.kernel.log.LogFactoryUtil;
import com.liferay.portal.kernel.messaging.Destination;
import com.liferay.portal.kernel.messaging.DestinationStatistics;
import com.liferay.portal.kernel.messaging.MessageBus;
import com.liferay.portal.kernel.scheduler.SchedulerEngineHelper;
import com.liferay.portal.kernel.scheduler.SchedulerException;
import com.liferay.portal.kernel.scheduler.StorageType;
import com.liferay.portal.kernel.scheduler.messaging.SchedulerResponse;

import java.util.List;
import java.util.concurrent.atomic.AtomicLong;

import javax.management.NotCompliantMBeanException;
import javax.management.StandardMBean;

/**
 * @author Raymond Augé
 */
public class AntivirusAsyncStatisticsManager
	extends StandardMBean implements AntivirusAsyncStatisticsManagerMBean {

	public AntivirusAsyncStatisticsManager(
			MessageBus messageBus, SchedulerEngineHelper schedulerEngineHelper)
		throws NotCompliantMBeanException {

		super(AntivirusAsyncStatisticsManagerMBean.class);

		_messageBus = messageBus;
		_schedulerEngineHelper = schedulerEngineHelper;
	}

	@Override
	public int getActiveScanCount() {
		if (_autoRefresh || (_destinationStatistics == null)) {
			refresh();
		}

		if (_destinationStatistics == null) {
			return 0;
		}

		return _destinationStatistics.getActiveThreadCount();
	}

	@Override
	public String getLastRefresh() {
		return String.valueOf(_lastRefresh);
	}

	@Override
	public long getPendingScanCount() {
		if (_autoRefresh || (_destinationStatistics == null)) {
			refresh();
		}

		long pendingScanCount = 0;

		if (_destinationStatistics != null) {
			pendingScanCount = _destinationStatistics.getPendingMessageCount();
		}

		try {
			List<SchedulerResponse> scheduledJobs =
				_schedulerEngineHelper.getScheduledJobs(
					AntivirusAsyncConstants.SCHEDULER_GROUP_NAME_ANTIVIRUS,
					StorageType.MEMORY_CLUSTERED);

			pendingScanCount += scheduledJobs.size();
		}
		catch (SchedulerException schedulerException) {
			_log.error(
				"Unable to get antivirus scheduled jobs", schedulerException);
		}

		return pendingScanCount;
	}

	@Override
	public long getProcessingErrorCount() {
		return _processingErrorCounter.get();
	}

	@Override
	public long getSizeExceededCount() {
		return _sizeExceededCounter.get();
	}

	@Override
	public long getTotalScannedCount() {
		return _totalScannedCounter.get();
	}

	@Override
	public long getVirusFoundCount() {
		return _virusFoundCounter.get();
	}

	public void incrementProcessingErrorCount() {
		_processingErrorCounter.incrementAndGet();
	}

	public void incrementSizeExceededCount() {
		_sizeExceededCounter.incrementAndGet();
	}

	public void incrementTotalScannedCount() {
		_totalScannedCounter.incrementAndGet();
	}

	public void incrementVirusFoundCount() {
		_virusFoundCounter.incrementAndGet();
	}

	@Override
	public boolean isAutoRefresh() {
		return _autoRefresh;
	}

	@Override
	public void refresh() {
		if (System.currentTimeMillis() > _lastRefresh) {
			Destination destination = _messageBus.getDestination(
				AntivirusAsyncDestinationNames.ANTIVIRUS);

			if (destination != null) {
				_destinationStatistics = destination.getDestinationStatistics();
			}

			_lastRefresh = System.currentTimeMillis();

			_processingErrorCounter.set(0);
			_sizeExceededCounter.set(0);
			_totalScannedCounter.set(0);
			_virusFoundCounter.set(0);
		}
	}

	@Override
	public void setAutoRefresh(boolean autoRefresh) {
		_autoRefresh = autoRefresh;
	}

	private static final Log _log = LogFactoryUtil.getLog(
		AntivirusAsyncStatisticsManager.class);

	private boolean _autoRefresh;
	private volatile DestinationStatistics _destinationStatistics;
	private long _lastRefresh;
	private final MessageBus _messageBus;
	private final AtomicLong _processingErrorCounter = new AtomicLong();
	private final SchedulerEngineHelper _schedulerEngineHelper;
	private final AtomicLong _sizeExceededCounter = new AtomicLong();
	private final AtomicLong _totalScannedCounter = new AtomicLong();
	private final AtomicLong _virusFoundCounter = new AtomicLong();

}