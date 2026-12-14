/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.login.web.internal.portlet.action.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.petra.lang.SafeCloseable;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.configuration.test.util.ConfigurationTemporarySwapper;
import com.liferay.portal.kernel.model.PasswordPolicy;
import com.liferay.portal.kernel.model.Ticket;
import com.liferay.portal.kernel.model.TicketConstants;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.portlet.bridges.mvc.MVCActionCommand;
import com.liferay.portal.kernel.security.pwd.PasswordEncryptor;
import com.liferay.portal.kernel.service.CompanyLocalServiceUtil;
import com.liferay.portal.kernel.service.PasswordPolicyLocalService;
import com.liferay.portal.kernel.service.PasswordPolicyRelLocalService;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.service.TicketLocalService;
import com.liferay.portal.kernel.service.UserLocalService;
import com.liferay.portal.kernel.servlet.SessionMessages;
import com.liferay.portal.kernel.test.portlet.MockLiferayPortletActionRequest;
import com.liferay.portal.kernel.test.portlet.MockLiferayPortletActionResponse;
import com.liferay.portal.kernel.test.randomizerbumpers.NumericStringRandomizerBumper;
import com.liferay.portal.kernel.test.randomizerbumpers.UniqueStringRandomizerBumper;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.rule.DeleteAfterTestRun;
import com.liferay.portal.kernel.test.util.PrefsPropsTestUtil;
import com.liferay.portal.kernel.test.util.PropsValuesTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.HashMapDictionaryBuilder;
import com.liferay.portal.kernel.util.JavaConstants;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.Portal;
import com.liferay.portal.kernel.util.PropsKeys;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.portal.security.ldap.test.util.configuration.LDAPAuthConfigurationProviderTemporarySwapper;
import com.liferay.portal.test.mail.MailMessage;
import com.liferay.portal.test.mail.MailServiceTestUtil;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.SynchronousMailTestRule;
import com.liferay.portlet.passwordpoliciesadmin.util.test.PasswordPolicyTestUtil;

import jakarta.portlet.PortletPreferences;

import java.util.Date;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

import org.osgi.framework.Bundle;
import org.osgi.framework.BundleContext;
import org.osgi.framework.FrameworkUtil;
import org.osgi.framework.ServiceRegistration;

/**
 * @author Alvaro Saugar
 * @author Olivér Kecskeméty
 */
