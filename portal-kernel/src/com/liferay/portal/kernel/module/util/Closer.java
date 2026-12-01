/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.kernel.module.util;

import com.liferay.petra.function.UnsafeRunnable;
import com.liferay.petra.reflect.ReflectionUtil;

import java.io.Closeable;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.function.Consumer;

import org.osgi.framework.ServiceRegistration;
import org.osgi.util.tracker.ServiceTracker;

/**
 * @author Shuyang Zhou
 */
public class Closer {

	public void close() {
		Exception exception1 = null;
		UnsafeRunnable<Exception> unsafeRunnable = null;

		while ((unsafeRunnable = _unsafeRunnables.poll()) != null) {
			try {
				unsafeRunnable.run();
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
			ReflectionUtil.throwException(exception1);
		}
	}

	public <S> ServiceRegistration<S> register(
		ServiceRegistration<S> serviceRegistration) {

		_unsafeRunnables.push(serviceRegistration::unregister);

		return serviceRegistration;
	}

	public <S, T> ServiceTracker<S, T> register(
		ServiceTracker<S, T> serviceTracker) {

		_unsafeRunnables.push(serviceTracker::close);

		return serviceTracker;
	}

	public <T extends Closeable> T register(T closeable) {
		_unsafeRunnables.push(closeable::close);

		return closeable;
	}

	public <T> T register(T resource, Consumer<? super T> closeConsumer) {
		_unsafeRunnables.push(() -> closeConsumer.accept(resource));

		return resource;
	}

	private final Deque<UnsafeRunnable<Exception>> _unsafeRunnables =
		new ArrayDeque<>();

}