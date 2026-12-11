/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.workflow.kaleo.service.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.portal.kernel.exception.ModelListenerException;
import com.liferay.portal.kernel.model.BaseModelListener;
import com.liferay.portal.kernel.model.ModelListener;
import com.liferay.portal.kernel.security.auth.CompanyInheritableThreadLocalCallable;
import com.liferay.portal.kernel.test.rule.DataGuard;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.workflow.kaleo.model.KaleoInstanceToken;
import com.liferay.portal.workflow.kaleo.service.KaleoInstanceTokenLocalService;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;

import org.junit.Assert;
import org.junit.Test;
import org.junit.runner.RunWith;

import org.osgi.framework.Bundle;
import org.osgi.framework.BundleContext;
import org.osgi.framework.FrameworkUtil;
import org.osgi.framework.ServiceRegistration;

/**
 * @author Guilherme Camacho
 */
@DataGuard(scope = DataGuard.Scope.METHOD)
@RunWith(Arquillian.class)
public class KaleoInstanceTokenLocalServiceTest
	extends BaseKaleoLocalServiceTestCase {

	@Test
	public void testUpdateKaleoInstanceToken() throws Exception {
		KaleoInstanceToken kaleoInstanceToken = addKaleoInstanceToken(
			addKaleoInstance());

		long currentKaleoNodeId = RandomTestUtil.randomLong();
		long kaleoInstanceTokenId =
			kaleoInstanceToken.getKaleoInstanceTokenId();

		FutureTask<KaleoInstanceToken> futureTask = new FutureTask<>(
			new CompanyInheritableThreadLocalCallable<>(
				() -> _kaleoInstanceTokenLocalService.updateKaleoInstanceToken(
					kaleoInstanceTokenId, currentKaleoNodeId,
					RandomTestUtil.randomString())));

		Thread thread = new Thread(futureTask, RandomTestUtil.randomString());

		CountDownLatch pausedCountDownLatch = new CountDownLatch(1);
		CountDownLatch resumeCountDownLatch = new CountDownLatch(1);

		Bundle bundle = FrameworkUtil.getBundle(
			KaleoInstanceTokenLocalServiceTest.class);

		BundleContext bundleContext = bundle.getBundleContext();

		ServiceRegistration<ModelListener<KaleoInstanceToken>>
			serviceRegistration = bundleContext.registerService(
				(Class<ModelListener<KaleoInstanceToken>>)
					(Class<?>)ModelListener.class,
				new BaseModelListener<KaleoInstanceToken>() {

					@Override
					public void onBeforeUpdate(
							KaleoInstanceToken originalKaleoInstanceToken,
							KaleoInstanceToken kaleoInstanceToken)
						throws ModelListenerException {

						if (Thread.currentThread() != thread) {
							return;
						}

						pausedCountDownLatch.countDown();

						try {
							resumeCountDownLatch.await();
						}
						catch (InterruptedException interruptedException) {
							throw new ModelListenerException(
								interruptedException);
						}
					}

				},
				null);

		try {
			thread.start();

			Assert.assertTrue(pausedCountDownLatch.await(10, TimeUnit.SECONDS));

			_kaleoInstanceTokenLocalService.updateKaleoInstanceToken(
				kaleoInstanceTokenId, RandomTestUtil.randomLong(),
				RandomTestUtil.randomString());

			resumeCountDownLatch.countDown();

			futureTask.get();
		}
		finally {
			resumeCountDownLatch.countDown();

			thread.join();

			serviceRegistration.unregister();
		}

		kaleoInstanceToken =
			_kaleoInstanceTokenLocalService.getKaleoInstanceToken(
				kaleoInstanceTokenId);

		Assert.assertEquals(
			currentKaleoNodeId, kaleoInstanceToken.getCurrentKaleoNodeId());
	}

	@Inject
	private KaleoInstanceTokenLocalService _kaleoInstanceTokenLocalService;

}