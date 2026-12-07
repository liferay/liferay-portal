/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.multi.factor.authentication.email.otp.web.internal.checker;

import com.liferay.multi.factor.authentication.email.otp.service.MFAEmailOTPEntryLocalService;
import com.liferay.multi.factor.authentication.email.otp.web.internal.constants.MFAEmailOTPWebKeys;
import com.liferay.portal.json.JSONFactoryImpl;
import com.liferay.portal.kernel.audit.AuditMessage;
import com.liferay.portal.kernel.json.JSONFactoryUtil;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.module.util.SystemBundleUtil;
import com.liferay.portal.kernel.service.UserLocalService;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.util.ObjectValuePair;
import com.liferay.portal.kernel.util.Portal;
import com.liferay.portal.test.rule.LiferayUnitTestRule;

import jakarta.servlet.ServletContext;
import jakarta.servlet.http.HttpSession;

import org.junit.AfterClass;
import org.junit.Assert;
import org.junit.BeforeClass;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

import org.mockito.Answers;
import org.mockito.MockedStatic;
import org.mockito.Mockito;

import org.osgi.framework.BundleContext;
import org.osgi.framework.FrameworkUtil;

import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

/**
 * @author Stian Sigvartsen
 */
public class EmailOTPBrowserMFACheckerTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@BeforeClass
	public static void setUpClass() {
		BundleContext bundleContext = SystemBundleUtil.getBundleContext();

		Mockito.when(
			FrameworkUtil.getBundle(Mockito.any())
		).thenReturn(
			bundleContext.getBundle()
		);

		JSONFactoryUtil jsonFactoryUtil = new JSONFactoryUtil();

		jsonFactoryUtil.setJSONFactory(new JSONFactoryImpl());
	}

	@AfterClass
	public static void tearDownClass() {
		_frameworkUtilMockedStatic.close();
	}

	@Test
	public void testBuildAuditMessages() throws Exception {
		AuditMessage auditMessage = _buildAuditMessage(
			"buildNonexistentUserVerificationFailureAuditMessage",
			new Class<?>[] {long.class, long.class, String.class},
			RandomTestUtil.randomLong(), RandomTestUtil.randomLong(),
			RandomTestUtil.randomString());

		Assert.assertEquals("mfa", auditMessage.getResourceType());

		JSONObject additionalInfoJSONObject = auditMessage.getAdditionalInfo();

		Assert.assertEquals(
			"email_otp", additionalInfoJSONObject.getString("factor"));

		_assertAuditMessage(
			_buildAuditMessage(
				"buildNotVerifiedAuditMessage",
				new Class<?>[] {User.class, String.class, String.class},
				Mockito.mock(User.class), RandomTestUtil.randomString(),
				RandomTestUtil.randomString()),
			"verify_failure", "not_verified");
		_assertAuditMessage(
			_buildAuditMessage(
				"buildVerificationFailureAuditMessage",
				new Class<?>[] {User.class, String.class, String.class},
				Mockito.mock(User.class), RandomTestUtil.randomString(),
				RandomTestUtil.randomString()),
			"verify_failure", "verification_failure");
		_assertAuditMessage(
			_buildAuditMessage(
				"buildVerificationSuccessAuditMessage",
				new Class<?>[] {User.class, String.class},
				Mockito.mock(User.class), RandomTestUtil.randomString()),
			"verify", "verification_success");
		_assertAuditMessage(
			_buildAuditMessage(
				"buildVerifiedAuditMessage",
				new Class<?>[] {User.class, String.class},
				Mockito.mock(User.class), RandomTestUtil.randomString()),
			"verify", "verified");
		_assertAuditMessage(
			auditMessage, "verify_failure", "verification_failure");
	}

	@Test
	public void testIncludeBrowserVerification() throws Exception {
		EmailOTPBrowserMFAChecker emailOTPBrowserMFAChecker =
			new EmailOTPBrowserMFAChecker();

		UserLocalService userLocalService = Mockito.mock(
			UserLocalService.class);

		User user = Mockito.mock(User.class);

		Mockito.when(
			user.getEmailAddress()
		).thenReturn(
			RandomTestUtil.randomString() + "@liferay.com"
		);

		Mockito.when(
			userLocalService.fetchUser(Mockito.anyLong())
		).thenReturn(
			user
		);

		Portal portal = Mockito.mock(Portal.class);

		Mockito.when(
			portal.getOriginalServletRequest(Mockito.any())
		).thenAnswer(
			invocation -> invocation.getArgument(0)
		);

		ReflectionTestUtil.setFieldValue(
			emailOTPBrowserMFAChecker, "_mfaEmailOTPEntryLocalService",
			Mockito.mock(MFAEmailOTPEntryLocalService.class));
		ReflectionTestUtil.setFieldValue(
			emailOTPBrowserMFAChecker, "_portal", portal);
		ReflectionTestUtil.setFieldValue(
			emailOTPBrowserMFAChecker, "_servletContext",
			Mockito.mock(ServletContext.class, Answers.RETURNS_MOCKS));
		ReflectionTestUtil.setFieldValue(
			emailOTPBrowserMFAChecker, "_userLocalService", userLocalService);

		MockHttpServletRequest mockHttpServletRequest =
			new MockHttpServletRequest();

		HttpSession httpSession = mockHttpServletRequest.getSession();

		httpSession.setAttribute(
			MFAEmailOTPWebKeys.MFA_EMAIL_OTP,
			new ObjectValuePair<>(
				RandomTestUtil.randomLong(), RandomTestUtil.randomString()));
		httpSession.setAttribute(
			MFAEmailOTPWebKeys.MFA_EMAIL_OTP_USER_ID,
			RandomTestUtil.randomLong());

		emailOTPBrowserMFAChecker.includeBrowserVerification(
			mockHttpServletRequest, new MockHttpServletResponse(),
			RandomTestUtil.randomLong());

		Assert.assertNull(
			httpSession.getAttribute(MFAEmailOTPWebKeys.MFA_EMAIL_OTP));
	}

	@Test
	public void testObfuscateEmailAddress() throws Exception {
		Assert.assertEquals(
			"*@liferay.com",
			EmailOTPBrowserMFAChecker.obfuscateEmailAddress("t@liferay.com"));
		Assert.assertEquals(
			"**@liferay.com",
			EmailOTPBrowserMFAChecker.obfuscateEmailAddress("te@liferay.com"));
		Assert.assertEquals(
			"***@liferay.com",
			EmailOTPBrowserMFAChecker.obfuscateEmailAddress("tes@liferay.com"));
		Assert.assertEquals(
			"t***@liferay.com",
			EmailOTPBrowserMFAChecker.obfuscateEmailAddress(
				"test@liferay.com"));
		Assert.assertEquals(
			"t***1@liferay.com",
			EmailOTPBrowserMFAChecker.obfuscateEmailAddress(
				"test1@liferay.com"));
		Assert.assertEquals(
			"te***1@liferay.com",
			EmailOTPBrowserMFAChecker.obfuscateEmailAddress(
				"test11@liferay.com"));
	}

	@Test
	public void testVerifyBrowserRequest() throws Exception {
		EmailOTPBrowserMFAChecker emailOTPBrowserMFAChecker =
			new EmailOTPBrowserMFAChecker();

		UserLocalService userLocalService = Mockito.mock(
			UserLocalService.class);

		Mockito.when(
			userLocalService.fetchUser(Mockito.anyLong())
		).thenReturn(
			Mockito.mock(User.class)
		);

		Portal portal = Mockito.mock(Portal.class);

		Mockito.when(
			portal.getOriginalServletRequest(Mockito.any())
		).thenAnswer(
			invocation -> invocation.getArgument(0)
		);

		ReflectionTestUtil.setFieldValue(
			emailOTPBrowserMFAChecker, "_mfaEmailOTPEntryLocalService",
			Mockito.mock(MFAEmailOTPEntryLocalService.class));
		ReflectionTestUtil.setFieldValue(
			emailOTPBrowserMFAChecker, "_portal", portal);
		ReflectionTestUtil.setFieldValue(
			emailOTPBrowserMFAChecker, "_userLocalService", userLocalService);

		MockHttpServletRequest mockHttpServletRequest =
			new MockHttpServletRequest();

		String otp = RandomTestUtil.randomString();

		mockHttpServletRequest.setParameter("otp", otp);

		HttpSession httpSession = mockHttpServletRequest.getSession();

		httpSession.setAttribute(
			MFAEmailOTPWebKeys.MFA_EMAIL_OTP,
			new ObjectValuePair<>(RandomTestUtil.randomLong(), otp));

		long userId = RandomTestUtil.randomLong();

		Assert.assertFalse(
			emailOTPBrowserMFAChecker.verifyBrowserRequest(
				mockHttpServletRequest, new MockHttpServletResponse(), userId));

		httpSession.setAttribute(
			MFAEmailOTPWebKeys.MFA_EMAIL_OTP,
			new ObjectValuePair<>(userId, otp));

		Assert.assertTrue(
			emailOTPBrowserMFAChecker.verifyBrowserRequest(
				mockHttpServletRequest, new MockHttpServletResponse(), userId));
	}

	private void _assertAuditMessage(
		AuditMessage auditMessage, String expectedAction,
		String expectedOutcome) {

		Assert.assertEquals(expectedAction, auditMessage.getAction());

		JSONObject additionalInfoJSONObject = auditMessage.getAdditionalInfo();

		Assert.assertEquals(
			expectedOutcome, additionalInfoJSONObject.getString("outcome"));
	}

	private AuditMessage _buildAuditMessage(
		String methodName, Class<?>[] parameterTypes, Object... arguments) {

		Object mfaEmailOTPAuditMessageBuilder =
			ReflectionTestUtil.getFieldValue(
				new EmailOTPBrowserMFAChecker(),
				"_mfaEmailOTPAuditMessageBuilder");

		return ReflectionTestUtil.invoke(
			mfaEmailOTPAuditMessageBuilder, methodName, parameterTypes,
			arguments);
	}

	private static final MockedStatic<FrameworkUtil>
		_frameworkUtilMockedStatic = Mockito.mockStatic(FrameworkUtil.class);

}