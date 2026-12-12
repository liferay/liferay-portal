/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.multi.factor.authentication.timebased.otp.web.internal.checker;

import com.liferay.multi.factor.authentication.timebased.otp.model.MFATimeBasedOTPEntry;
import com.liferay.multi.factor.authentication.timebased.otp.service.MFATimeBasedOTPEntryLocalService;
import com.liferay.multi.factor.authentication.timebased.otp.web.internal.configuration.MFATimeBasedOTPConfiguration;
import com.liferay.multi.factor.authentication.timebased.otp.web.internal.constants.MFATimeBasedOTPEventTypes;
import com.liferay.multi.factor.authentication.timebased.otp.web.internal.constants.MFATimeBasedOTPWebKeys;
import com.liferay.multi.factor.authentication.timebased.otp.web.internal.util.MFATimeBasedOTPUtil;
import com.liferay.petra.lang.SafeCloseable;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.json.JSONFactoryImpl;
import com.liferay.portal.kernel.audit.AuditMessage;
import com.liferay.portal.kernel.audit.AuditRequestContext;
import com.liferay.portal.kernel.audit.AuditRequestContextThreadLocal;
import com.liferay.portal.kernel.audit.AuditRouter;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.json.JSONFactoryUtil;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.module.util.SystemBundleUtil;
import com.liferay.portal.kernel.security.auth.PrincipalThreadLocal;
import com.liferay.portal.kernel.security.fips.FIPSAuditEvent;
import com.liferay.portal.kernel.security.fips.FIPSAuditUtil;
import com.liferay.portal.kernel.service.UserLocalService;
import com.liferay.portal.kernel.service.UserLocalServiceUtil;
import com.liferay.portal.kernel.servlet.SessionErrors;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.util.PropsValuesTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.Portal;
import com.liferay.portal.kernel.util.PortalUtil;
import com.liferay.portal.kernel.util.Time;
import com.liferay.portal.test.rule.LiferayUnitTestRule;

import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.ServletContext;

import java.util.Date;

import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

import org.mockito.ArgumentCaptor;
import org.mockito.MockedStatic;
import org.mockito.Mockito;

import org.osgi.framework.BundleContext;
import org.osgi.framework.ServiceRegistration;

import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

/**
 * @author Regisson Aguiar
 */
