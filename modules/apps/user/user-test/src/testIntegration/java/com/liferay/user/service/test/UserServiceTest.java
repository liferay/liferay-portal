/**
 * SPDX-FileCopyrightText: (c) 2024 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.user.service.test;

import com.liferay.announcements.kernel.model.AnnouncementsDelivery;
import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.petra.lang.SafeCloseable;
import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.exception.NoSuchListTypeException;
import com.liferay.portal.kernel.exception.UserPasswordException;
import com.liferay.portal.kernel.json.JSONFactoryUtil;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.model.Address;
import com.liferay.portal.kernel.model.Company;
import com.liferay.portal.kernel.model.Contact;
import com.liferay.portal.kernel.model.EmailAddress;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.ListType;
import com.liferay.portal.kernel.model.ListTypeConstants;
import com.liferay.portal.kernel.model.ModelHintsUtil;
import com.liferay.portal.kernel.model.Organization;
import com.liferay.portal.kernel.model.OrganizationConstants;
import com.liferay.portal.kernel.model.Phone;
import com.liferay.portal.kernel.model.ResourceConstants;
import com.liferay.portal.kernel.model.Role;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.model.Website;
import com.liferay.portal.kernel.model.role.RoleConstants;
import com.liferay.portal.kernel.security.auth.PrincipalException;
import com.liferay.portal.kernel.security.auth.PrincipalThreadLocal;
import com.liferay.portal.kernel.security.permission.ActionKeys;
import com.liferay.portal.kernel.security.permission.PermissionChecker;
import com.liferay.portal.kernel.security.permission.PermissionCheckerFactoryUtil;
import com.liferay.portal.kernel.security.permission.PermissionThreadLocal;
import com.liferay.portal.kernel.service.CompanyLocalService;
import com.liferay.portal.kernel.service.ListTypeLocalService;
import com.liferay.portal.kernel.service.OrganizationLocalService;
import com.liferay.portal.kernel.service.ResourcePermissionLocalService;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.service.UserLocalService;
import com.liferay.portal.kernel.service.UserService;
import com.liferay.portal.kernel.service.WorkflowDefinitionLinkLocalService;
import com.liferay.portal.kernel.test.context.ContextUserReplace;
import com.liferay.portal.kernel.test.randomizerbumpers.NumericStringRandomizerBumper;
import com.liferay.portal.kernel.test.randomizerbumpers.UniqueStringRandomizerBumper;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.rule.DataGuard;
import com.liferay.portal.kernel.test.util.CompanyTestUtil;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.OrganizationTestUtil;
import com.liferay.portal.kernel.test.util.PrefsPropsTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.RoleTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.util.CalendarFactoryUtil;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.PropsKeys;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.kernel.workflow.WorkflowConstants;
import com.liferay.portal.kernel.workflow.WorkflowTask;
import com.liferay.portal.kernel.workflow.WorkflowTaskManagerUtil;
import com.liferay.portal.kernel.workflow.search.WorkflowModelSearchResult;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;

import java.io.Serializable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.List;
import java.util.Map;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

import org.springframework.mock.web.MockHttpServletRequest;

/**
 * @author Danny Situ
 */
