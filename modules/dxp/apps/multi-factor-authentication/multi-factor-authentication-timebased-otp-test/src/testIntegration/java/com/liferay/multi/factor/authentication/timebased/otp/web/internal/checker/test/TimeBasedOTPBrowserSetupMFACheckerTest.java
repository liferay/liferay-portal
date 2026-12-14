/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.multi.factor.authentication.timebased.otp.web.internal.checker.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.multi.factor.authentication.spi.checker.browser.BrowserMFAChecker;
import com.liferay.multi.factor.authentication.timebased.otp.model.MFATimeBasedOTPEntry;
import com.liferay.multi.factor.authentication.timebased.otp.service.MFATimeBasedOTPEntryLocalService;
import com.liferay.petra.string.StringBundler;
import com.liferay.portal.configuration.test.util.ConfigurationTestUtil;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.module.util.SystemBundleUtil;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.rule.DeleteAfterTestRun;
import com.liferay.portal.kernel.test.util.BundleContextTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.util.HashMapDictionaryBuilder;
import com.liferay.portal.kernel.util.Time;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;

import java.nio.ByteBuffer;

import java.util.Date;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import jodd.util.Base32;

import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

import org.osgi.framework.BundleContext;
import org.osgi.util.tracker.ServiceTracker;

import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

/**
 * @author Álvaro Saugar
 */