public class TimeBasedOTPBrowserSetupMFACheckerTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Before
	public void setUp() {
		AuditRequestContext auditRequestContext =
			AuditRequestContextThreadLocal.getAuditRequestContext();

		auditRequestContext.setRealUserId(_REAL_USER_ID);

		JSONFactoryUtil jsonFactoryUtil = new JSONFactoryUtil();

		jsonFactoryUtil.setJSONFactory(new JSONFactoryImpl());

		PortalUtil portalUtil = new PortalUtil();

		Mockito.when(
			_portal.getOriginalServletRequest(Mockito.any())
		).thenAnswer(
			invocation -> invocation.getArgument(0)
		);

		Mockito.when(
			_portal.getUserName(_REAL_USER_ID, StringPool.BLANK)
		).thenReturn(
			_REAL_USER_NAME
		);

		portalUtil.setPortal(_portal);

		BundleContext bundleContext = SystemBundleUtil.getBundleContext();

		_serviceRegistration = bundleContext.registerService(
			AuditRouter.class, _auditRouter, null);

		ReflectionTestUtil.setFieldValue(
			_timeBasedOTPBrowserSetupMFAChecker,
			"_mfaTimeBasedOTPConfiguration", _mfaTimeBasedOTPConfiguration);
		ReflectionTestUtil.setFieldValue(
			_timeBasedOTPBrowserSetupMFAChecker,
			"_mfaTimeBasedOTPEntryLocalService",
			_mfaTimeBasedOTPEntryLocalService);
		ReflectionTestUtil.setFieldValue(
			_timeBasedOTPBrowserSetupMFAChecker, "_portal", _portal);
		ReflectionTestUtil.setFieldValue(
			_timeBasedOTPBrowserSetupMFAChecker, "_userLocalService",
			_userLocalService);
	}

	@After
	public void tearDown() {
		AuditRequestContextThreadLocal.removeAuditRequestContext();

		PrincipalThreadLocal.setName(null);

		_serviceRegistration.unregister();
	}

	@Test
	public void testBuildAuditMessages() throws Exception {
		PrincipalThreadLocal.setName(_REAL_USER_ID);

		AuditMessage auditMessage = _buildAuditMessage(
			"buildNonexistentUserVerificationFailureAuditMessage",
			new Class<?>[] {long.class, long.class, String.class},
			RandomTestUtil.randomLong(), RandomTestUtil.randomLong(),
			RandomTestUtil.randomString());

		Assert.assertEquals("mfa", auditMessage.getResourceType());

		JSONObject additionalInfoJSONObject = auditMessage.getAdditionalInfo();

		Assert.assertEquals(
			"timebased_otp", additionalInfoJSONObject.getString("factor"));

		_assertAuditMessage(
			_buildAuditMessage(
				"buildNotVerifiedAuditMessage",
				new Class<?>[] {User.class, String.class, String.class},
				Mockito.mock(User.class), RandomTestUtil.randomString(),
				RandomTestUtil.randomString()),
			"verify_failure", "not_verified");
		_assertAuditMessage(
			_buildAuditMessage(
				"buildUnconfiguredUserVerificationFailureAuditMessage",
				new Class<?>[] {long.class, User.class, String.class},
				RandomTestUtil.randomLong(), Mockito.mock(User.class),
				RandomTestUtil.randomString()),
			"verify_failure", "verification_failure");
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
		MFATimeBasedOTPEntry mfaTimeBasedOTPEntry = Mockito.mock(
			MFATimeBasedOTPEntry.class);

		long retryTimeout = RandomTestUtil.randomInt();

		long elapsedTime = RandomTestUtil.randomInt(0, (int)retryTimeout - 1);

		Mockito.when(
			mfaTimeBasedOTPEntry.getLastFailDate()
		).thenReturn(
			new Date(System.currentTimeMillis() - (elapsedTime * Time.SECOND))
		);

		int failedAttemptsAllowed = RandomTestUtil.randomInt();

		Mockito.when(
			mfaTimeBasedOTPEntry.getFailedAttempts()
		).thenReturn(
			failedAttemptsAllowed - 1
		);

		long userId = RandomTestUtil.randomLong();

		Mockito.when(
			_mfaTimeBasedOTPEntryLocalService.fetchMFATimeBasedOTPEntryByUserId(
				userId)
		).thenReturn(
			mfaTimeBasedOTPEntry
		);

		Mockito.when(
			_mfaTimeBasedOTPConfiguration.failedAttemptsAllowed()
		).thenReturn(
			failedAttemptsAllowed
		);

		Mockito.when(
			_mfaTimeBasedOTPConfiguration.retryTimeout()
		).thenReturn(
			retryTimeout
		);

		ServletContext servletContext = Mockito.mock(ServletContext.class);

		Mockito.when(
			servletContext.getRequestDispatcher(Mockito.anyString())
		).thenReturn(
			Mockito.mock(RequestDispatcher.class)
		);

		ReflectionTestUtil.setFieldValue(
			_timeBasedOTPBrowserSetupMFAChecker, "_servletContext",
			servletContext);

		MockHttpServletRequest mockHttpServletRequest =
			new MockHttpServletRequest();

		_timeBasedOTPBrowserSetupMFAChecker.includeBrowserVerification(
			mockHttpServletRequest, new MockHttpServletResponse(), userId);

		Assert.assertNull(
			mockHttpServletRequest.getAttribute(
				MFATimeBasedOTPWebKeys.
					MFA_TIME_BASED_OTP_FAILED_ATTEMPTS_RETRY_TIMEOUT));

		Mockito.when(
			mfaTimeBasedOTPEntry.getFailedAttempts()
		).thenReturn(
			failedAttemptsAllowed
		);

		_timeBasedOTPBrowserSetupMFAChecker.includeBrowserVerification(
			mockHttpServletRequest, new MockHttpServletResponse(), userId);

		Assert.assertEquals(
			retryTimeout - elapsedTime,
			mockHttpServletRequest.getAttribute(
				MFATimeBasedOTPWebKeys.
					MFA_TIME_BASED_OTP_FAILED_ATTEMPTS_RETRY_TIMEOUT));
	}

	@Test
	public void testRemoveExistingSetup() throws Exception {
		PrincipalThreadLocal.setName(_REAL_USER_ID);

		long selectedUserId = RandomTestUtil.randomLong();

		_timeBasedOTPBrowserSetupMFAChecker.removeExistingSetup(selectedUserId);

		Mockito.verify(
			_auditRouter, Mockito.never()
		).route(
			Mockito.any()
		);

		Mockito.when(
			_mfaTimeBasedOTPEntryLocalService.fetchMFATimeBasedOTPEntryByUserId(
				selectedUserId)
		).thenReturn(
			Mockito.mock(MFATimeBasedOTPEntry.class)
		);

		_timeBasedOTPBrowserSetupMFAChecker.removeExistingSetup(selectedUserId);

		_assertAuditMessage(
			MFATimeBasedOTPEventTypes.MFA_TIMEBASED_OTP_SETUP_REMOVED, 0,
			selectedUserId);
	}

	@Test
	public void testSetUp() throws Exception {
		long selectedUserId = RandomTestUtil.randomLong();

		PrincipalThreadLocal.setName(selectedUserId);

		try (MockedStatic<MFATimeBasedOTPUtil> mfaTimeBasedOTPUtilMockedStatic =
				Mockito.mockStatic(MFATimeBasedOTPUtil.class);
			MockedStatic<UserLocalServiceUtil>
				userLocalServiceUtilMockedStatic = Mockito.mockStatic(
					UserLocalServiceUtil.class)) {

			userLocalServiceUtilMockedStatic.when(
				() -> UserLocalServiceUtil.fetchUser(selectedUserId)
			).thenReturn(
				Mockito.mock(User.class)
			);

			Assert.assertFalse(
				_timeBasedOTPBrowserSetupMFAChecker.setUp(
					new MockHttpServletRequest(), selectedUserId));

			Mockito.verify(
				_auditRouter, Mockito.never()
			).route(
				Mockito.any()
			);

			String algorithm = RandomTestUtil.randomString();

			mfaTimeBasedOTPUtilMockedStatic.when(
				MFATimeBasedOTPUtil::getAlgorithm
			).thenReturn(
				algorithm
			);

			mfaTimeBasedOTPUtilMockedStatic.when(
				() -> MFATimeBasedOTPUtil.verifyTimeBasedOTP(
					Mockito.eq(algorithm), Mockito.anyLong(), Mockito.any(),
					Mockito.any())
			).thenReturn(
				true
			);

			Mockito.when(
				_mfaTimeBasedOTPEntryLocalService.addTimeBasedOTPEntry(
					Mockito.eq(selectedUserId), Mockito.eq(algorithm),
					Mockito.any())
			).thenReturn(
				Mockito.mock(MFATimeBasedOTPEntry.class)
			);

			Assert.assertTrue(
				_timeBasedOTPBrowserSetupMFAChecker.setUp(
					new MockHttpServletRequest(), selectedUserId));
		}

		_assertAuditMessage(
			MFATimeBasedOTPEventTypes.MFA_TIMEBASED_OTP_SETUP_ADDED,
			selectedUserId, selectedUserId);
	}

	@Test
	public void testVerifyBrowserRequest() throws Exception {
		PrincipalThreadLocal.setName(_REAL_USER_ID);

		_testVerifyBrowserRequest();
		_testVerifyBrowserRequestWhenAlgorithmIsNull();
		_testVerifyBrowserRequestWhenFailedAttemptsAllowedIsReached();
		_testVerifyBrowserRequestWhenSharedSecretIsShort();
		_testVerifyBrowserRequestWhenSharedSecretIsUnreadable();
	}

	private void _assertAuditMessage(
		AuditMessage auditMessage, String expectedAction,
		String expectedOutcome) {

		Assert.assertEquals(expectedAction, auditMessage.getAction());

		JSONObject additionalInfoJSONObject = auditMessage.getAdditionalInfo();

		Assert.assertEquals(
			expectedOutcome, additionalInfoJSONObject.getString("outcome"));
	}

	private void _assertAuditMessage(
			String eventType, long impersonatedUserId, long selectedUserId)
		throws Exception {

		ArgumentCaptor<AuditMessage> argumentCaptor = ArgumentCaptor.forClass(
			AuditMessage.class);

		Mockito.verify(
			_auditRouter
		).route(
			argumentCaptor.capture()
		);

		AuditMessage auditMessage = argumentCaptor.getValue();

		Assert.assertEquals(User.class.getName(), auditMessage.getClassName());
		Assert.assertEquals(
			String.valueOf(selectedUserId), auditMessage.getClassPK());
		Assert.assertEquals(eventType, auditMessage.getEventType());
		Assert.assertEquals(
			impersonatedUserId, auditMessage.getImpersonatedUserId());
		Assert.assertEquals(_REAL_USER_ID, auditMessage.getUserId());
		Assert.assertEquals(_REAL_USER_NAME, auditMessage.getUserName());
	}

	private AuditMessage _buildAuditMessage(
		String methodName, Class<?>[] parameterTypes, Object... arguments) {

		Object mfaTimeBasedOTPAuditMessageBuilder =
			ReflectionTestUtil.getFieldValue(
				new TimeBasedOTPBrowserSetupMFAChecker(),
				"_mfaTimeBasedOTPAuditMessageBuilder");

		return ReflectionTestUtil.invoke(
			mfaTimeBasedOTPAuditMessageBuilder, methodName, parameterTypes,
			arguments);
	}

	private void _testVerifyBrowserRequest() throws Exception {
		User user = Mockito.mock(User.class);
		long userId = RandomTestUtil.randomLong();

		Mockito.when(
			user.getUserId()
		).thenReturn(
			userId
		);

		Mockito.when(
			_userLocalService.fetchUser(userId)
		).thenReturn(
			user
		);

		MFATimeBasedOTPEntry mfaTimeBasedOTPEntry = Mockito.mock(
			MFATimeBasedOTPEntry.class);

		Mockito.when(
			mfaTimeBasedOTPEntry.getLastValidTOTP()
		).thenReturn(
			RandomTestUtil.randomString()
		);

		String algorithm = RandomTestUtil.randomString();

		Mockito.when(
			mfaTimeBasedOTPEntry.getAlgorithm()
		).thenReturn(
			algorithm
		);

		Mockito.when(
			_mfaTimeBasedOTPEntryLocalService.fetchMFATimeBasedOTPEntryByUserId(
				userId)
		).thenReturn(
			mfaTimeBasedOTPEntry
		);

		MockHttpServletRequest mockHttpServletRequest =
			new MockHttpServletRequest();

		mockHttpServletRequest.setParameter(
			"mfaTimeBasedOTP", RandomTestUtil.randomString());

		try (MockedStatic<MFATimeBasedOTPUtil> mfaTimeBasedOTPUtilMockedStatic =
				Mockito.mockStatic(MFATimeBasedOTPUtil.class)) {

			mfaTimeBasedOTPUtilMockedStatic.when(
				MFATimeBasedOTPUtil::getAlgorithms
			).thenReturn(
				new String[] {RandomTestUtil.randomString()}
			);

			mfaTimeBasedOTPUtilMockedStatic.when(
				() -> MFATimeBasedOTPUtil.verifyTimeBasedOTP(
					Mockito.argThat(
						verifiedAlgorithm -> !algorithm.equals(
							verifiedAlgorithm)),
					Mockito.anyLong(), Mockito.any(), Mockito.any())
			).thenReturn(
				true
			);

			Assert.assertFalse(
				_timeBasedOTPBrowserSetupMFAChecker.verifyBrowserRequest(
					mockHttpServletRequest, new MockHttpServletResponse(),
					userId));

			mfaTimeBasedOTPUtilMockedStatic.when(
				() -> MFATimeBasedOTPUtil.verifyTimeBasedOTP(
					Mockito.eq(algorithm), Mockito.anyLong(), Mockito.any(),
					Mockito.any())
			).thenReturn(
				true
			);

			Assert.assertTrue(
				_timeBasedOTPBrowserSetupMFAChecker.verifyBrowserRequest(
					mockHttpServletRequest, new MockHttpServletResponse(),
					userId));

			Mockito.verify(
				_mfaTimeBasedOTPEntryLocalService, Mockito.never()
			).updateAlgorithm(
				Mockito.anyLong(), Mockito.anyString()
			);
		}
	}

	private void _testVerifyBrowserRequestWhenAlgorithmIsNull()
		throws Exception {

		User user = Mockito.mock(User.class);
		long userId = RandomTestUtil.randomLong();

		Mockito.when(
			user.getUserId()
		).thenReturn(
			userId
		);

		Mockito.when(
			_userLocalService.fetchUser(userId)
		).thenReturn(
			user
		);

		MFATimeBasedOTPEntry mfaTimeBasedOTPEntry = Mockito.mock(
			MFATimeBasedOTPEntry.class);

		Mockito.when(
			mfaTimeBasedOTPEntry.getLastValidTOTP()
		).thenReturn(
			RandomTestUtil.randomString()
		);

		Mockito.when(
			_mfaTimeBasedOTPEntryLocalService.fetchMFATimeBasedOTPEntryByUserId(
				userId)
		).thenReturn(
			mfaTimeBasedOTPEntry
		);

		MockHttpServletRequest mockHttpServletRequest =
			new MockHttpServletRequest();

		mockHttpServletRequest.setParameter(
			"mfaTimeBasedOTP", RandomTestUtil.randomString());

		try (MockedStatic<MFATimeBasedOTPUtil> mfaTimeBasedOTPUtilMockedStatic =
				Mockito.mockStatic(MFATimeBasedOTPUtil.class)) {

			mfaTimeBasedOTPUtilMockedStatic.when(
				MFATimeBasedOTPUtil::getAlgorithms
			).thenReturn(
				new String[] {"HmacSHA256", "HmacSHA1"}
			);

			Assert.assertFalse(
				_timeBasedOTPBrowserSetupMFAChecker.verifyBrowserRequest(
					mockHttpServletRequest, new MockHttpServletResponse(),
					userId));

			Mockito.verify(
				_mfaTimeBasedOTPEntryLocalService, Mockito.never()
			).updateAlgorithm(
				Mockito.anyLong(), Mockito.anyString()
			);

			mfaTimeBasedOTPUtilMockedStatic.when(
				() -> MFATimeBasedOTPUtil.verifyTimeBasedOTP(
					Mockito.eq("HmacSHA1"), Mockito.anyLong(), Mockito.any(),
					Mockito.any())
			).thenReturn(
				true
			);

			Assert.assertTrue(
				_timeBasedOTPBrowserSetupMFAChecker.verifyBrowserRequest(
					mockHttpServletRequest, new MockHttpServletResponse(),
					userId));

			Mockito.verify(
				_mfaTimeBasedOTPEntryLocalService
			).updateAlgorithm(
				userId, "HmacSHA1"
			);

			mfaTimeBasedOTPUtilMockedStatic.when(
				() -> MFATimeBasedOTPUtil.verifyTimeBasedOTP(
					Mockito.eq("HmacSHA256"), Mockito.anyLong(), Mockito.any(),
					Mockito.any())
			).thenReturn(
				true
			);

			Assert.assertTrue(
				_timeBasedOTPBrowserSetupMFAChecker.verifyBrowserRequest(
					mockHttpServletRequest, new MockHttpServletResponse(),
					userId));

			Mockito.verify(
				_mfaTimeBasedOTPEntryLocalService
			).updateAlgorithm(
				userId, "HmacSHA256"
			);
		}
	}

	private void _testVerifyBrowserRequestWhenFailedAttemptsAllowedIsReached()
		throws Exception {

		User user = Mockito.mock(User.class);
		long userId = RandomTestUtil.randomLong();

		Mockito.when(
			user.getUserId()
		).thenReturn(
			userId
		);

		Mockito.when(
			_userLocalService.fetchUser(userId)
		).thenReturn(
			user
		);

		MFATimeBasedOTPEntry mfaTimeBasedOTPEntry = Mockito.mock(
			MFATimeBasedOTPEntry.class);

		Mockito.when(
			mfaTimeBasedOTPEntry.getLastFailDate()
		).thenReturn(
			new Date()
		);

		int failedAttemptsAllowed = RandomTestUtil.randomInt();

		Mockito.when(
			mfaTimeBasedOTPEntry.getFailedAttempts()
		).thenReturn(
			failedAttemptsAllowed - 1
		);

		Mockito.when(
			mfaTimeBasedOTPEntry.getLastValidTOTP()
		).thenReturn(
			RandomTestUtil.randomString()
		);

		String algorithm = RandomTestUtil.randomString();

		Mockito.when(
			mfaTimeBasedOTPEntry.getAlgorithm()
		).thenReturn(
			algorithm
		);

		Mockito.when(
			mfaTimeBasedOTPEntry.getUserId()
		).thenReturn(
			userId
		);

		Mockito.when(
			_mfaTimeBasedOTPEntryLocalService.fetchMFATimeBasedOTPEntryByUserId(
				userId)
		).thenReturn(
			mfaTimeBasedOTPEntry
		);

		Mockito.when(
			_mfaTimeBasedOTPConfiguration.failedAttemptsAllowed()
		).thenReturn(
			failedAttemptsAllowed
		);

		long retryTimeout = RandomTestUtil.randomInt();

		Mockito.when(
			_mfaTimeBasedOTPConfiguration.retryTimeout()
		).thenReturn(
			retryTimeout
		);

		MockHttpServletRequest mockHttpServletRequest =
			new MockHttpServletRequest();

		mockHttpServletRequest.setParameter(
			"mfaTimeBasedOTP", RandomTestUtil.randomString());

		try (MockedStatic<MFATimeBasedOTPUtil> mfaTimeBasedOTPUtilMockedStatic =
				Mockito.mockStatic(MFATimeBasedOTPUtil.class)) {

			mfaTimeBasedOTPUtilMockedStatic.when(
				() -> MFATimeBasedOTPUtil.verifyTimeBasedOTP(
					Mockito.eq(algorithm), Mockito.anyLong(), Mockito.any(),
					Mockito.any())
			).thenReturn(
				true
			);

			Assert.assertTrue(
				_timeBasedOTPBrowserSetupMFAChecker.verifyBrowserRequest(
					mockHttpServletRequest, new MockHttpServletResponse(),
					userId));

			Mockito.when(
				mfaTimeBasedOTPEntry.getFailedAttempts()
			).thenReturn(
				failedAttemptsAllowed
			);

			Assert.assertFalse(
				_timeBasedOTPBrowserSetupMFAChecker.verifyBrowserRequest(
					mockHttpServletRequest, new MockHttpServletResponse(),
					userId));

			Mockito.verify(
				_mfaTimeBasedOTPEntryLocalService, Mockito.never()
			).resetFailedAttempts(
				Mockito.anyLong()
			);

			Mockito.when(
				mfaTimeBasedOTPEntry.getLastFailDate()
			).thenReturn(
				new Date(
					System.currentTimeMillis() -
						((retryTimeout + 1) * Time.SECOND))
			);

			Assert.assertTrue(
				_timeBasedOTPBrowserSetupMFAChecker.verifyBrowserRequest(
					mockHttpServletRequest, new MockHttpServletResponse(),
					userId));

			Mockito.verify(
				_mfaTimeBasedOTPEntryLocalService
			).resetFailedAttempts(
				userId
			);

			Mockito.when(
				_mfaTimeBasedOTPConfiguration.failedAttemptsAllowed()
			).thenReturn(
				-1
			);

			Mockito.when(
				mfaTimeBasedOTPEntry.getLastFailDate()
			).thenReturn(
				new Date()
			);

			Assert.assertTrue(
				_timeBasedOTPBrowserSetupMFAChecker.verifyBrowserRequest(
					mockHttpServletRequest, new MockHttpServletResponse(),
					userId));

			mfaTimeBasedOTPUtilMockedStatic.verify(
				() -> MFATimeBasedOTPUtil.verifyTimeBasedOTP(
					Mockito.eq(algorithm), Mockito.anyLong(), Mockito.any(),
					Mockito.any()),
				Mockito.times(3));
		}
	}

	private void _testVerifyBrowserRequestWhenSharedSecretIsShort()
		throws Exception {

		User user = Mockito.mock(User.class);
		long userId = RandomTestUtil.randomLong();

		Mockito.when(
			user.getUserId()
		).thenReturn(
			userId
		);

		long companyId = RandomTestUtil.randomLong();

		Mockito.when(
			user.getCompanyId()
		).thenReturn(
			companyId
		);

		Mockito.when(
			_userLocalService.fetchUser(userId)
		).thenReturn(
			user
		);

		MFATimeBasedOTPEntry mfaTimeBasedOTPEntry = Mockito.mock(
			MFATimeBasedOTPEntry.class);

		Mockito.when(
			mfaTimeBasedOTPEntry.getAlgorithm()
		).thenReturn(
			RandomTestUtil.randomString()
		);

		Mockito.when(
			mfaTimeBasedOTPEntry.getLastValidTOTP()
		).thenReturn(
			RandomTestUtil.randomString()
		);

		Mockito.when(
			_mfaTimeBasedOTPEntryLocalService.fetchMFATimeBasedOTPEntryByUserId(
				userId)
		).thenReturn(
			mfaTimeBasedOTPEntry
		);

		String shortSharedSecret = MFATimeBasedOTPUtil.generateSharedSecret(
			MFATimeBasedOTPUtil.MFA_TIMEBASED_OTP_FIPS_ALGORITHM_KEY_SIZE_MIN -
				1);

		Mockito.when(
			_mfaTimeBasedOTPEntryLocalService.getPlaintextSharedSecret(
				mfaTimeBasedOTPEntry)
		).thenReturn(
			shortSharedSecret
		);

		MockHttpServletRequest mockHttpServletRequest =
			new MockHttpServletRequest();

		mockHttpServletRequest.setParameter(
			"mfaTimeBasedOTP", RandomTestUtil.randomString());

		String sharedSecret = MFATimeBasedOTPUtil.generateSharedSecret(
			MFATimeBasedOTPUtil.MFA_TIMEBASED_OTP_FIPS_ALGORITHM_KEY_SIZE_MIN);

		try (MockedStatic<FIPSAuditUtil> fipsAuditUtilMockedStatic =
				Mockito.mockStatic(FIPSAuditUtil.class);
			MockedStatic<MFATimeBasedOTPUtil> mfaTimeBasedOTPUtilMockedStatic =
				Mockito.mockStatic(MFATimeBasedOTPUtil.class)) {

			mfaTimeBasedOTPUtilMockedStatic.when(
				() -> MFATimeBasedOTPUtil.verifyTimeBasedOTP(
					Mockito.anyString(), Mockito.anyLong(), Mockito.anyString(),
					Mockito.anyString())
			).thenReturn(
				true
			);

			Assert.assertTrue(
				_timeBasedOTPBrowserSetupMFAChecker.verifyBrowserRequest(
					mockHttpServletRequest, new MockHttpServletResponse(),
					userId));

			try (SafeCloseable safeCloseable =
					PropsValuesTestUtil.swapWithSafeCloseable(
						"FIPS_ENABLED", true)) {

				Mockito.when(
					_mfaTimeBasedOTPEntryLocalService.getPlaintextSharedSecret(
						mfaTimeBasedOTPEntry)
				).thenReturn(
					sharedSecret
				);

				Assert.assertTrue(
					_timeBasedOTPBrowserSetupMFAChecker.verifyBrowserRequest(
						mockHttpServletRequest, new MockHttpServletResponse(),
						userId));

				fipsAuditUtilMockedStatic.verifyNoInteractions();

				Mockito.when(
					_mfaTimeBasedOTPEntryLocalService.getPlaintextSharedSecret(
						mfaTimeBasedOTPEntry)
				).thenReturn(
					shortSharedSecret
				);

				Assert.assertFalse(
					_timeBasedOTPBrowserSetupMFAChecker.verifyBrowserRequest(
						mockHttpServletRequest, new MockHttpServletResponse(),
						userId));
			}

			ArgumentCaptor<FIPSAuditEvent> argumentCaptor =
				ArgumentCaptor.forClass(FIPSAuditEvent.class);

			fipsAuditUtilMockedStatic.verify(
				() -> FIPSAuditUtil.write(argumentCaptor.capture()));

			FIPSAuditEvent fipsAuditEvent = argumentCaptor.getValue();

			Assert.assertEquals(
				"mfa-timebased-otp-setup-removed",
				fipsAuditEvent.getEventType());
			Assert.assertEquals(
				HashMapBuilder.<String, Object>put(
					"company-id", companyId
				).put(
					"user-id", userId
				).build(),
				fipsAuditEvent.getFields());

			mfaTimeBasedOTPUtilMockedStatic.verify(
				() -> MFATimeBasedOTPUtil.verifyTimeBasedOTP(
					Mockito.anyString(), Mockito.anyLong(), Mockito.anyString(),
					Mockito.anyString()),
				Mockito.times(2));
		}

		Assert.assertEquals(
			"your-time-based-one-time-password-setup-was-removed",
			SessionErrors.get(
				mockHttpServletRequest, "mfaVerificationFailedReason"));

		Mockito.verify(
			_mfaTimeBasedOTPEntryLocalService
		).deleteMFATimeBasedOTPEntry(
			mfaTimeBasedOTPEntry
		);

		Mockito.verify(
			_mfaTimeBasedOTPEntryLocalService, Mockito.times(2)
		).updateAttempts(
			Mockito.eq(userId), Mockito.any(), Mockito.anyBoolean()
		);
	}

	private void _testVerifyBrowserRequestWhenSharedSecretIsUnreadable()
		throws Exception {

		User user = Mockito.mock(User.class);
		long userId = RandomTestUtil.randomLong();

		Mockito.when(
			user.getUserId()
		).thenReturn(
			userId
		);

		Mockito.when(
			_userLocalService.fetchUser(userId)
		).thenReturn(
			user
		);

		MFATimeBasedOTPEntry mfaTimeBasedOTPEntry = Mockito.mock(
			MFATimeBasedOTPEntry.class);

		Mockito.when(
			_mfaTimeBasedOTPEntryLocalService.fetchMFATimeBasedOTPEntryByUserId(
				userId)
		).thenReturn(
			mfaTimeBasedOTPEntry
		);

		Mockito.when(
			_mfaTimeBasedOTPEntryLocalService.getPlaintextSharedSecret(
				mfaTimeBasedOTPEntry)
		).thenThrow(
			new PortalException(RandomTestUtil.randomString())
		);

		MockHttpServletRequest mockHttpServletRequest =
			new MockHttpServletRequest();

		mockHttpServletRequest.setParameter(
			"mfaTimeBasedOTP", RandomTestUtil.randomString());

		try (MockedStatic<FIPSAuditUtil> fipsAuditUtilMockedStatic =
				Mockito.mockStatic(FIPSAuditUtil.class);
			SafeCloseable safeCloseable =
				PropsValuesTestUtil.swapWithSafeCloseable(
					"FIPS_ENABLED", true)) {

			Assert.assertThrows(
				PortalException.class,
				() -> _timeBasedOTPBrowserSetupMFAChecker.verifyBrowserRequest(
					mockHttpServletRequest, new MockHttpServletResponse(),
					userId));

			fipsAuditUtilMockedStatic.verifyNoInteractions();
		}

		Assert.assertNull(
			SessionErrors.get(
				mockHttpServletRequest, "mfaVerificationFailedReason"));

		Mockito.verify(
			_mfaTimeBasedOTPEntryLocalService, Mockito.never()
		).deleteMFATimeBasedOTPEntry(
			mfaTimeBasedOTPEntry
		);
	}

	private static final long _REAL_USER_ID = RandomTestUtil.randomLong();

	private static final String _REAL_USER_NAME = RandomTestUtil.randomString();

	private final AuditRouter _auditRouter = Mockito.mock(AuditRouter.class);
	private final MFATimeBasedOTPConfiguration _mfaTimeBasedOTPConfiguration =
		Mockito.mock(MFATimeBasedOTPConfiguration.class);
	private final MFATimeBasedOTPEntryLocalService
		_mfaTimeBasedOTPEntryLocalService = Mockito.mock(
			MFATimeBasedOTPEntryLocalService.class);
	private final Portal _portal = Mockito.mock(Portal.class);
	private ServiceRegistration<AuditRouter> _serviceRegistration;
	private final TimeBasedOTPBrowserSetupMFAChecker
		_timeBasedOTPBrowserSetupMFAChecker =
			new TimeBasedOTPBrowserSetupMFAChecker();
	private final UserLocalService _userLocalService = Mockito.mock(
		UserLocalService.class);

}