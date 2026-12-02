/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.osb.faro.service.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.osb.faro.constants.FaroProjectConstants;
import com.liferay.osb.faro.constants.FaroUserConstants;
import com.liferay.osb.faro.model.FaroProject;
import com.liferay.osb.faro.service.FaroProjectLocalService;
import com.liferay.osb.faro.service.FaroUserLocalService;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.model.Role;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.model.role.RoleConstants;
import com.liferay.portal.kernel.service.RoleLocalService;
import com.liferay.portal.kernel.service.UserLocalService;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;

import java.util.Collections;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Eudaldo Alonso
 */
@RunWith(Arquillian.class)
public class FaroUserLocalServiceTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new LiferayIntegrationTestRule();

	@Test
	public void testAddFaroUser() throws Exception {
		FaroProject faroProject = _faroProjectLocalService.addFaroProject(
			TestPropsValues.getUserId(), RandomTestUtil.randomString(), null,
			null, null, null, Collections.emptyList(), null, null, null, null,
			null, FaroProjectConstants.STATE_READY, StringPool.BLANK,
			StringPool.UTC, null);

		Role role = _roleLocalService.getRole(
			TestPropsValues.getCompanyId(), RoleConstants.SITE_MEMBER);
		User user = UserTestUtil.addUser();

		_faroUserLocalService.addFaroUser(
			TestPropsValues.getUserId(), faroProject.getGroupId(),
			user.getUserId(), role.getRoleId(), user.getEmailAddress(),
			FaroUserConstants.STATUS_APPROVED, false);

		Assert.assertTrue(
			_userLocalService.hasGroupUser(
				faroProject.getGroupId(), user.getUserId()));

		user = UserTestUtil.addUser();

		_faroUserLocalService.addFaroUser(
			TestPropsValues.getUserId(), faroProject.getGroupId(),
			user.getUserId(), role.getRoleId(), user.getEmailAddress(),
			FaroUserConstants.STATUS_PENDING, false);

		Assert.assertFalse(
			_userLocalService.hasGroupUser(
				faroProject.getGroupId(), user.getUserId()));
	}

	@Inject
	private FaroProjectLocalService _faroProjectLocalService;

	@Inject
	private FaroUserLocalService _faroUserLocalService;

	@Inject
	private RoleLocalService _roleLocalService;

	@Inject
	private UserLocalService _userLocalService;

}