@RunWith(Arquillian.class)
public class TimeBasedOTPBrowserSetupMFACheckerTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new LiferayIntegrationTestRule();

	@Before
	public void setUp() throws Exception {
		_pid = ConfigurationTestUtil.createFactoryConfiguration(
			"com.liferay.multi.factor.authentication.timebased.otp.web." +
				"internal.configuration.MFATimeBasedOTPConfiguration.scoped",
			HashMapDictionaryBuilder.<String, Object>put(
				"companyId", TestPropsValues.getCompanyId()
			).put(
				"enabled", true
			).put(
				"failedAttemptsAllowed", _FAILED_ATTEMPTS_ALLOWED
			).put(
				"retryTimeout", _RETRY_TIMEOUT
			).build());

		BundleContext bundleContext = BundleContextTestUtil.getBundleContext(
			TimeBasedOTPBrowserSetupMFACheckerTest.class);

		_serviceTracker = new ServiceTracker<>(
			bundleContext,
			bundleContext.createFilter(
				StringBundler.concat(
					"(&(objectClass=", BrowserMFAChecker.class.getName(),
					")(service.pid=", SystemBundleUtil.escapeFilterValue(_pid),
					"))")),
			null);

		_serviceTracker.open();

		_browserMFAChecker = _serviceTracker.waitForService(
			TestPropsValues.CI_TEST_TIMEOUT_TIME);

		Assert.assertNotNull(_browserMFAChecker);

		_user = UserTestUtil.addUser();
	}

	@After
	public void tearDown() throws Exception {
		MFATimeBasedOTPEntry mfaTimeBasedOTPEntry =
			_mfaTimeBasedOTPEntryLocalService.fetchMFATimeBasedOTPEntryByUserId(
				_user.getUserId());

		if (mfaTimeBasedOTPEntry != null) {
			_mfaTimeBasedOTPEntryLocalService.deleteMFATimeBasedOTPEntry(
				mfaTimeBasedOTPEntry);
		}

		_serviceTracker.close();

		ConfigurationTestUtil.deleteConfiguration(_pid);
	}

	@Test
	public void testVerifyBrowserRequest() throws Exception {
		byte[] sharedSecret = RandomTestUtil.randomBytes();

		_mfaTimeBasedOTPEntryLocalService.addTimeBasedOTPEntry(
			_user.getUserId(), "HmacSHA1", Base32.encode(sharedSecret));

		MockHttpServletRequest mockHttpServletRequest =
			new MockHttpServletRequest();

		mockHttpServletRequest.setParameter(
			"mfaTimeBasedOTP", RandomTestUtil.randomString());

		_assertVerifyBrowserRequestFails(mockHttpServletRequest, 1);
		_assertVerifyBrowserRequestFails(mockHttpServletRequest, 2);
		_assertVerifyBrowserRequestFails(mockHttpServletRequest, 3);

		mockHttpServletRequest.setParameter(
			"mfaTimeBasedOTP", _getTimeBasedOTP(sharedSecret));

		Assert.assertFalse(
			_browserMFAChecker.verifyBrowserRequest(
				mockHttpServletRequest, new MockHttpServletResponse(),
				_user.getUserId()));

		MFATimeBasedOTPEntry mfaTimeBasedOTPEntry =
			_mfaTimeBasedOTPEntryLocalService.fetchMFATimeBasedOTPEntryByUserId(
				_user.getUserId());

		Assert.assertEquals(
			_FAILED_ATTEMPTS_ALLOWED, mfaTimeBasedOTPEntry.getFailedAttempts());

		mfaTimeBasedOTPEntry.setLastFailDate(
			new Date(
				System.currentTimeMillis() -
					((_RETRY_TIMEOUT - 30) * Time.SECOND)));

		mfaTimeBasedOTPEntry =
			_mfaTimeBasedOTPEntryLocalService.updateMFATimeBasedOTPEntry(
				mfaTimeBasedOTPEntry);

		Assert.assertFalse(
			_browserMFAChecker.verifyBrowserRequest(
				mockHttpServletRequest, new MockHttpServletResponse(),
				_user.getUserId()));

		mfaTimeBasedOTPEntry.setLastFailDate(
			new Date(
				System.currentTimeMillis() -
					((_RETRY_TIMEOUT + 1) * Time.SECOND)));

		_mfaTimeBasedOTPEntryLocalService.updateMFATimeBasedOTPEntry(
			mfaTimeBasedOTPEntry);

		mockHttpServletRequest.setParameter(
			"mfaTimeBasedOTP", _getTimeBasedOTP(sharedSecret));

		Assert.assertTrue(
			_browserMFAChecker.verifyBrowserRequest(
				mockHttpServletRequest, new MockHttpServletResponse(),
				_user.getUserId()));

		mfaTimeBasedOTPEntry =
			_mfaTimeBasedOTPEntryLocalService.fetchMFATimeBasedOTPEntryByUserId(
				_user.getUserId());

		Assert.assertEquals(0, mfaTimeBasedOTPEntry.getFailedAttempts());
	}

	private void _assertVerifyBrowserRequestFails(
			MockHttpServletRequest mockHttpServletRequest,
			int expectedFailedAttempts)
		throws Exception {

		Assert.assertFalse(
			_browserMFAChecker.verifyBrowserRequest(
				mockHttpServletRequest, new MockHttpServletResponse(),
				_user.getUserId()));

		MFATimeBasedOTPEntry mfaTimeBasedOTPEntry =
			_mfaTimeBasedOTPEntryLocalService.fetchMFATimeBasedOTPEntryByUserId(
				_user.getUserId());

		Assert.assertEquals(
			expectedFailedAttempts, mfaTimeBasedOTPEntry.getFailedAttempts());
	}

	private String _getTimeBasedOTP(byte[] sharedSecret) throws Exception {
		Mac mac = Mac.getInstance("HmacSHA1");

		mac.init(new SecretKeySpec(sharedSecret, "RAW"));

		ByteBuffer byteBuffer = ByteBuffer.allocate(Long.BYTES);

		byteBuffer.putLong(System.currentTimeMillis() / (30 * Time.SECOND));

		byte[] hash = mac.doFinal(byteBuffer.array());

		int offset = hash[hash.length - 1] & 0xf;

		int binary =
			((hash[offset] & 0x7f) << 24) | ((hash[offset + 1] & 0xff) << 16) |
			((hash[offset + 2] & 0xff) << 8) | (hash[offset + 3] & 0xff);

		return String.format("%06d", binary % 1000000);
	}

	private static final int _FAILED_ATTEMPTS_ALLOWED = 3;

	private static final long _RETRY_TIMEOUT = RandomTestUtil.randomInt(
		60, 3600);

	private BrowserMFAChecker _browserMFAChecker;

	@Inject
	private MFATimeBasedOTPEntryLocalService _mfaTimeBasedOTPEntryLocalService;

	private String _pid;
	private ServiceTracker<BrowserMFAChecker, BrowserMFAChecker>
		_serviceTracker;

	@DeleteAfterTestRun
	private User _user;

}