/**
 * SPDX-FileCopyrightText: (c) 2024 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.saml.opensaml.integration.processor.factory.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.model.UserGroup;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.service.ServiceContextThreadLocal;
import com.liferay.portal.kernel.service.UserGroupLocalService;
import com.liferay.portal.kernel.service.UserLocalService;
import com.liferay.portal.kernel.test.rule.DeleteAfterTestRun;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.UserGroupTestUtil;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.saml.opensaml.integration.field.expression.handler.registry.UserFieldExpressionHandlerRegistry;
import com.liferay.saml.opensaml.integration.processor.UserProcessor;
import com.liferay.saml.opensaml.integration.processor.factory.UserProcessorFactory;

import java.util.ArrayList;
import java.util.List;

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
public class UserProcessorFactoryTest {

	@ClassRule
	@Rule
	public static final LiferayIntegrationTestRule liferayIntegrationTestRule =
		new LiferayIntegrationTestRule();

	@Test
	public void testAddUserAndUpdateUser() throws Exception {
		_user = _userLocalService.createUser(0);

		_user.setCompanyId(TestPropsValues.getCompanyId());

		_assertProcess("John", "Doe", "JOHN.DOE@example.com", "john.doe");

		Assert.assertNotEquals(0, _user.getUserId());

		_assertProcess("Jane", "Doena", "jane.doena@example.com", "jane.doena");
		_assertProcess(
			"John-changed", "Doe-changed", "JOHN.DOE@example.com",
			"john.doe.changed");
		_assertProcess(null, null, "jane.doena@example.com", null);
	}

	@Test
	public void testMembershipUserGroups() throws Exception {
		_user = UserTestUtil.addUser();

		UserGroup userGroup = UserGroupTestUtil.addUserGroup();

		_userGroups.add(userGroup);

		_assertProcess(userGroup.getName());

		_assertProcess(null);
		_assertProcess();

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

	private void _assertProcess(String... userGroupName) throws Exception {
		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext(
				_user.getCompanyId(), _user.getGroupId(), _user.getUserId());

		UserProcessor userProcessor = _userProcessorFactory.create(
			_user, _userFieldExpressionHandlerRegistry);

		if (userGroupName == null) {
			int expected = _userGroupLocalService.getUserUserGroupsCount(
				_user.getUserId());

			userProcessor.process(serviceContext);

			Assert.assertEquals(
				expected,
				_userGroupLocalService.getUserUserGroupsCount(
					_user.getUserId()));
		}
		else {
			userProcessor.setValueArray(
				String.class, "membership:userGroups", userGroupName);

			userProcessor.process(serviceContext);

			Assert.assertEquals(
				userGroupName.length,
				_userGroupLocalService.getUserUserGroupsCount(
					_user.getUserId()));
		}
	}

	private void _assertProcess(
			String firstName, String lastName, String emailAddress,
			String screenName)
		throws Exception {

		UserProcessor userProcessor = _userProcessorFactory.create(
			_user, _userFieldExpressionHandlerRegistry);

		_setValueArray(userProcessor, "emailAddress", emailAddress);
		_setValueArray(userProcessor, "firstName", firstName);
		_setValueArray(userProcessor, "lastName", lastName);
		_setValueArray(userProcessor, "screenName", screenName);

		User user2 = userProcessor.process(
			ServiceContextTestUtil.getServiceContext());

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
			ServiceContext serviceContext, User user, String... userGroupNames)
		throws Exception {

		UserProcessor userProcessor = _userProcessorFactory.create(
			user, _userFieldExpressionHandlerRegistry);

		userProcessor.setValueArray(
			String.class, "membership:userGroups", userGroupNames);

		userProcessor.process(serviceContext);
	}

	private void _setValueArray(
		UserProcessor userProcessor, String fieldExpression, String value) {

		if (value != null) {
			userProcessor.setValueArray(fieldExpression, new String[] {value});
		}
	}

	@DeleteAfterTestRun
	private User _user;

	@Inject
	private UserFieldExpressionHandlerRegistry
		_userFieldExpressionHandlerRegistry;

	@Inject
	private UserGroupLocalService _userGroupLocalService;

	@DeleteAfterTestRun
	private final List<UserGroup> _userGroups = new ArrayList<>();

	@Inject
	private UserLocalService _userLocalService;

	@Inject
	private UserProcessorFactory _userProcessorFactory;

	@DeleteAfterTestRun
	private final List<User> _users = new ArrayList<>();

}