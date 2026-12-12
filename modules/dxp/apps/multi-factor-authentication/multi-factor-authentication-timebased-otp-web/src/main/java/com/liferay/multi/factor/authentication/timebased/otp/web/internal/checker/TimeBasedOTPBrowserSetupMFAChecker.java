/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.multi.factor.authentication.timebased.otp.web.internal.checker;

import com.liferay.mail.kernel.model.MailMessage;
import com.liferay.mail.kernel.service.MailService;
import com.liferay.mail.kernel.template.MailTemplate;
import com.liferay.mail.kernel.template.MailTemplateContext;
import com.liferay.mail.kernel.template.MailTemplateContextBuilder;
import com.liferay.mail.kernel.template.MailTemplateFactoryUtil;
import com.liferay.multi.factor.authentication.spi.checker.browser.BrowserMFAChecker;
import com.liferay.multi.factor.authentication.spi.checker.setup.SetupMFAChecker;
import com.liferay.multi.factor.authentication.timebased.otp.model.MFATimeBasedOTPEntry;
import com.liferay.multi.factor.authentication.timebased.otp.service.MFATimeBasedOTPEntryLocalService;
import com.liferay.multi.factor.authentication.timebased.otp.web.internal.configuration.MFATimeBasedOTPConfiguration;
import com.liferay.multi.factor.authentication.timebased.otp.web.internal.constants.MFATimeBasedOTPEventTypes;
import com.liferay.multi.factor.authentication.timebased.otp.web.internal.constants.MFATimeBasedOTPWebKeys;
import com.liferay.multi.factor.authentication.timebased.otp.web.internal.display.context.MFATimeBasedOTPCheckerDisplayContext;
import com.liferay.multi.factor.authentication.timebased.otp.web.internal.util.MFATimeBasedOTPUtil;
import com.liferay.petra.string.StringBundler;
import com.liferay.portal.configuration.metatype.bnd.util.ConfigurableUtil;
import com.liferay.portal.configuration.module.configuration.ConfigurationProvider;
import com.liferay.portal.kernel.audit.AuditException;
import com.liferay.portal.kernel.audit.AuditMessage;
import com.liferay.portal.kernel.audit.AuditRouterUtil;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.json.JSONUtil;
import com.liferay.portal.kernel.log.Log;
import com.liferay.portal.kernel.log.LogFactoryUtil;
import com.liferay.portal.kernel.model.Company;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.security.auth.CompanyThreadLocal;
import com.liferay.portal.kernel.security.fips.FIPSAuditEvent;
import com.liferay.portal.kernel.security.fips.FIPSAuditUtil;
import com.liferay.portal.kernel.service.UserLocalService;
import com.liferay.portal.kernel.servlet.SessionErrors;
import com.liferay.portal.kernel.settings.LocalizedValuesMap;
import com.liferay.portal.kernel.util.EscapableObject;
import com.liferay.portal.kernel.util.HashMapDictionary;
import com.liferay.portal.kernel.util.ParamUtil;
import com.liferay.portal.kernel.util.Portal;
import com.liferay.portal.kernel.util.PropsValues;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.kernel.util.Time;
import com.liferay.portal.kernel.util.Validator;
import com.liferay.portal.security.audit.event.generators.util.AuditMessageBuilder;

import jakarta.mail.internet.InternetAddress;

import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.ServletContext;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;

import java.nio.charset.StandardCharsets;

import java.security.MessageDigest;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import jodd.util.Base32;

import org.osgi.framework.BundleContext;
import org.osgi.framework.ServiceRegistration;
import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.ConfigurationPolicy;
import org.osgi.service.component.annotations.Deactivate;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Tomas Polesovsky
 * @author Marta Medio
 */