@RunWith(Arquillian.class)
public class ForgotPasswordMVCActionCommandTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(), SynchronousMailTestRule.INSTANCE);

	@Test
	public void testEqualPasswordHashCount() throws Exception {
		_createUser(false, false);

		Assert.assertEquals(1, _getPasswordHashCount(_user.getEmailAddress()));
		Assert.assertEquals(
			1,
			_getPasswordHashCount(
				RandomTestUtil.randomString() + "@liferay.com"));
	}

	@Test
	public void testLDAPPasswordPolicyPreventsLDAPUserPasswordReset()
		throws Exception {

		_createUser(true, false);

		try (LDAPAuthConfigurationProviderTemporarySwapper
				ldapAuthConfigurationProviderTemporarySwapper =
					new LDAPAuthConfigurationProviderTemporarySwapper(
						_user.getCompanyId(), true)) {

			List<Ticket> tickets = _processAction();

			Assert.assertTrue(tickets.isEmpty());
		}
	}

	@Test
	public void testLDAPUserWithoutLDAPPasswordPolicyCanResetPassword()
		throws Exception {

		_createUser(true, false);

		try (LDAPAuthConfigurationProviderTemporarySwapper
				ldapAuthConfigurationProviderTemporarySwapper =
					new LDAPAuthConfigurationProviderTemporarySwapper(
						_user.getCompanyId(), false)) {

			List<Ticket> tickets = _processAction();

			Assert.assertEquals(tickets.toString(), 1, tickets.size());
		}
	}

	@Test
	public void testPortalUserWithLDAPPasswordPolicyCanResetPassword()
		throws Exception {

		_createUser(false, false);

		try (LDAPAuthConfigurationProviderTemporarySwapper
				ldapAuthConfigurationProviderTemporarySwapper =
					new LDAPAuthConfigurationProviderTemporarySwapper(
						_user.getCompanyId(), true)) {

			List<Ticket> tickets = _processAction();

			Assert.assertEquals(tickets.toString(), 1, tickets.size());
		}
	}

	@Test
	public void testProcessAction() throws Exception {
		_createUser(false, false);

		MockLiferayPortletActionRequest mockLiferayPortletActionRequest =
			_getMockLiferayPortletActionRequest();

		String languageId = LocaleUtil.toLanguageId(LocaleUtil.getDefault());
		PortletPreferences portletPreferences =
			mockLiferayPortletActionRequest.getPreferences();

		portletPreferences.setValue(
			"emailPasswordResetSubject_" + languageId,
			RandomTestUtil.randomString());
		portletPreferences.setValue(
			"emailPasswordResetBody_" + languageId,
			RandomTestUtil.randomString());

		String body = RandomTestUtil.randomString();
		String subject = RandomTestUtil.randomString();

		try (ConfigurationTemporarySwapper configurationTemporarySwapper =
				new ConfigurationTemporarySwapper(
					"com.liferay.captcha.configuration.CaptchaConfiguration",
					HashMapDictionaryBuilder.<String, Object>put(
						"sendPasswordCaptchaEnabled", false
					).build());
			SafeCloseable safeCloseable =
				PrefsPropsTestUtil.swapWithSafeCloseable(
					_user.getCompanyId(),
					"adminEmailPasswordResetBody_" + languageId, body,
					"adminEmailPasswordResetSubject_" + languageId, subject,
					PropsKeys.USERS_REMINDER_QUERIES_ENABLED,
					Boolean.FALSE.toString())) {

			_mvcActionCommand.processAction(
				mockLiferayPortletActionRequest,
				new MockLiferayPortletActionResponse());
		}

		MailMessage mailMessage = MailServiceTestUtil.getLastMailMessage();

		Assert.assertEquals(
			subject, mailMessage.getFirstHeaderValue("Subject"));

		String mailMessageBody = mailMessage.getBody();

		Assert.assertTrue(mailMessageBody.contains(body));
	}

	@Test
	public void testSendPasswordReminderToLockedOutUser() throws Exception {
		_createUser(false, true);

		try (ConfigurationTemporarySwapper configurationTemporarySwapper =
				new ConfigurationTemporarySwapper(
					"com.liferay.captcha.configuration.CaptchaConfiguration",
					HashMapDictionaryBuilder.<String, Object>put(
						"sendPasswordCaptchaEnabled", false
					).build());
			SafeCloseable safeCloseable =
				PrefsPropsTestUtil.swapWithSafeCloseable(
					_user.getCompanyId(),
					PropsKeys.USERS_REMINDER_QUERIES_ENABLED,
					Boolean.FALSE.toString())) {

			List<Ticket> tickets1 = _ticketLocalService.getTickets(
				_user.getCompanyId(), User.class.getName(), _user.getUserId());

			_mvcActionCommand.processAction(
				_getMockLiferayPortletActionRequest(),
				new MockLiferayPortletActionResponse());

			List<Ticket> tickets2 = _ticketLocalService.getTickets(
				_user.getCompanyId(), User.class.getName(), _user.getUserId());

			Assert.assertTrue((tickets1.size() + 1) == tickets2.size());
		}
	}

	private void _createUser(boolean ldapUser, boolean lockout)
		throws Exception {

		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext();

		serviceContext.setAttribute("ldapServerId", ldapUser ? 1 : -1);

		_user = UserTestUtil.addUser(
			TestPropsValues.getCompanyId(), TestPropsValues.getUserId(),
			StringPool.BLANK,
			RandomTestUtil.randomString() + RandomTestUtil.nextLong() +
				"@liferay.com",
			RandomTestUtil.randomString(
				NumericStringRandomizerBumper.INSTANCE,
				UniqueStringRandomizerBumper.INSTANCE),
			LocaleUtil.getDefault(), RandomTestUtil.randomString(),
			RandomTestUtil.randomString(),
			new long[] {TestPropsValues.getGroupId()}, serviceContext);

		_user.setLockout(lockout);
		_user.setLockoutDate(new Date());

		_user = _userLocalService.updateUser(_user);

		_passwordPolicyRelLocalService.deletePasswordPolicyRel(
			User.class.getName(), _user.getUserId());

		serviceContext = new ServiceContext();

		serviceContext.setUserId(_user.getUserId());

		_testPasswordPolicy = PasswordPolicyTestUtil.addPasswordPolicy(
			serviceContext);

		_testPasswordPolicy.setChangeable(true);
		_testPasswordPolicy.setLockout(lockout);
		_testPasswordPolicy.setLockoutDuration(0);
		_testPasswordPolicy.setResetTicketMaxAge(10);

		_testPasswordPolicy = _passwordPolicyLocalService.updatePasswordPolicy(
			_testPasswordPolicy);

		_userLocalService.addPasswordPolicyUsers(
			_testPasswordPolicy.getPasswordPolicyId(),
			new long[] {_user.getUserId()});
	}

	private MockLiferayPortletActionRequest
			_getMockLiferayPortletActionRequest()
		throws Exception {

		return _getMockLiferayPortletActionRequest(_user.getEmailAddress());
	}

	private MockLiferayPortletActionRequest _getMockLiferayPortletActionRequest(
			String emailAddress)
		throws Exception {

		MockLiferayPortletActionRequest mockLiferayPortletActionRequest =
			new MockLiferayPortletActionRequest();

		mockLiferayPortletActionRequest.addParameter("login", emailAddress);
		mockLiferayPortletActionRequest.setAttribute(
			JavaConstants.JAKARTA_PORTLET_CONFIG, null);
		mockLiferayPortletActionRequest.setAttribute(
			WebKeys.COMPANY_ID, TestPropsValues.getCompanyId());

		ThemeDisplay themeDisplay = new ThemeDisplay();

		themeDisplay.setCompany(
			CompanyLocalServiceUtil.fetchCompany(
				TestPropsValues.getCompanyId()));
		themeDisplay.setUser(_user);

		mockLiferayPortletActionRequest.setAttribute(
			WebKeys.THEME_DISPLAY, themeDisplay);

		return mockLiferayPortletActionRequest;
	}

	private int _getPasswordHashCount(String emailAddress) throws Exception {
		AtomicInteger atomicInteger = new AtomicInteger();

		Bundle bundle = FrameworkUtil.getBundle(getClass());

		BundleContext bundleContext = bundle.getBundleContext();

		ServiceRegistration<PasswordEncryptor> serviceRegistration =
			bundleContext.registerService(
				PasswordEncryptor.class,
				new TestPasswordEncryptor(atomicInteger),
				HashMapDictionaryBuilder.<String, Object>put(
					"service.ranking", Integer.MAX_VALUE
				).put(
					"type",
					new String[] {
						PasswordEncryptor.TYPE_BCRYPT,
						PasswordEncryptor.TYPE_DEFAULT,
						PasswordEncryptor.TYPE_MD2, PasswordEncryptor.TYPE_MD5,
						PasswordEncryptor.TYPE_NONE,
						PasswordEncryptor.TYPE_PBKDF2,
						PasswordEncryptor.TYPE_SHA,
						PasswordEncryptor.TYPE_SHA_256,
						PasswordEncryptor.TYPE_SHA_384,
						PasswordEncryptor.TYPE_SSHA,
						PasswordEncryptor.TYPE_UFC_CRYPT
					}
				).build());

		try (ConfigurationTemporarySwapper configurationTemporarySwapper =
				new ConfigurationTemporarySwapper(
					"com.liferay.captcha.configuration.CaptchaConfiguration",
					HashMapDictionaryBuilder.<String, Object>put(
						"sendPasswordCaptchaEnabled", false
					).build());
			SafeCloseable safeCloseable1 =
				PrefsPropsTestUtil.swapWithSafeCloseable(
					_user.getCompanyId(),
					PropsKeys.USERS_REMINDER_QUERIES_ENABLED,
					Boolean.FALSE.toString());
			SafeCloseable safeCloseable2 =
				PropsValuesTestUtil.swapWithSafeCloseable(
					"LOGIN_SECURE_FORGOT_PASSWORD", true)) {

			_mvcActionCommand.processAction(
				_getMockLiferayPortletActionRequest(emailAddress),
				new MockLiferayPortletActionResponse());
		}
		finally {
			serviceRegistration.unregister();
		}

		return atomicInteger.get();
	}

	private List<Ticket> _processAction() throws Exception {
		try (ConfigurationTemporarySwapper configurationTemporarySwapper =
				new ConfigurationTemporarySwapper(
					"com.liferay.captcha.configuration.CaptchaConfiguration",
					HashMapDictionaryBuilder.<String, Object>put(
						"sendPasswordCaptchaEnabled", false
					).build());
			SafeCloseable safeCloseable =
				PrefsPropsTestUtil.swapWithSafeCloseable(
					_user.getCompanyId(),
					PropsKeys.USERS_REMINDER_QUERIES_ENABLED,
					Boolean.FALSE.toString())) {

			MockLiferayPortletActionRequest mockLiferayPortletActionRequest =
				_getMockLiferayPortletActionRequest();

			_mvcActionCommand.processAction(
				mockLiferayPortletActionRequest,
				new MockLiferayPortletActionResponse());

			Assert.assertNotNull(
				SessionMessages.get(
					_portal.getHttpServletRequest(
						mockLiferayPortletActionRequest),
					"forgotPasswordSent"));

			return _ticketLocalService.getTickets(
				_user.getCompanyId(), User.class.getName(), _user.getUserId(),
				TicketConstants.TYPE_PASSWORD);
		}
	}

	@Inject(
		filter = "mvc.command.name=/login/forgot_password",
		type = MVCActionCommand.class
	)
	private MVCActionCommand _mvcActionCommand;

	@Inject
	private PasswordPolicyLocalService _passwordPolicyLocalService;

	@Inject
	private PasswordPolicyRelLocalService _passwordPolicyRelLocalService;

	@Inject
	private Portal _portal;

	@DeleteAfterTestRun
	private PasswordPolicy _testPasswordPolicy;

	@Inject
	private TicketLocalService _ticketLocalService;

	@DeleteAfterTestRun
	private User _user;

	@Inject
	private UserLocalService _userLocalService;

	private static class TestPasswordEncryptor implements PasswordEncryptor {

		@Override
		public String encrypt(
			String algorithm, String plaintextPassword,
			String encryptedPassword, boolean upgradeHashSecurity) {

			_atomicInteger.incrementAndGet();

			return RandomTestUtil.randomString();
		}

		private TestPasswordEncryptor(AtomicInteger atomicInteger) {
			_atomicInteger = atomicInteger;
		}

		private final AtomicInteger _atomicInteger;

	}

}