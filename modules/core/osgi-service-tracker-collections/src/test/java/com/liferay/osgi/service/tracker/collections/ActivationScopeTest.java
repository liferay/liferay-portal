/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.osgi.service.tracker.collections;

import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.rule.CodeCoverageAssertor;
import com.liferay.portal.test.rule.LiferayUnitTestRule;

import java.io.Closeable;
import java.io.IOException;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

import org.mockito.Mockito;

import org.osgi.framework.BundleContext;
import org.osgi.framework.Filter;
import org.osgi.framework.ServiceRegistration;
import org.osgi.util.tracker.ServiceTracker;

/**
 * @author Shuyang Zhou
 */
public class ActivationScopeTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			CodeCoverageAssertor.INSTANCE, LiferayUnitTestRule.INSTANCE);

	@Test
	public void testAddCloseable() {
		ActivationScope activationScope = new ActivationScope();

		List<String> invokedMethodNames = new ArrayList<>();

		Closeable closeable = () -> invokedMethodNames.add("close");

		Assert.assertSame(closeable, activationScope.add(closeable));

		activationScope.close();

		Assert.assertEquals(Arrays.asList("close"), invokedMethodNames);
	}

	@Test
	public void testAddServiceRegistration() {
		ActivationScope activationScope = new ActivationScope();

		ServiceRegistration<?> serviceRegistration = Mockito.mock(
			ServiceRegistration.class);

		Assert.assertSame(
			serviceRegistration, activationScope.add(serviceRegistration));

		activationScope.close();

		Mockito.verify(
			serviceRegistration
		).unregister();
	}

	@Test
	public void testAddServiceTracker() {
		ActivationScope activationScope = new ActivationScope();

		List<String> invokedMethodNames = new ArrayList<>();

		ServiceTracker<?, ?> serviceTracker =
			new ServiceTracker<Object, Object>(
				Mockito.mock(BundleContext.class), Mockito.mock(Filter.class),
				null) {

				@Override
				public void close() {
					invokedMethodNames.add("close");
				}

			};

		Assert.assertSame(serviceTracker, activationScope.add(serviceTracker));

		activationScope.close();

		Assert.assertEquals(Arrays.asList("close"), invokedMethodNames);
	}

	@Test
	public void testClose() {
		ActivationScope activationScope = new ActivationScope();

		List<String> closedObjects = new ArrayList<>();

		Assert.assertEquals("a", activationScope.add("a", closedObjects::add));
		Assert.assertEquals("b", activationScope.add("b", closedObjects::add));
		Assert.assertEquals("c", activationScope.add("c", closedObjects::add));

		activationScope.close();

		Assert.assertEquals(Arrays.asList("c", "b", "a"), closedObjects);
	}

	@Test
	public void testCloseTwice() {
		ActivationScope activationScope = new ActivationScope();

		List<String> closedObjects = new ArrayList<>();

		activationScope.add("a", closedObjects::add);

		activationScope.close();

		Assert.assertEquals(Arrays.asList("a"), closedObjects);

		activationScope.close();

		Assert.assertEquals(Arrays.asList("a"), closedObjects);
	}

	@Test
	public void testCloseWithAddDuringClose() {
		ActivationScope activationScope = new ActivationScope();

		List<String> closedObjects = new ArrayList<>();

		activationScope.add("a", closedObjects::add);
		activationScope.add(
			"b",
			object -> {
				closedObjects.add(object);

				activationScope.add("c", closedObjects::add);
			});

		activationScope.close();

		Assert.assertEquals(Arrays.asList("b", "c", "a"), closedObjects);
	}

	@Test
	public void testCloseWithIOException() {
		ActivationScope activationScope = new ActivationScope();

		List<String> closedObjects = new ArrayList<>();

		activationScope.add("a", closedObjects::add);

		IOException ioException = new IOException();

		Closeable closeable = () -> {
			throw ioException;
		};

		activationScope.add(closeable);

		try {
			activationScope.close();

			Assert.fail();
		}
		catch (Exception exception) {
			Assert.assertSame(ioException, exception);
		}

		Assert.assertEquals(Arrays.asList("a"), closedObjects);
	}

	@Test
	public void testCloseWithRuntimeExceptions() {
		ActivationScope activationScope = new ActivationScope();

		List<String> closedObjects = new ArrayList<>();

		activationScope.add("a", closedObjects::add);

		RuntimeException runtimeException1 = new RuntimeException();

		activationScope.add(
			"b",
			object -> {
				closedObjects.add(object);

				throw runtimeException1;
			});

		RuntimeException runtimeException2 = new RuntimeException();

		activationScope.add(
			"c",
			object -> {
				closedObjects.add(object);

				throw runtimeException2;
			});

		try {
			activationScope.close();

			Assert.fail();
		}
		catch (RuntimeException runtimeException3) {
			Assert.assertSame(runtimeException2, runtimeException3);

			Throwable[] throwables = runtimeException3.getSuppressed();

			Assert.assertSame(runtimeException1, throwables[0]);

			Assert.assertEquals(
				Arrays.toString(throwables), 1, throwables.length);
		}

		Assert.assertEquals(Arrays.asList("c", "b", "a"), closedObjects);
	}

}