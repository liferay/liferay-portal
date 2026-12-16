/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.staging.processes.web.internal.portlet.action.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.counter.kernel.service.CounterLocalService;
import com.liferay.portal.background.task.model.BackgroundTask;
import com.liferay.portal.background.task.service.BackgroundTaskLocalService;
import com.liferay.portal.kernel.backgroundtask.constants.BackgroundTaskConstants;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.ResourceConstants;
import com.liferay.portal.kernel.model.Role;
import com.liferay.portal.kernel.model.RoleConstants;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.portlet.bridges.mvc.MVCActionCommand;
import com.liferay.portal.kernel.security.auth.PrincipalException;
import com.liferay.portal.kernel.security.permission.ActionKeys;
import com.liferay.portal.kernel.service.UserLocalService;
import com.liferay.portal.kernel.servlet.SessionErrors;
import com.liferay.portal.kernel.test.context.ContextUserReplace;
import com.liferay.portal.kernel.test.portlet.MockLiferayPortletActionRequest;
import com.liferay.portal.kernel.test.portlet.MockLiferayPortletActionResponse;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.rule.DeleteAfterTestRun;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.RoleTestUtil;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;

import java.util.HashMap;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Brian Wulbern
 */
@RunWith(Arquillian.class)
public class DeleteBackgroundTasksMVCActionCommandTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new LiferayIntegrationTestRule();

	@Test
	public void testProcessAction() throws Exception {
		User user = UserTestUtil.addUser();

		_user = user;

		Group group1 = GroupTestUtil.addGroup();

		_group1 = group1;

		Group group2 = GroupTestUtil.addGroup();

		_group2 = group2;

		BackgroundTask backgroundTask1 = _addBackgroundTask(group1);
		BackgroundTask backgroundTask2 = _addBackgroundTask(group2);

		_assertRefused(user, backgroundTask1);

		Role role = RoleTestUtil.addRole(RoleConstants.TYPE_REGULAR);

		_role = role;

		RoleTestUtil.addResourcePermission(
			role, Group.class.getName(), ResourceConstants.SCOPE_GROUP,
			String.valueOf(group1.getGroupId()), ActionKeys.PUBLISH_STAGING);

		_userLocalService.addRoleUser(role.getRoleId(), user);

		_assertRefused(user, backgroundTask2);

		_process(user, backgroundTask1);

		Assert.assertNull(
			_backgroundTaskLocalService.fetchBackgroundTask(
				backgroundTask1.getBackgroundTaskId()));
	}

	private BackgroundTask _addBackgroundTask(Group group) {
		BackgroundTask backgroundTask =
			_backgroundTaskLocalService.createBackgroundTask(
				_counterLocalService.increment());

		backgroundTask.setGroupId(group.getGroupId());
		backgroundTask.setCompanyId(group.getCompanyId());
		backgroundTask.setName(RandomTestUtil.randomString());
		backgroundTask.setTaskExecutorClassName(RandomTestUtil.randomString());
		backgroundTask.setTaskContextMap(new HashMap<>());
		backgroundTask.setStatus(BackgroundTaskConstants.STATUS_SUCCESSFUL);

		return _backgroundTaskLocalService.updateBackgroundTask(backgroundTask);
	}

	private void _assertRefused(User user, BackgroundTask backgroundTask)
		throws Exception {

		MockLiferayPortletActionRequest mockLiferayPortletActionRequest =
			_process(user, backgroundTask);

		Assert.assertTrue(
			SessionErrors.contains(
				mockLiferayPortletActionRequest,
				PrincipalException.MustHavePermission.class.getName()));

		Assert.assertNotNull(
			_backgroundTaskLocalService.fetchBackgroundTask(
				backgroundTask.getBackgroundTaskId()));
	}

	private MockLiferayPortletActionRequest _process(
			User user, BackgroundTask backgroundTask)
		throws Exception {

		MockLiferayPortletActionRequest mockLiferayPortletActionRequest =
			new MockLiferayPortletActionRequest();

		mockLiferayPortletActionRequest.setParameter(
			"deleteBackgroundTaskIds",
			String.valueOf(backgroundTask.getBackgroundTaskId()));

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				user)) {

			_mvcActionCommand.processAction(
				mockLiferayPortletActionRequest,
				new MockLiferayPortletActionResponse());
		}

		return mockLiferayPortletActionRequest;
	}

	@Inject
	private BackgroundTaskLocalService _backgroundTaskLocalService;

	@Inject
	private CounterLocalService _counterLocalService;

	@DeleteAfterTestRun
	private Group _group1;

	@DeleteAfterTestRun
	private Group _group2;

	@Inject(
		filter = "mvc.command.name=/staging_processes/delete_background_tasks"
	)
	private MVCActionCommand _mvcActionCommand;

	@DeleteAfterTestRun
	private Role _role;

	@DeleteAfterTestRun
	private User _user;

	@Inject
	private UserLocalService _userLocalService;

}