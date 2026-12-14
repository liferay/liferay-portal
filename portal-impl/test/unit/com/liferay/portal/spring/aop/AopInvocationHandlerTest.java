/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.spring.aop;

import com.liferay.portal.kernel.aop.ChainableMethodAdvice;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.util.ProxyUtil;
import com.liferay.portal.test.rule.LiferayUnitTestRule;

import java.lang.annotation.Annotation;
import java.lang.reflect.Method;

import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.FutureTask;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

/**
 * @author Shuyang Zhou
 */
public class AopInvocationHandlerTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Test
	public void testSetTarget() throws Exception {
		CountDownLatch enteredCountDownLatch = new CountDownLatch(1);
		CountDownLatch releaseCountDownLatch = new CountDownLatch(1);

		AopInvocationHandler aopInvocationHandler = new AopInvocationHandler(
			new TestInterfaceImpl(RandomTestUtil.randomString()),
			new ChainableMethodAdvice[] {
				new ChainableMethodAdvice() {

					@Override
					public Object createMethodContext(
						Object target, Method method,
						Map<Class<? extends Annotation>, Annotation>
							annotations) {

						if (enteredCountDownLatch.getCount() == 0) {
							return null;
						}

						enteredCountDownLatch.countDown();

						try {
							releaseCountDownLatch.await();
						}
						catch (InterruptedException interruptedException) {
							throw new RuntimeException(interruptedException);
						}

						return null;
					}

				}
			},
			null);

		TestInterface testInterface = (TestInterface)ProxyUtil.newProxyInstance(
			AopInvocationHandlerTest.class.getClassLoader(),
			new Class<?>[] {TestInterface.class}, aopInvocationHandler);

		FutureTask<String> futureTask = new FutureTask<>(
			testInterface::getValue);

		Thread thread = new Thread(futureTask);

		thread.start();

		enteredCountDownLatch.await();

		aopInvocationHandler.setTarget(new TestInterfaceImpl("new"));

		releaseCountDownLatch.countDown();

		futureTask.get();

		Assert.assertEquals("new", testInterface.getValue());
	}

	private static class TestInterfaceImpl implements TestInterface {

		@Override
		public String getValue() {
			return _value;
		}

		private TestInterfaceImpl(String value) {
			_value = value;
		}

		private final String _value;

	}

	private interface TestInterface {

		public String getValue();

	}

}