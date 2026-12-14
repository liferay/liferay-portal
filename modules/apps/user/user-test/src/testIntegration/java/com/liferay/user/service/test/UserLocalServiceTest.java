/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.user.service.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.asset.kernel.model.AssetCategory;
import com.liferay.asset.kernel.model.AssetCategoryConstants;
import com.liferay.asset.kernel.model.AssetVocabulary;
import com.liferay.asset.kernel.service.AssetEntryLocalService;
import com.liferay.asset.test.util.AssetTestUtil;
import com.liferay.petra.function.UnsafeRunnable;
import com.liferay.petra.function.transform.TransformUtil;
import com.liferay.petra.lang.SafeCloseable;
import com.liferay.petra.string.CharPool;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.image.ImageToolUtil;
import com.liferay.portal.kernel.audit.AuditMessage;
import com.liferay.portal.kernel.audit.AuditRequestContext;
import com.liferay.portal.kernel.audit.AuditRequestContextThreadLocal;
import com.liferay.portal.kernel.dao.orm.EntityCacheUtil;
import com.liferay.portal.kernel.dao.orm.QueryUtil;
import com.liferay.portal.kernel.exception.ContactBirthdayException;
import com.liferay.portal.kernel.exception.ModelListenerException;
import com.liferay.portal.kernel.exception.NoSuchTicketException;
import com.liferay.portal.kernel.exception.PasswordExpiredException;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.exception.RequiredRoleException;
import com.liferay.portal.kernel.exception.UserEmailAddressException;
import com.liferay.portal.kernel.exception.UserLockoutException;
import com.liferay.portal.kernel.exception.UserPasswordException;
import com.liferay.portal.kernel.exception.UserScreenNameException;
import com.liferay.portal.kernel.json.JSONFactoryUtil;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.language.LanguageUtil;
import com.liferay.portal.kernel.model.BaseModelListener;
import com.liferay.portal.kernel.model.Company;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.GroupConstants;
import com.liferay.portal.kernel.model.ModelListener;
import com.liferay.portal.kernel.model.Organization;
import com.liferay.portal.kernel.model.PasswordPolicy;
import com.liferay.portal.kernel.model.RememberMeToken;
import com.liferay.portal.kernel.model.Role;
import com.liferay.portal.kernel.model.SystemEvent;
import com.liferay.portal.kernel.model.SystemEventConstants;
import com.liferay.portal.kernel.model.Team;
import com.liferay.portal.kernel.model.Ticket;
import com.liferay.portal.kernel.model.TicketConstants;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.model.UserConstants;
import com.liferay.portal.kernel.model.UserGroup;
import com.liferay.portal.kernel.model.role.RoleConstants;
import com.liferay.portal.kernel.search.Field;
import com.liferay.portal.kernel.search.Hits;
import com.liferay.portal.kernel.search.Sort;
import com.liferay.portal.kernel.security.auth.Authenticator;
import com.liferay.portal.kernel.security.auth.CompanyThreadLocal;
import com.liferay.portal.kernel.security.auth.PrincipalThreadLocal;
import com.liferay.portal.kernel.security.fips.FIPSModeValidator;
import com.liferay.portal.kernel.security.permission.PermissionChecker;
import com.liferay.portal.kernel.security.permission.PermissionCheckerFactoryUtil;
import com.liferay.portal.kernel.security.permission.PermissionThreadLocal;
import com.liferay.portal.kernel.security.pwd.PasswordEncryptorUtil;
import com.liferay.portal.kernel.service.CompanyLocalService;
import com.liferay.portal.kernel.service.GroupLocalService;
import com.liferay.portal.kernel.service.GroupLocalServiceUtil;
import com.liferay.portal.kernel.service.PasswordPolicyLocalService;
import com.liferay.portal.kernel.service.PortalPreferencesLocalService;
import com.liferay.portal.kernel.service.PortletPreferencesLocalService;
import com.liferay.portal.kernel.service.RememberMeTokenLocalService;
import com.liferay.portal.kernel.service.RoleLocalService;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.service.ServiceContextThreadLocal;
import com.liferay.portal.kernel.service.ServiceWrapper;
import com.liferay.portal.kernel.service.SystemEventLocalService;
import com.liferay.portal.kernel.service.TeamLocalService;
import com.liferay.portal.kernel.service.TicketLocalService;
import com.liferay.portal.kernel.service.UserGroupLocalService;
import com.liferay.portal.kernel.service.UserLocalService;
import com.liferay.portal.kernel.service.UserNotificationEventLocalService;
import com.liferay.portal.kernel.service.WorkflowDefinitionLinkLocalService;
import com.liferay.portal.kernel.test.AssertUtils;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.randomizerbumpers.NumericStringRandomizerBumper;
import com.liferay.portal.kernel.test.randomizerbumpers.UniqueStringRandomizerBumper;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.rule.DataGuard;
import com.liferay.portal.kernel.test.util.CompanyTestUtil;
import com.liferay.portal.kernel.test.util.FIPSModeTestUtil;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.OrganizationTestUtil;
import com.liferay.portal.kernel.test.util.PropsValuesTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.RoleTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.UserGroupTestUtil;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.transaction.Propagation;
import com.liferay.portal.kernel.transaction.TransactionConfig;
import com.liferay.portal.kernel.transaction.TransactionInvokerUtil;
import com.liferay.portal.kernel.util.ArrayUtil;
import com.liferay.portal.kernel.util.Base64;
import com.liferay.portal.kernel.util.BatchProcessor;
import com.liferay.portal.kernel.util.Constants;
import com.liferay.portal.kernel.util.DateUtil;
import com.liferay.portal.kernel.util.DigesterUtil;
import com.liferay.portal.kernel.util.GetterUtil;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.HashMapDictionaryBuilder;
import com.liferay.portal.kernel.util.HttpUtil;
import com.liferay.portal.kernel.util.LinkedHashMapBuilder;
import com.liferay.portal.kernel.util.ListUtil;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.OrderByComparator;
import com.liferay.portal.kernel.util.Portal;
import com.liferay.portal.kernel.util.PortletKeys;
import com.liferay.portal.kernel.util.PropsKeys;
import com.liferay.portal.kernel.util.PropsValues;
import com.liferay.portal.kernel.util.ProxyUtil;
import com.liferay.portal.kernel.util.Validator;
import com.liferay.portal.kernel.util.comparator.UserLastLoginDateComparator;
import com.liferay.portal.kernel.workflow.WorkflowConstants;
import com.liferay.portal.kernel.workflow.WorkflowHandler;
import com.liferay.portal.kernel.workflow.WorkflowHandlerRegistryUtil;
import com.liferay.portal.kernel.workflow.WorkflowTask;
import com.liferay.portal.kernel.workflow.WorkflowTaskManager;
import com.liferay.portal.model.impl.UserImpl;
import com.liferay.portal.security.audit.AuditMessageProcessor;
import com.liferay.portal.security.audit.event.generators.constants.EventTypes;
import com.liferay.portal.security.ldap.test.util.configuration.LDAPAuthConfigurationProviderTemporarySwapper;
import com.liferay.portal.service.impl.UserLocalServiceImpl;
import com.liferay.portal.spring.aop.AopInvocationHandler;
import com.liferay.portal.test.mail.MailMessage;
import com.liferay.portal.test.mail.MailServiceTestUtil;
import com.liferay.portal.test.rule.FeatureFlag;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;
import com.liferay.portal.test.rule.SynchronousMailTestRule;

import java.awt.image.BufferedImage;

import java.io.Serializable;

import java.nio.charset.StandardCharsets;

import java.security.MessageDigest;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.junit.AfterClass;
import org.junit.Assert;
import org.junit.Before;
import org.junit.BeforeClass;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

import org.osgi.framework.Bundle;
import org.osgi.framework.BundleContext;
import org.osgi.framework.FrameworkUtil;
import org.osgi.framework.ServiceRegistration;

/**
 * @author Michael C. Han
 */