@DataGuard(scope = DataGuard.Scope.METHOD)
@RunWith(Arquillian.class)
public class UserServiceTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new LiferayIntegrationTestRule();

	@Test
	public void testAddInvalidOrganizationUsers() throws Exception {
		PermissionChecker originalPermissionChecker =
			PermissionThreadLocal.getPermissionChecker();

		User user1 = UserTestUtil.addUser();

		Company company = CompanyTestUtil.addCompany();

		User user2 = UserTestUtil.addCompanyAdminUser(company);

		Organization organization = _organizationLocalService.addOrganization(
			user2.getUserId(),
			OrganizationConstants.DEFAULT_PARENT_ORGANIZATION_ID,
			RandomTestUtil.randomString(), false);

		try {
			PermissionThreadLocal.setPermissionChecker(
				PermissionCheckerFactoryUtil.create(user2));

			_userService.addOrganizationUsers(
				organization.getOrganizationId(),
				new long[] {user1.getUserId()});

			Assert.fail();
		}
		catch (Exception exception) {
			String message = exception.getMessage();

			Assert.assertTrue(
				message.contains(
					"User " + user2.getUserId() +
						" must have VIEW permission"));
		}
		finally {
			PermissionThreadLocal.setPermissionChecker(
				originalPermissionChecker);
		}
	}

	@Test
	public void testAddOrUpdateUser() throws Exception {
		User user = UserTestUtil.addUser();

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				user)) {

			Contact contact = user.getContact();

			Calendar calendar = CalendarFactoryUtil.getCalendar();

			calendar.setTime(contact.getBirthday());

			String password = RandomTestUtil.randomString();

			Assert.assertThrows(
				UserPasswordException.MustNotBeNull.class,
				() -> _userService.addOrUpdateUser(
					user.getExternalReferenceCode(), user.getUserId(),
					user.getCompanyId(), false, password, password, false,
					user.getScreenName(), user.getEmailAddress(),
					user.getLocale(), user.getFirstName(), user.getMiddleName(),
					user.getLastName(), contact.getPrefixListTypeId(),
					contact.getSuffixListTypeId(), contact.isMale(),
					calendar.get(Calendar.MONTH),
					calendar.get(Calendar.DAY_OF_MONTH),
					calendar.get(Calendar.YEAR), user.getJobTitle(), null, null,
					null, null, false, new ServiceContext()));

			_userService.addOrUpdateUser(
				user.getExternalReferenceCode(), user.getUserId(),
				user.getCompanyId(), false, null, null, false,
				user.getScreenName(), user.getEmailAddress(), user.getLocale(),
				user.getFirstName(), user.getMiddleName(), user.getLastName(),
				contact.getPrefixListTypeId(), contact.getSuffixListTypeId(),
				contact.isMale(), calendar.get(Calendar.MONTH),
				calendar.get(Calendar.DAY_OF_MONTH),
				calendar.get(Calendar.YEAR), user.getJobTitle(), null, null,
				null, null, false, new ServiceContext());
		}
	}

	@Test
	public void testAddOrganizationUsers() throws Exception {
		Role role = RoleTestUtil.addRole(RoleConstants.TYPE_REGULAR);

		User user1 = UserTestUtil.addUser();

		_userLocalService.addRoleUser(role.getRoleId(), user1.getUserId());

		_resourcePermissionLocalService.setResourcePermissions(
			TestPropsValues.getCompanyId(), Organization.class.getName(),
			ResourceConstants.SCOPE_COMPANY,
			String.valueOf(TestPropsValues.getCompanyId()), role.getRoleId(),
			new String[] {
				ActionKeys.ASSIGN_MEMBERS, ActionKeys.MANAGE_USERS,
				ActionKeys.VIEW_MEMBERS
			});

		RoleTestUtil.addResourcePermission(
			role, User.class.getName(), ResourceConstants.SCOPE_COMPANY,
			String.valueOf(TestPropsValues.getCompanyId()), ActionKeys.VIEW);

		Organization organization = _organizationLocalService.addOrganization(
			TestPropsValues.getUserId(),
			OrganizationConstants.DEFAULT_PARENT_ORGANIZATION_ID,
			RandomTestUtil.randomString(), false);

		User user2 = UserTestUtil.addUser();

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				user1, PermissionCheckerFactoryUtil.create(user1))) {

			_userService.addOrganizationUsers(
				organization.getOrganizationId(),
				new long[] {user2.getUserId()});

			long[] userIds = _userService.getOrganizationUserIds(
				organization.getOrganizationId());

			Assert.assertEquals(user2.getUserId(), userIds[0]);
		}
	}

	@Test
	public void testAddUser() throws Exception {
		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				_userLocalService.getGuestUser(TestPropsValues.getCompanyId()));
			SafeCloseable safeCloseable =
				PrefsPropsTestUtil.swapWithSafeCloseable(
					TestPropsValues.getCompanyId(),
					PropsKeys.COMPANY_SECURITY_STRANGERS,
					Boolean.FALSE.toString())) {

			ServiceContext serviceContext = new ServiceContext();

			serviceContext.setAttribute("anonymousUser", Boolean.TRUE);

			try {
				_addUser(serviceContext);

				Assert.fail();
			}
			catch (PrincipalException.MustHavePermission principalException) {
				Assert.assertArrayEquals(
					new String[] {
						ActionKeys.ADD_USER, ActionKeys.ASSIGN_MEMBERS
					},
					principalException.actionId);
			}

			serviceContext = new ServiceContext();

			MockHttpServletRequest mockHttpServletRequest =
				new MockHttpServletRequest();

			mockHttpServletRequest.setAttribute("anonymousUser", Boolean.TRUE);

			serviceContext.setRequest(mockHttpServletRequest);

			User user = _addUser(serviceContext);

			Assert.assertNotNull(_userLocalService.fetchUser(user.getUserId()));
		}

		_testAddUserWithDifferentCompany();
	}

	@Test
	public void testAddUserWithInvalidName() {
		try {
			ServiceContext serviceContext =
				ServiceContextTestUtil.getServiceContext();

			UserTestUtil.addUser(
				TestPropsValues.getCompanyId(), TestPropsValues.getUserId(),
				RandomTestUtil.randomString(
					NumericStringRandomizerBumper.INSTANCE,
					UniqueStringRandomizerBumper.INSTANCE),
				LocaleUtil.getDefault(), RandomTestUtil.randomString(76),
				RandomTestUtil.randomString(),
				new long[] {serviceContext.getScopeGroupId()},
				ServiceContextTestUtil.getServiceContext());

			Assert.fail();
		}
		catch (Exception exception) {
			int firstNameMaxLength = ModelHintsUtil.getMaxLength(
				User.class.getName(), "firstName");
			String message = exception.getMessage();

			Assert.assertTrue(
				message.contains(
					StringBundler.concat(
						"Contact first name must have fewer than ",
						firstNameMaxLength, " characters")));
		}
	}

	@Test
	public void testAddUserWithInvalidScreenName() {
		int screenNameMaxLength = ModelHintsUtil.getMaxLength(
			User.class.getName(), "screenName");

		String screenName = RandomTestUtil.randomString(
			screenNameMaxLength + 1, NumericStringRandomizerBumper.INSTANCE,
			UniqueStringRandomizerBumper.INSTANCE);

		try {
			ServiceContext serviceContext =
				ServiceContextTestUtil.getServiceContext();

			UserTestUtil.addUser(
				TestPropsValues.getCompanyId(), TestPropsValues.getUserId(),
				screenName, LocaleUtil.getDefault(),
				RandomTestUtil.randomString(), RandomTestUtil.randomString(),
				new long[] {serviceContext.getScopeGroupId()},
				ServiceContextTestUtil.getServiceContext());

			Assert.fail();
		}
		catch (Exception exception) {
			String message = exception.getMessage();

			Assert.assertTrue(
				message.contains(
					StringBundler.concat(
						"Screen name ", StringUtil.toLowerCase(screenName),
						" must have fewer than ", screenNameMaxLength,
						" characters")));
		}
	}

	@Test
	public void testAddUserWithWorkflow() throws Exception {
		String originalName = PrincipalThreadLocal.getName();

		PermissionChecker originalPermissionChecker =
			PermissionThreadLocal.getPermissionChecker();

		try {
			PrincipalThreadLocal.setName(TestPropsValues.getUserId());

			PermissionChecker adminPermissionChecker =
				PermissionCheckerFactoryUtil.create(TestPropsValues.getUser());

			PermissionThreadLocal.setPermissionChecker(adminPermissionChecker);

			_workflowDefinitionLinkLocalService.addWorkflowDefinitionLink(
				null, TestPropsValues.getUserId(),
				TestPropsValues.getCompanyId(),
				WorkflowConstants.DEFAULT_GROUP_ID, User.class.getName(), 0, 0,
				"Single Approver", 1);

			User user = _userService.addUserWithWorkflow(
				TestPropsValues.getCompanyId(), true, StringPool.BLANK,
				StringPool.BLANK, true, StringPool.BLANK,
				"UserServiceTest." + RandomTestUtil.nextLong() + "@liferay.com",
				LocaleUtil.getDefault(), "UserServiceTest", StringPool.BLANK,
				"UserServiceTest", 0, 0, true, Calendar.JANUARY, 1, 1970,
				StringPool.BLANK, null, null, null, null,
				new ArrayList<Address>(), new ArrayList<EmailAddress>(),
				new ArrayList<Phone>(), new ArrayList<Website>(),
				new ArrayList<AnnouncementsDelivery>(), false,
				ServiceContextTestUtil.getServiceContext());

			WorkflowModelSearchResult<WorkflowTask> workflowModelSearchResult =
				WorkflowTaskManagerUtil.searchWorkflowTasks(
					TestPropsValues.getCompanyId(), TestPropsValues.getUserId(),
					StringPool.BLANK, new String[0], null, null, null, null,
					null, null, null, true, true, null, null, false, 0, 20,
					null);

			Assert.assertEquals(1, workflowModelSearchResult.getLength());

			List<WorkflowTask> workflowTasks =
				workflowModelSearchResult.getWorkflowModels();

			WorkflowTask workflowTask = workflowTasks.get(0);

			Map<String, Serializable> optionalAttributes =
				workflowTask.getOptionalAttributes();

			Assert.assertEquals(
				optionalAttributes.get("entryClassPK"),
				String.valueOf(user.getUserId()));
		}
		finally {
			PrincipalThreadLocal.setName(originalName);

			PermissionThreadLocal.setPermissionChecker(
				originalPermissionChecker);
		}
	}

	@Test
	public void testGetGroupUsers() throws Exception {
		Group group = GroupTestUtil.addGroup();

		User user = UserTestUtil.addGroupUser(group, RoleConstants.SITE_MEMBER);

		user.setGraceLoginCount(RandomTestUtil.randomInt());
		user.setGoogleUserId(RandomTestUtil.randomString());
		user.setLdapServerId(RandomTestUtil.randomLong());
		user.setOpenId(RandomTestUtil.randomString());
		user.setLoginDate(RandomTestUtil.nextDate());
		user.setLoginIP(RandomTestUtil.randomString());
		user.setLastLoginDate(RandomTestUtil.nextDate());
		user.setLastLoginIP(RandomTestUtil.randomString());
		user.setLastFailedLoginDate(RandomTestUtil.nextDate());
		user.setFailedLoginAttempts(RandomTestUtil.randomInt());
		user.setLockout(true);
		user.setLockoutDate(RandomTestUtil.nextDate());

		user = _userLocalService.updateUser(user);

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				TestPropsValues.getUser())) {

			JSONObject jsonObject = JSONFactoryUtil.createJSONObject(
				JSONFactoryUtil.looseSerialize(
					_getGroupUser(group.getGroupId(), user.getUserId())));

			Assert.assertEquals(
				user.getEmailAddress(), jsonObject.getString("emailAddress"));
			Assert.assertEquals(
				user.getFailedLoginAttempts(),
				jsonObject.getInt("failedLoginAttempts"));
			Assert.assertEquals(
				user.getGoogleUserId(), jsonObject.getString("googleUserId"));
			Assert.assertEquals(
				user.getGraceLoginCount(),
				jsonObject.getInt("graceLoginCount"));
			Assert.assertFalse(jsonObject.isNull("lastFailedLoginDate"));
			Assert.assertFalse(jsonObject.isNull("lastLoginDate"));
			Assert.assertEquals(
				user.getLastLoginIP(), jsonObject.getString("lastLoginIP"));
			Assert.assertEquals(
				user.getLdapServerId(), jsonObject.getLong("ldapServerId"));
			Assert.assertTrue(jsonObject.getBoolean("lockout"));
			Assert.assertFalse(jsonObject.isNull("lockoutDate"));
			Assert.assertFalse(jsonObject.isNull("loginDate"));
			Assert.assertEquals(
				user.getLoginIP(), jsonObject.getString("loginIP"));
			Assert.assertEquals(
				user.getOpenId(), jsonObject.getString("openId"));
		}

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				UserTestUtil.addGroupUser(
					group, RoleConstants.SITE_ADMINISTRATOR))) {

			_testGetGroupUsersWithoutViewPermission(group.getGroupId(), user);
		}

		Role role = RoleTestUtil.addRole(
			RandomTestUtil.randomString(), RoleConstants.TYPE_SITE,
			Group.class.getName(), ResourceConstants.SCOPE_GROUP,
			String.valueOf(group.getGroupId()), ActionKeys.VIEW_MEMBERS);

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				UserTestUtil.addGroupUser(group, role.getName()))) {

			_testGetGroupUsersWithoutViewPermission(group.getGroupId(), user);
		}
	}

	@Test
	public void testGetRoleUserIds() throws Exception {
		PermissionChecker originalPermissionChecker =
			PermissionThreadLocal.getPermissionChecker();

		try {
			Role role = RoleTestUtil.addRole(RoleConstants.TYPE_REGULAR);

			User user = UserTestUtil.addUser();

			PermissionThreadLocal.setPermissionChecker(
				PermissionCheckerFactoryUtil.create(user));

			_userLocalService.addRoleUser(role.getRoleId(), user.getUserId());

			try {
				_userService.getRoleUserIds(role.getRoleId());

				Assert.fail();
			}
			catch (Exception exception) {
				String message = exception.getMessage();

				Assert.assertTrue(
					message.contains(
						"User " + user.getUserId() +
							" must have ASSIGN_MEMBERS permission"));
			}

			RoleTestUtil.addResourcePermission(
				role, Role.class.getName(), ResourceConstants.SCOPE_COMPANY,
				String.valueOf(TestPropsValues.getCompanyId()),
				ActionKeys.ASSIGN_MEMBERS);

			long[] roleUserIds = _userService.getRoleUserIds(role.getRoleId());

			Assert.assertEquals(
				Arrays.toString(roleUserIds), 1, roleUserIds.length);
		}
		finally {
			PermissionThreadLocal.setPermissionChecker(
				originalPermissionChecker);
		}
	}

	@Test
	public void testUpdateCredentialsWithCurrentPassword() throws Exception {
		String password = RandomTestUtil.randomString();

		User user = UserTestUtil.addUser(
			_companyLocalService.getCompany(TestPropsValues.getCompanyId()),
			password);

		_userLocalService.updateEmailAddressVerified(user.getUserId(), true);

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				user)) {

			String emailAddress =
				RandomTestUtil.randomString() + "@liferay.com";

			Assert.assertThrows(
				UserPasswordException.MustMatchCurrentPassword.class,
				() -> _userService.updateEmailAddress(
					user.getUserId(), RandomTestUtil.randomString(),
					emailAddress, emailAddress, new ServiceContext()));

			_userService.updateEmailAddress(
				user.getUserId(), password, emailAddress, emailAddress,
				new ServiceContext());

			String newPassword = RandomTestUtil.randomString();

			Assert.assertThrows(
				UserPasswordException.MustMatchCurrentPassword.class,
				() -> _updateUser(
					newPassword, RandomTestUtil.randomString(), null,
					user.getUserId()));

			_updateUser(newPassword, password, null, user.getUserId());

			_updateUser(null, null, null, user.getUserId());
		}

		_userLocalService.updateEmailAddressVerified(user.getUserId(), false);

		try (SafeCloseable safeCloseable =
				PrefsPropsTestUtil.swapWithSafeCloseable(
					TestPropsValues.getCompanyId(),
					PropsKeys.COMPANY_SECURITY_STRANGERS_VERIFY,
					Boolean.TRUE.toString());
			ContextUserReplace contextUserReplace = new ContextUserReplace(
				user)) {

			String emailAddress =
				RandomTestUtil.randomString() + "@liferay.com";

			_userService.updateEmailAddress(
				user.getUserId(), null, emailAddress, emailAddress,
				new ServiceContext());
		}

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				TestPropsValues.getUser())) {

			_updateUser(
				RandomTestUtil.randomString(), null, null, user.getUserId());
		}
	}

	@Test
	public void testUpdateIncompleteUserWithDifferentCompany()
		throws Exception {

		ListType prefixListType = _addListType(
			ListTypeConstants.CONTACT_PREFIX);
		ListType suffixListType = _addListType(
			ListTypeConstants.CONTACT_SUFFIX);

		User user = _userLocalService.updateStatus(
			UserTestUtil.addUser(), WorkflowConstants.STATUS_INCOMPLETE,
			new ServiceContext());

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				TestPropsValues.getUser())) {

			_testUpdateIncompleteUserWithDifferentCompany(
				user, 0, suffixListType.getListTypeId());
			_testUpdateIncompleteUserWithDifferentCompany(
				user, prefixListType.getListTypeId(), 0);
		}
	}

	@Test
	public void testUpdateOrganizationsWithoutPermission() throws Exception {
		Role role = RoleTestUtil.addRole(RoleConstants.TYPE_REGULAR);

		RoleTestUtil.addResourcePermission(
			role, Organization.class.getName(), ResourceConstants.SCOPE_COMPANY,
			String.valueOf(TestPropsValues.getCompanyId()),
			ActionKeys.ASSIGN_MEMBERS);
		RoleTestUtil.addResourcePermission(
			role, User.class.getName(), ResourceConstants.SCOPE_COMPANY,
			String.valueOf(TestPropsValues.getCompanyId()), ActionKeys.UPDATE);

		User user1 = UserTestUtil.addUser();

		_userLocalService.addRoleUser(role.getRoleId(), user1.getUserId());

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				user1)) {

			Organization organization = OrganizationTestUtil.addOrganization();
			User user2 = UserTestUtil.addUser();

			_userService.updateOrganizations(
				user2.getUserId(),
				new long[] {organization.getOrganizationId()},
				ServiceContextTestUtil.getServiceContext());

			Assert.fail();
		}
		catch (Exception exception) {
			String message = exception.getMessage();

			Assert.assertTrue(
				message.contains(
					"User " + user1.getUserId() +
						" must have MANAGE_USERS permission"));
		}
	}

	@Test
	public void testUpdateUser() throws Exception {
		Organization organization = OrganizationTestUtil.addOrganization();

		User organizationAdminUser = UserTestUtil.addOrganizationAdminUser(
			organization);

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				organizationAdminUser)) {

			User user1 = UserTestUtil.addUser();

			_userLocalService.addOrganizationUser(
				organization.getOrganizationId(), user1.getUserId());

			_updateUser(
				null, null, new long[] {organization.getOrganizationId()},
				user1.getUserId());

			User user2 = UserTestUtil.addUser();

			Assert.assertThrows(
				PrincipalException.class,
				() -> _updateUser(
					RandomTestUtil.randomString(), null,
					new long[] {organization.getOrganizationId()},
					user2.getUserId()));

			Assert.assertFalse(
				_userLocalService.hasOrganizationUser(
					organization.getOrganizationId(), user2.getUserId()));
		}

		_testUpdateUserWithDifferentCompany();
		_testUpdateUserWithDifferentListType();
	}

	private ListType _addListType(String type) {
		return _listTypeLocalService.addListType(
			RandomTestUtil.nextLong(), RandomTestUtil.randomString(), type);
	}

	private User _addUser(ServiceContext serviceContext) throws Exception {
		return _userService.addUser(
			TestPropsValues.getCompanyId(), true, StringPool.BLANK,
			StringPool.BLANK, true, StringPool.BLANK,
			RandomTestUtil.randomString() + "@example.com",
			LocaleUtil.getDefault(), RandomTestUtil.randomString(),
			StringPool.BLANK, RandomTestUtil.randomString(), 0, 0, true,
			Calendar.JANUARY, 1, 1970, StringPool.BLANK, null, null, null, null,
			false, serviceContext);
	}

	private User _getGroupUser(long groupId, long userId) throws Exception {
		for (User user : _userService.getGroupUsers(groupId)) {
			if (user.getUserId() == userId) {
				return user;
			}
		}

		throw new AssertionError("User " + userId + " is not a group user");
	}

	private void _testAddUserWithDifferentCompany() throws Exception {
		ListType prefixListType = _addListType(
			ListTypeConstants.CONTACT_PREFIX);
		ListType suffixListType = _addListType(
			ListTypeConstants.CONTACT_SUFFIX);

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				TestPropsValues.getUser())) {

			_testAddUserWithDifferentCompany(0, suffixListType.getListTypeId());
			_testAddUserWithDifferentCompany(prefixListType.getListTypeId(), 0);
		}
	}

	private void _testAddUserWithDifferentCompany(
			long prefixListTypeId, long suffixListTypeId)
		throws Exception {

		try {
			_userService.addUser(
				TestPropsValues.getCompanyId(), true, null, null, true, null,
				RandomTestUtil.randomString() + "@example.com",
				LocaleUtil.getDefault(), RandomTestUtil.randomString(), null,
				RandomTestUtil.randomString(), prefixListTypeId,
				suffixListTypeId, true, Calendar.JANUARY, 1, 1970, null, null,
				null, null, null, false, new ServiceContext());

			Assert.fail();
		}
		catch (PrincipalException principalException) {
			Assert.assertSame(
				PrincipalException.class, principalException.getClass());
		}
	}

	private void _testGetGroupUsersWithoutViewPermission(
			long groupId, User user)
		throws Exception {

		JSONObject jsonObject = JSONFactoryUtil.createJSONObject(
			JSONFactoryUtil.looseSerialize(
				_getGroupUser(groupId, user.getUserId())));

		Assert.assertEquals(
			StringPool.BLANK, jsonObject.getString("emailAddress"));
		Assert.assertEquals(0, jsonObject.getInt("failedLoginAttempts"));
		Assert.assertEquals(
			StringPool.BLANK, jsonObject.getString("googleUserId"));
		Assert.assertEquals(0, jsonObject.getInt("graceLoginCount"));
		Assert.assertTrue(jsonObject.isNull("lastFailedLoginDate"));
		Assert.assertTrue(jsonObject.isNull("lastLoginDate"));
		Assert.assertEquals(
			StringPool.BLANK, jsonObject.getString("lastLoginIP"));
		Assert.assertEquals(0, jsonObject.getLong("ldapServerId"));
		Assert.assertFalse(jsonObject.getBoolean("lockout"));
		Assert.assertTrue(jsonObject.isNull("lockoutDate"));
		Assert.assertTrue(jsonObject.isNull("loginDate"));
		Assert.assertEquals(StringPool.BLANK, jsonObject.getString("loginIP"));
		Assert.assertEquals(StringPool.BLANK, jsonObject.getString("openId"));
	}

	private void _testUpdateIncompleteUserWithDifferentCompany(
			User user, long prefixListTypeId, long suffixListTypeId)
		throws Exception {

		try {
			_userService.updateIncompleteUser(
				user.getCompanyId(), true, null, null, false,
				user.getScreenName(), user.getEmailAddress(), user.getLocale(),
				user.getFirstName(), null, user.getLastName(), prefixListTypeId,
				suffixListTypeId, true, Calendar.JANUARY, 1, 1970, null, true,
				false, new ServiceContext());

			Assert.fail();
		}
		catch (PrincipalException principalException) {
			Assert.assertSame(
				PrincipalException.class, principalException.getClass());
		}
	}

	private void _testUpdateUserWithDifferentCompany() throws Exception {
		ListType prefixListType = _addListType(
			ListTypeConstants.CONTACT_PREFIX);
		ListType suffixListType = _addListType(
			ListTypeConstants.CONTACT_SUFFIX);

		User user = UserTestUtil.addUser();

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				TestPropsValues.getUser())) {

			_testUpdateUserWithDifferentCompany(
				user, 0, suffixListType.getListTypeId());
			_testUpdateUserWithDifferentCompany(
				user, prefixListType.getListTypeId(), 0);
		}
	}

	private void _testUpdateUserWithDifferentCompany(
			User user, long prefixListTypeId, long suffixListTypeId)
		throws Exception {

		try {
			_userService.updateUser(
				user.getUserId(), null, null, null, false, null, null,
				user.getScreenName(), user.getEmailAddress(), false, null,
				user.getLanguageId(), user.getTimeZoneId(), user.getGreeting(),
				null, user.getFirstName(), null, user.getLastName(),
				prefixListTypeId, suffixListTypeId, true, Calendar.JANUARY, 1,
				1970, null, null, null, null, null, null, null, null, null,
				null, null, null, null, null, null, null, new ServiceContext());

			Assert.fail();
		}
		catch (PrincipalException principalException) {
			Assert.assertSame(
				PrincipalException.class, principalException.getClass());
		}
	}

	private void _testUpdateUserWithDifferentListType() throws Exception {
		User user = UserTestUtil.addUser();

		ListType listType = _listTypeLocalService.addListType(
			user.getCompanyId(), RandomTestUtil.randomString(),
			ListTypeConstants.CONTACT_SUFFIX);

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				TestPropsValues.getUser())) {

			_userService.updateUser(
				user.getUserId(), null, null, null, false, null, null,
				user.getScreenName(), user.getEmailAddress(), false, null,
				user.getLanguageId(), user.getTimeZoneId(), user.getGreeting(),
				null, user.getFirstName(), null, user.getLastName(),
				listType.getListTypeId(), 0, true, Calendar.JANUARY, 1, 1970,
				null, null, null, null, null, null, null, null, null, null,
				null, null, null, null, null, null, new ServiceContext());

			Assert.fail();
		}
		catch (NoSuchListTypeException noSuchListTypeException) {
			Assert.assertEquals(
				ListTypeConstants.CONTACT_PREFIX,
				noSuchListTypeException.getType());
		}
	}

	private User _updateUser(
			String newPassword, String oldPassword, long[] organizationIds,
			long userId)
		throws Exception {

		User user = _userLocalService.getUser(userId);

		Contact contact = user.getContact();

		Calendar calendar = CalendarFactoryUtil.getCalendar();

		calendar.setTime(contact.getBirthday());

		return _userService.updateUser(
			user.getUserId(), oldPassword, newPassword, newPassword, false,
			user.getReminderQueryQuestion(), user.getReminderQueryAnswer(),
			user.getScreenName(), user.getEmailAddress(), user.getLanguageId(),
			user.getTimeZoneId(), user.getGreeting(), user.getComments(),
			user.getFirstName(), user.getMiddleName(), user.getLastName(),
			contact.getPrefixListTypeId(), contact.getSuffixListTypeId(),
			contact.isMale(), calendar.get(Calendar.MONTH),
			calendar.get(Calendar.DAY_OF_MONTH), calendar.get(Calendar.YEAR),
			contact.getSmsSn(), contact.getFacebookSn(), contact.getJabberSn(),
			contact.getSkypeSn(), contact.getTwitterSn(), user.getJobTitle(),
			null, organizationIds, null, null, null, new ServiceContext());
	}

	@Inject
	private CompanyLocalService _companyLocalService;

	@Inject
	private ListTypeLocalService _listTypeLocalService;

	@Inject
	private OrganizationLocalService _organizationLocalService;

	@Inject
	private ResourcePermissionLocalService _resourcePermissionLocalService;

	@Inject
	private UserLocalService _userLocalService;

	@Inject
	private UserService _userService;

	@Inject
	private WorkflowDefinitionLinkLocalService
		_workflowDefinitionLinkLocalService;

}