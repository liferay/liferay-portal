/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.launch.internal.entry.permission.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.journal.model.JournalArticle;
import com.liferay.launch.entry.permission.LaunchEntryPermission;
import com.liferay.object.constants.ObjectActionKeys;
import com.liferay.object.model.ObjectDefinition;
import com.liferay.object.service.ObjectDefinitionLocalService;
import com.liferay.portal.kernel.model.ResourceConstants;
import com.liferay.portal.kernel.model.Role;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.model.role.RoleConstants;
import com.liferay.portal.kernel.security.permission.PermissionCheckerFactoryUtil;
import com.liferay.portal.kernel.service.UserLocalService;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.rule.DeleteAfterTestRun;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.RoleTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.test.rule.FeatureFlag;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Jorge González
 */
@FeatureFlag("LPD-72278")
@RunWith(Arquillian.class)
public class LaunchEntryPermissionTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new LiferayIntegrationTestRule();

	@Test
	public void testHasAddPermission() throws Exception {
		Assert.assertTrue(
			_launchEntryPermission.hasAddPermission(
				PermissionCheckerFactoryUtil.create(TestPropsValues.getUser()),
				JournalArticle.class.getName()));
		Assert.assertFalse(
			_launchEntryPermission.hasAddPermission(
				PermissionCheckerFactoryUtil.create(TestPropsValues.getUser()),
				RandomTestUtil.randomString()));

		_user = UserTestUtil.addUser();

		Assert.assertFalse(
			_launchEntryPermission.hasAddPermission(
				PermissionCheckerFactoryUtil.create(_user),
				JournalArticle.class.getName()));

		ObjectDefinition objectDefinition =
			_objectDefinitionLocalService.
				fetchObjectDefinitionByExternalReferenceCode(
					"L_LAUNCH_ENTRY", TestPropsValues.getCompanyId());

		_role = RoleTestUtil.addRole(
			RandomTestUtil.randomString(), RoleConstants.TYPE_REGULAR,
			objectDefinition.getResourceName(), ResourceConstants.SCOPE_COMPANY,
			String.valueOf(TestPropsValues.getCompanyId()),
			ObjectActionKeys.ADD_OBJECT_ENTRY);

		_userLocalService.addRoleUser(_role.getRoleId(), _user);

		Assert.assertTrue(
			_launchEntryPermission.hasAddPermission(
				PermissionCheckerFactoryUtil.create(_user),
				JournalArticle.class.getName()));
	}

	@FeatureFlag(enable = false, value = "LPD-72278")
	@Test
	public void testHasAddPermissionWithFeatureFlagDisabled() throws Exception {
		Assert.assertFalse(
			_launchEntryPermission.hasAddPermission(
				PermissionCheckerFactoryUtil.create(TestPropsValues.getUser()),
				JournalArticle.class.getName()));
	}

	@Inject
	private LaunchEntryPermission _launchEntryPermission;

	@Inject
	private ObjectDefinitionLocalService _objectDefinitionLocalService;

	@DeleteAfterTestRun
	private Role _role;

	@DeleteAfterTestRun
	private User _user;

	@Inject
	private UserLocalService _userLocalService;

}