@DataGuard(scope = DataGuard.Scope.METHOD)
@RunWith(Arquillian.class)
public class UserLocalServiceTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE,
			SynchronousMailTestRule.INSTANCE);

	@BeforeClass
	public static void setUpClass() throws Exception {
		_originalName = PrincipalThreadLocal.getName();

		PrincipalThreadLocal.setName(TestPropsValues.getUserId());
	}

	@AfterClass
	public static void tearDownClass() throws Exception {
		PrincipalThreadLocal.setName(_originalName);
	}

	@Before
	public void setUp() throws Exception {
		Bundle bundle = FrameworkUtil.getBundle(UserLocalServiceTest.class);

		_bundleContext = bundle.getBundleContext();
	}

	@Test
	public void testAddLDAPUserWithLDAPPasswordPolicy() throws Exception {
		try (LDAPAuthConfigurationProviderTemporarySwapper
				ldapAuthConfigurationProviderTemporarySwapper =
					new LDAPAuthConfigurationProviderTemporarySwapper(
						TestPropsValues.getCompanyId(), true);
			SafeCloseable safeCloseable =
				_updateDefaultPasswordPolicyWithSafeCloseable(
					passwordPolicy -> {
						passwordPolicy.setChangeRequired(true);
						passwordPolicy.setCheckSyntax(true);
					})) {

			User user = _addUser(true, "abc");

			Assert.assertFalse(user.isPasswordReset());
			Assert.assertEquals(1, user.getLdapServerId());
			Assert.assertNull(user.getPasswordPolicy());
		}
	}

	@Test
	public void testAddLDAPUserWithoutLDAPPasswordPolicy() throws Exception {
		try (LDAPAuthConfigurationProviderTemporarySwapper
				ldapAuthConfigurationProviderTemporarySwapper =
					new LDAPAuthConfigurationProviderTemporarySwapper(
						TestPropsValues.getCompanyId(), false);
			SafeCloseable safeCloseable =
				_updateDefaultPasswordPolicyWithSafeCloseable(
					passwordPolicy -> {
						passwordPolicy.setChangeRequired(true);
						passwordPolicy.setCheckSyntax(true);
					})) {

			AssertUtils.assertFailure(
				UserPasswordException.class,
				"Password for user 0 must be at least 6 characters",
				() -> _addUser(true, "abc"));

			_assertUserHasPasswordPolicy(true, _addUser(true, "Liferay123"));
		}
	}

	@Test
	public void testAddUser() throws Exception {
		UserGroup userGroup = UserGroupTestUtil.addUserGroup();

		User user = _userLocalService.addUser(
			0, TestPropsValues.getCompanyId(), true, StringPool.BLANK,
			StringPool.BLANK, true, StringPool.BLANK,
			RandomTestUtil.randomString() + "@liferay.com", LocaleUtil.US,
			RandomTestUtil.randomString(), RandomTestUtil.randomString(),
			RandomTestUtil.randomString(), 0, 0, true, 1, 1, 1970,
			StringPool.BLANK, UserConstants.TYPE_REGULAR, new long[0],
			new long[0], new long[0], new long[] {userGroup.getUserGroupId()},
			false,
			ServiceContextTestUtil.getServiceContext(
				TestPropsValues.getCompanyId(), TestPropsValues.getGroupId(),
				TestPropsValues.getUserId()));

		_assertSearchUserGroup(true, user, userGroup);
	}

	@Test
	public void testAddUserGroupUsers() throws Exception {
		User user1 = UserTestUtil.addUser();
		UserGroup userGroup = UserGroupTestUtil.addUserGroup();

		_userLocalService.addUserGroupUser(
			userGroup.getUserGroupId(), user1.getUserId());

		_assertSearchUserGroup(true, user1, userGroup);

		User user2 = UserTestUtil.addUser();

		_assertSearchUserGroup(false, user2, userGroup);

		_userLocalService.addUserGroupUsers(
			userGroup.getUserGroupId(), Collections.singletonList(user2));

		_assertSearchUserGroup(true, user2, userGroup);
	}

	@Test
	public void testAddUserWithAutoPassword() throws Exception {
		User user = _addUser(LocaleUtil.US);

		List<Ticket> tickets = _ticketLocalService.getTickets(
			user.getCompanyId(), User.class.getName(), user.getUserId());

		Ticket ticket = tickets.get(0);

		Assert.assertNotNull(ticket.getExpirationDate());
		Assert.assertEquals(TicketConstants.TYPE_PASSWORD, ticket.getType());

		Assert.assertEquals(tickets.toString(), 1, tickets.size());
	}

	@Test
	@TestInfo("LPS-104643")
	public void testAddUserWithDuplicateEmailAddress() throws Exception {
		User user = UserTestUtil.addUser();

		try {
			_userLocalService.addUser(
				0, TestPropsValues.getCompanyId(), true, StringPool.BLANK,
				StringPool.BLANK, false, RandomTestUtil.randomString(),
				user.getEmailAddress(), LocaleUtil.US,
				RandomTestUtil.randomString(), RandomTestUtil.randomString(),
				RandomTestUtil.randomString(), 0, 0, true, 1, 1, 1970,
				StringPool.BLANK, UserConstants.TYPE_REGULAR, new long[0],
				new long[0], new long[0], new long[0], false,
				ServiceContextTestUtil.getServiceContext(
					TestPropsValues.getCompanyId(),
					TestPropsValues.getGroupId(), TestPropsValues.getUserId()));

			Assert.fail();
		}
		catch (UserEmailAddressException.MustNotBeDuplicate
					userEmailAddressException) {

			Assert.assertEquals(
				userEmailAddressException.getMessage(),
				String.format(
					"A user with company %s and email address %s is already " +
						"in use",
					user.getCompanyId(), user.getEmailAddress()));
		}
	}

	@Test
	public void testAddUserWithEmptyPassword() throws Exception {
		User user = _userLocalService.addUser(
			0, TestPropsValues.getCompanyId(), true, StringPool.BLANK,
			StringPool.BLANK, false, RandomTestUtil.randomString(),
			RandomTestUtil.randomString() + "@liferay.com", LocaleUtil.US,
			RandomTestUtil.randomString(), RandomTestUtil.randomString(),
			RandomTestUtil.randomString(), 0, 0, true, 1, 1, 1970,
			StringPool.BLANK, UserConstants.TYPE_REGULAR, new long[0],
			new long[0], new long[0], new long[0], false,
			ServiceContextTestUtil.getServiceContext(
				TestPropsValues.getCompanyId(), TestPropsValues.getGroupId(),
				TestPropsValues.getUserId()));

		Assert.assertTrue(Validator.isNull(user.getPassword()));

		String password = RandomTestUtil.randomString(
			UniqueStringRandomizerBumper.INSTANCE);

		user = _userLocalService.addUser(
			0, TestPropsValues.getCompanyId(), false, password, password, false,
			RandomTestUtil.randomString(),
			RandomTestUtil.randomString() + "@liferay.com", LocaleUtil.US,
			RandomTestUtil.randomString(), RandomTestUtil.randomString(),
			RandomTestUtil.randomString(), 0, 0, true, 1, 1, 1970,
			StringPool.BLANK, UserConstants.TYPE_REGULAR, new long[0],
			new long[0], new long[0], new long[0], false,
			ServiceContextTestUtil.getServiceContext(
				TestPropsValues.getCompanyId(), TestPropsValues.getGroupId(),
				TestPropsValues.getUserId()));

		Assert.assertTrue(Validator.isNotNull(user.getPassword()));
	}

	@Test(expected = ContactBirthdayException.class)
	public void testAddUserWithInvalidBirthday() throws Exception {
		_userLocalService.addUser(
			0, TestPropsValues.getCompanyId(), true, StringPool.BLANK,
			StringPool.BLANK, false, RandomTestUtil.randomString(),
			RandomTestUtil.randomString() + "@liferay.com", LocaleUtil.US,
			RandomTestUtil.randomString(), RandomTestUtil.randomString(),
			RandomTestUtil.randomString(), 0, 0, true, 1, 1, 2099,
			StringPool.BLANK, UserConstants.TYPE_REGULAR, new long[0],
			new long[0], new long[0], new long[0], false,
			ServiceContextTestUtil.getServiceContext(
				TestPropsValues.getCompanyId(), TestPropsValues.getGroupId(),
				TestPropsValues.getUserId()));
	}

	@Test(expected = UserEmailAddressException.class)
	public void testAddUserWithInvalidEmailAddressDomain() throws Exception {
		_userLocalService.addUser(
			0, TestPropsValues.getCompanyId(), true, StringPool.BLANK,
			StringPool.BLANK, false, RandomTestUtil.randomString(),
			RandomTestUtil.randomString() + "@liferay_123.com", LocaleUtil.US,
			RandomTestUtil.randomString(), RandomTestUtil.randomString(),
			RandomTestUtil.randomString(), 0, 0, true, 1, 1, 1970,
			StringPool.BLANK, UserConstants.TYPE_REGULAR, new long[0],
			new long[0], new long[0], new long[0], false,
			ServiceContextTestUtil.getServiceContext(
				TestPropsValues.getCompanyId(), TestPropsValues.getGroupId(),
				TestPropsValues.getUserId()));
	}

	@Test
	@TestInfo("LPS-12849")
	public void testAddUserWithInvalidScreenName() throws Exception {
		_userLocalService.addUser(
			0, TestPropsValues.getCompanyId(), true, StringPool.BLANK,
			StringPool.BLANK, false, "01234",
			RandomTestUtil.randomString() + "@liferay.com", LocaleUtil.US,
			RandomTestUtil.randomString(), RandomTestUtil.randomString(),
			RandomTestUtil.randomString(), 0, 0, true, 1, 1, 1970,
			StringPool.BLANK, UserConstants.TYPE_REGULAR, new long[0],
			new long[0], new long[0], new long[0], false,
			ServiceContextTestUtil.getServiceContext(
				TestPropsValues.getCompanyId(), TestPropsValues.getGroupId(),
				TestPropsValues.getUserId()));

		try (SafeCloseable safeCloseable =
				PropsValuesTestUtil.swapWithSafeCloseable(
					"USERS_SCREEN_NAME_ALLOW_NUMERIC", false)) {

			try {
				_userLocalService.addUser(
					0, TestPropsValues.getCompanyId(), true, StringPool.BLANK,
					StringPool.BLANK, false, "56789",
					RandomTestUtil.randomString() + "@liferay.com",
					LocaleUtil.US, RandomTestUtil.randomString(),
					RandomTestUtil.randomString(),
					RandomTestUtil.randomString(), 0, 0, true, 1, 1, 1970,
					StringPool.BLANK, UserConstants.TYPE_REGULAR, new long[0],
					new long[0], new long[0], new long[0], false,
					ServiceContextTestUtil.getServiceContext(
						TestPropsValues.getCompanyId(),
						TestPropsValues.getGroupId(),
						TestPropsValues.getUserId()));

				Assert.fail();
			}
			catch (UserScreenNameException userScreenNameException) {
				String message = userScreenNameException.getMessage();

				Assert.assertTrue(message.contains("must not be numeric"));
			}
		}
	}

	@Test
	public void testAddUserWithLDAPPasswordPolicy() throws Exception {
		try (LDAPAuthConfigurationProviderTemporarySwapper
				ldapAuthConfigurationProviderTemporarySwapper =
					new LDAPAuthConfigurationProviderTemporarySwapper(
						TestPropsValues.getCompanyId(), true);
			SafeCloseable safeCloseable =
				_updateDefaultPasswordPolicyWithSafeCloseable(
					passwordPolicy -> {
						passwordPolicy.setChangeRequired(true);
						passwordPolicy.setCheckSyntax(true);
					})) {

			AssertUtils.assertFailure(
				UserPasswordException.class,
				"Password for user 0 must be at least 6 characters",
				() -> _addUser(false, "abc"));

			_assertUserHasPasswordPolicy(false, _addUser(false, "Liferay123"));
		}
	}

	@Test
	@TestInfo("LPD-105501")
	public void testAddUserWithUserLanguageId() throws Exception {
		int initialInboxSize = MailServiceTestUtil.getInboxSize();

		_addUser(LocaleUtil.FRANCE);

		Assert.assertEquals(
			initialInboxSize + 1, MailServiceTestUtil.getInboxSize());
		Assert.assertTrue(
			MailServiceTestUtil.lastMailMessageContains(
				"/portal/update_password?"));
		Assert.assertTrue(
			MailServiceTestUtil.lastMailMessageContains(
				"doAsUserLanguageId=fr_FR"));
		Assert.assertFalse(
			MailServiceTestUtil.lastMailMessageContains("languageId="));

		MailMessage mailMessage = MailServiceTestUtil.getLastMailMessage();

		String content = HttpUtil.URLtoString(
			_getUpdatePasswordURL(mailMessage.getBody()), true);

		Assert.assertTrue(
			content,
			content.contains(
				LanguageUtil.get(LocaleUtil.FRANCE, "change-password")));
		Assert.assertTrue(content, content.contains(" lang=\"fr-FR\""));
	}

	@Test
	public void testAuthenticateByEmailAddress() throws Exception {
		User user = UserTestUtil.addUser();

		user = _userLocalService.updatePassword(
			user.getUserId(), "password", "password", false, true);

		try (SafeCloseable safeCloseable =
				_updateDefaultPasswordPolicyWithSafeCloseable(
					passwordPolicy -> {
						passwordPolicy.setExpireable(true);
						passwordPolicy.setMaxAge(0);
					})) {

			int failedLoginAttempts = user.getFailedLoginAttempts();

			Assert.assertEquals(
				Authenticator.FAILURE,
				_userLocalService.authenticateByEmailAddress(
					user.getCompanyId(), user.getEmailAddress(),
					RandomTestUtil.randomString(), null, null, null));

			long companyId = user.getCompanyId();
			String emailAddress = user.getEmailAddress();

			AssertUtils.assertFailure(
				PasswordExpiredException.class, null,
				() -> _userLocalService.authenticateByEmailAddress(
					companyId, emailAddress, "password", null, null, null));

			EntityCacheUtil.removeResult(UserImpl.class, user.getUserId());

			user = _userLocalService.fetchUser(user.getUserId());

			Assert.assertEquals(
				failedLoginAttempts + 2, user.getFailedLoginAttempts());
		}

		try (SafeCloseable safeCloseable =
				_updateDefaultPasswordPolicyWithSafeCloseable(
					passwordPolicy -> {
						passwordPolicy.setExpireable(false);
						passwordPolicy.setMaxAge(0);
					})) {

			user.setPassword("password");
			user.setPasswordEncrypted(false);

			user = _userLocalService.updateUser(user);

			long mvccVersion = user.getMvccVersion();

			EntityCacheUtil.removeResult(UserImpl.class, user.getUserId());

			Assert.assertEquals(
				Authenticator.SUCCESS,
				_userLocalService.authenticateByEmailAddress(
					user.getCompanyId(), user.getEmailAddress(), "password",
					null, null, null));

			EntityCacheUtil.removeResult(UserImpl.class, user.getUserId());

			user = _userLocalService.fetchUser(user.getUserId());

			Assert.assertEquals(0, user.getFailedLoginAttempts());
			Assert.assertEquals(mvccVersion + 1, user.getMvccVersion());
			Assert.assertTrue(user.isPasswordEncrypted());

			Assert.assertEquals(
				Authenticator.SUCCESS,
				_userLocalService.authenticateByEmailAddress(
					user.getCompanyId(), user.getEmailAddress(), "password",
					null, null, null));

			EntityCacheUtil.removeResult(UserImpl.class, user.getUserId());

			User curUser = _userLocalService.fetchUser(user.getUserId());

			Assert.assertEquals(
				user.getModifiedDate(), curUser.getModifiedDate());
			Assert.assertEquals(
				user.getMvccVersion(), curUser.getMvccVersion());
		}
	}

	@Test
	public void testAuthenticateByEmailAddressWithOutdatedPasswordsEncryptionAlgorithm()
		throws Exception {

		try (SafeCloseable safeCloseable =
				_updateDefaultPasswordPolicyWithSafeCloseable(
					passwordPolicy -> passwordPolicy.setChangeable(false))) {

			_testAuthenticateByEmailAddressWithLegacyHashInFIPSMode(0, "MD5");
		}

		_testAuthenticateByEmailAddressWithLegacyHashInFIPSMode(1, "BCRYPT/10");
		_testAuthenticateByEmailAddressWithLegacyHashInFIPSMode(1, "MD5");
		_testAuthenticateByEmailAddressWithLegacyHashInFIPSMode(1, "NONE");
		_testAuthenticateByEmailAddressWithLegacyHashInFIPSMode(1, "SSHA");
		_testAuthenticateByEmailAddressWithMACInFIPSMode();
		_testAuthenticateByEmailAddressWithOutdatedPasswordsEncryptionAlgorithm(
			"BCRYPT/15", "BCRYPT/10");
		_testAuthenticateByEmailAddressWithOutdatedPasswordsEncryptionAlgorithm(
			"PBKDF2WITHHMACSHA1/160/2600000", "PBKDF2WITHHMACSHA1/160/1300000");
		_testAuthenticateByEmailAddressWithOutdatedPasswordsEncryptionAlgorithm(
			"SHA-384", "PBKDF2WITHHMACSHA1/160/1300000");
		_testAuthenticateByEmailAddressWithOutdatedPasswordsEncryptionAlgorithmInFIPSMode(
			Authenticator.FAILURE, 0, "PBKDF2WITHHMACSHA1/160/1300000",
			RandomTestUtil.randomString(13));
		_testAuthenticateByEmailAddressWithOutdatedPasswordsEncryptionAlgorithmInFIPSMode(
			Authenticator.SUCCESS, 1, "PBKDF2WITHHMACSHA256/256/1300000",
			RandomTestUtil.randomString(14));
	}

	@Test
	@TestInfo("LPD-117791")
	public void testAuthenticateByUserId() throws Exception {
		ServiceRegistration<Authenticator> serviceRegistration =
			_bundleContext.registerService(
				Authenticator.class,
				(Authenticator)ProxyUtil.newProxyInstance(
					Authenticator.class.getClassLoader(),
					new Class<?>[] {Authenticator.class},
					(proxy, method, args) -> Authenticator.SKIP_LIFERAY_CHECK),
				HashMapDictionaryBuilder.<String, Object>put(
					"key", PropsKeys.AUTH_PIPELINE_PRE
				).put(
					"service.ranking", Integer.MAX_VALUE
				).build());

		try {
			_company = CompanyTestUtil.addCompany();

			User user = UserTestUtil.addUser();

			Map<String, Object> resultsMap = new HashMap<>();

			Assert.assertEquals(
				Authenticator.DNE,
				_userLocalService.authenticateByUserId(
					_company.getCompanyId(), user.getUserId(),
					RandomTestUtil.randomString(), null, null, resultsMap));

			Assert.assertTrue(resultsMap.isEmpty());

			Assert.assertEquals(
				Authenticator.SUCCESS,
				_userLocalService.authenticateByUserId(
					user.getCompanyId(), user.getUserId(),
					RandomTestUtil.randomString(), null, null, resultsMap));

			Assert.assertEquals(user.getUserId(), resultsMap.get("userId"));
		}
		finally {
			serviceRegistration.unregister();
		}
	}

	@Test
	public void testAuthenticateForDigest() throws Exception {
		String method = RandomTestUtil.randomString();
		String nonce = RandomTestUtil.randomString();
		String password = RandomTestUtil.randomString();
		String uriString = RandomTestUtil.randomString();

		User user = UserTestUtil.addUser();

		Assert.assertEquals(
			user.getUserId(),
			_authenticateForDigest(
				DigesterUtil.MD5, user.getCompanyId(), method, nonce, password,
				uriString, user));

		_company = CompanyTestUtil.addCompany();

		Assert.assertEquals(
			0,
			_authenticateForDigest(
				DigesterUtil.MD5, _company.getCompanyId(), method, nonce,
				password, uriString, user));

		try (SafeCloseable safeCloseable =
				PropsValuesTestUtil.swapWithSafeCloseable(
					"FIPS_ENABLED", true)) {

			Assert.assertEquals(
				0,
				_authenticateForDigest(
					DigesterUtil.MD5, user.getCompanyId(), method, nonce,
					password, uriString, user));
			Assert.assertEquals(
				user.getUserId(),
				_authenticateForDigest(
					DigesterUtil.SHA_256, user.getCompanyId(), method, nonce,
					password, uriString, user));
		}
	}

	@Test
	public void testAuthenticationWhenUserDoesNotExist() throws Exception {
		List<AuditMessage> auditMessages = new ArrayList<>();

		ServiceRegistration<AuditMessageProcessor> serviceRegistration =
			_bundleContext.registerService(
				AuditMessageProcessor.class, auditMessages::add,
				HashMapDictionaryBuilder.<String, Object>put(
					"eventTypes", EventTypes.LOGIN_DNE
				).build());

		try {
			Assert.assertEquals(
				Authenticator.DNE,
				_userLocalService.authenticateByEmailAddress(
					RandomTestUtil.randomLong(), RandomTestUtil.randomString(),
					RandomTestUtil.randomString(), null, null, null));

			AuditMessage auditMessage = auditMessages.get(0);

			JSONObject additionalInfoJSONObject =
				auditMessage.getAdditionalInfo();

			Assert.assertEquals(
				"emailAddress", additionalInfoJSONObject.getString("authType"));
			Assert.assertEquals(
				"User does not exist",
				additionalInfoJSONObject.getString("reason"));

			Assert.assertEquals(
				EventTypes.LOGIN_DNE, auditMessage.getEventType());

			Assert.assertEquals(
				auditMessages.toString(), 1, auditMessages.size());
		}
		finally {
			serviceRegistration.unregister();
		}
	}

	@Test
	public void testCheckLockoutLDAPUserWithLDAPPasswordPolicy()
		throws Exception {

		try (LDAPAuthConfigurationProviderTemporarySwapper
				ldapAuthConfigurationProviderTemporarySwapper =
					new LDAPAuthConfigurationProviderTemporarySwapper(
						TestPropsValues.getCompanyId(), true);
			SafeCloseable safeCloseable =
				_updateDefaultPasswordPolicyWithSafeCloseable(
					passwordPolicy -> passwordPolicy.setLockout(true))) {

			User user = UserTestUtil.addUser();

			user.setLdapServerId(1);
			user.setLockout(true);
			user.setLockoutDate(user.getModifiedDate());

			user = _userLocalService.updateUser(user);

			_userLocalService.checkLockout(user);
		}
	}

	@Test(expected = UserLockoutException.PasswordPolicyLockout.class)
	public void testCheckLockoutLDAPUserWithoutLDAPPasswordPolicy()
		throws Exception {

		try (LDAPAuthConfigurationProviderTemporarySwapper
				ldapAuthConfigurationProviderTemporarySwapper =
					new LDAPAuthConfigurationProviderTemporarySwapper(
						TestPropsValues.getCompanyId(), false);
			SafeCloseable safeCloseable =
				_updateDefaultPasswordPolicyWithSafeCloseable(
					passwordPolicy -> passwordPolicy.setLockout(true))) {

			User user = UserTestUtil.addUser();

			user.setLdapServerId(1);
			user.setLockout(true);
			user.setLockoutDate(user.getModifiedDate());

			user = _userLocalService.updateUser(user);

			_userLocalService.checkLockout(user);

			Assert.fail("Password policy is not being enforced");
		}
	}

	@Test(expected = UserLockoutException.PasswordPolicyLockout.class)
	public void testCheckLockoutPortalUserWithLDAPPasswordPolicy()
		throws Exception {

		try (LDAPAuthConfigurationProviderTemporarySwapper
				ldapAuthConfigurationProviderTemporarySwapper =
					new LDAPAuthConfigurationProviderTemporarySwapper(
						TestPropsValues.getCompanyId(), true);
			SafeCloseable safeCloseable =
				_updateDefaultPasswordPolicyWithSafeCloseable(
					passwordPolicy -> passwordPolicy.setLockout(true))) {

			User user = UserTestUtil.addUser();

			user.setLockout(true);
			user.setLockoutDate(user.getModifiedDate());

			user = _userLocalService.updateUser(user);

			_userLocalService.checkLockout(user);
		}
	}

	@Test
	public void testClearGroupUsers() throws Exception {
		Group group = GroupTestUtil.addGroup();
		User user = UserTestUtil.addUser();

		_userLocalService.addGroupUser(group.getGroupId(), user);

		_assertSearchUser(true, "usersGroups", group.getGroupId(), user);

		_userLocalService.clearGroupUsers(group.getGroupId());

		_assertSearchUser(false, "usersGroups", group.getGroupId(), user);
	}

	@Test
	public void testClearOrganizationUsers() throws Exception {
		Organization organization = OrganizationTestUtil.addOrganization();
		User user = UserTestUtil.addUser();

		_userLocalService.addOrganizationUser(
			organization.getOrganizationId(), user);

		_assertSearchUser(
			true, "usersOrgs", organization.getOrganizationId(), user);

		_userLocalService.clearOrganizationUsers(
			organization.getOrganizationId());

		_assertSearchUser(
			false, "usersOrgs", organization.getOrganizationId(), user);
	}

	@Test
	public void testClearRoleUsers() throws Exception {
		Role role = RoleTestUtil.addRole(RoleConstants.TYPE_REGULAR);
		User user = UserTestUtil.addUser();

		_userLocalService.addRoleUser(role.getRoleId(), user);

		_assertSearchUser(true, "usersRoles", role.getRoleId(), user);

		_userLocalService.clearRoleUsers(role.getRoleId());

		_assertSearchUser(false, "usersRoles", role.getRoleId(), user);
	}

	@Test
	public void testClearTeamUsers() throws Exception {
		Team team = _addTeam();
		User user = UserTestUtil.addUser();

		_userLocalService.addTeamUser(team.getTeamId(), user);

		_assertSearchUser(true, "usersTeams", team.getTeamId(), user);

		_userLocalService.clearTeamUsers(team.getTeamId());

		_assertSearchUser(false, "usersTeams", team.getTeamId(), user);
	}

	@Test
	public void testClearUserGroupUsers() throws Exception {
		User user = UserTestUtil.addUser();
		UserGroup userGroup = UserGroupTestUtil.addUserGroup();

		_userLocalService.addUserGroupUser(userGroup.getUserGroupId(), user);

		_assertSearchUser(
			true, "usersUserGroups", userGroup.getUserGroupId(), user);
		_assertSearchUserGroup(true, user, userGroup);

		_userLocalService.clearUserGroupUsers(userGroup.getUserGroupId());

		_assertSearchUser(
			false, "usersUserGroups", userGroup.getUserGroupId(), user);
		_assertSearchUserGroup(false, user, userGroup);
	}

	@Test
	public void testDeleteGroupUser() throws Exception {
		Group group = GroupTestUtil.addGroup();
		User user = UserTestUtil.addUser();

		_userLocalService.addGroupUser(group.getGroupId(), user);

		_assertSearchUser(true, "usersGroups", group.getGroupId(), user);

		_userLocalService.deleteGroupUser(group.getGroupId(), user.getUserId());

		_assertSearchUser(false, "usersGroups", group.getGroupId(), user);

		_userLocalService.addGroupUser(group.getGroupId(), user);

		_assertSearchUser(true, "usersGroups", group.getGroupId(), user);

		_userLocalService.deleteGroupUser(group.getGroupId(), user);

		_assertSearchUser(false, "usersGroups", group.getGroupId(), user);
	}

	@Test
	public void testDeleteGroupUsers() throws Exception {
		Group group = GroupTestUtil.addGroup();
		User user = UserTestUtil.addUser();

		_userLocalService.addGroupUsers(
			group.getGroupId(), new long[] {user.getUserId()});

		_assertSearchUser(true, "usersGroups", group.getGroupId(), user);

		_userLocalService.deleteGroupUsers(
			group.getGroupId(), new long[] {user.getUserId()});

		_assertSearchUser(false, "usersGroups", group.getGroupId(), user);

		_userLocalService.addGroupUsers(
			group.getGroupId(), Collections.singletonList(user));

		_assertSearchUser(true, "usersGroups", group.getGroupId(), user);

		_userLocalService.deleteGroupUsers(
			group.getGroupId(), Collections.singletonList(user));

		_assertSearchUser(false, "usersGroups", group.getGroupId(), user);
	}

	@Test
	public void testDeleteOrganizationUser() throws Exception {
		Organization organization = OrganizationTestUtil.addOrganization();
		User user = UserTestUtil.addUser();

		_userLocalService.addOrganizationUser(
			organization.getOrganizationId(), user);

		_assertSearchUser(
			true, "usersOrgs", organization.getOrganizationId(), user);

		_userLocalService.deleteOrganizationUser(
			organization.getOrganizationId(), user.getUserId());

		_assertSearchUser(
			false, "usersOrgs", organization.getOrganizationId(), user);

		_userLocalService.addOrganizationUser(
			organization.getOrganizationId(), user);

		_assertSearchUser(
			true, "usersOrgs", organization.getOrganizationId(), user);

		_userLocalService.deleteOrganizationUser(
			organization.getOrganizationId(), user);

		_assertSearchUser(
			false, "usersOrgs", organization.getOrganizationId(), user);
	}

	@Test
	public void testDeleteOrganizationUsers() throws Exception {
		Organization organization = OrganizationTestUtil.addOrganization();
		User user = UserTestUtil.addUser();

		_userLocalService.addOrganizationUsers(
			organization.getOrganizationId(), new long[] {user.getUserId()});

		_assertSearchUser(
			true, "usersOrgs", organization.getOrganizationId(), user);

		_userLocalService.deleteOrganizationUsers(
			organization.getOrganizationId(), new long[] {user.getUserId()});

		_assertSearchUser(
			false, "usersOrgs", organization.getOrganizationId(), user);

		_userLocalService.addOrganizationUsers(
			organization.getOrganizationId(), Collections.singletonList(user));

		_assertSearchUser(
			true, "usersOrgs", organization.getOrganizationId(), user);

		_userLocalService.deleteOrganizationUsers(
			organization.getOrganizationId(), Collections.singletonList(user));

		_assertSearchUser(
			false, "usersOrgs", organization.getOrganizationId(), user);
	}

	@Test
	public void testDeletePortrait() throws Exception {
		User user = UserTestUtil.addUser();

		_userLocalService.updatePortrait(
			user.getUserId(),
			ImageToolUtil.getBytes(
				new BufferedImage(1, 1, BufferedImage.TYPE_INT_RGB), "png"));

		_userLocalService.deletePortrait(user.getUserId());

		user = _userLocalService.getUser(user.getUserId());

		Assert.assertEquals(0, user.getPortraitId());
	}

	@Test
	public void testDeleteRoleUser() throws Exception {
		Role role = RoleTestUtil.addRole(RoleConstants.TYPE_REGULAR);
		User user = UserTestUtil.addUser();

		_userLocalService.addRoleUser(role.getRoleId(), user);

		_assertSearchUser(true, "usersRoles", role.getRoleId(), user);

		_userLocalService.deleteRoleUser(role.getRoleId(), user.getUserId());

		_assertSearchUser(false, "usersRoles", role.getRoleId(), user);

		_userLocalService.addRoleUser(role.getRoleId(), user);

		_assertSearchUser(true, "usersRoles", role.getRoleId(), user);

		_userLocalService.deleteRoleUser(role.getRoleId(), user);

		_assertSearchUser(false, "usersRoles", role.getRoleId(), user);
	}

	@Test
	public void testDeleteRoleUsers() throws Exception {
		Role role = RoleTestUtil.addRole(RoleConstants.TYPE_REGULAR);
		User user = UserTestUtil.addUser();

		_userLocalService.addRoleUsers(
			role.getRoleId(), new long[] {user.getUserId()});

		_assertSearchUser(true, "usersRoles", role.getRoleId(), user);

		_userLocalService.deleteRoleUsers(
			role.getRoleId(), new long[] {user.getUserId()});

		_assertSearchUser(false, "usersRoles", role.getRoleId(), user);

		_userLocalService.addRoleUsers(
			role.getRoleId(), Collections.singletonList(user));

		_assertSearchUser(true, "usersRoles", role.getRoleId(), user);

		_userLocalService.deleteRoleUsers(
			role.getRoleId(), Collections.singletonList(user));

		_assertSearchUser(false, "usersRoles", role.getRoleId(), user);
	}

	@Test
	public void testDeleteTeamUser() throws Exception {
		Team team = _addTeam();
		User user = UserTestUtil.addUser();

		_userLocalService.addTeamUser(team.getTeamId(), user);

		_assertSearchUser(true, "usersTeams", team.getTeamId(), user);

		_userLocalService.deleteTeamUser(team.getTeamId(), user.getUserId());

		_assertSearchUser(false, "usersTeams", team.getTeamId(), user);

		_userLocalService.addTeamUser(team.getTeamId(), user);

		_assertSearchUser(true, "usersTeams", team.getTeamId(), user);

		_userLocalService.deleteTeamUser(team.getTeamId(), user);

		_assertSearchUser(false, "usersTeams", team.getTeamId(), user);
	}

	@Test
	public void testDeleteTeamUsers() throws Exception {
		Team team = _addTeam();
		User user = UserTestUtil.addUser();

		_userLocalService.addTeamUsers(
			team.getTeamId(), new long[] {user.getUserId()});

		_assertSearchUser(true, "usersTeams", team.getTeamId(), user);

		_userLocalService.deleteTeamUsers(
			team.getTeamId(), new long[] {user.getUserId()});

		_assertSearchUser(false, "usersTeams", team.getTeamId(), user);

		_userLocalService.addTeamUsers(
			team.getTeamId(), Collections.singletonList(user));

		_assertSearchUser(true, "usersTeams", team.getTeamId(), user);

		_userLocalService.deleteTeamUsers(
			team.getTeamId(), Collections.singletonList(user));

		_assertSearchUser(false, "usersTeams", team.getTeamId(), user);
	}

	@Test
	public void testDeleteUser() throws Exception {
		_testDeleteUser();
		_testDeleteUserAddsSystemEvent();
		_testDeleteUserDeletesNotificationEvents();
		_testDeleteUserDeletesPreferences();
		_testDeleteUserDeletesRememberMeTokens();
		_testDeleteUserDeletesTickets();
	}

	@Test
	public void testDeleteUserGroupUser() throws Exception {
		User user = UserTestUtil.addUser();
		UserGroup userGroup = UserGroupTestUtil.addUserGroup();

		_userLocalService.addUserGroupUser(userGroup.getUserGroupId(), user);

		Assert.assertTrue(
			_userLocalService.hasUserGroupUser(
				userGroup.getUserGroupId(), user.getUserId()));
		Assert.assertEquals(
			ListUtil.fromArray(user.getUserId()), _search(userGroup));

		_assertSearchUserGroup(true, user, userGroup);

		_userLocalService.deleteUserGroupUser(userGroup.getUserGroupId(), user);

		Assert.assertFalse(
			_userLocalService.hasUserGroupUser(
				userGroup.getUserGroupId(), user.getUserId()));

		Assert.assertEquals(Collections.emptyList(), _search(userGroup));

		_assertSearchUserGroup(false, user, userGroup);
	}

	@Test
	public void testDeleteUserGroupUsers() throws Exception {
		User user1 = UserTestUtil.addUser();
		User user2 = UserTestUtil.addUser();
		UserGroup userGroup = UserGroupTestUtil.addUserGroup();

		_userLocalService.addUserGroupUsers(
			userGroup.getUserGroupId(),
			new long[] {user1.getUserId(), user2.getUserId()});

		Assert.assertTrue(
			_userLocalService.hasUserGroupUsers(userGroup.getUserGroupId()));
		Assert.assertEquals(
			ListUtil.sort(
				ListUtil.fromArray(user1.getUserId(), user2.getUserId())),
			_search(userGroup));

		_assertSearchUserGroup(true, user1, userGroup);
		_assertSearchUserGroup(true, user2, userGroup);

		_userLocalService.deleteUserGroupUsers(
			userGroup.getUserGroupId(), Collections.singletonList(user1));

		Assert.assertFalse(
			_userLocalService.hasUserGroupUser(
				userGroup.getUserGroupId(), user1.getUserId()));
		Assert.assertEquals(
			ListUtil.fromArray(user2.getUserId()), _search(userGroup));

		_assertSearchUserGroup(false, user1, userGroup);
		_assertSearchUserGroup(true, user2, userGroup);

		_userLocalService.deleteUserGroupUsers(
			userGroup.getUserGroupId(), new long[] {user2.getUserId()});

		Assert.assertFalse(
			_userLocalService.hasUserGroupUsers(userGroup.getUserGroupId()));
		Assert.assertEquals(Collections.emptyList(), _search(userGroup));

		_assertSearchUserGroup(false, user2, userGroup);
	}

	@Test
	public void testGetGroupUsers() throws Exception {
		Group group = GroupTestUtil.addGroup();

		long[] userIds = _addUsers(20);

		_userLocalService.addGroupUsers(group.getGroupId(), userIds);

		long[] allGroupUserIds = _userLocalService.getGroupUserIds(
			group.getGroupId());

		Assert.assertEquals(
			allGroupUserIds.toString(), userIds.length + 1,
			allGroupUserIds.length);
		Assert.assertTrue(ArrayUtil.containsAll(allGroupUserIds, userIds));

		int start = 5;
		int delta = 5;

		List<User> partialGroupUsers = _userLocalService.getGroupUsers(
			group.getGroupId(), WorkflowConstants.STATUS_APPROVED, start,
			start + delta, null);

		Assert.assertEquals(
			partialGroupUsers.toString(), delta, partialGroupUsers.size());
		Assert.assertTrue(
			ArrayUtil.containsAll(
				allGroupUserIds,
				ListUtil.toLongArray(
					partialGroupUsers, User.USER_ID_ACCESSOR)));
	}

	@Test
	public void testGetOrganizationUsers() throws Exception {
		Organization organization = OrganizationTestUtil.addOrganization();

		long[] userIds = _addUsers(20);

		_userLocalService.addOrganizationUsers(
			organization.getOrganizationId(), userIds);

		long[] organizationUserIds = _userLocalService.getOrganizationUserIds(
			organization.getOrganizationId());

		Assert.assertEquals(
			organizationUserIds.toString(), userIds.length,
			organizationUserIds.length);
		Assert.assertTrue(ArrayUtil.containsAll(organizationUserIds, userIds));

		int start = 5;
		int delta = 5;

		List<User> organizationUsers = _userLocalService.getOrganizationUsers(
			organization.getOrganizationId(), WorkflowConstants.STATUS_APPROVED,
			start, start + delta, null);

		Assert.assertEquals(
			organizationUsers.toString(), delta, organizationUsers.size());
		Assert.assertTrue(
			ArrayUtil.containsAll(
				userIds,
				ListUtil.toLongArray(
					organizationUsers, User.USER_ID_ACCESSOR)));
	}

	@Test
	public void testGetOrganizationsAndUserGroupsUsersCount() throws Exception {
		long[] commonUserIds = _addUsers(5);

		int organizationIterations = 4;
		int uniqueOrganizationUsersCount = 0;

		long[] organizationIds = new long[organizationIterations];

		for (int i = 0; i < organizationIterations; i++) {
			long[] uniqueUserIds = _addUsers(organizationIterations);

			Organization organization = OrganizationTestUtil.addOrganization();

			_userLocalService.addOrganizationUsers(
				organization.getOrganizationId(), commonUserIds);
			_userLocalService.addOrganizationUsers(
				organization.getOrganizationId(), uniqueUserIds);

			organizationIds[i] = organization.getOrganizationId();

			uniqueOrganizationUsersCount += uniqueUserIds.length;
		}

		int uniqueUserGroupUsersCount = 0;

		int userGroupIterations = 3;

		long[] userGroupIds = new long[userGroupIterations];

		for (int i = 0; i < userGroupIterations; i++) {
			long[] uniqueUserIds = _addUsers(userGroupIterations);

			UserGroup userGroup = UserGroupTestUtil.addUserGroup();

			_userLocalService.addUserGroupUsers(
				userGroup.getUserGroupId(), commonUserIds);
			_userLocalService.addUserGroupUsers(
				userGroup.getUserGroupId(), uniqueUserIds);

			userGroupIds[i] = userGroup.getUserGroupId();

			uniqueUserGroupUsersCount += uniqueUserIds.length;
		}

		long[] emptyLongArray = new long[0];

		Assert.assertEquals(
			0,
			_userLocalService.getOrganizationsAndUserGroupsUsersCount(
				null, null));
		Assert.assertEquals(
			0,
			_userLocalService.getOrganizationsAndUserGroupsUsersCount(
				emptyLongArray.clone(), null));
		Assert.assertEquals(
			0,
			_userLocalService.getOrganizationsAndUserGroupsUsersCount(
				null, emptyLongArray.clone()));
		Assert.assertEquals(
			0,
			_userLocalService.getOrganizationsAndUserGroupsUsersCount(
				emptyLongArray.clone(), emptyLongArray.clone()));

		int commonUsersCount = commonUserIds.length;

		Assert.assertEquals(
			commonUsersCount + uniqueOrganizationUsersCount +
				uniqueUserGroupUsersCount,
			_userLocalService.getOrganizationsAndUserGroupsUsersCount(
				organizationIds, userGroupIds));

		Assert.assertEquals(
			commonUsersCount + uniqueOrganizationUsersCount,
			_userLocalService.getOrganizationsAndUserGroupsUsersCount(
				organizationIds, null));
		Assert.assertEquals(
			commonUsersCount + uniqueOrganizationUsersCount,
			_userLocalService.getOrganizationsAndUserGroupsUsersCount(
				organizationIds, emptyLongArray.clone()));
		Assert.assertEquals(
			commonUsersCount + uniqueUserGroupUsersCount,
			_userLocalService.getOrganizationsAndUserGroupsUsersCount(
				null, userGroupIds));
		Assert.assertEquals(
			commonUsersCount + uniqueUserGroupUsersCount,
			_userLocalService.getOrganizationsAndUserGroupsUsersCount(
				emptyLongArray.clone(), userGroupIds));
	}

	@Test
	public void testGetUserGroupUsers() throws Exception {
		UserGroup userGroup = UserGroupTestUtil.addUserGroup();

		long[] userIds = _addUsers(20);

		_userLocalService.addUserGroupUsers(
			userGroup.getUserGroupId(), userIds);

		List<User> userGroupUsers = _userLocalService.getUserGroupUsers(
			userGroup.getUserGroupId());

		Assert.assertEquals(
			userGroupUsers.toString(), userIds.length, userGroupUsers.size());
		Assert.assertTrue(
			ArrayUtil.containsAll(
				ListUtil.toLongArray(userGroupUsers, User.USER_ID_ACCESSOR),
				userIds));

		int start = 5;
		int delta = 5;

		userGroupUsers = _userLocalService.getUserGroupUsers(
			userGroup.getUserGroupId(), start, start + delta);

		Assert.assertEquals(
			userGroupUsers.toString(), delta, userGroupUsers.size());
		Assert.assertTrue(
			ArrayUtil.containsAll(
				userIds,
				ListUtil.toLongArray(userGroupUsers, User.USER_ID_ACCESSOR)));
	}

	@Test
	public void testLockoutUser() throws Exception {
		User user = UserTestUtil.addUser();

		user = _userLocalService.updatePassword(
			user.getUserId(), "password", "password", false, true);

		Assert.assertEquals(
			Authenticator.SUCCESS,
			_userLocalService.authenticateByEmailAddress(
				user.getCompanyId(), user.getEmailAddress(), "password", null,
				null, null));

		try (SafeCloseable safeCloseable =
				_updateDefaultPasswordPolicyWithSafeCloseable(
					passwordPolicy -> {
						passwordPolicy.setLockout(true);
						passwordPolicy.setMaxFailure(1);
					})) {

			int failedLoginAttempts = user.getFailedLoginAttempts();

			Assert.assertEquals(
				Authenticator.FAILURE,
				_userLocalService.authenticateByEmailAddress(
					user.getCompanyId(), user.getEmailAddress(),
					RandomTestUtil.randomString(), null, null, null));

			user = _userLocalService.getUser(user.getUserId());

			long companyId = user.getCompanyId();
			String emailAddress = user.getEmailAddress();

			PasswordPolicy passwordPolicy = user.getPasswordPolicy();

			String message = String.format(
				"User %s was locked on %s by password policy %s and will be " +
					"automatically unlocked on %s",
				user.getUserId(), user.getLockoutDate(),
				passwordPolicy.getName(), user.getUnlockDate(passwordPolicy));

			AssertUtils.assertFailure(
				UserLockoutException.PasswordPolicyLockout.class, message,
				() -> _userLocalService.authenticateByEmailAddress(
					companyId, emailAddress, "password", null, null, null));

			user = _userLocalService.fetchUser(user.getUserId());

			Assert.assertEquals(
				failedLoginAttempts + 2, user.getFailedLoginAttempts());
		}

		try (SafeCloseable safeCloseable =
				_updateDefaultPasswordPolicyWithSafeCloseable(
					passwordPolicy -> passwordPolicy.setLockout(false))) {

			Assert.assertEquals(
				Authenticator.SUCCESS,
				_userLocalService.authenticateByEmailAddress(
					user.getCompanyId(), user.getEmailAddress(), "password",
					null, null, null));
		}
	}

	@Test
	public void testPasswordHistory() throws Exception {
		User user = UserTestUtil.addUser();

		try (SafeCloseable safeCloseable =
				_updateDefaultPasswordPolicyWithSafeCloseable(
					passwordPolicy -> {
						passwordPolicy.setHistory(true);
						passwordPolicy.setHistoryCount(2);
					})) {

			ServiceContextThreadLocal.pushServiceContext(
				ServiceContextTestUtil.getServiceContext(
					user.getGroupId(), user.getUserId()));

			user = _userLocalService.updatePassword(
				user.getUserId(), "password1", "password1", false, false);

			user = _userLocalService.updatePassword(
				user.getUserId(), "password2", "password2", false, false);

			Assert.assertEquals(
				Authenticator.SUCCESS,
				_userLocalService.authenticateByEmailAddress(
					user.getCompanyId(), user.getEmailAddress(), "password2",
					null, null, null));

			_userLocalService.updatePassword(
				user.getUserId(), "password1", "password1", false, false);

			Assert.fail();
		}
		catch (PortalException portalException) {
			Assert.assertEquals(
				UserPasswordException.MustNotBeRecentlyUsed.class,
				portalException.getClass());

			Assert.assertEquals(
				Authenticator.SUCCESS,
				_userLocalService.authenticateByEmailAddress(
					user.getCompanyId(), user.getEmailAddress(), "password2",
					null, null, null));
		}
		finally {
			ServiceContextThreadLocal.popServiceContext();
		}
	}

	@Test
	public void testPasswordHistoryWithModifiedEncryption() throws Exception {
		User user = UserTestUtil.addUser();

		try (AutoCloseable autoCloseable1 =
				ReflectionTestUtil.setFieldValueWithAutoCloseable(
					DigesterUtil.class, "_BASE_64", false);
			AutoCloseable autoCloseable2 =
				ReflectionTestUtil.setFieldValueWithAutoCloseable(
					PasswordEncryptorUtil.class,
					"_PASSWORDS_ENCRYPTION_ALGORITHM", "SHA-384");
			SafeCloseable safeCloseable =
				_updateDefaultPasswordPolicyWithSafeCloseable(
					passwordPolicy -> {
						passwordPolicy.setHistory(true);
						passwordPolicy.setHistoryCount(2);
					})) {

			ServiceContextThreadLocal.pushServiceContext(
				ServiceContextTestUtil.getServiceContext(
					user.getGroupId(), user.getUserId()));

			user = _userLocalService.updatePassword(
				user.getUserId(), "password1", "password1", false, false);

			Assert.assertEquals(
				"{SHA-384}f5e2dd85fe11cec4c913f0f1fcecddb4a654dd92852f978d634" +
					"5638a0779a5e77ea39d33d6254bde0e1afa7a6c8ef0b9",
				user.getPassword());

			user = _userLocalService.updatePassword(
				user.getUserId(), "password2", "password2", false, false);

			Assert.assertEquals(
				"{SHA-384}66b6aa56af08dc8caf7e001683058338244f436de61d40e342d" +
					"0c69bda9f73cd6d167fdb29925db579923bdcef1fe5ae",
				user.getPassword());

			Assert.assertEquals(
				Authenticator.SUCCESS,
				_userLocalService.authenticateByEmailAddress(
					user.getCompanyId(), user.getEmailAddress(), "password2",
					null, null, null));

			_userLocalService.updatePassword(
				user.getUserId(), "password1", "password1", false, false);

			Assert.fail();
		}
		catch (UserPasswordException.MustNotBeRecentlyUsed
					userPasswordException) {

			Assert.assertEquals(
				"{SHA-384}66b6aa56af08dc8caf7e001683058338244f436de61d40e342d" +
					"0c69bda9f73cd6d167fdb29925db579923bdcef1fe5ae",
				user.getPassword());
		}
		finally {
			ServiceContextThreadLocal.popServiceContext();
		}
	}

	@Test
	public void testSearch() throws Exception {
		List<User> users = _userLocalService.search(
			TestPropsValues.getCompanyId(), null,
			WorkflowConstants.STATUS_APPROVED, null, QueryUtil.ALL_POS,
			QueryUtil.ALL_POS, (OrderByComparator<User>)null);

		users = ListUtil.filter(
			users, user -> user.getType() != UserConstants.TYPE_REGULAR);

		Assert.assertTrue(users.isEmpty());

		PermissionChecker oldPermissionChecker =
			PermissionThreadLocal.getPermissionChecker();

		try {
			PermissionThreadLocal.setPermissionChecker(
				PermissionCheckerFactoryUtil.create(TestPropsValues.getUser()));

			users = _userLocalService.search(
				TestPropsValues.getCompanyId(), null,
				WorkflowConstants.STATUS_APPROVED,
				LinkedHashMapBuilder.<String, Object>put(
					"types",
					new long[] {UserConstants.TYPE_DEFAULT_SERVICE_ACCOUNT}
				).build(),
				QueryUtil.ALL_POS, QueryUtil.ALL_POS,
				(OrderByComparator<User>)null);

			User user = users.get(0);

			Assert.assertEquals(
				UserConstants.TYPE_DEFAULT_SERVICE_ACCOUNT, user.getType());
			Assert.assertTrue(user.isServiceAccountUser());

			Assert.assertEquals(users.toString(), 1, users.size());

			PermissionThreadLocal.setPermissionChecker(
				PermissionCheckerFactoryUtil.create(UserTestUtil.addUser()));

			users = _userLocalService.search(
				TestPropsValues.getCompanyId(), null,
				WorkflowConstants.STATUS_APPROVED,
				LinkedHashMapBuilder.<String, Object>put(
					"types",
					new long[] {UserConstants.TYPE_DEFAULT_SERVICE_ACCOUNT}
				).build(),
				QueryUtil.ALL_POS, QueryUtil.ALL_POS,
				(OrderByComparator<User>)null);

			Assert.assertTrue(users.isEmpty());
		}
		finally {
			PermissionThreadLocal.setPermissionChecker(oldPermissionChecker);
		}
	}

	@Test
	public void testSearchByKeywords() throws Exception {
		User user1 = UserTestUtil.addUser();

		List<User> users = _userLocalService.search(
			TestPropsValues.getCompanyId(), user1.getScreenName(),
			WorkflowConstants.STATUS_APPROVED, null, QueryUtil.ALL_POS,
			QueryUtil.ALL_POS, (OrderByComparator<User>)null);

		User user2 = users.get(0);

		Assert.assertEquals(user1.getUserId(), user2.getUserId());

		Assert.assertEquals(users.toString(), 1, users.size());

		users = _userLocalService.search(
			TestPropsValues.getCompanyId(), user1.getFullName(),
			WorkflowConstants.STATUS_APPROVED, null, QueryUtil.ALL_POS,
			QueryUtil.ALL_POS, (OrderByComparator<User>)null);

		user2 = users.get(0);

		Assert.assertEquals(user1.getUserId(), user2.getUserId());

		Assert.assertEquals(users.toString(), 1, users.size());

		users = _userLocalService.search(
			TestPropsValues.getCompanyId(),
			StringPool.QUOTE + user1.getFirstName() + StringPool.QUOTE,
			WorkflowConstants.STATUS_APPROVED, null, QueryUtil.ALL_POS,
			QueryUtil.ALL_POS, (OrderByComparator<User>)null);

		user2 = users.get(0);

		Assert.assertEquals(user1.getUserId(), user2.getUserId());

		Assert.assertEquals(users.toString(), 1, users.size());
	}

	@Test
	public void testSearchBySocial() throws Exception {
		User user = UserTestUtil.addUser();

		List<User> users = _userLocalService.searchBySocial(
			TestPropsValues.getCompanyId(), null, null, null, QueryUtil.ALL_POS,
			QueryUtil.ALL_POS, null);

		Assert.assertTrue(users.contains(user));

		_testSearchBySocialWithGroup();
		_testSearchBySocialWithGroupAndUserGroup();
		_testSearchBySocialWithUserGroup();
	}

	@Test
	public void testSearchCountBySocial() throws Exception {
		int usersCount1 = _userLocalService.searchCountBySocial(
			TestPropsValues.getCompanyId(), null, null, null);

		UserTestUtil.addUser();

		int usersCount2 = _userLocalService.searchCountBySocial(
			TestPropsValues.getCompanyId(), null, null, null);

		Assert.assertEquals(usersCount1 + 1, usersCount2);

		_testSearchCountBySocialWithGroup();
		_testSearchCountBySocialWithGroupAndUserGroup();
		_testSearchCountBySocialWithUserGroup();
	}

	@Test
	public void testSearchCounts() throws Exception {

		// LPS-119805

		long[] values = new long[2001];

		int index = 0;

		for (long i = 1000; i <= 3000; i++) {
			values[index++] = i;
		}

		_userLocalService.searchCounts(
			TestPropsValues.getCompanyId(), WorkflowConstants.STATUS_APPROVED,
			values);
	}

	@Test
	public void testSearchCountsUserRole() throws Exception {
		Group group = GroupTestUtil.addGroup();

		PermissionChecker oldPermissionChecker =
			PermissionThreadLocal.getPermissionChecker();

		PermissionThreadLocal.setPermissionChecker(
			PermissionCheckerFactoryUtil.create(UserTestUtil.addUser()));

		try {
			Map<Long, Integer> counts = _userLocalService.searchCounts(
				TestPropsValues.getCompanyId(),
				WorkflowConstants.STATUS_APPROVED,
				new long[] {group.getGroupId()});

			Integer count = counts.get(group.getGroupId());

			Assert.assertNotNull(count);

			Assert.assertEquals(1, count.intValue());
		}
		finally {
			PermissionThreadLocal.setPermissionChecker(oldPermissionChecker);
		}
	}

	@Test
	public void testSearchUserGroupUserInOrganizationSite() throws Exception {
		Organization organization = OrganizationTestUtil.addOrganization(true);

		Group organizationSite = _groupLocalService.getOrganizationGroup(
			TestPropsValues.getCompanyId(), organization.getOrganizationId());

		organizationSite.setManualMembership(true);

		User user = UserTestUtil.addUser();

		UserGroup userGroup = UserGroupTestUtil.addUserGroup();

		_userGroupLocalService.addUserUserGroup(user.getUserId(), userGroup);

		_groupLocalService.addUserGroupGroup(
			userGroup.getUserGroupId(), organizationSite);

		List<User> users = _userLocalService.search(
			TestPropsValues.getCompanyId(), user.getFirstName(),
			WorkflowConstants.STATUS_APPROVED,
			LinkedHashMapBuilder.<String, Object>put(
				"inherit", Boolean.TRUE
			).put(
				"usersGroups", organizationSite.getGroupId()
			).build(),
			QueryUtil.ALL_POS, QueryUtil.ALL_POS,
			(OrderByComparator<User>)null);

		Assert.assertTrue(users.contains(user));
		Assert.assertEquals(users.toString(), 1, users.size());
	}

	@Test
	public void testSearchUsersFromDatabase() throws Exception {
		try (SafeCloseable safeCloseable =
				PropsValuesTestUtil.swapWithSafeCloseable(
					"USERS_SEARCH_WITH_INDEX", false)) {

			_userLocalService.searchCount(
				TestPropsValues.getCompanyId(), null,
				WorkflowConstants.STATUS_APPROVED,
				LinkedHashMapBuilder.<String, Object>put(
					Field.GROUP_ID, TestPropsValues.getGroupId()
				).build());
		}
	}

	@Test
	@TestInfo("LPD-105501")
	public void testSendPasswordWithUserLanguageId() throws Exception {
		int initialInboxSize = MailServiceTestUtil.getInboxSize();

		User user = UserTestUtil.addUser(
			TestPropsValues.getGroupId(), LocaleUtil.FRANCE);

		try (SafeCloseable safeCloseable =
				_updateSecuritySendPasswordResetLinkWithSafeCloseable(
					TestPropsValues.getCompanyId(), true)) {

			ServiceContext serviceContext =
				ServiceContextTestUtil.getServiceContext();

			serviceContext.setPathMain(_portal.getPathMain());

			_userLocalService.sendPassword(
				TestPropsValues.getCompanyId(), user.getEmailAddress(), null,
				null, null, null, serviceContext);

			Assert.assertEquals(
				initialInboxSize + 1, MailServiceTestUtil.getInboxSize());
			Assert.assertTrue(
				MailServiceTestUtil.lastMailMessageContains(
					"/portal/update_password?"));
			Assert.assertTrue(
				MailServiceTestUtil.lastMailMessageContains(
					"doAsUserLanguageId=fr_FR"));
		}
	}

	@Test
	public void testSetGroupUsers() throws Exception {
		Group group = GroupTestUtil.addGroup();
		User user1 = UserTestUtil.addUser();

		_userLocalService.setGroupUsers(
			group.getGroupId(), new long[] {user1.getUserId()});

		_assertSearchUser(true, "usersGroups", group.getGroupId(), user1);

		User user2 = UserTestUtil.addUser();

		_userLocalService.setGroupUsers(
			group.getGroupId(), new long[] {user2.getUserId()});

		_assertSearchUser(false, "usersGroups", group.getGroupId(), user1);
		_assertSearchUser(true, "usersGroups", group.getGroupId(), user2);
	}

	@Test
	public void testSetOrganizationUsers() throws Exception {
		Organization organization = OrganizationTestUtil.addOrganization();
		User user1 = UserTestUtil.addUser();

		_userLocalService.setOrganizationUsers(
			organization.getOrganizationId(), new long[] {user1.getUserId()});

		_assertSearchUser(
			true, "usersOrgs", organization.getOrganizationId(), user1);

		User user2 = UserTestUtil.addUser();

		_userLocalService.setOrganizationUsers(
			organization.getOrganizationId(), new long[] {user2.getUserId()});

		_assertSearchUser(
			false, "usersOrgs", organization.getOrganizationId(), user1);
		_assertSearchUser(
			true, "usersOrgs", organization.getOrganizationId(), user2);
	}

	@Test
	public void testSetRoleUsers() throws Exception {
		User user = UserTestUtil.addUser();

		long roleId = RoleTestUtil.addGroupRole(user.getGroupId());

		_userLocalService.addRoleUser(roleId, user);

		user = _userLocalService.getUser(user.getUserId());

		Assert.assertTrue(ArrayUtil.contains(user.getRoleIds(), roleId));
	}

	@Test
	public void testSetTeamUsers() throws Exception {
		Team team = _addTeam();
		User user1 = UserTestUtil.addUser();

		_userLocalService.setTeamUsers(
			team.getTeamId(), new long[] {user1.getUserId()});

		_assertSearchUser(true, "usersTeams", team.getTeamId(), user1);

		User user2 = UserTestUtil.addUser();

		_userLocalService.setTeamUsers(
			team.getTeamId(), new long[] {user2.getUserId()});

		_assertSearchUser(false, "usersTeams", team.getTeamId(), user1);
		_assertSearchUser(true, "usersTeams", team.getTeamId(), user2);
	}

	@Test
	public void testSetUserGroupUsers() throws Exception {
		User user1 = UserTestUtil.addUser();
		UserGroup userGroup = UserGroupTestUtil.addUserGroup();

		_userLocalService.setUserGroupUsers(
			userGroup.getUserGroupId(), new long[] {user1.getUserId()});

		_assertSearchUser(
			true, "usersUserGroups", userGroup.getUserGroupId(), user1);
		_assertSearchUserGroup(true, user1, userGroup);

		User user2 = UserTestUtil.addUser();

		_assertSearchUserGroup(false, user2, userGroup);

		_userLocalService.setUserGroupUsers(
			userGroup.getUserGroupId(), new long[] {user2.getUserId()});

		_assertSearchUser(
			false, "usersUserGroups", userGroup.getUserGroupId(), user1);
		_assertSearchUserGroup(false, user1, userGroup);
		_assertSearchUserGroup(true, user2, userGroup);
	}

	@FeatureFlag(enable = false, value = "LPD-36010")
	@Test
	public void testSortUsersByLastLoginDate() throws Exception {
		Calendar calendar = Calendar.getInstance();
		String middleName = RandomTestUtil.randomString();

		User user1 = UserTestUtil.addUser();

		user1.setMiddleName(middleName);
		user1.setLastLoginDate(calendar.getTime());

		user1 = _userLocalService.updateUser(user1);

		calendar.add(Calendar.MINUTE, -5);

		User user2 = UserTestUtil.addUser();

		user2.setMiddleName(middleName);
		user2.setLastLoginDate(calendar.getTime());

		user2 = _userLocalService.updateUser(user2);

		calendar.add(Calendar.MINUTE, 2);

		User user3 = UserTestUtil.addUser();

		user3.setMiddleName(middleName);
		user3.setLastLoginDate(calendar.getTime());

		user3 = _userLocalService.updateUser(user3);

		List<User> users = _userLocalService.search(
			user1.getCompanyId(), middleName, 0, null, QueryUtil.ALL_POS,
			QueryUtil.ALL_POS, UserLastLoginDateComparator.getInstance(false));

		Assert.assertEquals(user1, users.get(0));
		Assert.assertEquals(user2, users.get(2));
		Assert.assertEquals(user3, users.get(1));

		users = _userLocalService.search(
			user1.getCompanyId(), middleName, 0, null, QueryUtil.ALL_POS,
			QueryUtil.ALL_POS, UserLastLoginDateComparator.getInstance(true));

		Assert.assertEquals(user1, users.get(2));
		Assert.assertEquals(user2, users.get(0));
		Assert.assertEquals(user3, users.get(1));
	}

	@Test
	public void testUnlockoutUserWithStaleLastFailedLoginDate()
		throws Exception {

		try (SafeCloseable safeCloseable =
				_updateDefaultPasswordPolicyWithSafeCloseable(
					passwordPolicy -> {
						passwordPolicy.setLockout(false);
						passwordPolicy.setResetFailureCount(3L);
					})) {

			User user = UserTestUtil.addUser();

			long companyId = user.getCompanyId();
			String emailAddress = user.getEmailAddress();
			String screenName = user.getScreenName();
			long userId = user.getUserId();

			user = _assertFailedLoginAttempts(
				() -> _userLocalService.authenticateByEmailAddress(
					companyId, emailAddress, RandomTestUtil.randomString(),
					null, null, null),
				user);
			user = _assertFailedLoginAttempts(
				() -> _userLocalService.authenticateByScreenName(
					companyId, screenName, RandomTestUtil.randomString(), null,
					null, null),
				user);

			_assertFailedLoginAttempts(
				() -> _userLocalService.authenticateByUserId(
					companyId, userId, RandomTestUtil.randomString(), null,
					null, null),
				user);
		}
	}

	@Test
	public void testUnlockoutUserWithStaleLockoutDate() throws Exception {
		try (SafeCloseable safeCloseable =
				_updateDefaultPasswordPolicyWithSafeCloseable(
					passwordPolicy -> {
						passwordPolicy.setLockout(true);
						passwordPolicy.setMaxFailure(0);
						passwordPolicy.setLockoutDuration(3L);
					})) {

			User user = UserTestUtil.addUser();

			long companyId = user.getCompanyId();
			String emailAddress = user.getEmailAddress();
			String screenName = user.getScreenName();
			long userId = user.getUserId();

			user = _assertLockout(
				() -> _userLocalService.authenticateByEmailAddress(
					companyId, emailAddress, RandomTestUtil.randomString(),
					null, null, null),
				user);
			user = _assertLockout(
				() -> _userLocalService.authenticateByScreenName(
					companyId, screenName, RandomTestUtil.randomString(), null,
					null, null),
				user);

			_assertLockout(
				() -> _userLocalService.authenticateByUserId(
					companyId, userId, RandomTestUtil.randomString(), null,
					null, null),
				user);
		}
	}

	@Test
	public void testUnsetRoleUsers() throws Exception {
		User user = UserTestUtil.addUser();

		long roleId = RoleTestUtil.addGroupRole(user.getGroupId());

		_userLocalService.addRoleUser(roleId, user);

		_userLocalService.unsetRoleUsers(roleId, new long[] {user.getUserId()});

		Assert.assertFalse(ArrayUtil.contains(user.getRoleIds(), roleId));
	}

	@Test(expected = RequiredRoleException.MustNotRemoveLastAdministator.class)
	public void testUnsetRoleUsersLastAdministratorRole() throws Exception {
		Group group = GroupTestUtil.addGroup();

		UserTestUtil.addUser(group.getGroupId());

		List<User> groupUsers = _userLocalService.getGroupUsers(
			group.getGroupId());

		Role role = _roleLocalService.getRole(
			group.getCompanyId(), RoleConstants.ADMINISTRATOR);

		_userLocalService.unsetRoleUsers(role.getRoleId(), groupUsers);
	}

	@Test(expected = RequiredRoleException.MustNotRemoveUserRole.class)
	public void testUnsetRoleUsersUserRole() throws Exception {
		Group group = GroupTestUtil.addGroup();

		User user = UserTestUtil.addUser(group.getGroupId());

		Role role = _roleLocalService.getRole(
			group.getCompanyId(), RoleConstants.USER);

		_userLocalService.unsetRoleUsers(
			role.getRoleId(), new long[] {user.getUserId()});
	}

	@Test
	public void testUnsetUserGroupUsers() throws Exception {
		User user = UserTestUtil.addUser();
		UserGroup userGroup = UserGroupTestUtil.addUserGroup();

		_userLocalService.addUserGroupUser(userGroup.getUserGroupId(), user);

		_assertSearchUser(
			true, "usersUserGroups", userGroup.getUserGroupId(), user);
		_assertSearchUserGroup(true, user, userGroup);

		_userLocalService.unsetUserGroupUsers(
			userGroup.getUserGroupId(), new long[] {user.getUserId()});

		_assertSearchUser(
			false, "usersUserGroups", userGroup.getUserGroupId(), user);
		_assertSearchUserGroup(false, user, userGroup);
	}

	@Test
	public void testUpdateLastLogin() throws Throwable {
		_testUpdateLastLogin(UserTestUtil.addUser());
		_testUpdateLastLoginInsideRolledBackTransaction();

		_company = CompanyTestUtil.addCompany();

		User user = null;

		try (SafeCloseable safeCloseable =
				CompanyThreadLocal.setCompanyIdWithSafeCloseable(
					_company.getCompanyId())) {

			Group group = GroupLocalServiceUtil.getGroup(
				_company.getCompanyId(), GroupConstants.GUEST);

			user = UserTestUtil.addUser(
				_company.getCompanyId(), _company.getUserId(),
				RandomTestUtil.randomString(
					NumericStringRandomizerBumper.INSTANCE,
					UniqueStringRandomizerBumper.INSTANCE),
				LocaleUtil.getDefault(), RandomTestUtil.randomString(),
				RandomTestUtil.randomString(), new long[] {group.getGroupId()},
				ServiceContextTestUtil.getServiceContext(group.getGroupId()));
		}

		_testUpdateLastLogin(user);
	}

	@Test
	public void testUpdateLastLoginKeepsUserGroupIds() throws Exception {
		User user = UserTestUtil.addUser();

		user.setLoginDate(new Date());
		user.setLastLoginDate(new Date());

		EntityCacheUtil.removeResult(UserImpl.class, user.getUserId());

		_updateLastLogin(user);

		Assert.assertNull(
			EntityCacheUtil.getResult(UserImpl.class, user.getUserId()));

		user = _userLocalService.getUser(user.getUserId());

		Assert.assertArrayEquals(new long[0], user.getUserGroupIds());

		UserGroup userGroup = UserGroupTestUtil.addUserGroup();

		_userGroupLocalService.addUserUserGroup(user.getUserId(), userGroup);

		User reloadedUser = _userLocalService.getUser(user.getUserId());

		Assert.assertArrayEquals(
			new long[] {userGroup.getUserGroupId()},
			reloadedUser.getUserGroupIds());

		user.setLoginDate(new Date());

		_updateLastLogin(user);

		User cachedUser = (User)EntityCacheUtil.getResult(
			UserImpl.class, user.getUserId());

		Assert.assertEquals(user.getLoginDate(), cachedUser.getLoginDate());
		Assert.assertArrayEquals(
			new long[] {userGroup.getUserGroupId()},
			cachedUser.getUserGroupIds());
	}

	@Test
	public void testUpdatePassword() throws Exception {
		User user = UserTestUtil.addUser();
		String password = RandomTestUtil.randomString(
			UniqueStringRandomizerBumper.INSTANCE);

		Date oldPasswordModifiedDate = user.getPasswordModifiedDate();

		try {
			ServiceContextThreadLocal.pushServiceContext(
				ServiceContextTestUtil.getServiceContext(
					user.getGroupId(), user.getUserId()));

			_userLocalService.updatePassword(
				user.getUserId(), password, password, false, true);

			user = _userLocalService.getUser(user.getUserId());

			Date passwordModifiedDate = user.getPasswordModifiedDate();

			Assert.assertTrue(
				passwordModifiedDate.after(oldPasswordModifiedDate));
		}
		finally {
			ServiceContextThreadLocal.popServiceContext();
		}

		try (SafeCloseable safeCloseable =
				PropsValuesTestUtil.swapWithSafeCloseable(
					"FIPS_ENABLED", true)) {

			String newPassword = RandomTestUtil.randomString(13);
			long userId = user.getUserId();

			Assert.assertThrows(
				UserPasswordException.MustBeLonger.class,
				() -> _userLocalService.updatePassword(
					userId, newPassword, newPassword, false, false));
			Assert.assertThrows(
				UserPasswordException.MustBeLonger.class,
				() -> _userLocalService.updatePassword(
					userId, newPassword, newPassword, false, true));
			Assert.assertThrows(
				UserPasswordException.MustNotBeNull.class,
				() -> _userLocalService.updatePassword(
					userId, null, null, false, false));
		}

		User curUser = _userLocalService.getUser(user.getUserId());

		Assert.assertEquals(user.getPassword(), curUser.getPassword());
	}

	@Test
	public void testUpdatePasswordDoesNotNotifyUnapprovedUser()
		throws Exception {

		_workflowDefinitionLinkLocalService.addWorkflowDefinitionLink(
			null, TestPropsValues.getUserId(), TestPropsValues.getCompanyId(),
			GroupConstants.DEFAULT_LIVE_GROUP_ID, User.class.getName(), 0, 0,
			"Single Approver", 1);

		User user = _userLocalService.addUserWithWorkflow(
			0, TestPropsValues.getCompanyId(), false, "test", "test", false,
			RandomTestUtil.randomString(),
			RandomTestUtil.randomString() + "@liferay.com", LocaleUtil.US,
			RandomTestUtil.randomString(), RandomTestUtil.randomString(),
			RandomTestUtil.randomString(), 0, 0, true, 1, 1, 1970,
			StringPool.BLANK, UserConstants.TYPE_REGULAR, null, null, null,
			null, true,
			ServiceContextTestUtil.getServiceContext(
				TestPropsValues.getCompanyId(), TestPropsValues.getGroupId(),
				TestPropsValues.getUserId()));

		Assert.assertNotEquals(
			WorkflowConstants.STATUS_APPROVED, user.getStatus());

		_userLocalService.updatePassword(
			user.getUserId(), "test2", "test2", false);

		Assert.assertFalse(
			MailServiceTestUtil.lastMailMessageContains(
				"The request for a new password"));

		for (WorkflowTask workflowTask :
				_workflowTaskManager.getWorkflowTasks(
					TestPropsValues.getCompanyId(), false, QueryUtil.ALL_POS,
					QueryUtil.ALL_POS, null)) {

			workflowTask = _workflowTaskManager.assignWorkflowTaskToUser(
				TestPropsValues.getCompanyId(), TestPropsValues.getUserId(),
				workflowTask.getWorkflowTaskId(), TestPropsValues.getUserId(),
				StringPool.BLANK, null, null);

			workflowTask = _workflowTaskManager.completeWorkflowTask(
				user.getCompanyId(), TestPropsValues.getUserId(),
				workflowTask.getWorkflowTaskId(), Constants.APPROVE,
				StringPool.BLANK, null);

			Assert.assertTrue(workflowTask.isCompleted());
		}

		user = _userLocalService.getUser(user.getUserId());

		Assert.assertEquals(
			WorkflowConstants.STATUS_APPROVED, user.getStatus());

		ServiceContextThreadLocal.pushServiceContext(
			ServiceContextTestUtil.getServiceContext(
				user.getGroupId(), user.getUserId()));

		try {
			_userLocalService.updatePassword(
				user.getUserId(), "newpassword", "newpassword", false);

			Assert.assertTrue(
				MailServiceTestUtil.lastMailMessageContains(
					"The request for a new password"));
		}
		finally {
			ServiceContextThreadLocal.popServiceContext();
		}
	}

	@Test
	public void testUpdatePasswordWithModifiedAlgorithm() throws Exception {
		try (AutoCloseable autoCloseable =
				ReflectionTestUtil.setFieldValueWithAutoCloseable(
					PasswordEncryptorUtil.class,
					"_PASSWORDS_ENCRYPTION_ALGORITHM",
					"PBKDF2WithHmacSHA1/160/720000")) {

			String password = RandomTestUtil.randomString(
				UniqueStringRandomizerBumper.INSTANCE);

			User user = _userLocalService.addUser(
				0, TestPropsValues.getCompanyId(), false, password, password,
				false, RandomTestUtil.randomString(),
				RandomTestUtil.randomString() + "@liferay.com", LocaleUtil.US,
				RandomTestUtil.randomString(), RandomTestUtil.randomString(),
				RandomTestUtil.randomString(), 0, 0, true, 1, 1, 1970,
				StringPool.BLANK, UserConstants.TYPE_REGULAR, new long[0],
				new long[0], new long[0], new long[0], false,
				ServiceContextTestUtil.getServiceContext(
					TestPropsValues.getCompanyId(),
					TestPropsValues.getGroupId(), TestPropsValues.getUserId()));

			String encryptedPassword = user.getPassword();

			Assert.assertTrue(
				encryptedPassword.startsWith("{PBKDF2WithHmacSHA1}"));

			ReflectionTestUtil.setFieldValue(
				PasswordEncryptorUtil.class, "_PASSWORDS_ENCRYPTION_ALGORITHM",
				"MD5");

			password = RandomTestUtil.randomString(
				UniqueStringRandomizerBumper.INSTANCE);

			user = _userLocalService.updatePassword(
				user.getUserId(), password, password, false, true);

			encryptedPassword = user.getPassword();

			Assert.assertTrue(encryptedPassword.startsWith("{MD5}"));
		}

		try (SafeCloseable safeCloseable =
				_updateDefaultPasswordPolicyWithSafeCloseable(
					passwordPolicy -> {
						passwordPolicy.setHistory(true);
						passwordPolicy.setHistoryCount(3);
					})) {

			User user = UserTestUtil.addUser();

			ServiceContextThreadLocal.pushServiceContext(
				ServiceContextTestUtil.getServiceContext(
					user.getGroupId(), user.getUserId()));

			user = _updatePassword("BCRYPT/10", user);
			user = _updatePassword("UFC-CRYPT", user);

			try (SafeCloseable safeCloseable1 =
					PropsValuesTestUtil.swapWithSafeCloseable(
						"FIPS_ENABLED", true)) {

				user = _updatePassword(
					"PBKDF2WITHHMACSHA256/256/1300000", user);

				Assert.assertFalse(
					FIPSModeValidator.isNotAllowedEncryptedPassword(
						user.getPassword()));
			}
		}
		finally {
			ServiceContextThreadLocal.popServiceContext();
		}
	}

	@Test
	public void testUpdateStatus() throws Exception {
		_workflowDefinitionLinkLocalService.addWorkflowDefinitionLink(
			null, TestPropsValues.getUserId(), TestPropsValues.getCompanyId(),
			GroupConstants.DEFAULT_LIVE_GROUP_ID, User.class.getName(), 0, 0,
			"Single Approver", 1);

		User user = _userLocalService.addUserWithWorkflow(
			0, TestPropsValues.getCompanyId(), true, null, null, false,
			RandomTestUtil.randomString(),
			RandomTestUtil.randomString() + "@liferay.com", LocaleUtil.US,
			RandomTestUtil.randomString(), RandomTestUtil.randomString(),
			RandomTestUtil.randomString(), 0, 0, true, 1, 1, 1970,
			StringPool.BLANK, UserConstants.TYPE_REGULAR, null, null, null,
			null, true,
			ServiceContextTestUtil.getServiceContext(
				TestPropsValues.getCompanyId(), TestPropsValues.getGroupId(),
				TestPropsValues.getUserId()));

		Assert.assertEquals(WorkflowConstants.STATUS_PENDING, user.getStatus());
		Assert.assertFalse(user.isPasswordModified());

		WorkflowHandler<User> workflowHandler =
			WorkflowHandlerRegistryUtil.getWorkflowHandler(
				User.class.getName());

		user = workflowHandler.updateStatus(
			WorkflowConstants.STATUS_APPROVED,
			HashMapBuilder.<String, Serializable>put(
				WorkflowConstants.CONTEXT_ENTRY_CLASS_PK,
				String.valueOf(user.getUserId())
			).put(
				WorkflowConstants.CONTEXT_USER_ID,
				String.valueOf(TestPropsValues.getUserId())
			).put(
				"serviceContext",
				ServiceContextTestUtil.getServiceContext(
					user.getGroupId(), user.getUserId())
			).build());

		Assert.assertEquals(
			WorkflowConstants.STATUS_APPROVED, user.getStatus());
		Assert.assertFalse(user.isPasswordModified());
	}

	@Test
	public void testUpdateStatusWithAuditRequestContext() throws Exception {
		_workflowDefinitionLinkLocalService.addWorkflowDefinitionLink(
			null, TestPropsValues.getUserId(), TestPropsValues.getCompanyId(),
			GroupConstants.DEFAULT_LIVE_GROUP_ID, User.class.getName(), 0, 0,
			"Single Approver", 1);

		AuditRequestContext auditRequestContext =
			AuditRequestContextThreadLocal.getAuditRequestContext();

		String clientHost = RandomTestUtil.randomString();

		auditRequestContext.setClientHost(clientHost);

		String clientIP = RandomTestUtil.randomString();

		auditRequestContext.setClientIP(clientIP);

		long realUserId = RandomTestUtil.randomLong();

		auditRequestContext.setRealUserId(realUserId);

		String serverName = RandomTestUtil.randomString();

		auditRequestContext.setServerName(serverName);

		int serverPort = RandomTestUtil.randomInt();

		auditRequestContext.setServerPort(serverPort);

		String sessionID = RandomTestUtil.randomString();

		auditRequestContext.setSessionID(sessionID);

		try {
			User user1 = _addUserWithWorkflow();

			WorkflowHandler<User> workflowHandler =
				WorkflowHandlerRegistryUtil.getWorkflowHandler(
					User.class.getName());

			user1 = workflowHandler.updateStatus(
				WorkflowConstants.STATUS_APPROVED, _getWorkflowContext(user1));

			Assert.assertEquals(
				WorkflowConstants.STATUS_APPROVED, user1.getStatus());

			_assertAuditRequestContext(
				clientHost, clientIP, realUserId, serverName, serverPort,
				sessionID);

			ServiceRegistration<?> serviceRegistration =
				_bundleContext.registerService(
					ModelListener.class,
					new BaseModelListener<User>() {

						@Override
						public void onBeforeUpdate(User originalUser, User user)
							throws ModelListenerException {

							if (user.getStatus() ==
									WorkflowConstants.STATUS_APPROVED) {

								throw new ModelListenerException();
							}
						}

					},
					null);

			try {
				User user2 = _addUserWithWorkflow();

				Assert.assertThrows(
					ModelListenerException.class,
					() -> workflowHandler.updateStatus(
						WorkflowConstants.STATUS_APPROVED,
						_getWorkflowContext(user2)));
			}
			finally {
				serviceRegistration.unregister();
			}

			_assertAuditRequestContext(
				clientHost, clientIP, realUserId, serverName, serverPort,
				sessionID);
		}
		finally {
			AuditRequestContextThreadLocal.removeAuditRequestContext();
		}
	}

	@Test
	public void testUpdateTicketWithModifiedEncryption() throws Exception {
		try (AutoCloseable autoCloseable1 =
				ReflectionTestUtil.setFieldValueWithAutoCloseable(
					DigesterUtil.class, "_BASE_64", false);
			AutoCloseable autoCloseable2 =
				ReflectionTestUtil.setFieldValueWithAutoCloseable(
					PasswordEncryptorUtil.class,
					"_PASSWORDS_ENCRYPTION_ALGORITHM", "SHA-384")) {

			Ticket ticket = _ticketLocalService.addDistinctTicket(
				RandomTestUtil.randomLong(), null, RandomTestUtil.randomLong(),
				TicketConstants.TYPE_PASSWORD, null, RandomTestUtil.nextDate(),
				null);

			ticket.setKey(PasswordEncryptorUtil.encrypt("password"));

			ticket = _ticketLocalService.updateTicket(ticket);

			Assert.assertEquals(
				"{SHA-384}a8b64babd0aca91a59bdbb7761b421d4f2bb38280" +
					"d3a75ba0f21f2bebc45583d446c598660c94ce680c47d19c30783a7",
				ticket.getKey());
		}
	}

	@Test
	public void testUpdateUser() throws Exception {
		User user = UserTestUtil.addUser();

		TransactionConfig transactionConfig = TransactionConfig.Factory.create(
			Propagation.REQUIRED, new Class<?>[] {Exception.class});

		// Update user twice in same transaction (with email address change)

		try {
			TransactionInvokerUtil.invoke(
				transactionConfig,
				() -> {
					_userLocalService.updateUser(user);

					return _userLocalService.updateUser(
						user.getUserId(), StringPool.BLANK, StringPool.BLANK,
						StringPool.BLANK, false, StringPool.BLANK,
						StringPool.BLANK,
						"TestUser" + RandomTestUtil.nextLong(),
						"UserServiceTest." + RandomTestUtil.nextLong() +
							"@liferay.com",
						false, null, StringPool.BLANK, StringPool.BLANK,
						StringPool.BLANK, StringPool.BLANK, "UserServiceTest",
						StringPool.BLANK, "UserServiceTest", 0, 0, true,
						Calendar.JANUARY, 1, 1970, StringPool.BLANK,
						StringPool.BLANK, StringPool.BLANK, StringPool.BLANK,
						StringPool.BLANK, StringPool.BLANK, null, null, null,
						null, null,
						ServiceContextTestUtil.getServiceContext(
							user.getGroupId(), user.getUserId()));
				});
		}
		catch (Throwable throwable) {
			throw new Exception(throwable);
		}

		UserGroup userGroup1 = UserGroupTestUtil.addUserGroup();

		_userLocalService.addUserGroupUser(userGroup1.getUserGroupId(), user);

		_assertSearchUserGroup(true, user, userGroup1);

		UserGroup userGroup2 = UserGroupTestUtil.addUserGroup();

		_assertSearchUserGroup(false, user, userGroup2);

		_userLocalService.updateUser(
			user.getUserId(), StringPool.BLANK, StringPool.BLANK,
			StringPool.BLANK, false, StringPool.BLANK, StringPool.BLANK,
			"TestUser" + RandomTestUtil.nextLong(),
			"UserServiceTest." + RandomTestUtil.nextLong() + "@liferay.com",
			false, null, StringPool.BLANK, StringPool.BLANK, StringPool.BLANK,
			StringPool.BLANK, "UserServiceTest", StringPool.BLANK,
			"UserServiceTest", 0, 0, true, Calendar.JANUARY, 1, 1970,
			StringPool.BLANK, StringPool.BLANK, StringPool.BLANK,
			StringPool.BLANK, StringPool.BLANK, StringPool.BLANK, null, null,
			null, null, new long[] {userGroup2.getUserGroupId()},
			ServiceContextTestUtil.getServiceContext(
				user.getGroupId(), user.getUserId()));

		_assertSearchUserGroup(false, user, userGroup1);
		_assertSearchUserGroup(true, user, userGroup2);
	}

	@Test
	@TestInfo("LPS-104643")
	public void testUpdateUserWithDuplicateEmailAddress() throws Exception {
		User user1 = UserTestUtil.addUser();
		User user2 = UserTestUtil.addUser();

		try {
			user2 = _userLocalService.updateUser(
				user2.getUserId(), StringPool.BLANK, StringPool.BLANK,
				StringPool.BLANK, false, StringPool.BLANK, StringPool.BLANK,
				user2.getScreenName(), user1.getEmailAddress(), false, null,
				user2.getLanguageId(), user2.getTimeZoneId(),
				user2.getGreeting(), user2.getComments(), user2.getFirstName(),
				user2.getMiddleName(), user2.getLastName(), 0, 0,
				user2.getMale(), 1, 1, 1970, StringPool.BLANK, StringPool.BLANK,
				StringPool.BLANK, StringPool.BLANK, StringPool.BLANK,
				user2.getJobTitle(), user2.getGroupIds(),
				user2.getOrganizationIds(), user2.getRoleIds(),
				user2.getUserGroupRoles(), user2.getUserGroupIds(),
				ServiceContextTestUtil.getServiceContext(
					TestPropsValues.getCompanyId(),
					TestPropsValues.getGroupId(), TestPropsValues.getUserId()));

			Assert.fail();
		}
		catch (UserEmailAddressException.MustNotBeDuplicate
					userEmailAddressException) {

			Assert.assertEquals(
				userEmailAddressException.getMessage(),
				String.format(
					"User %s cannot be created or updated because a user " +
						"with company %s and email address %s is already in " +
							"use",
					user2.getUserId(), user2.getCompanyId(),
					user1.getEmailAddress()));
		}
	}

	@Test
	public void testUpdateUserWithRequiredAssetVocabulary() throws Exception {
		User user = UserTestUtil.addUser();

		Company company = _companyLocalService.getCompany(
			TestPropsValues.getCompanyId());

		Group companyGroup = company.getGroup();

		AssetVocabulary assetVocabulary = AssetTestUtil.addVocabulary(
			companyGroup.getGroupId(), _portal.getClassNameId(User.class),
			AssetCategoryConstants.ALL_CLASS_TYPE_PK, true);

		AssetCategory assetCategory = AssetTestUtil.addCategory(
			companyGroup.getGroupId(), assetVocabulary.getVocabularyId());

		long[] assetCategoryIds = {assetCategory.getCategoryId()};

		_assetEntryLocalService.updateEntry(
			user.getUserId(), companyGroup.getGroupId(), user.getCreateDate(),
			user.getModifiedDate(), User.class.getName(), user.getUserId(),
			user.getUuid(), 0, assetCategoryIds, null, true, false, null, null,
			null, null, null, user.getFullName(), null, null, null, null, 0, 0,
			null);

		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext(
				companyGroup.getGroupId(), user.getUserId());

		serviceContext.setAssetCategoryIds(null);

		Group group = GroupTestUtil.addGroup();

		long[] groupIds = {companyGroup.getGroupId(), group.getGroupId()};

		user = _userLocalService.updateUser(
			user.getUserId(), StringPool.BLANK, StringPool.BLANK,
			StringPool.BLANK, false, StringPool.BLANK, StringPool.BLANK,
			user.getScreenName(), user.getEmailAddress(), false, null,
			StringPool.BLANK, StringPool.BLANK, StringPool.BLANK,
			StringPool.BLANK, user.getFirstName(), user.getMiddleName(),
			user.getLastName(), 0, 0, user.isMale(), Calendar.JANUARY, 12, 1980,
			StringPool.BLANK, StringPool.BLANK, StringPool.BLANK,
			StringPool.BLANK, StringPool.BLANK, StringPool.BLANK, groupIds,
			null, null, null, null, serviceContext);

		Assert.assertArrayEquals(groupIds, user.getGroupIds());
	}

	@Test
	public void testVerifyEmailAddress() throws Exception {
		_testVerifyEmailAddress(false);
		_testVerifyEmailAddress(true);
	}

	private Team _addTeam() throws Exception {
		Group group = GroupTestUtil.addGroup();

		return _teamLocalService.addTeam(
			TestPropsValues.getUserId(), group.getGroupId(),
			RandomTestUtil.randomString(), RandomTestUtil.randomString(),
			ServiceContextTestUtil.getServiceContext(group.getGroupId()));
	}

	private User _addUser(boolean ldapUser, String password) throws Exception {
		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext();

		serviceContext.setAttribute("ldapServerId", ldapUser ? 1 : -1);

		return UserTestUtil.addUser(
			TestPropsValues.getCompanyId(), TestPropsValues.getUserId(),
			password,
			RandomTestUtil.randomString() + RandomTestUtil.nextLong() +
				"@liferay.com",
			RandomTestUtil.randomString(
				NumericStringRandomizerBumper.INSTANCE,
				UniqueStringRandomizerBumper.INSTANCE),
			LocaleUtil.getDefault(), RandomTestUtil.randomString(),
			RandomTestUtil.randomString(),
			new long[] {TestPropsValues.getGroupId()}, serviceContext);
	}

	private User _addUser(Locale locale) throws Exception {
		String screenName = RandomTestUtil.randomString(
			NumericStringRandomizerBumper.INSTANCE,
			UniqueStringRandomizerBumper.INSTANCE);

		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext();

		serviceContext.setPathMain(_portal.getPathMain());

		return _userLocalService.addUser(
			TestPropsValues.getUserId(), TestPropsValues.getCompanyId(), true,
			null, null, false, screenName,
			RandomTestUtil.randomString() + RandomTestUtil.nextLong() +
				"@liferay.com",
			locale, RandomTestUtil.randomString(),
			RandomTestUtil.randomString(), RandomTestUtil.randomString(), 0, 0,
			true, Calendar.JANUARY, 1, 1970, null, UserConstants.TYPE_REGULAR,
			null, null, null, null, true, serviceContext);
	}

	private User _addUserWithWorkflow() throws Exception {
		return _userLocalService.addUserWithWorkflow(
			0, TestPropsValues.getCompanyId(), true, null, null, false,
			RandomTestUtil.randomString(),
			RandomTestUtil.randomString() + "@liferay.com", LocaleUtil.US,
			RandomTestUtil.randomString(), RandomTestUtil.randomString(),
			RandomTestUtil.randomString(), 0, 0, true, 1, 1, 1970,
			StringPool.BLANK, UserConstants.TYPE_REGULAR, null, null, null,
			null, true,
			ServiceContextTestUtil.getServiceContext(
				TestPropsValues.getCompanyId(), TestPropsValues.getGroupId(),
				TestPropsValues.getUserId()));
	}

	private long[] _addUsers(int numberOfUsers) throws Exception {
		long[] userIds = new long[numberOfUsers];

		for (int i = 0; i < numberOfUsers; i++) {
			User user = UserTestUtil.addUser();

			userIds[i] = user.getUserId();
		}

		return userIds;
	}

	private void _assertAuditRequestContext(
		String clientHost, String clientIP, long realUserId, String serverName,
		int serverPort, String sessionID) {

		AuditRequestContext auditRequestContext =
			AuditRequestContextThreadLocal.getAuditRequestContext();

		Assert.assertEquals(clientHost, auditRequestContext.getClientHost());
		Assert.assertEquals(clientIP, auditRequestContext.getClientIP());
		Assert.assertEquals(realUserId, auditRequestContext.getRealUserId());
		Assert.assertEquals(serverName, auditRequestContext.getServerName());
		Assert.assertEquals(serverPort, auditRequestContext.getServerPort());
		Assert.assertEquals(sessionID, auditRequestContext.getSessionID());
	}

	private User _assertFailedLoginAttempts(
			UnsafeRunnable<PortalException> unsafeRunnable, User user)
		throws Exception {

		user.setLastFailedLoginDate(
			DateUtil.newDate(System.currentTimeMillis() - 5000L));
		user.setFailedLoginAttempts(3);

		user = _userLocalService.updateUser(user);

		unsafeRunnable.run();

		user = _userLocalService.fetchUser(user.getUserId());

		Assert.assertEquals(1, user.getFailedLoginAttempts());

		return user;
	}

	private User _assertLockout(
			UnsafeRunnable<PortalException> unsafeRunnable, User user)
		throws Exception {

		user.setLockout(true);
		user.setLockoutDate(
			DateUtil.newDate(System.currentTimeMillis() - 5000L));

		user = _userLocalService.updateUser(user);

		unsafeRunnable.run();

		user = _userLocalService.fetchUser(user.getUserId());

		Assert.assertFalse(user.isLockout());

		return user;
	}

	private void _assertSearchUser(
			boolean expected, String paramKey, long paramValue, User user)
		throws Exception {

		Hits hits = _userLocalService.search(
			TestPropsValues.getCompanyId(), null,
			WorkflowConstants.STATUS_APPROVED,
			LinkedHashMapBuilder.<String, Object>put(
				paramKey, paramValue
			).build(),
			QueryUtil.ALL_POS, QueryUtil.ALL_POS, (Sort[])null);

		List<Long> userIds = TransformUtil.transform(
			hits.toList(),
			document -> GetterUtil.getLong(document.get(Field.USER_ID)));

		Assert.assertEquals(
			userIds.toString(), expected, userIds.contains(user.getUserId()));
	}

	private void _assertSearchUserGroup(
		boolean expected, User user, UserGroup userGroup) {

		Hits hits = _userGroupLocalService.search(
			userGroup.getCompanyId(), null,
			LinkedHashMapBuilder.<String, Object>put(
				"userIds", new long[] {user.getUserId()}
			).build(),
			QueryUtil.ALL_POS, QueryUtil.ALL_POS, (Sort)null);

		List<Long> userGroupIds = TransformUtil.transform(
			hits.toList(),
			document -> GetterUtil.getLong(document.get(Field.USER_GROUP_ID)));

		Assert.assertEquals(
			userGroupIds.toString(), expected,
			userGroupIds.contains(userGroup.getUserGroupId()));
	}

	private void _assertUserHasPasswordPolicy(boolean ldapUser, User user)
		throws Exception {

		Assert.assertEquals(ldapUser ? 1 : -1, user.getLdapServerId());
		Assert.assertTrue(user.isPasswordReset());
		Assert.assertNotNull(user.getPasswordPolicy());
	}

	private long _authenticateForDigest(
			String algorithm, long companyId, String method, String nonce,
			String password, String uriString, User user)
		throws Exception {

		user = _userLocalService.getUser(user.getUserId());

		user.setDigest(user.getDigest(password));

		user = _userLocalService.updateUser(user);

		String ha1 = DigesterUtil.digestHex(
			algorithm, String.valueOf(user.getUserId()), Portal.PORTAL_REALM,
			password);

		String ha2 = DigesterUtil.digestHex(algorithm, method, uriString);

		return _userLocalService.authenticateForDigest(
			companyId, String.valueOf(user.getUserId()), Portal.PORTAL_REALM,
			nonce, method, uriString,
			DigesterUtil.digestHex(algorithm, ha1, nonce, ha2));
	}

	private List<JSONObject> _getAuditLogJSONObjects(
			String eventType, User user)
		throws Exception {

		String userId = String.valueOf(user.getUserId());

		return ListUtil.filter(
			FIPSModeTestUtil.getAuditLogJSONObjects(),
			jsonObject -> {
				if (!Objects.equals(
						jsonObject.getString("event-type"), eventType)) {

					return false;
				}

				JSONObject fieldsJSONObject = jsonObject.getJSONObject(
					"fields");

				return Objects.equals(
					fieldsJSONObject.getString("user-id"), userId);
			});
	}

	private String _getUpdatePasswordURL(String content) {
		Matcher matcher = _updatePasswordURLPattern.matcher(content);

		if (!matcher.find()) {
			throw new IllegalStateException(
				"Unable to find an update password URL in " + content);
		}

		return matcher.group();
	}

	private UserLocalServiceImpl _getUserLocalServiceImpl() {
		AopInvocationHandler aopInvocationHandler =
			ProxyUtil.fetchInvocationHandler(
				_userLocalService, AopInvocationHandler.class);

		ServiceWrapper<UserLocalService> serviceWrapper =
			(ServiceWrapper<UserLocalService>)aopInvocationHandler.getTarget();

		return (UserLocalServiceImpl)serviceWrapper.getWrappedService();
	}

	private Map<String, Serializable> _getWorkflowContext(User user)
		throws Exception {

		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext(
				user.getGroupId(), user.getUserId());

		serviceContext.setAttribute(
			"serverName", RandomTestUtil.randomString());
		serviceContext.setAttribute("serverPort", RandomTestUtil.randomInt());
		serviceContext.setAttribute("sessionId", RandomTestUtil.randomString());
		serviceContext.setRemoteAddr(RandomTestUtil.randomString());
		serviceContext.setRemoteHost(RandomTestUtil.randomString());

		return HashMapBuilder.<String, Serializable>put(
			WorkflowConstants.CONTEXT_ENTRY_CLASS_PK,
			String.valueOf(user.getUserId())
		).put(
			WorkflowConstants.CONTEXT_USER_ID,
			String.valueOf(TestPropsValues.getUserId())
		).put(
			"serviceContext", serviceContext
		).build();
	}

	private List<Long> _search(UserGroup userGroup) {
		Hits hits = _userLocalService.search(
			userGroup.getCompanyId(), null, WorkflowConstants.STATUS_APPROVED,
			LinkedHashMapBuilder.<String, Object>put(
				"usersUserGroups", userGroup.getUserGroupId()
			).build(),
			QueryUtil.ALL_POS, QueryUtil.ALL_POS, (Sort[])null);

		return ListUtil.sort(
			TransformUtil.transform(
				hits.toList(),
				document -> GetterUtil.getLong(document.get(Field.USER_ID))));
	}

	private void _testAuthenticateByEmailAddressWithLegacyHashInFIPSMode(
			int expectedMailMessagesCount, String passwordsEncryptionAlgorithm)
		throws Exception {

		String password = RandomTestUtil.randomString(14);
		User user = UserTestUtil.addUser();

		try (AutoCloseable autoCloseable =
				ReflectionTestUtil.setFieldValueWithAutoCloseable(
					PasswordEncryptorUtil.class,
					"_PASSWORDS_ENCRYPTION_ALGORITHM",
					passwordsEncryptionAlgorithm)) {

			user = _userLocalService.updatePassword(
				user.getUserId(), password, password, false, true);
		}

		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext();

		serviceContext.setPathMain(_portal.getPathMain());
		serviceContext.setPortalURL(RandomTestUtil.randomString());

		ServiceContextThreadLocal.pushServiceContext(serviceContext);

		try (SafeCloseable safeCloseable =
				PropsValuesTestUtil.swapWithSafeCloseable(
					"FIPS_ENABLED", true)) {

			int initialInboxSize = MailServiceTestUtil.getInboxSize();

			Assert.assertEquals(
				Authenticator.FAILURE,
				_userLocalService.authenticateByEmailAddress(
					user.getCompanyId(), user.getDisplayEmailAddress(),
					password, null, null, null));
			Assert.assertEquals(
				initialInboxSize + expectedMailMessagesCount,
				MailServiceTestUtil.getInboxSize());
			Assert.assertEquals(
				Authenticator.FAILURE,
				_userLocalService.authenticateByEmailAddress(
					user.getCompanyId(), user.getDisplayEmailAddress(),
					password, null, null, null));
			Assert.assertEquals(
				initialInboxSize + expectedMailMessagesCount,
				MailServiceTestUtil.getInboxSize());

			List<JSONObject> jsonObjects = _getAuditLogJSONObjects(
				"password-reset-notification", user);

			Assert.assertEquals(
				jsonObjects.toString(), expectedMailMessagesCount,
				jsonObjects.size());

			String encryptedPassword = user.getPassword();

			user = _userLocalService.getUser(user.getUserId());

			Assert.assertEquals(encryptedPassword, user.getPassword());
		}
		finally {
			ServiceContextThreadLocal.popServiceContext();
		}
	}

	private void _testAuthenticateByEmailAddressWithMACInFIPSMode()
		throws Exception {

		User user = UserTestUtil.addUser();

		try (AutoCloseable autoCloseable =
				ReflectionTestUtil.setFieldValueWithAutoCloseable(
					PasswordEncryptorUtil.class,
					"_PASSWORDS_ENCRYPTION_ALGORITHM", "MD5")) {

			String password = RandomTestUtil.randomString(14);

			user = _userLocalService.updatePassword(
				user.getUserId(), password, password, false, true);
		}

		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext();

		serviceContext.setPathMain(_portal.getPathMain());
		serviceContext.setPortalURL(RandomTestUtil.randomString());

		ServiceContextThreadLocal.pushServiceContext(serviceContext);

		String sharedKey = RandomTestUtil.randomString();

		try (SafeCloseable safeCloseable1 =
				PropsValuesTestUtil.swapWithSafeCloseable(
					"AUTH_MAC_ALGORITHM", "SHA-256", false);
			SafeCloseable safeCloseable2 =
				PropsValuesTestUtil.swapWithSafeCloseable(
					"AUTH_MAC_ALLOW", true, false);
			SafeCloseable safeCloseable3 =
				PropsValuesTestUtil.swapWithSafeCloseable(
					"AUTH_MAC_SHARED_KEY", sharedKey, false);
			SafeCloseable safeCloseable4 =
				PropsValuesTestUtil.swapWithSafeCloseable(
					"FIPS_ENABLED", true)) {

			int initialInboxSize = MailServiceTestUtil.getInboxSize();

			MessageDigest messageDigest = MessageDigest.getInstance("SHA-256");

			String emailAddress = user.getEmailAddress();

			messageDigest.update(emailAddress.getBytes(StandardCharsets.UTF_8));

			Assert.assertEquals(
				Authenticator.SUCCESS,
				_userLocalService.authenticateByEmailAddress(
					user.getCompanyId(), emailAddress,
					Base64.encode(
						messageDigest.digest(
							sharedKey.getBytes(StandardCharsets.UTF_8))),
					null, null, null));

			Assert.assertEquals(
				initialInboxSize, MailServiceTestUtil.getInboxSize());

			String encryptedPassword = user.getPassword();

			user = _userLocalService.getUser(user.getUserId());

			Assert.assertEquals(encryptedPassword, user.getPassword());
		}
		finally {
			ServiceContextThreadLocal.popServiceContext();
		}
	}

	private void
			_testAuthenticateByEmailAddressWithOutdatedPasswordsEncryptionAlgorithm(
				String newPasswordsEncryptionAlgorithm,
				String oldPasswordsEncryptionAlgorithm)
		throws Exception {

		User user = UserTestUtil.addUser();

		try (AutoCloseable autoCloseable =
				ReflectionTestUtil.setFieldValueWithAutoCloseable(
					PasswordEncryptorUtil.class,
					"_PASSWORDS_ENCRYPTION_ALGORITHM",
					oldPasswordsEncryptionAlgorithm)) {

			user = _userLocalService.updatePassword(
				user.getUserId(), "password", "password", false, true);

			Assert.assertEquals(
				oldPasswordsEncryptionAlgorithm,
				PasswordEncryptorUtil.getEncryptedPasswordAlgorithmSettings(
					user.getPassword()));
		}

		try (AutoCloseable autoCloseable1 =
				PropsValuesTestUtil.swapWithSafeCloseable(
					"PASSWORDS_ENCRYPTION_ALGORITHM_LEGACY",
					newPasswordsEncryptionAlgorithm);
			AutoCloseable autoCloseable2 =
				ReflectionTestUtil.setFieldValueWithAutoCloseable(
					PasswordEncryptorUtil.class,
					"_PASSWORDS_ENCRYPTION_ALGORITHM",
					newPasswordsEncryptionAlgorithm);
			AutoCloseable autoCloseable3 =
				ReflectionTestUtil.setFieldValueWithAutoCloseable(
					UserLocalServiceImpl.class,
					"_PASSWORDS_ENCRYPTION_ALGORITHM",
					newPasswordsEncryptionAlgorithm)) {

			Assert.assertEquals(
				Authenticator.SUCCESS,
				_userLocalService.authenticateByEmailAddress(
					user.getCompanyId(), user.getDisplayEmailAddress(),
					"password", null, null, null));

			user = _userLocalService.getUser(user.getUserId());

			Assert.assertEquals(
				newPasswordsEncryptionAlgorithm,
				PasswordEncryptorUtil.getEncryptedPasswordAlgorithmSettings(
					user.getPassword()));

			String password = user.getPassword();

			user.setPassword(
				password.substring(
					password.indexOf(CharPool.CLOSE_CURLY_BRACE) + 1));

			user = _userLocalService.updateUser(user);

			Assert.assertEquals(
				Authenticator.SUCCESS,
				_userLocalService.authenticateByEmailAddress(
					user.getCompanyId(), user.getDisplayEmailAddress(),
					"password", null, null, null));

			user = _userLocalService.getUser(user.getUserId());

			Assert.assertEquals(
				newPasswordsEncryptionAlgorithm,
				PasswordEncryptorUtil.getEncryptedPasswordAlgorithmSettings(
					user.getPassword()));
		}
	}

	private void
			_testAuthenticateByEmailAddressWithOutdatedPasswordsEncryptionAlgorithmInFIPSMode(
				int expectedAuthResult, int expectedFIPSAuditEventsCount,
				String expectedPasswordsEncryptionAlgorithm, String password)
		throws Exception {

		User user = UserTestUtil.addUser();

		try (AutoCloseable autoCloseable =
				ReflectionTestUtil.setFieldValueWithAutoCloseable(
					PasswordEncryptorUtil.class,
					"_PASSWORDS_ENCRYPTION_ALGORITHM",
					"PBKDF2WITHHMACSHA1/160/1300000")) {

			user = _userLocalService.updatePassword(
				user.getUserId(), password, password, false, true);
		}

		String passwordsEncryptionAlgorithm =
			"PBKDF2WITHHMACSHA256/256/1300000";

		try (AutoCloseable autoCloseable1 =
				PropsValuesTestUtil.swapWithSafeCloseable("FIPS_ENABLED", true);
			AutoCloseable autoCloseable2 =
				ReflectionTestUtil.setFieldValueWithAutoCloseable(
					PasswordEncryptorUtil.class,
					"_PASSWORDS_ENCRYPTION_ALGORITHM",
					passwordsEncryptionAlgorithm);
			AutoCloseable autoCloseable3 =
				ReflectionTestUtil.setFieldValueWithAutoCloseable(
					UserLocalServiceImpl.class,
					"_PASSWORDS_ENCRYPTION_ALGORITHM",
					passwordsEncryptionAlgorithm)) {

			Assert.assertEquals(
				expectedAuthResult,
				_userLocalService.authenticateByEmailAddress(
					user.getCompanyId(), user.getDisplayEmailAddress(),
					password, null, null, null));

			user = _userLocalService.getUser(user.getUserId());

			Assert.assertEquals(
				expectedPasswordsEncryptionAlgorithm,
				PasswordEncryptorUtil.getEncryptedPasswordAlgorithmSettings(
					user.getPassword()));
			Assert.assertFalse(user.isPasswordReset());

			List<JSONObject> jsonObjects = _getAuditLogJSONObjects(
				"password-rehash", user);

			for (JSONObject jsonObject : jsonObjects) {
				JSONObject fieldsJSONObject = jsonObject.getJSONObject(
					"fields");

				Assert.assertEquals(
					"PBKDF2WITHHMACSHA1/160/1300000",
					fieldsJSONObject.getString("from-algorithm"));
				Assert.assertEquals(
					passwordsEncryptionAlgorithm,
					fieldsJSONObject.getString("to-algorithm"));
			}

			Assert.assertEquals(
				jsonObjects.toString(), expectedFIPSAuditEventsCount,
				jsonObjects.size());
		}
	}

	private void _testDeleteUser() throws Exception {
		User user = UserTestUtil.addUser();
		UserGroup userGroup = UserGroupTestUtil.addUserGroup();

		_userLocalService.addUserGroupUser(userGroup.getUserGroupId(), user);

		_assertSearchUserGroup(true, user, userGroup);

		_userLocalService.deleteUser(user);

		_assertSearchUserGroup(false, user, userGroup);
	}

	private void _testDeleteUserAddsSystemEvent() throws Exception {
		User user = UserTestUtil.addUser();

		_userLocalService.deleteUser(user);

		List<SystemEvent> systemEvents =
			_systemEventLocalService.getSystemEvents(
				0, _portal.getClassNameId(user.getModelClassName()),
				user.getPrimaryKey(), SystemEventConstants.TYPE_DELETE);

		SystemEvent systemEvent = systemEvents.get(0);

		Assert.assertEquals(
			user.getExternalReferenceCode(),
			systemEvent.getClassExternalReferenceCode());
	}

	private void _testDeleteUserDeletesNotificationEvents() throws Exception {
		User user = UserTestUtil.addUser();

		_userNotificationEventLocalService.sendUserNotificationEvents(
			user.getUserId(), null, 0, false, false,
			JSONFactoryUtil.createJSONObject());

		_userLocalService.deleteUser(user);

		int count =
			_userNotificationEventLocalService.getUserNotificationEventsCount(
				user.getUserId());

		Assert.assertEquals(0, count);
	}

	private void _testDeleteUserDeletesPreferences() throws Exception {
		User user = UserTestUtil.addUser();

		_portalPreferencesLocalService.addPortalPreferences(
			user.getUserId(), PortletKeys.PREFS_OWNER_TYPE_USER, null);
		_portletPreferencesLocalService.addPortletPreferences(
			user.getCompanyId(), user.getUserId(),
			PortletKeys.PREFS_OWNER_TYPE_USER, 0, null, null, null);

		_userLocalService.deleteUser(user);

		Assert.assertNull(
			_portalPreferencesLocalService.fetchPortalPreferences(
				user.getUserId(), PortletKeys.PREFS_OWNER_TYPE_USER));
		Assert.assertNull(
			_portletPreferencesLocalService.fetchPortletPreferences(
				user.getUserId(), PortletKeys.PREFS_OWNER_TYPE_USER, 0, null));
	}

	private void _testDeleteUserDeletesRememberMeTokens() throws Exception {
		User user = UserTestUtil.addUser();

		RememberMeToken rememberMeToken =
			_rememberMeTokenLocalService.addRememberMeToken(
				user.getCompanyId(), user.getUserId(),
				RandomTestUtil.nextDate(),
				value -> {
				});

		_userLocalService.deleteUser(user);

		Assert.assertNull(
			_rememberMeTokenLocalService.fetchRememberMeToken(
				rememberMeToken.getRememberMeTokenId()));
	}

	private void _testDeleteUserDeletesTickets() throws Exception {
		User user = UserTestUtil.addUser();

		_userLocalService.deleteUser(user);

		List<Ticket> tickets = _ticketLocalService.getTickets(
			user.getCompanyId(), User.class.getName(), user.getUserId());

		Assert.assertEquals(tickets.toString(), 0, tickets.size());
	}

	private void _testSearchBySocialWithGroup() throws Exception {
		Group group = GroupTestUtil.addGroup();
		User user = UserTestUtil.addUser();

		List<User> users = _userLocalService.searchBySocial(
			TestPropsValues.getCompanyId(), new long[] {group.getGroupId()},
			null, null, QueryUtil.ALL_POS, QueryUtil.ALL_POS, null);

		Assert.assertFalse(users.contains(user));

		_userLocalService.addGroupUser(group.getGroupId(), user);

		users = _userLocalService.searchBySocial(
			TestPropsValues.getCompanyId(), new long[] {group.getGroupId()},
			null, null, QueryUtil.ALL_POS, QueryUtil.ALL_POS, null);

		Assert.assertTrue(users.contains(user));
	}

	private void _testSearchBySocialWithGroupAndUserGroup() throws Exception {
		Group group = GroupTestUtil.addGroup();

		User user1 = UserTestUtil.addUser();

		_userLocalService.addGroupUser(group.getGroupId(), user1);

		User user2 = UserTestUtil.addUser();

		UserGroup userGroup = UserGroupTestUtil.addUserGroup();

		_userGroupLocalService.addUserUserGroup(user2.getUserId(), userGroup);

		List<User> users = _userLocalService.searchBySocial(
			TestPropsValues.getCompanyId(), new long[] {group.getGroupId()},
			new long[] {userGroup.getUserGroupId()}, null, QueryUtil.ALL_POS,
			QueryUtil.ALL_POS, null);

		Assert.assertFalse(users.contains(user1));
		Assert.assertFalse(users.contains(user2));

		_userLocalService.addGroupUser(group.getGroupId(), user2);
		_userGroupLocalService.addUserUserGroup(user1.getUserId(), userGroup);

		users = _userLocalService.searchBySocial(
			TestPropsValues.getCompanyId(), new long[] {group.getGroupId()},
			new long[] {userGroup.getUserGroupId()}, null, QueryUtil.ALL_POS,
			QueryUtil.ALL_POS, null);

		Assert.assertTrue(users.contains(user1));
		Assert.assertTrue(users.contains(user2));
	}

	private void _testSearchBySocialWithUserGroup() throws Exception {
		User user = UserTestUtil.addUser();

		UserGroup userGroup = UserGroupTestUtil.addUserGroup();

		List<User> users = _userLocalService.searchBySocial(
			TestPropsValues.getCompanyId(), null,
			new long[] {userGroup.getUserGroupId()}, null, QueryUtil.ALL_POS,
			QueryUtil.ALL_POS, null);

		Assert.assertFalse(users.contains(user));

		_userGroupLocalService.addUserUserGroup(user.getUserId(), userGroup);

		users = _userLocalService.searchBySocial(
			TestPropsValues.getCompanyId(), null,
			new long[] {userGroup.getUserGroupId()}, null, QueryUtil.ALL_POS,
			QueryUtil.ALL_POS, null);

		Assert.assertTrue(users.contains(user));
	}

	private void _testSearchCountBySocialWithGroup() throws Exception {
		Group group = GroupTestUtil.addGroup();
		User user = UserTestUtil.addUser();

		int usersCount1 = _userLocalService.searchCountBySocial(
			TestPropsValues.getCompanyId(), new long[] {group.getGroupId()},
			null, null);

		_userLocalService.addGroupUser(group.getGroupId(), user);

		int usersCount2 = _userLocalService.searchCountBySocial(
			TestPropsValues.getCompanyId(), new long[] {group.getGroupId()},
			null, null);

		Assert.assertEquals(usersCount1 + 1, usersCount2);
	}

	private void _testSearchCountBySocialWithGroupAndUserGroup()
		throws Exception {

		Group group = GroupTestUtil.addGroup();

		User user1 = UserTestUtil.addUser();

		_userLocalService.addGroupUser(group.getGroupId(), user1);

		User user2 = UserTestUtil.addUser();

		UserGroup userGroup = UserGroupTestUtil.addUserGroup();

		_userGroupLocalService.addUserUserGroup(user2.getUserId(), userGroup);

		int usersCount1 = _userLocalService.searchCountBySocial(
			TestPropsValues.getCompanyId(), new long[] {group.getGroupId()},
			new long[] {userGroup.getUserGroupId()}, null);

		_userLocalService.addGroupUser(group.getGroupId(), user2);
		_userGroupLocalService.addUserUserGroup(user1.getUserId(), userGroup);

		int usersCount2 = _userLocalService.searchCountBySocial(
			TestPropsValues.getCompanyId(), new long[] {group.getGroupId()},
			new long[] {userGroup.getUserGroupId()}, null);

		Assert.assertEquals(usersCount1 + 2, usersCount2);
	}

	private void _testSearchCountBySocialWithUserGroup() throws Exception {
		User user = UserTestUtil.addUser();

		UserGroup userGroup = UserGroupTestUtil.addUserGroup();

		int usersCount1 = _userLocalService.searchCountBySocial(
			TestPropsValues.getCompanyId(), null,
			new long[] {userGroup.getUserGroupId()}, null);

		_userGroupLocalService.addUserUserGroup(user.getUserId(), userGroup);

		int usersCount2 = _userLocalService.searchCountBySocial(
			TestPropsValues.getCompanyId(), null,
			new long[] {userGroup.getUserGroupId()}, null);

		Assert.assertEquals(usersCount1 + 1, usersCount2);
	}

	private void _testUpdateLastLogin(User user) throws Exception {
		user.setLoginDate(new Date());
		user.setLastLoginDate(new Date());

		_updateLastLogin(user);

		try (SafeCloseable safeCloseable =
				CompanyThreadLocal.setCompanyIdWithSafeCloseable(
					user.getCompanyId())) {

			EntityCacheUtil.clearCache(UserImpl.class);

			User updatedUser = _userLocalService.getUser(user.getUserId());

			Assert.assertEquals(
				user.getLoginDate(), updatedUser.getLoginDate());
			Assert.assertEquals(
				user.getLastLoginDate(), updatedUser.getLastLoginDate());
		}
	}

	private void _testUpdateLastLoginInsideRolledBackTransaction()
		throws Throwable {

		User user = _userLocalService.updateLastLogin(
			UserTestUtil.addUser(), RandomTestUtil.randomString());

		BatchProcessor<User> batchProcessor = ReflectionTestUtil.getFieldValue(
			_getUserLocalServiceImpl(), "_batchProcessor");

		batchProcessor.configure(0, 1);

		String loginIP = RandomTestUtil.randomString();
		String message = RandomTestUtil.randomString();

		try {
			TransactionInvokerUtil.invoke(
				TransactionConfig.Factory.create(
					Propagation.REQUIRED, new Class<?>[] {Exception.class}),
				() -> {
					_userLocalService.updateLastLogin(user, loginIP);

					throw new Exception(message);
				});

			Assert.fail();
		}
		catch (Exception exception) {
			Assert.assertEquals(message, exception.getMessage());
		}
		finally {
			batchProcessor.configure(
				PropsValues.USERS_UPDATE_LAST_LOGIN_BATCH_INTERVAL,
				PropsValues.USERS_UPDATE_LAST_LOGIN_BATCH_SIZE);
		}

		EntityCacheUtil.clearCache(UserImpl.class);

		User updatedUser = _userLocalService.getUser(user.getUserId());

		Assert.assertEquals(loginIP, updatedUser.getLoginIP());
	}

	private void _testVerifyEmailAddress(boolean expired) throws Exception {
		try (SafeCloseable safeCloseable =
				_updateSecurityStrangersVerifyWithSafeCloseable(
					TestPropsValues.getCompanyId(), true)) {

			User user = _userLocalService.addUserWithWorkflow(
				0, TestPropsValues.getCompanyId(), false, "test", "test", false,
				RandomTestUtil.randomString(),
				RandomTestUtil.randomString() + "@liferay.com", LocaleUtil.US,
				RandomTestUtil.randomString(), RandomTestUtil.randomString(),
				RandomTestUtil.randomString(), 0, 0, true, 1, 1, 1970,
				StringPool.BLANK, UserConstants.TYPE_REGULAR, null, null, null,
				null, true,
				ServiceContextTestUtil.getServiceContext(
					TestPropsValues.getCompanyId(),
					TestPropsValues.getGroupId(), TestPropsValues.getUserId()));

			List<Ticket> tickets = _ticketLocalService.getTickets(
				user.getCompanyId(), User.class.getName(), user.getUserId());

			Ticket ticket = tickets.get(0);

			Assert.assertEquals(
				TicketConstants.TYPE_EMAIL_ADDRESS, ticket.getType());
			Assert.assertFalse(ticket.isExpired());
			Assert.assertNotNull(ticket.getExpirationDate());

			if (expired) {
				try {
					ticket.setExpirationDate(
						new Date(System.currentTimeMillis() - 5000));

					ticket = _ticketLocalService.updateTicket(ticket);

					Assert.assertTrue(ticket.isExpired());

					_userLocalService.verifyEmailAddress(ticket.getKey());

					Assert.fail();
				}
				catch (NoSuchTicketException noSuchTicketException) {
					Assert.assertNotNull(noSuchTicketException);
				}
			}
			else {
				_userLocalService.verifyEmailAddress(ticket.getKey());

				tickets = _ticketLocalService.getTickets(
					user.getCompanyId(), User.class.getName(),
					user.getUserId());

				Assert.assertEquals(tickets.toString(), 0, tickets.size());

				Assert.assertEquals(
					Authenticator.SUCCESS,
					_userLocalService.authenticateByEmailAddress(
						user.getCompanyId(), user.getEmailAddress(), "test",
						null, null, null));
			}
		}
	}

	private SafeCloseable _updateDefaultPasswordPolicyWithSafeCloseable(
			Consumer<PasswordPolicy> consumer)
		throws Exception {

		PasswordPolicy passwordPolicy =
			_passwordPolicyLocalService.getDefaultPasswordPolicy(
				TestPropsValues.getCompanyId());

		PasswordPolicy originalPasswordPolicy =
			(PasswordPolicy)passwordPolicy.clone();

		consumer.accept(passwordPolicy);

		PasswordPolicy updatedPasswordPolicy =
			_passwordPolicyLocalService.updatePasswordPolicy(passwordPolicy);

		return () -> {
			updatedPasswordPolicy.setChangeable(
				originalPasswordPolicy.isChangeable());
			updatedPasswordPolicy.setChangeRequired(
				originalPasswordPolicy.isChangeRequired());
			updatedPasswordPolicy.setCheckSyntax(
				originalPasswordPolicy.isCheckSyntax());
			updatedPasswordPolicy.setHistory(
				originalPasswordPolicy.isHistory());
			updatedPasswordPolicy.setHistoryCount(
				originalPasswordPolicy.getHistoryCount());
			updatedPasswordPolicy.setExpireable(
				originalPasswordPolicy.isExpireable());
			updatedPasswordPolicy.setMaxAge(originalPasswordPolicy.getMaxAge());
			updatedPasswordPolicy.setLockout(
				originalPasswordPolicy.isLockout());
			updatedPasswordPolicy.setMaxFailure(
				originalPasswordPolicy.getMaxFailure());
			updatedPasswordPolicy.setLockoutDuration(
				originalPasswordPolicy.getLockoutDuration());
			updatedPasswordPolicy.setResetFailureCount(
				originalPasswordPolicy.getResetFailureCount());

			_passwordPolicyLocalService.updatePasswordPolicy(
				updatedPasswordPolicy);
		};
	}

	private void _updateLastLogin(User user) {
		ReflectionTestUtil.invoke(
			_getUserLocalServiceImpl(), "_updateLastLogin",
			new Class<?>[] {List.class}, Collections.singletonList(user));
	}

	private User _updatePassword(String passwordsEncryptionAlgorithm, User user)
		throws Exception {

		try (AutoCloseable autoCloseable =
				ReflectionTestUtil.setFieldValueWithAutoCloseable(
					PasswordEncryptorUtil.class,
					"_PASSWORDS_ENCRYPTION_ALGORITHM",
					passwordsEncryptionAlgorithm)) {

			String password = RandomTestUtil.randomString(14);

			return _userLocalService.updatePassword(
				user.getUserId(), password, password, false, false);
		}
	}

	private SafeCloseable _updateSecuritySendPasswordResetLinkWithSafeCloseable(
			long companyId, boolean sendPasswordResetLink)
		throws Exception {

		Company company = _companyLocalService.getCompany(companyId);

		boolean originalSendPasswordResetLink =
			company.isSendPasswordResetLink();

		_companyLocalService.updateSecurity(
			companyId, company.getAuthType(), company.isAutoLogin(),
			sendPasswordResetLink, company.isStrangers(),
			company.isStrangersWithMx(), company.isStrangersVerify(),
			company.isSiteLogo());

		return () -> _companyLocalService.updateSecurity(
			companyId, company.getAuthType(), company.isAutoLogin(),
			originalSendPasswordResetLink, company.isStrangers(),
			company.isStrangersWithMx(), company.isStrangersVerify(),
			company.isSiteLogo());
	}

	private SafeCloseable _updateSecurityStrangersVerifyWithSafeCloseable(
			long companyId, boolean strangersVerify)
		throws Exception {

		Company company = _companyLocalService.getCompany(companyId);

		boolean originalStrangersVerify = company.isStrangersVerify();

		_companyLocalService.updateSecurity(
			companyId, company.getAuthType(), company.isAutoLogin(),
			company.isSendPasswordResetLink(), company.isStrangers(),
			company.isStrangersWithMx(), strangersVerify, company.isSiteLogo());

		return () -> _companyLocalService.updateSecurity(
			companyId, company.getAuthType(), company.isAutoLogin(),
			company.isSendPasswordResetLink(), company.isStrangers(),
			company.isStrangersWithMx(), originalStrangersVerify,
			company.isSiteLogo());
	}

	private static String _originalName;
	private static final Pattern _updatePasswordURLPattern = Pattern.compile(
		"https?://[^\\s<]*/portal/update_password\\?[^\\s<]*");

	@Inject
	private AssetEntryLocalService _assetEntryLocalService;

	private BundleContext _bundleContext;
	private Company _company;

	@Inject
	private CompanyLocalService _companyLocalService;

	@Inject
	private GroupLocalService _groupLocalService;

	@Inject
	private PasswordPolicyLocalService _passwordPolicyLocalService;

	@Inject
	private Portal _portal;

	@Inject
	private PortalPreferencesLocalService _portalPreferencesLocalService;

	@Inject
	private PortletPreferencesLocalService _portletPreferencesLocalService;

	@Inject
	private RememberMeTokenLocalService _rememberMeTokenLocalService;

	@Inject
	private RoleLocalService _roleLocalService;

	@Inject
	private SystemEventLocalService _systemEventLocalService;

	@Inject
	private TeamLocalService _teamLocalService;

	@Inject
	private TicketLocalService _ticketLocalService;

	@Inject
	private UserGroupLocalService _userGroupLocalService;

	@Inject
	private UserLocalService _userLocalService;

	@Inject
	private UserNotificationEventLocalService
		_userNotificationEventLocalService;

	@Inject
	private WorkflowDefinitionLinkLocalService
		_workflowDefinitionLinkLocalService;

	@Inject
	private WorkflowTaskManager _workflowTaskManager;

}