@Component(
	configurationPid = "com.liferay.multi.factor.authentication.timebased.otp.web.internal.configuration.MFATimeBasedOTPConfiguration.scoped",
	configurationPolicy = ConfigurationPolicy.REQUIRE, service = {}
)
public class TimeBasedOTPBrowserSetupMFAChecker
	implements BrowserMFAChecker, SetupMFAChecker {

	@Override
	public void includeBrowserVerification(
			HttpServletRequest httpServletRequest,
			HttpServletResponse httpServletResponse, long userId)
		throws IOException, ServletException {

		MFATimeBasedOTPEntry mfaTimeBasedOTPEntry =
			_mfaTimeBasedOTPEntryLocalService.fetchMFATimeBasedOTPEntryByUserId(
				userId);

		if (_isMaximumAllowedAttemptsReached(mfaTimeBasedOTPEntry)) {
			Date lastFailDate = mfaTimeBasedOTPEntry.getLastFailDate();

			long time =
				(_mfaTimeBasedOTPConfiguration.retryTimeout() * Time.SECOND) +
					lastFailDate.getTime();

			httpServletRequest.setAttribute(
				MFATimeBasedOTPWebKeys.
					MFA_TIME_BASED_OTP_FAILED_ATTEMPTS_RETRY_TIMEOUT,
				Math.ceilDiv(time - System.currentTimeMillis(), Time.SECOND));
		}

		RequestDispatcher requestDispatcher =
			_servletContext.getRequestDispatcher(
				"/mfa_timebased_otp_checker/verify_browser.jsp");

		requestDispatcher.include(httpServletRequest, httpServletResponse);
	}

	@Override
	public void includeSetup(
			HttpServletRequest httpServletRequest,
			HttpServletResponse httpServletResponse, long userId)
		throws Exception {

		MFATimeBasedOTPEntry mfaTimeBasedOTPEntry =
			_mfaTimeBasedOTPEntryLocalService.fetchMFATimeBasedOTPEntryByUserId(
				userId);

		if (mfaTimeBasedOTPEntry != null) {
			RequestDispatcher requestDispatcher =
				_servletContext.getRequestDispatcher(
					"/mfa_timebased_otp_checker/setup_completed.jsp");

			requestDispatcher.include(httpServletRequest, httpServletResponse);
		}
		else {
			Company company = _portal.getCompany(httpServletRequest);
			String mfaTimeBasedOTPSharedSecret =
				MFATimeBasedOTPUtil.generateSharedSecret(
					_mfaTimeBasedOTPConfiguration.algorithmKeySize());

			httpServletRequest.setAttribute(
				MFATimeBasedOTPWebKeys.MFA_TIME_BASED_OTP_ALGORITHM,
				StringUtil.removeSubstring(
					MFATimeBasedOTPUtil.getAlgorithm(), "Hmac"));
			httpServletRequest.setAttribute(
				MFATimeBasedOTPWebKeys.
					MFA_TIME_BASED_OTP_CHECKER_DISPLAY_CONTEXT,
				new MFATimeBasedOTPCheckerDisplayContext(httpServletRequest));
			httpServletRequest.setAttribute(
				MFATimeBasedOTPWebKeys.MFA_TIME_BASED_OTP_COMPANY_NAME,
				company.getName());
			httpServletRequest.setAttribute(
				MFATimeBasedOTPWebKeys.MFA_TIME_BASED_OTP_DIGITS,
				MFATimeBasedOTPUtil.MFA_TIMEBASED_OTP_DIGITS);
			httpServletRequest.setAttribute(
				MFATimeBasedOTPWebKeys.MFA_TIME_BASED_OTP_SHARED_SECRET,
				mfaTimeBasedOTPSharedSecret);
			httpServletRequest.setAttribute(
				MFATimeBasedOTPWebKeys.MFA_TIME_BASED_OTP_TIME_COUNTER,
				MFATimeBasedOTPUtil.MFA_TIMEBASED_OTP_COUNTER);

			RequestDispatcher requestDispatcher =
				_servletContext.getRequestDispatcher(
					"/mfa_timebased_otp_checker/setup.jsp");

			requestDispatcher.include(httpServletRequest, httpServletResponse);

			HttpServletRequest originalHttpServletRequest =
				_portal.getOriginalServletRequest(httpServletRequest);

			HttpSession httpSession = originalHttpServletRequest.getSession();

			httpSession.setAttribute(
				MFATimeBasedOTPWebKeys.MFA_TIME_BASED_OTP_SHARED_SECRET,
				mfaTimeBasedOTPSharedSecret);
		}
	}

	@Override
	public boolean isAvailable(long userId) {
		MFATimeBasedOTPEntry mfaTimeBasedOTPEntry =
			_mfaTimeBasedOTPEntryLocalService.fetchMFATimeBasedOTPEntryByUserId(
				userId);

		if (mfaTimeBasedOTPEntry != null) {
			return true;
		}

		return false;
	}

	@Override
	public boolean isBrowserVerified(
		HttpServletRequest httpServletRequest, long userId) {

		HttpServletRequest originalHttpServletRequest =
			_portal.getOriginalServletRequest(httpServletRequest);

		HttpSession httpSession = originalHttpServletRequest.getSession(false);

		return _isVerified(httpSession, userId);
	}

	@Override
	public void removeExistingSetup(long userId) {
		MFATimeBasedOTPEntry mfaTimeBasedOTPEntry =
			_mfaTimeBasedOTPEntryLocalService.fetchMFATimeBasedOTPEntryByUserId(
				userId);

		if (mfaTimeBasedOTPEntry != null) {
			_mfaTimeBasedOTPEntryLocalService.deleteMFATimeBasedOTPEntry(
				mfaTimeBasedOTPEntry);

			_mfaTimeBasedOTPAuditMessageBuilder.routeAuditMessage(
				_mfaTimeBasedOTPAuditMessageBuilder.
					buildSetupRemovedAuditMessage(userId));
		}
	}

	@Override
	public boolean setUp(HttpServletRequest httpServletRequest, long userId) {
		HttpServletRequest originalHttpServletRequest =
			_portal.getOriginalServletRequest(httpServletRequest);

		HttpSession httpSession = originalHttpServletRequest.getSession();

		String mfaTimeBasedOTPSharedSecret = (String)httpSession.getAttribute(
			MFATimeBasedOTPWebKeys.MFA_TIME_BASED_OTP_SHARED_SECRET);

		String mfaTimeBasedOTP = ParamUtil.getString(
			httpServletRequest, "mfaTimeBasedOTP");

		try {
			String algorithm = MFATimeBasedOTPUtil.getAlgorithm();

			if (MFATimeBasedOTPUtil.verifyTimeBasedOTP(
					algorithm, _mfaTimeBasedOTPConfiguration.clockSkew(),
					mfaTimeBasedOTPSharedSecret, mfaTimeBasedOTP)) {

				MFATimeBasedOTPEntry timeBasedOTPEntry =
					_mfaTimeBasedOTPEntryLocalService.addTimeBasedOTPEntry(
						userId, algorithm, mfaTimeBasedOTPSharedSecret);

				if (timeBasedOTPEntry != null) {
					_mfaTimeBasedOTPAuditMessageBuilder.routeAuditMessage(
						_mfaTimeBasedOTPAuditMessageBuilder.
							buildSetupAddedAuditMessage(userId));

					return true;
				}
			}
		}
		catch (PortalException portalException) {
			_log.error(
				StringBundler.concat(
					"Unable to generate time-based one-time password for user ",
					userId, ": ", portalException.getMessage()),
				portalException);
		}

		return false;
	}

	@Override
	public boolean verifyBrowserRequest(
			HttpServletRequest httpServletRequest,
			HttpServletResponse httpServletResponse, long userId)
		throws Exception {

		User user = _userLocalService.fetchUser(userId);

		if (user == null) {
			if (_log.isWarnEnabled()) {
				_log.warn(
					"Requested one-time password time-based verification for " +
						"nonexistent user " + userId);
			}

			_mfaTimeBasedOTPAuditMessageBuilder.routeAuditMessage(
				_mfaTimeBasedOTPAuditMessageBuilder.
					buildNonexistentUserVerificationFailureAuditMessage(
						CompanyThreadLocal.getCompanyId(), userId,
						_getClassName()));

			return false;
		}

		MFATimeBasedOTPEntry mfaTimeBasedOTPEntry =
			_mfaTimeBasedOTPEntryLocalService.fetchMFATimeBasedOTPEntryByUserId(
				user.getUserId());

		if (mfaTimeBasedOTPEntry == null) {
			if (_log.isWarnEnabled()) {
				_log.warn(
					"Requested time-based one time password for user" + userId +
						" with incomplete configuration");
			}

			_mfaTimeBasedOTPAuditMessageBuilder.routeAuditMessage(
				_mfaTimeBasedOTPAuditMessageBuilder.
					buildUnconfiguredUserVerificationFailureAuditMessage(
						CompanyThreadLocal.getCompanyId(), user,
						_getClassName()));

			return false;
		}

		if (_isMaximumAllowedAttemptsReached(mfaTimeBasedOTPEntry)) {
			_mfaTimeBasedOTPAuditMessageBuilder.routeAuditMessage(
				_mfaTimeBasedOTPAuditMessageBuilder.
					buildVerificationFailureAuditMessage(
						user, _getClassName(),
						"Reached maximum allowed attempts"));

			return false;
		}

		String mfaTimeBasedOTP = ParamUtil.getString(
			httpServletRequest, "mfaTimeBasedOTP");

		if (Validator.isBlank(mfaTimeBasedOTP)) {
			return false;
		}

		String plaintextSharedSecret =
			_mfaTimeBasedOTPEntryLocalService.getPlaintextSharedSecret(
				mfaTimeBasedOTPEntry);

		if (PropsValues.FIPS_ENABLED &&
			(Base32.decode(plaintextSharedSecret).length < MFATimeBasedOTPUtil.
				MFA_TIMEBASED_OTP_FIPS_ALGORITHM_KEY_SIZE_MIN)) {

			removeExistingSetup(user.getUserId());

			FIPSAuditEvent fipsAuditEvent = new FIPSAuditEvent(
				"mfa-timebased-otp-setup-removed",
				FIPSAuditEvent.Severity.WARNING);

			fipsAuditEvent.put("company-id", user.getCompanyId());
			fipsAuditEvent.put("user-id", user.getUserId());

			FIPSAuditUtil.write(fipsAuditEvent);

			SessionErrors.add(
				httpServletRequest, "mfaVerificationFailedReason",
				"your-time-based-one-time-password-setup-was-removed");

			return false;
		}

		HttpServletRequest originalHttpServletRequest =
			_portal.getOriginalServletRequest(httpServletRequest);

		String remoteAddress = originalHttpServletRequest.getRemoteAddr();

		if (_verify(
				httpServletRequest, mfaTimeBasedOTP, mfaTimeBasedOTPEntry,
				plaintextSharedSecret, user)) {

			HttpSession httpSession = originalHttpServletRequest.getSession();

			httpSession.setAttribute(
				MFATimeBasedOTPWebKeys.MFA_TIME_BASED_OTP_VALIDATED_AT_TIME,
				System.currentTimeMillis());
			httpSession.setAttribute(
				MFATimeBasedOTPWebKeys.MFA_TIME_BASED_OTP_VALIDATED_USER_ID,
				userId);

			_mfaTimeBasedOTPEntryLocalService.updateAttempts(
				userId, remoteAddress, true);

			_mfaTimeBasedOTPEntryLocalService.updateLastTOTP(
				userId, mfaTimeBasedOTP);

			_mfaTimeBasedOTPAuditMessageBuilder.routeAuditMessage(
				_mfaTimeBasedOTPAuditMessageBuilder.
					buildVerificationSuccessAuditMessage(
						user, _getClassName()));

			return true;
		}

		_mfaTimeBasedOTPEntryLocalService.updateAttempts(
			user.getUserId(), remoteAddress, false);

		_mfaTimeBasedOTPAuditMessageBuilder.routeAuditMessage(
			_mfaTimeBasedOTPAuditMessageBuilder.
				buildVerificationFailureAuditMessage(
					user, _getClassName(),
					"Incorrect time-based one-time password"));

		return false;
	}

	@Activate
	protected void activate(
		BundleContext bundleContext, Map<String, Object> properties) {

		_mfaTimeBasedOTPConfiguration = ConfigurableUtil.createConfigurable(
			MFATimeBasedOTPConfiguration.class, properties);

		if (!_mfaTimeBasedOTPConfiguration.enabled()) {
			return;
		}

		if (PropsValues.SESSION_ENABLE_PHISHING_PROTECTION) {
			List<String> sessionPhishingProtectedAttributes = new ArrayList<>(
				Arrays.asList(
					PropsValues.SESSION_PHISHING_PROTECTED_ATTRIBUTES));

			sessionPhishingProtectedAttributes.add(
				MFATimeBasedOTPWebKeys.MFA_TIME_BASED_OTP_VALIDATED_AT_TIME);
			sessionPhishingProtectedAttributes.add(
				MFATimeBasedOTPWebKeys.MFA_TIME_BASED_OTP_VALIDATED_USER_ID);

			PropsValues.SESSION_PHISHING_PROTECTED_ATTRIBUTES =
				sessionPhishingProtectedAttributes.toArray(new String[0]);
		}

		_serviceRegistration = bundleContext.registerService(
			new String[] {
				BrowserMFAChecker.class.getName(),
				SetupMFAChecker.class.getName()
			},
			this, new HashMapDictionary<>(properties));
	}

	@Deactivate
	protected void deactivate() {
		if (_serviceRegistration == null) {
			return;
		}

		_serviceRegistration.unregister();

		if (PropsValues.SESSION_ENABLE_PHISHING_PROTECTION) {
			List<String> sessionPhishingProtectedAttributes = new ArrayList<>(
				Arrays.asList(
					PropsValues.SESSION_PHISHING_PROTECTED_ATTRIBUTES));

			sessionPhishingProtectedAttributes.remove(
				MFATimeBasedOTPWebKeys.MFA_TIME_BASED_OTP_VALIDATED_AT_TIME);
			sessionPhishingProtectedAttributes.remove(
				MFATimeBasedOTPWebKeys.MFA_TIME_BASED_OTP_VALIDATED_USER_ID);

			PropsValues.SESSION_PHISHING_PROTECTED_ATTRIBUTES =
				sessionPhishingProtectedAttributes.toArray(new String[0]);
		}
	}

	private String _getClassName() {
		Class<?> clazz = getClass();

		return clazz.getName();
	}

	private boolean _isMaximumAllowedAttemptsReached(
		MFATimeBasedOTPEntry mfaTimeBasedOTPEntry) {

		if (mfaTimeBasedOTPEntry == null) {
			return false;
		}

		Date lastFailDate = mfaTimeBasedOTPEntry.getLastFailDate();

		if ((lastFailDate == null) ||
			(_mfaTimeBasedOTPConfiguration.failedAttemptsAllowed() < 0) ||
			(_mfaTimeBasedOTPConfiguration.failedAttemptsAllowed() >
				mfaTimeBasedOTPEntry.getFailedAttempts()) ||
			(_mfaTimeBasedOTPConfiguration.retryTimeout() < 0)) {

			return false;
		}

		long time =
			(_mfaTimeBasedOTPConfiguration.retryTimeout() * Time.SECOND) +
				lastFailDate.getTime();

		if (time > System.currentTimeMillis()) {
			return true;
		}

		try {
			_mfaTimeBasedOTPEntryLocalService.resetFailedAttempts(
				mfaTimeBasedOTPEntry.getUserId());
		}
		catch (PortalException portalException) {
			_log.error(portalException);
		}

		return false;
	}

	private boolean _isVerified(HttpSession httpSession, long userId) {
		User user = _userLocalService.fetchUser(userId);

		if (user == null) {
			if (_log.isWarnEnabled()) {
				_log.warn(
					"Requested one-time password email verification for " +
						"nonexistent user " + userId);
			}

			_mfaTimeBasedOTPAuditMessageBuilder.routeAuditMessage(
				_mfaTimeBasedOTPAuditMessageBuilder.
					buildNonexistentUserVerificationFailureAuditMessage(
						CompanyThreadLocal.getCompanyId(), userId,
						_getClassName()));

			return false;
		}

		if (httpSession == null) {
			_mfaTimeBasedOTPAuditMessageBuilder.routeAuditMessage(
				_mfaTimeBasedOTPAuditMessageBuilder.
					buildNotVerifiedAuditMessage(
						user, _getClassName(), "Empty session"));

			return false;
		}

		Object mfaTimeBasedOTPValidatedUserId = httpSession.getAttribute(
			MFATimeBasedOTPWebKeys.MFA_TIME_BASED_OTP_VALIDATED_USER_ID);

		if (mfaTimeBasedOTPValidatedUserId == null) {
			_mfaTimeBasedOTPAuditMessageBuilder.routeAuditMessage(
				_mfaTimeBasedOTPAuditMessageBuilder.
					buildNotVerifiedAuditMessage(
						user, _getClassName(), "Not verified yet"));

			return false;
		}

		if (!Objects.equals(mfaTimeBasedOTPValidatedUserId, userId)) {
			_mfaTimeBasedOTPAuditMessageBuilder.routeAuditMessage(
				_mfaTimeBasedOTPAuditMessageBuilder.
					buildNotVerifiedAuditMessage(
						user, _getClassName(), "Not the same user"));

			return false;
		}

		return true;
	}

	private void _sendEmail(
			User user, String emailAddress,
			HttpServletRequest httpServletRequest)
		throws Exception {

		MFATimeBasedOTPConfiguration mfaTimeBasedOTPConfiguration =
			_configurationProvider.getCompanyConfiguration(
				MFATimeBasedOTPConfiguration.class, user.getCompanyId());

		String fromAddress =
			mfaTimeBasedOTPConfiguration.
				emailTOTPReuseAttemptWarningFromAddress();
		String fromName =
			mfaTimeBasedOTPConfiguration.emailTOTPReuseAttemptWarningFromName();

		LocalizedValuesMap subjectLocalizedValuesMap =
			mfaTimeBasedOTPConfiguration.emailTOTPReuseAttemptWarningSubject();

		String subject = subjectLocalizedValuesMap.get(user.getLocale());

		MailTemplate subjectMailTemplate =
			MailTemplateFactoryUtil.createMailTemplate(subject, false);

		LocalizedValuesMap bodyLocalizedValuesMap =
			mfaTimeBasedOTPConfiguration.emailTOTPReuseAttemptWarningBody();

		String body = bodyLocalizedValuesMap.get(user.getLocale());

		MailTemplate bodyMailTemplate =
			MailTemplateFactoryUtil.createMailTemplate(body, true);

		MailTemplateContextBuilder mailTemplateContextBuilder =
			MailTemplateFactoryUtil.createMailTemplateContextBuilder();

		mailTemplateContextBuilder.put("[$FROM_ADDRESS$]", fromAddress);
		mailTemplateContextBuilder.put("[$FROM_NAME$]", fromName);
		mailTemplateContextBuilder.put(
			"[$PORTAL_URL$]", _portal.getPortalURL(httpServletRequest));
		mailTemplateContextBuilder.put(
			"[$REMOTE_ADDRESS$]", httpServletRequest.getRemoteAddr());
		mailTemplateContextBuilder.put(
			"[$REMOTE_HOST$]",
			new EscapableObject<>(httpServletRequest.getRemoteHost()));
		mailTemplateContextBuilder.put(
			"[$TO_NAME$]", new EscapableObject<>(user.getFullName()));

		MailTemplateContext mailTemplateContext =
			mailTemplateContextBuilder.build();

		MailMessage mailMessage = new MailMessage(
			new InternetAddress(fromAddress, fromName),
			new InternetAddress(emailAddress, user.getFullName()),
			subjectMailTemplate.renderAsString(
				user.getLocale(), mailTemplateContext),
			bodyMailTemplate.renderAsString(
				user.getLocale(), mailTemplateContext),
			true);

		_mailService.sendEmail(mailMessage);
	}

	private boolean _verify(
			HttpServletRequest httpServletRequest, String mfaTimeBasedOTP,
			MFATimeBasedOTPEntry mfaTimeBasedOTPEntry,
			String plaintextSharedSecret, User user)
		throws Exception {

		String lastValidTOTP = mfaTimeBasedOTPEntry.getLastValidTOTP();

		if (MessageDigest.isEqual(
				mfaTimeBasedOTP.getBytes(StandardCharsets.UTF_8),
				lastValidTOTP.getBytes(StandardCharsets.UTF_8))) {

			_sendEmail(user, user.getEmailAddress(), httpServletRequest);

			return false;
		}

		if (Validator.isNotNull(mfaTimeBasedOTPEntry.getAlgorithm())) {
			return MFATimeBasedOTPUtil.verifyTimeBasedOTP(
				mfaTimeBasedOTPEntry.getAlgorithm(),
				_mfaTimeBasedOTPConfiguration.clockSkew(),
				plaintextSharedSecret, mfaTimeBasedOTP);
		}

		for (String algorithm : MFATimeBasedOTPUtil.getAlgorithms()) {
			if (MFATimeBasedOTPUtil.verifyTimeBasedOTP(
					algorithm, _mfaTimeBasedOTPConfiguration.clockSkew(),
					plaintextSharedSecret, mfaTimeBasedOTP)) {

				_mfaTimeBasedOTPEntryLocalService.updateAlgorithm(
					user.getUserId(), algorithm);

				return true;
			}
		}

		return false;
	}

	private static final Log _log = LogFactoryUtil.getLog(
		TimeBasedOTPBrowserSetupMFAChecker.class);

	@Reference
	private ConfigurationProvider _configurationProvider;

	@Reference
	private MailService _mailService;

	private final MFATimeBasedOTPAuditMessageBuilder
		_mfaTimeBasedOTPAuditMessageBuilder =
			new MFATimeBasedOTPAuditMessageBuilder();
	private MFATimeBasedOTPConfiguration _mfaTimeBasedOTPConfiguration;

	@Reference
	private MFATimeBasedOTPEntryLocalService _mfaTimeBasedOTPEntryLocalService;

	@Reference
	private Portal _portal;

	private ServiceRegistration<?> _serviceRegistration;

	@Reference(
		target = "(osgi.web.symbolicname=com.liferay.multi.factor.authentication.timebased.otp.web)"
	)
	private ServletContext _servletContext;

	@Reference
	private UserLocalService _userLocalService;

	private class MFATimeBasedOTPAuditMessageBuilder {

		public AuditMessage buildNonexistentUserVerificationFailureAuditMessage(
			long companyId, long userId, String checkerClassName) {

			AuditMessage auditMessage = new AuditMessage(
				companyId, userId, "Nonexistent", "verify_failure",
				JSONUtil.put("reason", "Nonexistent User"), checkerClassName,
				String.valueOf(userId),
				MFATimeBasedOTPEventTypes.
					MFA_TIMEBASED_OTP_VERIFICATION_FAILURE,
				null, "mfa");

			_setVerificationResult(auditMessage, "verification_failure");

			return auditMessage;
		}

		public AuditMessage buildNotVerifiedAuditMessage(
			User user, String checkerClassName, String reason) {

			AuditMessage auditMessage = new AuditMessage(
				user.getCompanyId(), user.getUserId(), user.getFullName(),
				"verify_failure", JSONUtil.put("reason", reason),
				checkerClassName, String.valueOf(user.getPrimaryKey()),
				MFATimeBasedOTPEventTypes.MFA_TIMEBASED_OTP_NOT_VERIFIED, null,
				"mfa");

			_setVerificationResult(auditMessage, "not_verified");

			return auditMessage;
		}

		public AuditMessage buildSetupAddedAuditMessage(long userId) {
			return AuditMessageBuilder.buildAuditMessage(
				User.class.getName(), userId,
				MFATimeBasedOTPEventTypes.MFA_TIMEBASED_OTP_SETUP_ADDED, null);
		}

		public AuditMessage buildSetupRemovedAuditMessage(long userId) {
			return AuditMessageBuilder.buildAuditMessage(
				User.class.getName(), userId,
				MFATimeBasedOTPEventTypes.MFA_TIMEBASED_OTP_SETUP_REMOVED,
				null);
		}

		public AuditMessage
			buildUnconfiguredUserVerificationFailureAuditMessage(
				long companyId, User user, String checkerClassName) {

			AuditMessage auditMessage = new AuditMessage(
				companyId, user.getUserId(), "Unconfigured", "verify_failure",
				JSONUtil.put("reason", "Unconfigured for User"),
				checkerClassName, null,
				MFATimeBasedOTPEventTypes.
					MFA_TIMEBASED_OTP_VERIFICATION_FAILURE,
				null, "mfa");

			_setVerificationResult(auditMessage, "verification_failure");

			return auditMessage;
		}

		public AuditMessage buildVerificationFailureAuditMessage(
			User user, String checkerClassName, String reason) {

			AuditMessage auditMessage = new AuditMessage(
				user.getCompanyId(), user.getUserId(), user.getFullName(),
				"verify_failure", JSONUtil.put("reason", reason),
				checkerClassName, String.valueOf(user.getPrimaryKey()),
				MFATimeBasedOTPEventTypes.
					MFA_TIMEBASED_OTP_VERIFICATION_FAILURE,
				null, "mfa");

			_setVerificationResult(auditMessage, "verification_failure");

			return auditMessage;
		}

		public AuditMessage buildVerificationSuccessAuditMessage(
			User user, String checkerClassName) {

			AuditMessage auditMessage = new AuditMessage(
				user.getCompanyId(), user.getUserId(), user.getFullName(),
				"verify", null, checkerClassName,
				String.valueOf(user.getPrimaryKey()),
				MFATimeBasedOTPEventTypes.
					MFA_TIMEBASED_OTP_VERIFICATION_SUCCESS,
				null, "mfa");

			_setVerificationResult(auditMessage, "verification_success");

			return auditMessage;
		}

		public AuditMessage buildVerifiedAuditMessage(
			User user, String checkerClassName) {

			AuditMessage auditMessage = new AuditMessage(
				user.getCompanyId(), user.getUserId(), user.getFullName(),
				"verify", null, checkerClassName,
				String.valueOf(user.getPrimaryKey()),
				MFATimeBasedOTPEventTypes.MFA_TIMEBASED_OTP_VERIFIED, null,
				"mfa");

			_setVerificationResult(auditMessage, "verified");

			return auditMessage;
		}

		public void routeAuditMessage(AuditMessage auditMessage) {
			try {
				AuditRouterUtil.route(auditMessage);
			}
			catch (AuditException auditException) {
				if (_log.isWarnEnabled()) {
					_log.warn("Unable to route audit message", auditException);
				}
			}
			catch (Exception exception) {
				if (_log.isDebugEnabled()) {
					_log.debug(exception);
				}
			}
		}

		private void _setVerificationResult(
			AuditMessage auditMessage, String outcome) {

			JSONObject additionalInfoJSONObject =
				auditMessage.getAdditionalInfo();

			additionalInfoJSONObject.put(
				"factor", "timebased_otp"
			).put(
				"outcome", outcome
			);
		}

		private final Log _log = LogFactoryUtil.getLog(
			MFATimeBasedOTPAuditMessageBuilder.class);

	}

}