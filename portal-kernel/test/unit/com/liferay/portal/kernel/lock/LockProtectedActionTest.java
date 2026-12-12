/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.kernel.lock;

import com.liferay.portal.kernel.module.util.SystemBundleUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.util.ProxyUtil;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;

import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;

import org.osgi.framework.BundleContext;
import org.osgi.framework.ServiceRegistration;

/**
 * @author Shuyang Zhou
 */
public class LockProtectedActionTest {

	@Before
	public void setUp() {
		BundleContext bundleContext = SystemBundleUtil.getBundleContext();

		_serviceRegistration = bundleContext.registerService(
			LockManager.class,
			(LockManager)ProxyUtil.newProxyInstance(
				LockManager.class.getClassLoader(),
				new Class<?>[] {LockManager.class},
				(proxy, method, args) -> {
					String methodName = method.getName();

					if (methodName.equals("lock")) {
						return _locks.remove(0);
					}

					return null;
				}),
			null);
	}

	@After
	public void tearDown() {
		_serviceRegistration.unregister();
	}

	@Test
	public void testPerformAction() throws Exception {
		Collections.addAll(_locks, _createLock(false), _createLock(true));

		LockProtectedAction<String> lockProtectedAction =
			new LockProtectedAction<String>(
				LockProtectedActionTest.class, RandomTestUtil.randomString(),
				Long.MAX_VALUE, 0) {

				@Override
				protected String performProtectedAction() {
					return "value";
				}

			};

		lockProtectedAction.performAction();

		Assert.assertEquals("value", lockProtectedAction.getReturnValue());

		Assert.assertEquals(_locks.toString(), 0, _locks.size());
	}

	private Lock _createLock(boolean newLock) {
		return (Lock)ProxyUtil.newProxyInstance(
			Lock.class.getClassLoader(), new Class<?>[] {Lock.class},
			(proxy, method, args) -> {
				String methodName = method.getName();

				if (methodName.equals("getCreateDate")) {
					return new Date();
				}

				if (methodName.equals("isNew")) {
					return newLock;
				}

				return null;
			});
	}

	private final List<Lock> _locks = new ArrayList<>();
	private ServiceRegistration<LockManager> _serviceRegistration;

}