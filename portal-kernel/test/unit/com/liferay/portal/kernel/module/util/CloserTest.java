/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.kernel.module.util;

import com.liferay.portal.kernel.test.rule.CodeCoverageAssertor;
import com.liferay.portal.kernel.util.ProxyFactory;
import com.liferay.portal.kernel.util.ProxyUtil;

import java.io.Closeable;
import java.io.IOException;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Test;

import org.osgi.framework.BundleContext;
import org.osgi.framework.Filter;
import org.osgi.framework.ServiceRegistration;
import org.osgi.util.tracker.ServiceTracker;

/**
 * @author Shuyang Zhou
 */
public class CloserTest {

	@ClassRule
	public static final CodeCoverageAssertor codeCoverageAssertor =
		CodeCoverageAssertor.INSTANCE;

	@Test
	public void testClose() {
		Closer closer = new Closer();

		List<String> closedResources = new ArrayList<>();

		Assert.assertEquals("a", closer.register("a", closedResources::add));
		Assert.assertEquals("b", closer.register("b", closedResources::add));
		Assert.assertEquals("c", closer.register("c", closedResources::add));

		closer.close();

		Assert.assertEquals(Arrays.asList("c", "b", "a"), closedResources);
	}

	@Test
	public void testCloseTwice() {
		Closer closer = new Closer();

		List<String> closedResources = new ArrayList<>();

		closer.register("a", closedResources::add);

		closer.close();

		Assert.assertEquals(Arrays.asList("a"), closedResources);

		closer.close();

		Assert.assertEquals(Arrays.asList("a"), closedResources);
	}

	@Test
	public void testCloseWithIOException() {
		Closer closer = new Closer();

		List<String> closedResources = new ArrayList<>();

		closer.register("a", closedResources::add);

		IOException ioException = new IOException();

		Closeable closeable = () -> {
			throw ioException;
		};

		closer.register(closeable);

		try {
			closer.close();

			Assert.fail();
		}
		catch (Exception exception) {
			Assert.assertSame(ioException, exception);
		}

		Assert.assertEquals(Arrays.asList("a"), closedResources);
	}

	@Test
	public void testCloseWithRegisterDuringClose() {
		Closer closer = new Closer();

		List<String> closedResources = new ArrayList<>();

		closer.register("a", closedResources::add);
		closer.register(
			"b",
			resource -> {
				closedResources.add(resource);

				closer.register("c", closedResources::add);
			});

		closer.close();

		Assert.assertEquals(Arrays.asList("b", "c", "a"), closedResources);
	}

	@Test
	public void testCloseWithRuntimeExceptions() {
		Closer closer = new Closer();

		List<String> closedResources = new ArrayList<>();

		closer.register("a", closedResources::add);

		RuntimeException runtimeException1 = new RuntimeException();

		closer.register(
			"b",
			resource -> {
				closedResources.add(resource);

				throw runtimeException1;
			});

		RuntimeException runtimeException2 = new RuntimeException();

		closer.register(
			"c",
			resource -> {
				closedResources.add(resource);

				throw runtimeException2;
			});

		try {
			closer.close();

			Assert.fail();
		}
		catch (RuntimeException runtimeException3) {
			Assert.assertSame(runtimeException2, runtimeException3);

			Throwable[] throwables = runtimeException3.getSuppressed();

			Assert.assertEquals(
				Arrays.toString(throwables), 1, throwables.length);
			Assert.assertSame(runtimeException1, throwables[0]);
		}

		Assert.assertEquals(Arrays.asList("c", "b", "a"), closedResources);
	}

	@Test
	public void testRegisterCloseable() {
		Closer closer = new Closer();

		List<String> invokedMethodNames = new ArrayList<>();

		Closeable closeable = () -> invokedMethodNames.add("close");

		Assert.assertSame(closeable, closer.register(closeable));

		closer.close();

		Assert.assertEquals(Arrays.asList("close"), invokedMethodNames);
	}

	@Test
	public void testRegisterServiceRegistration() {
		Closer closer = new Closer();

		List<String> invokedMethodNames = new ArrayList<>();

		ServiceRegistration<?> serviceRegistration =
			(ServiceRegistration<?>)ProxyUtil.newProxyInstance(
				ServiceRegistration.class.getClassLoader(),
				new Class<?>[] {ServiceRegistration.class},
				(proxy, method, arguments) -> {
					invokedMethodNames.add(method.getName());

					return null;
				});

		Assert.assertSame(
			serviceRegistration, closer.register(serviceRegistration));

		closer.close();

		Assert.assertEquals(Arrays.asList("unregister"), invokedMethodNames);
	}

	@Test
	public void testRegisterServiceTracker() {
		Closer closer = new Closer();

		List<String> invokedMethodNames = new ArrayList<>();

		ServiceTracker<?, ?> serviceTracker =
			new ServiceTracker<Object, Object>(
				ProxyFactory.newDummyInstance(BundleContext.class),
				ProxyFactory.newDummyInstance(Filter.class), null) {

				@Override
				public void close() {
					invokedMethodNames.add("close");
				}

			};

		Assert.assertSame(serviceTracker, closer.register(serviceTracker));

		closer.close();

		Assert.assertEquals(Arrays.asList("close"), invokedMethodNames);
	}

}