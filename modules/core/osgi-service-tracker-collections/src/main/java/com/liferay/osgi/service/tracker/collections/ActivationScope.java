/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.osgi.service.tracker.collections;

import com.liferay.osgi.service.tracker.collections.internal.ServiceTrackerUtil;

import java.io.Closeable;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.function.Consumer;

import org.osgi.framework.ServiceRegistration;
import org.osgi.util.tracker.ServiceTracker;

/**
 * @author Shuyang Zhou
 */
public class ActivationScope {

	public <S> ServiceRegistration<S> add(
		ServiceRegistration<S> serviceRegistration) {

		_closeActions.push(serviceRegistration::unregister);

		return serviceRegistration;
	}

	public <S, T> ServiceTracker<S, T> add(
		ServiceTracker<S, T> serviceTracker) {

		_closeActions.push(serviceTracker::close);

		return serviceTracker;
	}

	public <T extends Closeable> T add(T closeable) {
		_closeActions.push(closeable::close);

		return closeable;
	}

	public <T> T add(T object, Consumer<? super T> objectConsumer) {
		_closeActions.push(() -> objectConsumer.accept(object));

		return object;
	}

	public void close() {
		Exception exception1 = null;

		CloseAction closeAction = null;

		while ((closeAction = _closeActions.poll()) != null) {
			try {
				closeAction.close();
			}
			catch (Exception exception2) {
				if (exception1 == null) {
					exception1 = exception2;
				}
				else {
					exception1.addSuppressed(exception2);
				}
			}
		}

		if (exception1 != null) {
			ServiceTrackerUtil.throwException(exception1);
		}
	}

	private final Deque<CloseAction> _closeActions = new ArrayDeque<>();

	private interface CloseAction {

		public void close() throws Exception;

	}

}