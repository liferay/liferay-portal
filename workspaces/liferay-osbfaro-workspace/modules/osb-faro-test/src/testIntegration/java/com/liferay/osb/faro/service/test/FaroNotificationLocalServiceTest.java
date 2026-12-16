/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.osb.faro.service.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.osb.faro.constants.FaroNotificationConstants;
import com.liferay.osb.faro.constants.FaroProjectConstants;
import com.liferay.osb.faro.constants.FaroUserConstants;
import com.liferay.osb.faro.exception.NoSuchFaroNotificationException;
import com.liferay.osb.faro.model.FaroNotification;
import com.liferay.osb.faro.model.FaroProject;
import com.liferay.osb.faro.model.FaroUser;
import com.liferay.osb.faro.service.FaroNotificationLocalService;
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
public class FaroNotificationLocalServiceTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new LiferayIntegrationTestRule();

	@Test
	public void testGetFaroNotification() throws Exception {
		_testGetFaroNotificationWithSiteAdministrator();
		_testGetFaroNotificationWithSiteMember();
	}

	private FaroProject _addFaroProject() throws Exception {
		return _faroProjectLocalService.addFaroProject(
			TestPropsValues.getUserId(), RandomTestUtil.randomString(), null,
			null, null, null, Collections.emptyList(), null, null, null, null,
			null, FaroProjectConstants.STATE_READY, StringPool.BLANK,
			StringPool.UTC, null);
	}

	private FaroUser _addFaroUser(long groupId, String roleName)
		throws Exception {

		Role role = _roleLocalService.getRole(
			TestPropsValues.getCompanyId(), roleName);
		User user = UserTestUtil.addUser();

		return _faroUserLocalService.addFaroUser(
			TestPropsValues.getUserId(), groupId, user.getUserId(),
			role.getRoleId(), user.getEmailAddress(),
			FaroUserConstants.STATUS_APPROVED, false);
	}

	private void _assertGetFaroNotificationFails(
			long faroNotificationId, long groupId, long userId)
		throws Exception {

		try {
			_faroNotificationLocalService.getFaroNotification(
				faroNotificationId, groupId, userId);

			Assert.fail();
		}
		catch (NoSuchFaroNotificationException
					noSuchFaroNotificationException) {

			Assert.assertNotNull(noSuchFaroNotificationException);
		}
	}

	private void _testGetFaroNotificationWithSiteAdministrator()
		throws Exception {

		FaroProject faroProject = _addFaroProject();

		FaroUser siteMemberFaroUser = _addFaroUser(
			faroProject.getGroupId(), RoleConstants.SITE_MEMBER);

		FaroNotification faroNotification =
			_faroNotificationLocalService.addFaroNotification(
				TestPropsValues.getUserId(), faroProject.getGroupId(),
				siteMemberFaroUser.getLiveUserId(),
				FaroNotificationConstants.SCOPE_USER,
				FaroNotificationConstants.TYPE_ALERT,
				FaroNotificationConstants.SUBTYPE_TIME_ZONE_CHANGED);

		FaroNotification workspaceFaroNotification =
			_faroNotificationLocalService.addFaroNotification(
				TestPropsValues.getUserId(), faroProject.getGroupId(),
				faroProject.getGroupId(),
				FaroNotificationConstants.SCOPE_WORKSPACE,
				FaroNotificationConstants.TYPE_MODAL,
				FaroNotificationConstants.SUBTYPE_TIME_ZONE_ADMIN);

		try {
			FaroUser administratorFaroUser = _addFaroUser(
				faroProject.getGroupId(), RoleConstants.SITE_ADMINISTRATOR);

			UserTestUtil.setUser(
				_userLocalService.getUser(
					administratorFaroUser.getLiveUserId()));

			Assert.assertEquals(
				workspaceFaroNotification,
				_faroNotificationLocalService.getFaroNotification(
					workspaceFaroNotification.getFaroNotificationId(),
					faroProject.getGroupId(),
					administratorFaroUser.getLiveUserId()));

			_assertGetFaroNotificationFails(
				faroNotification.getFaroNotificationId(),
				faroProject.getGroupId(),
				administratorFaroUser.getLiveUserId());
		}
		finally {
			UserTestUtil.setUser(TestPropsValues.getUser());
		}
	}

	private void _testGetFaroNotificationWithSiteMember() throws Exception {
		FaroProject faroProject = _addFaroProject();

		FaroUser siteMemberFaroUser = _addFaroUser(
			faroProject.getGroupId(), RoleConstants.SITE_MEMBER);

		FaroNotification faroNotification =
			_faroNotificationLocalService.addFaroNotification(
				TestPropsValues.getUserId(), faroProject.getGroupId(),
				siteMemberFaroUser.getLiveUserId(),
				FaroNotificationConstants.SCOPE_USER,
				FaroNotificationConstants.TYPE_ALERT,
				FaroNotificationConstants.SUBTYPE_TIME_ZONE_CHANGED);

		FaroNotification workspaceFaroNotification =
			_faroNotificationLocalService.addFaroNotification(
				TestPropsValues.getUserId(), faroProject.getGroupId(),
				faroProject.getGroupId(),
				FaroNotificationConstants.SCOPE_WORKSPACE,
				FaroNotificationConstants.TYPE_MODAL,
				FaroNotificationConstants.SUBTYPE_TIME_ZONE_ADMIN);

		try {
			UserTestUtil.setUser(
				_userLocalService.getUser(siteMemberFaroUser.getLiveUserId()));

			Assert.assertEquals(
				faroNotification,
				_faroNotificationLocalService.getFaroNotification(
					faroNotification.getFaroNotificationId(),
					faroProject.getGroupId(),
					siteMemberFaroUser.getLiveUserId()));

			_assertGetFaroNotificationFails(
				faroNotification.getFaroNotificationId(),
				RandomTestUtil.randomLong(),
				siteMemberFaroUser.getLiveUserId());
			_assertGetFaroNotificationFails(
				workspaceFaroNotification.getFaroNotificationId(),
				faroProject.getGroupId(), siteMemberFaroUser.getLiveUserId());
		}
		finally {
			UserTestUtil.setUser(TestPropsValues.getUser());
		}
	}

	@Inject
	private FaroNotificationLocalService _faroNotificationLocalService;

	@Inject
	private FaroProjectLocalService _faroProjectLocalService;

	@Inject
	private FaroUserLocalService _faroUserLocalService;

	@Inject
	private RoleLocalService _roleLocalService;

	@Inject
	private UserLocalService _userLocalService;

}