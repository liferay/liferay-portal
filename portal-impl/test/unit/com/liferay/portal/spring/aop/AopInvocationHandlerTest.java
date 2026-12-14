/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.spring.aop;

import com.liferay.portal.kernel.aop.ChainableMethodAdvice;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.util.ProxyUtil;
import com.liferay.portal.test.rule.LiferayUnitTestRule;
import com.liferay.portal.transaction.TransactionsUtil;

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
	public void testInvoke() throws Throwable {
		_testInvokeAfterSetTarget();
		_testInvokeThrowsTargetException();
		_testInvokeWithNullArguments();
		_testInvokeWithTransactionsDisabled();
		_testInvokeWithVarargs();
	}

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

	private void _assertThrowsTargetException(TestInterface testInterface) {
		Exception exception1 = new Exception();

		try {
			testInterface.throwException(exception1);

			Assert.fail();
		}
		catch (Exception exception2) {
			Assert.assertSame(exception1, exception2);
		}
	}

	private AopInvocationHandler _createAopInvocationHandler(String value) {
		return new AopInvocationHandler(
			new TestInterfaceImpl(value), new ChainableMethodAdvice[0], null);
	}

	private TestInterface _createTestInterface(
		AopInvocationHandler aopInvocationHandler) {

		return (TestInterface)ProxyUtil.newProxyInstance(
			AopInvocationHandlerTest.class.getClassLoader(),
			new Class<?>[] {TestInterface.class}, aopInvocationHandler);
	}

	private void _testInvokeAfterSetTarget() {
		AopInvocationHandler aopInvocationHandler = _createAopInvocationHandler(
			"old");

		TestInterface testInterface = _createTestInterface(
			aopInvocationHandler);

		Assert.assertEquals("old", testInterface.getValue());

		aopInvocationHandler.setTarget(new TestInterfaceImpl("new"));

		Assert.assertEquals("new", testInterface.getValue());
	}

	private void _testInvokeThrowsTargetException() {
		_assertThrowsTargetException(
			_createTestInterface(
				_createAopInvocationHandler(RandomTestUtil.randomString())));
	}

	private void _testInvokeWithNullArguments() throws Throwable {
		AopInvocationHandler aopInvocationHandler = _createAopInvocationHandler(
			"value");

		Assert.assertEquals(
			"value",
			aopInvocationHandler.invoke(
				null, TestInterface.class.getMethod("getValue"), null));
	}

	private void _testInvokeWithTransactionsDisabled() {
		TransactionsUtil.disableTransactions();

		try {
			TestInterface testInterface = _createTestInterface(
				_createAopInvocationHandler("value"));

			Assert.assertEquals("value", testInterface.getValue());

			_assertThrowsTargetException(testInterface);
		}
		finally {
			TransactionsUtil.enableTransactions();
		}
	}

	private void _testInvokeWithVarargs() {
		TestInterface testInterface = _createTestInterface(
			_createAopInvocationHandler(RandomTestUtil.randomString()));

		Assert.assertEquals(3, testInterface.count(1, 2, 3));
	}

	private static class TestInterfaceImpl implements TestInterface {

		@Override
		public int count(Object... values) {
			return values.length;
		}

		@Override
		public String getValue() {
			return _value;
		}

		@Override
		public void throwException(Exception exception) throws Exception {
			throw exception;
		}

		private TestInterfaceImpl(String value) {
			_value = value;
		}

		private final String _value;

	}

	private interface TestInterface {

		public int count(Object... values);

		public String getValue();

		public void throwException(Exception exception) throws Exception;

	}

}