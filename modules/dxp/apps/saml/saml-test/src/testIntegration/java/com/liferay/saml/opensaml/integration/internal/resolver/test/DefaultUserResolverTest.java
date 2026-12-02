/**
 * SPDX-FileCopyrightText: (c) 2024 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.saml.opensaml.integration.internal.resolver.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.model.UserGroup;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.service.ServiceContextThreadLocal;
import com.liferay.portal.kernel.service.UserGroupLocalService;
import com.liferay.portal.kernel.service.UserLocalService;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.rule.DeleteAfterTestRun;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.UserGroupTestUtil;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.util.ListUtil;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.saml.opensaml.integration.resolver.UserResolver;

import java.io.Serializable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Jorge García Jiménez
 * @author Stian Sigvartsen
 * @author Tamas Biro
 */
@RunWith(Arquillian.class)
public class DefaultUserResolverTest {

	@ClassRule
	@Rule
	public static final LiferayIntegrationTestRule liferayIntegrationTestRule =
		new LiferayIntegrationTestRule();

	@Test
	public void testAddUserAndUpdateUser() throws Exception {
		_user = _userLocalService.createUser(0);

		_user.setCompanyId(TestPropsValues.getCompanyId());

		_assertProcess("JOHN.DOE@example.com", "John", "Doe", "john.doe");

		Assert.assertNotEquals(0, _user.getUserId());

		_assertProcess(
			"JOHN.DOE@example.com", "John-changed", "Doe-changed",
			"john.doe.changed");
		_assertProcess("jane.doena@example.com", "Jane", "Doena", "jane.doena");
		_assertProcess("jane.doena@example.com", null, null, null);
	}

	@Test
	public void testMembershipUserGroups() throws Exception {
		_user = UserTestUtil.addUser();

		_assertProcess();
		_assertProcess(null);

		UserGroup userGroup = UserGroupTestUtil.addUserGroup();

		_userGroups.add(userGroup);

		_assertProcess(userGroup.getName());

		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext();

		serviceContext.setAttribute(
			"SamlIdpEntityId", RandomTestUtil.randomString());

		ServiceContextThreadLocal.pushServiceContext(serviceContext);

		try {
			User user1 = UserTestUtil.addUser();

			_users.add(user1);

			String userGroupName = RandomTestUtil.randomString();

			_process(serviceContext, user1, userGroupName);

			userGroup = _userGroupLocalService.getUserGroup(
				user1.getCompanyId(), userGroupName);

			_userGroups.add(userGroup);

			User user2 = UserTestUtil.addUser();

			_users.add(user2);

			_process(serviceContext, user2, userGroupName);

			Assert.assertTrue(
				_userGroupLocalService.hasUserUserGroup(
					user2.getUserId(), userGroup.getUserGroupId()));

			_process(serviceContext, user1);

			Assert.assertFalse(
				_userGroupLocalService.hasUserUserGroup(
					user1.getUserId(), userGroup.getUserGroupId()));

			_process(serviceContext, user2);

			Assert.assertFalse(
				_userGroupLocalService.hasUserUserGroup(
					user2.getUserId(), userGroup.getUserGroupId()));
		}
		finally {
			ServiceContextThreadLocal.popServiceContext();
		}
	}

	private void _assertProcess(String... userGroupNames) throws Exception {
		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext(
				_user.getCompanyId(), _user.getGroupId(), _user.getUserId());

		if (userGroupNames == null) {
			int expected = _userGroupLocalService.getUserUserGroupsCount(
				_user.getUserId());

			_processUser(Collections.emptyMap(), serviceContext, _user);

			Assert.assertEquals(
				expected,
				_userGroupLocalService.getUserUserGroupsCount(
					_user.getUserId()));
		}
		else {
			_process(serviceContext, _user, userGroupNames);

			Assert.assertEquals(
				userGroupNames.length,
				_userGroupLocalService.getUserUserGroupsCount(
					_user.getUserId()));
		}
	}

	private void _assertProcess(
			String emailAddress, String firstName, String lastName,
			String screenName)
		throws Exception {

		Map<String, List<Serializable>> attributesMap = new HashMap<>();

		_putValue(attributesMap, "emailAddress", emailAddress);
		_putValue(attributesMap, "firstName", firstName);
		_putValue(attributesMap, "lastName", lastName);
		_putValue(attributesMap, "screenName", screenName);

		User user2 = _processUser(
			attributesMap, ServiceContextTestUtil.getServiceContext(), _user);

		user2 = _userLocalService.getUser(user2.getUserId());

		Assert.assertEquals(
			StringUtil.toLowerCase(_user.getEmailAddress()),
			user2.getEmailAddress());
		Assert.assertEquals(_user.getFirstName(), user2.getFirstName());
		Assert.assertEquals(_user.getLastName(), user2.getLastName());
		Assert.assertEquals(_user.getScreenName(), user2.getScreenName());

		_user = user2;
	}

	private void _process(
		ServiceContext serviceContext, User user, String... userGroupNames) {

		_processUser(
			Collections.singletonMap(
				"membership:userGroups", ListUtil.fromArray(userGroupNames)),
			serviceContext, user);
	}

	private User _processUser(
		Map<String, List<Serializable>> attributesMap,
		ServiceContext serviceContext, User user) {

		return ReflectionTestUtil.invoke(
			_userResolver, "_processUser",
			new Class<?>[] {User.class, Map.class, ServiceContext.class}, user,
			attributesMap, serviceContext);
	}

	private void _putValue(
		Map<String, List<Serializable>> attributesMap, String key,
		String value) {

		if (value != null) {
			attributesMap.put(key, Collections.singletonList(value));
		}
	}

	@DeleteAfterTestRun
	private User _user;

	@Inject
	private UserGroupLocalService _userGroupLocalService;

	@DeleteAfterTestRun
	private final List<UserGroup> _userGroups = new ArrayList<>();

	@Inject
	private UserLocalService _userLocalService;

	@Inject
	private UserResolver _userResolver;

	@DeleteAfterTestRun
	private final List<User> _users = new ArrayList<>();

}