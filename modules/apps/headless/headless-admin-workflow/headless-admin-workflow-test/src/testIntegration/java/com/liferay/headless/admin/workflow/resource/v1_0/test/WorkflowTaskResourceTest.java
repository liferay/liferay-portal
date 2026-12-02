/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.headless.admin.workflow.resource.v1_0.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.headless.admin.workflow.client.dto.v1_0.Assignee;
import com.liferay.headless.admin.workflow.client.dto.v1_0.ChangeTransition;
import com.liferay.headless.admin.workflow.client.dto.v1_0.ObjectReviewed;
import com.liferay.headless.admin.workflow.client.dto.v1_0.SLAResult;
import com.liferay.headless.admin.workflow.client.dto.v1_0.WorkflowDefinition;
import com.liferay.headless.admin.workflow.client.dto.v1_0.WorkflowInstance;
import com.liferay.headless.admin.workflow.client.dto.v1_0.WorkflowTask;
import com.liferay.headless.admin.workflow.client.dto.v1_0.WorkflowTaskAssignToMe;
import com.liferay.headless.admin.workflow.client.dto.v1_0.WorkflowTaskAssignToRole;
import com.liferay.headless.admin.workflow.client.dto.v1_0.WorkflowTaskAssignToUser;
import com.liferay.headless.admin.workflow.client.dto.v1_0.WorkflowTasksBulkSelection;
import com.liferay.headless.admin.workflow.client.pagination.Page;
import com.liferay.headless.admin.workflow.client.pagination.Pagination;
import com.liferay.headless.admin.workflow.client.resource.v1_0.WorkflowTaskResource;
import com.liferay.headless.admin.workflow.resource.v1_0.test.util.AssigneeTestUtil;
import com.liferay.headless.admin.workflow.resource.v1_0.test.util.ObjectReviewedTestUtil;
import com.liferay.headless.admin.workflow.resource.v1_0.test.util.WorkflowDefinitionTestUtil;
import com.liferay.headless.admin.workflow.resource.v1_0.test.util.WorkflowInstanceTestUtil;
import com.liferay.headless.admin.workflow.resource.v1_0.test.util.WorkflowTaskTestUtil;
import com.liferay.petra.function.UnsafeFunction;
import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.model.ResourceConstants;
import com.liferay.portal.kernel.model.Role;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.model.role.RoleConstants;
import com.liferay.portal.kernel.security.permission.PermissionCheckerFactoryUtil;
import com.liferay.portal.kernel.security.permission.PermissionThreadLocal;
import com.liferay.portal.kernel.service.RoleLocalService;
import com.liferay.portal.kernel.service.UserLocalService;
import com.liferay.portal.kernel.service.UserLocalServiceUtil;
import com.liferay.portal.kernel.test.rule.DataGuard;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.RoleTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.util.GetterUtil;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.MapUtil;
import com.liferay.portal.kernel.util.PortalUtil;
import com.liferay.portal.kernel.util.PropsValues;
import com.liferay.portal.kernel.util.Time;
import com.liferay.portal.kernel.workflow.WorkflowConstants;
import com.liferay.portal.kernel.workflow.WorkflowTaskManager;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.workflow.constants.WorkflowActionKeys;
import com.liferay.portal.workflow.metrics.sla.task.WorkflowMetricsSLATaskResult;
import com.liferay.portal.workflow.metrics.sla.task.WorkflowMetricsSLATaskResultProvider;

import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Stack;

import org.junit.Assert;
import org.junit.Before;
import org.junit.BeforeClass;
import org.junit.Test;
import org.junit.runner.RunWith;

import org.osgi.framework.Bundle;
import org.osgi.framework.BundleContext;
import org.osgi.framework.FrameworkUtil;
import org.osgi.framework.ServiceRegistration;

/**
 * @author Javier Gamarra
 */
@DataGuard(scope = DataGuard.Scope.METHOD)
@RunWith(Arquillian.class)
public class WorkflowTaskResourceTest extends BaseWorkflowTaskResourceTestCase {

	@BeforeClass
	public static void setUpClass() throws Exception {
		BaseWorkflowTaskResourceTestCase.setUpClass();

		_workflowDefinition = WorkflowDefinitionTestUtil.addWorkflowDefinition(
			"fork-and-join-workflow-definition.xml");

		PermissionThreadLocal.setPermissionChecker(
			PermissionCheckerFactoryUtil.create(
				UserLocalServiceUtil.getUser(TestPropsValues.getUserId())));
	}

	@Before
	@Override
	public void setUp() throws Exception {
		super.setUp();

		String password = RandomTestUtil.randomString();

		_user = UserTestUtil.addUser(testCompany, password);

		_userWorkflowTaskResource = WorkflowTaskResource.builder(
		).authentication(
			_user.getEmailAddress(), password
		).endpoint(
			testCompany.getVirtualHostname(),
			PortalUtil.getPortalServerPort(false), "http"
		).locale(
			LocaleUtil.getDefault()
		).build();

		ObjectReviewed objectReviewed =
			ObjectReviewedTestUtil.addObjectReviewed();

		_workflowInstance = WorkflowInstanceTestUtil.addWorkflowInstance(
			testGroup.getGroupId(), objectReviewed, _workflowDefinition);

		_workflowTasks.addAll(
			WorkflowTaskTestUtil.getWorkflowTasks(_workflowInstance.getId()));
	}

	@Override
	@Test
	public void testGetWorkflowInstanceWorkflowTasksAssignedToUserPage()
		throws Exception {

		Page<WorkflowTask> page =
			workflowTaskResource.
				getWorkflowInstanceWorkflowTasksAssignedToUserPage(
					_workflowInstance.getId(), TestPropsValues.getUserId(),
					null, Pagination.of(1, 2));

		Assert.assertEquals(0, page.getTotalCount());

		WorkflowTask workflowTask1 =
			testGetWorkflowInstanceWorkflowTasksAssignedToUserPage_addWorkflowTask(
				_workflowInstance.getId(), randomWorkflowTask());

		WorkflowTask workflowTask2 =
			testGetWorkflowInstanceWorkflowTasksAssignedToUserPage_addWorkflowTask(
				_workflowInstance.getId(), randomWorkflowTask());

		page =
			workflowTaskResource.
				getWorkflowInstanceWorkflowTasksAssignedToUserPage(
					_workflowInstance.getId(), TestPropsValues.getUserId(),
					null, Pagination.of(1, 2));

		Assert.assertEquals(2, page.getTotalCount());

		assertEqualsIgnoringOrder(
			Arrays.asList(workflowTask1, workflowTask2),
			(List<WorkflowTask>)page.getItems());
		assertValid(page);

		Role portalContentReviewerRole = _roleLocalService.getRole(
			testGroup.getCompanyId(), RoleConstants.PORTAL_CONTENT_REVIEWER);

		_userLocalService.addRoleUser(
			portalContentReviewerRole.getRoleId(), _user);

		assertHttpResponseStatusCode(
			404,
			_userWorkflowTaskResource.
				getWorkflowInstanceWorkflowTasksAssignedToUserPageHttpResponse(
					_workflowInstance.getId(), TestPropsValues.getUserId(),
					null, Pagination.of(1, 2)));

		_addListOthersWorkflowTasksPermission(_user);

		page =
			_userWorkflowTaskResource.
				getWorkflowInstanceWorkflowTasksAssignedToUserPage(
					_workflowInstance.getId(), TestPropsValues.getUserId(),
					null, Pagination.of(1, 2));

		Assert.assertEquals(0, page.getTotalCount());
	}

	@Override
	@Test
	public void testGetWorkflowInstanceWorkflowTasksAssignedToUserPageWithPagination()
		throws Exception {

		_testGetWorkflowInstanceWorkflowTasksPageWithPagination(
			pagination ->
				workflowTaskResource.
					getWorkflowInstanceWorkflowTasksAssignedToUserPage(
						_workflowInstance.getId(), null, null, pagination));
	}

	@Override
	@Test
	public void testGetWorkflowInstanceWorkflowTasksPage() throws Exception {
		Page<WorkflowTask> page =
			workflowTaskResource.getWorkflowInstanceWorkflowTasksPage(
				_workflowInstance.getId(), null, Pagination.of(1, 3));

		Assert.assertEquals(3, page.getTotalCount());

		List<WorkflowTask> workflowTasks = (List<WorkflowTask>)page.getItems();

		WorkflowTask workflowTask1 = workflowTasks.get(0);

		_assertActions(false, workflowTask1);

		WorkflowTask workflowTask2 = workflowTasks.get(1);

		_assertActions(false, workflowTask2);

		WorkflowTask workflowTask3 = workflowTasks.get(2);

		_assertActions(false, workflowTask3);

		assertEqualsIgnoringOrder(
			Arrays.asList(
				new WorkflowTask() {
					{
						completed = false;
						label = "Task 1";
						name = "task1";
						workflowDefinitionName = _workflowDefinition.getName();
						workflowDefinitionTitle =
							_workflowDefinition.getTitle();
					}
				},
				new WorkflowTask() {
					{
						completed = false;
						label = "task2";
						name = "task2";
						workflowDefinitionName = _workflowDefinition.getName();
						workflowDefinitionTitle =
							_workflowDefinition.getTitle();
					}
				},
				new WorkflowTask() {
					{
						completed = false;
						label = "task3";
						name = "task3";
						workflowDefinitionName = _workflowDefinition.getName();
						workflowDefinitionTitle =
							_workflowDefinition.getTitle();
					}
				}),
			(List<WorkflowTask>)page.getItems());
		assertValid(page);

		workflowTask1 = workflowTaskResource.postWorkflowTaskAssignToMe(
			workflowTask1.getId(), new WorkflowTaskAssignToMe());

		_assertActions(true, workflowTask1);

		workflowTask2 = workflowTaskResource.postWorkflowTaskAssignToMe(
			workflowTask2.getId(), new WorkflowTaskAssignToMe());

		_assertActions(true, workflowTask2);

		_assertActions(false, workflowTask3);

		assertHttpResponseStatusCode(
			404,
			workflowTaskResource.
				getWorkflowInstanceWorkflowTasksPageHttpResponse(
					RandomTestUtil.randomLong(), null, Pagination.of(1, 2)));
		assertHttpResponseStatusCode(
			404,
			_userWorkflowTaskResource.
				getWorkflowInstanceWorkflowTasksPageHttpResponse(
					_workflowInstance.getId(), null, Pagination.of(10, 2)));

		for (WorkflowTask workflowTask :
				Arrays.asList(workflowTask1, workflowTask2)) {

			workflowTaskResource.postWorkflowTaskAssignToUser(
				workflowTask.getId(),
				new WorkflowTaskAssignToUser() {
					{
						assigneeId = _user.getUserId();
						workflowTaskId = workflowTask.getId();
					}
				});
		}

		page = _userWorkflowTaskResource.getWorkflowInstanceWorkflowTasksPage(
			_workflowInstance.getId(), null, Pagination.of(1, 3));

		Assert.assertEquals(2, page.getTotalCount());

		assertEqualsIgnoringOrder(
			Arrays.asList(workflowTask1, workflowTask2),
			(List<WorkflowTask>)page.getItems());
		assertValid(page);
	}

	@Override
	@Test
	public void testGetWorkflowInstanceWorkflowTasksPageWithPagination()
		throws Exception {

		_testGetWorkflowInstanceWorkflowTasksPageWithPagination(
			pagination ->
				workflowTaskResource.getWorkflowInstanceWorkflowTasksPage(
					_workflowInstance.getId(), null, pagination));
	}

	@Override
	@Test
	public void testGetWorkflowTask() throws Exception {
		super.testGetWorkflowTask();

		_testGetWorkflowTaskWithSLAResults();
	}

	@Override
	@Test
	public void testGetWorkflowTaskHasAssignableUsers() throws Exception {
		WorkflowTask workflowTask = _workflowTasks.pop();

		Assert.assertTrue(
			workflowTaskResource.getWorkflowTaskHasAssignableUsers(
				workflowTask.getId()));

		_workflowTaskManager.assignWorkflowTaskToUser(
			TestPropsValues.getCompanyId(), TestPropsValues.getUserId(),
			workflowTask.getId(), TestPropsValues.getUserId(), StringPool.BLANK,
			null, null);

		Assert.assertFalse(
			workflowTaskResource.getWorkflowTaskHasAssignableUsers(
				workflowTask.getId()));

		AssigneeTestUtil.addAssignee(testGroup);

		Assert.assertTrue(
			workflowTaskResource.getWorkflowTaskHasAssignableUsers(
				workflowTask.getId()));
	}

	@Override
	@Test
	public void testGetWorkflowTasksAssignedToMyRolesPage() throws Exception {
		Page<WorkflowTask> page =
			workflowTaskResource.getWorkflowTasksAssignedToMyRolesPage(
				Pagination.of(1, 3));

		Assert.assertEquals(3, page.getTotalCount());

		WorkflowTask workflowTask1 = _workflowTasks.pop();
		WorkflowTask workflowTask2 = _workflowTasks.pop();
		WorkflowTask workflowTask3 = _workflowTasks.pop();

		assertEqualsIgnoringOrder(
			Arrays.asList(workflowTask1, workflowTask2, workflowTask3),
			(List<WorkflowTask>)page.getItems());

		assertValid(page);

		workflowTaskResource.postWorkflowTaskAssignToMe(
			workflowTask1.getId(), new WorkflowTaskAssignToMe());
		workflowTaskResource.postWorkflowTaskAssignToMe(
			workflowTask2.getId(), new WorkflowTaskAssignToMe());
		workflowTaskResource.postWorkflowTaskAssignToMe(
			workflowTask3.getId(), new WorkflowTaskAssignToMe());

		page = workflowTaskResource.getWorkflowTasksAssignedToMyRolesPage(
			Pagination.of(1, 1));

		Assert.assertEquals(0, page.getTotalCount());
	}

	@Override
	@Test
	public void testGetWorkflowTasksAssignedToMyRolesPageWithPagination()
		throws Exception {

		Page<WorkflowTask> page1 =
			workflowTaskResource.getWorkflowTasksAssignedToMyRolesPage(
				Pagination.of(1, 2));

		List<WorkflowTask> workflowTasks1 =
			(List<WorkflowTask>)page1.getItems();

		Assert.assertEquals(
			workflowTasks1.toString(), 2, workflowTasks1.size());

		Page<WorkflowTask> page2 =
			workflowTaskResource.getWorkflowTasksAssignedToMyRolesPage(
				Pagination.of(2, 2));

		List<WorkflowTask> workflowTasks2 =
			(List<WorkflowTask>)page2.getItems();

		Assert.assertEquals(
			workflowTasks2.toString(), 1, workflowTasks2.size());

		Page<WorkflowTask> page3 =
			workflowTaskResource.getWorkflowTasksAssignedToMyRolesPage(
				Pagination.of(1, 3));

		assertEqualsIgnoringOrder(
			Arrays.asList(
				_workflowTasks.pop(), _workflowTasks.pop(),
				_workflowTasks.pop()),
			(List<WorkflowTask>)page3.getItems());
	}

	@Override
	@Test
	public void testGetWorkflowTasksAssignedToRolePage() throws Exception {
		Role guestRole = _roleLocalService.getRole(
			testGroup.getCompanyId(), RoleConstants.GUEST);

		Page<WorkflowTask> page =
			workflowTaskResource.getWorkflowTasksAssignedToRolePage(
				guestRole.getRoleId(), Pagination.of(1, 2));

		Assert.assertEquals(0, page.getTotalCount());

		WorkflowTask workflowTask1 =
			testGetWorkflowTasksAssignedToRolePage_addWorkflowTask(
				randomWorkflowTask());

		_workflowTaskManager.assignWorkflowTaskToRole(
			TestPropsValues.getCompanyId(), TestPropsValues.getUserId(),
			workflowTask1.getId(), guestRole.getRoleId(), StringPool.BLANK,
			null, null);

		page = workflowTaskResource.getWorkflowTasksAssignedToRolePage(
			guestRole.getRoleId(), Pagination.of(1, 2));

		Assert.assertEquals(1, page.getTotalCount());

		assertEqualsIgnoringOrder(
			Collections.singletonList(workflowTask1),
			(List<WorkflowTask>)page.getItems());
		assertValid(page);

		assertHttpResponseStatusCode(
			404,
			_userWorkflowTaskResource.
				getWorkflowTasksAssignedToRolePageHttpResponse(
					guestRole.getRoleId(), Pagination.of(10, 2)));

		_addListOthersWorkflowTasksPermission(_user);

		page = _userWorkflowTaskResource.getWorkflowTasksAssignedToRolePage(
			guestRole.getRoleId(), Pagination.of(10, 2));

		Assert.assertEquals(1, page.getTotalCount());

		page = _userWorkflowTaskResource.getWorkflowTasksAssignedToRolePage(
			guestRole.getRoleId(), Pagination.of(1, 2));

		assertEqualsIgnoringOrder(
			Collections.singletonList(workflowTask1),
			(List<WorkflowTask>)page.getItems());
	}

	@Override
	@Test
	public void testGetWorkflowTasksAssignedToRolePageWithPagination()
		throws Exception {

		Role siteContentReviewerRole = _roleLocalService.getRole(
			testGroup.getCompanyId(), RoleConstants.SITE_CONTENT_REVIEWER);

		Page<WorkflowTask> page1 =
			workflowTaskResource.getWorkflowTasksAssignedToRolePage(
				siteContentReviewerRole.getRoleId(), Pagination.of(1, 2));

		List<WorkflowTask> workflowTasks1 =
			(List<WorkflowTask>)page1.getItems();

		Assert.assertEquals(
			workflowTasks1.toString(), 2, workflowTasks1.size());

		Page<WorkflowTask> page2 =
			workflowTaskResource.getWorkflowTasksAssignedToRolePage(
				siteContentReviewerRole.getRoleId(), Pagination.of(2, 2));

		Assert.assertEquals(3, page2.getTotalCount());

		List<WorkflowTask> workflowTasks2 =
			(List<WorkflowTask>)page2.getItems();

		Assert.assertEquals(
			workflowTasks2.toString(), 1, workflowTasks2.size());

		Page<WorkflowTask> page3 =
			workflowTaskResource.getWorkflowTasksAssignedToRolePage(
				siteContentReviewerRole.getRoleId(), Pagination.of(1, 3));

		assertEqualsIgnoringOrder(
			Arrays.asList(
				_workflowTasks.pop(), _workflowTasks.pop(),
				_workflowTasks.pop()),
			(List<WorkflowTask>)page3.getItems());
	}

	@Override
	@Test
	public void testGetWorkflowTasksAssignedToUserPage() throws Exception {
		Page<WorkflowTask> page =
			workflowTaskResource.getWorkflowTasksAssignedToUserPage(
				TestPropsValues.getUserId(), Pagination.of(1, 2));

		Assert.assertEquals(0, page.getTotalCount());

		WorkflowTask workflowTask1 =
			testGetWorkflowTasksAssignedToUserPage_addWorkflowTask(
				randomWorkflowTask());

		WorkflowTask workflowTask2 =
			testGetWorkflowTasksAssignedToUserPage_addWorkflowTask(
				randomWorkflowTask());

		page = workflowTaskResource.getWorkflowTasksAssignedToUserPage(
			TestPropsValues.getUserId(), Pagination.of(1, 2));

		Assert.assertEquals(2, page.getTotalCount());

		assertEqualsIgnoringOrder(
			Arrays.asList(workflowTask1, workflowTask2),
			(List<WorkflowTask>)page.getItems());
		assertValid(page);

		assertHttpResponseStatusCode(
			404,
			_userWorkflowTaskResource.
				getWorkflowTasksAssignedToUserPageHttpResponse(
					TestPropsValues.getUserId(), Pagination.of(10, 2)));

		page = _userWorkflowTaskResource.getWorkflowTasksAssignedToUserPage(
			_user.getUserId(), Pagination.of(1, 2));

		Assert.assertEquals(0, page.getTotalCount());

		_addListOthersWorkflowTasksPermission(_user);

		page = _userWorkflowTaskResource.getWorkflowTasksAssignedToUserPage(
			TestPropsValues.getUserId(), Pagination.of(10, 2));

		Assert.assertEquals(2, page.getTotalCount());

		assertHttpResponseStatusCode(
			404,
			_userWorkflowTaskResource.
				getWorkflowTasksAssignedToUserPageHttpResponse(
					TestPropsValues.getUserId(), Pagination.of(1, 2)));
	}

	@Override
	@Test
	public void testGetWorkflowTasksAssignedToUserPageWithPagination()
		throws Exception {

		WorkflowTask workflowTask1 =
			testGetWorkflowTasksAssignedToUserPage_addWorkflowTask(
				randomWorkflowTask());

		WorkflowTask workflowTask2 =
			testGetWorkflowTasksAssignedToUserPage_addWorkflowTask(
				randomWorkflowTask());

		WorkflowTask workflowTask3 =
			testGetWorkflowTasksAssignedToUserPage_addWorkflowTask(
				randomWorkflowTask());

		Page<WorkflowTask> page1 =
			workflowTaskResource.getWorkflowTasksAssignedToUserPage(
				TestPropsValues.getUserId(), Pagination.of(1, 2));

		List<WorkflowTask> workflowTasks1 =
			(List<WorkflowTask>)page1.getItems();

		Assert.assertEquals(
			workflowTasks1.toString(), 2, workflowTasks1.size());

		Page<WorkflowTask> page2 =
			workflowTaskResource.getWorkflowTasksAssignedToUserPage(
				TestPropsValues.getUserId(), Pagination.of(2, 2));

		Assert.assertEquals(3, page2.getTotalCount());

		List<WorkflowTask> workflowTasks2 =
			(List<WorkflowTask>)page2.getItems();

		Assert.assertEquals(
			workflowTasks2.toString(), 1, workflowTasks2.size());

		Page<WorkflowTask> page3 =
			workflowTaskResource.getWorkflowTasksAssignedToUserPage(
				TestPropsValues.getUserId(), Pagination.of(1, 3));

		assertEqualsIgnoringOrder(
			Arrays.asList(workflowTask1, workflowTask2, workflowTask3),
			(List<WorkflowTask>)page3.getItems());
	}

	@Override
	@Test
	public void testGetWorkflowTasksAssignedToUserRolesPage() throws Exception {
		Assignee assignee = AssigneeTestUtil.addAssignee(
			testGroup, RoleConstants.GUEST);

		Page<WorkflowTask> page =
			workflowTaskResource.getWorkflowTasksAssignedToUserRolesPage(
				assignee.getId(), Pagination.of(1, 1));

		Assert.assertEquals(0, page.getTotalCount());

		UserTestUtil.addUserGroupRole(
			assignee.getId(), testGroup.getGroupId(),
			RoleConstants.SITE_CONTENT_REVIEWER);

		page = workflowTaskResource.getWorkflowTasksAssignedToUserRolesPage(
			assignee.getId(), Pagination.of(1, 3));

		Assert.assertEquals(3, page.getTotalCount());

		assertValid(page);

		assertHttpResponseStatusCode(
			404,
			_userWorkflowTaskResource.
				getWorkflowTasksAssignedToUserRolesPageHttpResponse(
					assignee.getId(), Pagination.of(10, 2)));

		_addListOthersWorkflowTasksPermission(_user);

		page =
			_userWorkflowTaskResource.getWorkflowTasksAssignedToUserRolesPage(
				assignee.getId(), Pagination.of(10, 2));

		Assert.assertEquals(0, page.getTotalCount());
	}

	@Override
	@Test
	public void testGetWorkflowTasksAssignedToUserRolesPageWithPagination()
		throws Exception {

		Assignee assignee = AssigneeTestUtil.addAssignee(testGroup);

		Page<WorkflowTask> page1 =
			workflowTaskResource.getWorkflowTasksAssignedToUserRolesPage(
				assignee.getId(), Pagination.of(1, 2));

		List<WorkflowTask> workflowTasks1 =
			(List<WorkflowTask>)page1.getItems();

		Assert.assertEquals(
			workflowTasks1.toString(), 2, workflowTasks1.size());

		Page<WorkflowTask> page2 =
			workflowTaskResource.getWorkflowTasksAssignedToUserRolesPage(
				assignee.getId(), Pagination.of(2, 2));

		Assert.assertEquals(3, page2.getTotalCount());

		List<WorkflowTask> workflowTasks2 =
			(List<WorkflowTask>)page2.getItems();

		Assert.assertEquals(
			workflowTasks2.toString(), 1, workflowTasks2.size());

		Page<WorkflowTask> page3 =
			workflowTaskResource.getWorkflowTasksAssignedToUserRolesPage(
				assignee.getId(), Pagination.of(1, 3));

		assertEqualsIgnoringOrder(
			Arrays.asList(
				_workflowTasks.pop(), _workflowTasks.pop(),
				_workflowTasks.pop()),
			(List<WorkflowTask>)page3.getItems());
	}

	@Override
	@Test
	public void testGetWorkflowTasksSubmittingUserPage() throws Exception {
		Assignee assignee = AssigneeTestUtil.addAssignee(
			testGroup, RoleConstants.GUEST);

		Page<WorkflowTask> page =
			workflowTaskResource.getWorkflowTasksSubmittingUserPage(
				assignee.getId(), Pagination.of(1, 3));

		Assert.assertEquals(0, page.getTotalCount());

		page = workflowTaskResource.getWorkflowTasksSubmittingUserPage(
			TestPropsValues.getUserId(), Pagination.of(1, 3));

		Assert.assertEquals(3, page.getTotalCount());

		assertEqualsIgnoringOrder(
			Arrays.asList(
				_workflowTasks.pop(), _workflowTasks.pop(),
				_workflowTasks.pop()),
			(List<WorkflowTask>)page.getItems());
		assertValid(page);

		assertHttpResponseStatusCode(
			404,
			_userWorkflowTaskResource.
				getWorkflowTasksSubmittingUserPageHttpResponse(
					TestPropsValues.getUserId(), Pagination.of(10, 2)));

		page = _userWorkflowTaskResource.getWorkflowTasksSubmittingUserPage(
			_user.getUserId(), Pagination.of(1, 3));

		Assert.assertEquals(0, page.getTotalCount());

		_addListOthersWorkflowTasksPermission(_user);

		page = _userWorkflowTaskResource.getWorkflowTasksSubmittingUserPage(
			TestPropsValues.getUserId(), Pagination.of(10, 2));

		Assert.assertEquals(3, page.getTotalCount());

		assertHttpResponseStatusCode(
			404,
			_userWorkflowTaskResource.
				getWorkflowTasksSubmittingUserPageHttpResponse(
					TestPropsValues.getUserId(), Pagination.of(1, 2)));
	}

	@Override
	@Test
	public void testGetWorkflowTasksSubmittingUserPageWithPagination()
		throws Exception {

		Page<WorkflowTask> page1 =
			workflowTaskResource.getWorkflowTasksSubmittingUserPage(
				TestPropsValues.getUserId(), Pagination.of(1, 2));

		List<WorkflowTask> workflowTasks1 =
			(List<WorkflowTask>)page1.getItems();

		Assert.assertEquals(
			workflowTasks1.toString(), 2, workflowTasks1.size());

		Page<WorkflowTask> page2 =
			workflowTaskResource.getWorkflowTasksSubmittingUserPage(
				TestPropsValues.getUserId(), Pagination.of(2, 2));

		Assert.assertEquals(3, page2.getTotalCount());

		List<WorkflowTask> workflowTasks2 =
			(List<WorkflowTask>)page2.getItems();

		Assert.assertEquals(
			workflowTasks2.toString(), 1, workflowTasks2.size());

		Page<WorkflowTask> page3 =
			workflowTaskResource.getWorkflowTasksSubmittingUserPage(
				TestPropsValues.getUserId(), Pagination.of(1, 3));

		assertEqualsIgnoringOrder(
			Arrays.asList(
				_workflowTasks.pop(), _workflowTasks.pop(),
				_workflowTasks.pop()),
			(List<WorkflowTask>)page3.getItems());
	}

	@Override
	@Test
	public void testPatchWorkflowTaskAssignToUser() throws Exception {
		WorkflowTask workflowTask = _workflowTasks.pop();

		assertHttpResponseStatusCode(
			204,
			workflowTaskResource.patchWorkflowTaskAssignToUserHttpResponse(
				new WorkflowTaskAssignToUser[] {
					new WorkflowTaskAssignToUser() {
						{
							assigneeId = TestPropsValues.getUserId();
							workflowTaskId = workflowTask.getId();
						}
					}
				}));

		assertHttpResponseStatusCode(
			404,
			workflowTaskResource.patchWorkflowTaskAssignToUserHttpResponse(
				new WorkflowTaskAssignToUser[] {
					new WorkflowTaskAssignToUser() {
						{
							assigneeId = TestPropsValues.getUserId();
							workflowTaskId = 0L;
						}
					}
				}));
	}

	@Override
	@Test
	public void testPatchWorkflowTaskChangeTransition() throws Exception {
		WorkflowTask workflowTask1 = _workflowTasks.pop();

		assertHttpResponseStatusCode(
			404,
			workflowTaskResource.patchWorkflowTaskChangeTransitionHttpResponse(
				new ChangeTransition[] {
					new ChangeTransition() {
						{
							transitionName = "join";
							workflowTaskId = workflowTask1.getId();
						}
					}
				}));

		workflowTaskResource.postWorkflowTaskAssignToMe(
			workflowTask1.getId(), new WorkflowTaskAssignToMe());

		assertHttpResponseStatusCode(
			204,
			workflowTaskResource.patchWorkflowTaskChangeTransitionHttpResponse(
				new ChangeTransition[] {
					new ChangeTransition() {
						{
							transitionName = "join";
							workflowTaskId = workflowTask1.getId();
						}
					}
				}));

		assertHttpResponseStatusCode(
			404,
			workflowTaskResource.patchWorkflowTaskChangeTransitionHttpResponse(
				new ChangeTransition[] {
					new ChangeTransition() {
						{
							transitionName = "join";
							workflowTaskId = 0L;
						}
					}
				}));

		WorkflowTask workflowTask2 = _workflowTasks.pop();

		workflowTaskResource.postWorkflowTaskAssignToMe(
			workflowTask2.getId(), new WorkflowTaskAssignToMe());

		assertHttpResponseStatusCode(
			404,
			workflowTaskResource.patchWorkflowTaskChangeTransitionHttpResponse(
				new ChangeTransition[] {
					new ChangeTransition() {
						{
							transitionName = "non-existent-transition";
							workflowTaskId = workflowTask2.getId();
						}
					}
				}));
	}

	@Override
	@Test
	public void testPatchWorkflowTaskUpdateDueDate() throws Exception {
		WorkflowTask workflowTask1 = _workflowTasks.pop();

		WorkflowTask workflowTask2 = _workflowTasks.pop();

		assertHttpResponseStatusCode(
			204,
			workflowTaskResource.patchWorkflowTaskUpdateDueDateHttpResponse(
				new WorkflowTaskAssignToMe[] {
					new WorkflowTaskAssignToMe() {
						{
							dueDate = new Date(
								System.currentTimeMillis() + (1 * Time.DAY));
							workflowTaskId = workflowTask1.getId();
						}
					},
					new WorkflowTaskAssignToMe() {
						{
							dueDate = new Date(
								System.currentTimeMillis() + (2 * Time.DAY));
							workflowTaskId = workflowTask2.getId();
						}
					}
				}));

		assertHttpResponseStatusCode(
			404,
			workflowTaskResource.patchWorkflowTaskUpdateDueDateHttpResponse(
				new WorkflowTaskAssignToMe[] {
					new WorkflowTaskAssignToMe() {
						{
							dueDate = RandomTestUtil.nextDate();
							workflowTaskId = 0L;
						}
					},
					new WorkflowTaskAssignToMe() {
						{
							dueDate = RandomTestUtil.nextDate();
							workflowTaskId = workflowTask2.getId();
						}
					}
				}));
	}

	@Override
	@Test
	public void testPostWorkflowTaskAssignToMe() throws Exception {
		WorkflowTask workflowTask = _workflowTasks.pop();

		Page<WorkflowTask> page1 =
			workflowTaskResource.getWorkflowTasksAssignedToMePage(
				Pagination.of(1, 1));

		Assert.assertEquals(0, page1.getTotalCount());

		WorkflowTask postWorkflowTask =
			workflowTaskResource.postWorkflowTaskAssignToMe(
				workflowTask.getId(), new WorkflowTaskAssignToMe());

		Page<WorkflowTask> page2 =
			workflowTaskResource.getWorkflowTasksAssignedToMePage(
				Pagination.of(1, 1));

		Assert.assertEquals(1, page2.getTotalCount());

		List<WorkflowTask> workflowTasks = (List<WorkflowTask>)page2.getItems();

		equals(postWorkflowTask, workflowTasks.get(0));

		assertValid(page2);
	}

	@Override
	@Test
	public void testPostWorkflowTaskAssignToRole() throws Exception {
		WorkflowTask workflowTask = _workflowTasks.pop();

		Role role = _roleLocalService.getRole(
			testGroup.getCompanyId(), RoleConstants.SITE_ADMINISTRATOR);

		Page<WorkflowTask> page1 =
			workflowTaskResource.getWorkflowTasksAssignedToRolePage(
				role.getRoleId(), Pagination.of(1, 1));

		Assert.assertEquals(0, page1.getTotalCount());

		WorkflowTask postWorkflowTask =
			workflowTaskResource.postWorkflowTaskAssignToRole(
				workflowTask.getId(),
				new WorkflowTaskAssignToRole() {
					{
						roleId = role.getRoleId();
					}
				});

		Page<WorkflowTask> page2 =
			workflowTaskResource.getWorkflowTasksAssignedToRolePage(
				role.getRoleId(), Pagination.of(1, 3));

		Assert.assertEquals(1, page2.getTotalCount());

		List<WorkflowTask> workflowTasks = (List<WorkflowTask>)page2.getItems();

		equals(postWorkflowTask, workflowTasks.get(0));

		assertValid(page2);
	}

	@Override
	@Test
	public void testPostWorkflowTaskAssignToUser() throws Exception {
		WorkflowTask workflowTask = _workflowTasks.pop();

		Page<WorkflowTask> page1 =
			workflowTaskResource.getWorkflowTasksAssignedToUserPage(
				TestPropsValues.getUserId(), Pagination.of(1, 2));

		Assert.assertEquals(0, page1.getTotalCount());

		WorkflowTask postWorkflowTask =
			workflowTaskResource.postWorkflowTaskAssignToUser(
				workflowTask.getId(),
				new WorkflowTaskAssignToUser() {
					{
						assigneeId = TestPropsValues.getUserId();
						workflowTaskId = workflowTask.getId();
					}
				});

		Page<WorkflowTask> page2 =
			workflowTaskResource.getWorkflowTasksAssignedToUserPage(
				TestPropsValues.getUserId(), Pagination.of(1, 2));

		Assert.assertEquals(1, page2.getTotalCount());

		List<WorkflowTask> workflowTasks = (List<WorkflowTask>)page2.getItems();

		equals(postWorkflowTask, workflowTasks.get(0));

		assertValid(page2);
	}

	@Override
	@Test
	public void testPostWorkflowTaskChangeTransition() throws Exception {
		WorkflowTask workflowTask =
			testGetWorkflowInstanceWorkflowTasksAssignedToMePage_addWorkflowTask(
				null, null);

		workflowTaskResource.postWorkflowTaskChangeTransition(
			workflowTask.getId(),
			new ChangeTransition() {
				{
					transitionName = "join";
					workflowTaskId = workflowTask.getId();
				}
			});

		Page<WorkflowTask> page =
			workflowTaskResource.getWorkflowInstanceWorkflowTasksPage(
				_workflowInstance.getId(), null, Pagination.of(1, 3));

		Assert.assertEquals(3, page.getTotalCount());

		assertEqualsIgnoringOrder(
			Arrays.asList(
				new WorkflowTask() {
					{
						completed = false;
						label = "Task 1";
						name = "task1";
						workflowDefinitionName = _workflowDefinition.getName();
						workflowDefinitionTitle =
							_workflowDefinition.getTitle();
					}
				},
				new WorkflowTask() {
					{
						completed = false;
						label = "task2";
						name = "task2";
						workflowDefinitionName = _workflowDefinition.getName();
						workflowDefinitionTitle =
							_workflowDefinition.getTitle();
					}
				},
				new WorkflowTask() {
					{
						completed = true;
						label = "task3";
						name = "task3";
						workflowDefinitionName = _workflowDefinition.getName();
						workflowDefinitionTitle =
							_workflowDefinition.getTitle();
					}
				}),
			(List<WorkflowTask>)page.getItems());
		assertValid(page);
	}

	@Override
	@Test
	public void testPostWorkflowTaskUpdateDueDate() throws Exception {
		WorkflowTask workflowTask = testGetWorkflowTask_addWorkflowTask();

		Assert.assertNull(workflowTask.getDateDue());

		WorkflowTask postWorkflowTask =
			workflowTaskResource.postWorkflowTaskUpdateDueDate(
				workflowTask.getId(),
				new WorkflowTaskAssignToMe() {
					{
						dueDate = new Date(
							System.currentTimeMillis() + (2 * Time.DAY));
					}
				});

		assertEquals(workflowTask, postWorkflowTask);
		assertValid(postWorkflowTask);
		Assert.assertNotNull(postWorkflowTask.getDateDue());
	}

	@Override
	@Test
	public void testPostWorkflowTasksPage() throws Exception {
		WorkflowTask workflowTask1 = testGetWorkflowTask_addWorkflowTask();

		WorkflowTask workflowTask2 = testGetWorkflowTask_addWorkflowTask();

		Page<WorkflowTask> page = workflowTaskResource.postWorkflowTasksPage(
			Pagination.of(1, 3), null,
			new WorkflowTasksBulkSelection() {
				{
					assigneeIds = new Long[] {TestPropsValues.getUserId()};
				}
			});

		Assert.assertEquals(2, page.getTotalCount());

		assertEqualsIgnoringOrder(
			Arrays.asList(workflowTask1, workflowTask2),
			(List<WorkflowTask>)page.getItems());
		assertValid(page);

		page = workflowTaskResource.postWorkflowTasksPage(
			Pagination.of(1, 3), null,
			new WorkflowTasksBulkSelection() {
				{
					workflowTaskNames = new String[] {"task2"};
				}
			});

		Assert.assertEquals(1, page.getTotalCount());

		assertEqualsIgnoringOrder(
			Arrays.asList(workflowTask2), (List<WorkflowTask>)page.getItems());
		assertValid(page);
	}

	@Override
	protected String[] getAdditionalAssertFieldNames() {
		return new String[] {
			"completed", "label", "name", "workflowDefinitionName",
			"workflowDefinitionTitle"
		};
	}

	@Override
	protected WorkflowTask
			testGetWorkflowInstanceWorkflowTasksAssignedToMePage_addWorkflowTask(
				Long workflowInstanceId, WorkflowTask workflowTask)
		throws Exception {

		return testGetWorkflowTasksAssignedToMePage_addWorkflowTask(
			workflowTask);
	}

	@Override
	protected Long
			testGetWorkflowInstanceWorkflowTasksAssignedToMePage_getWorkflowInstanceId()
		throws Exception {

		return testGetWorkflowInstanceWorkflowTasksPage_getWorkflowInstanceId();
	}

	@Override
	protected WorkflowTask
			testGetWorkflowInstanceWorkflowTasksAssignedToUserPage_addWorkflowTask(
				Long workflowInstanceId, WorkflowTask workflowTask)
		throws Exception {

		workflowTask = _workflowTasks.pop();

		workflowTaskResource.postWorkflowTaskAssignToUser(
			workflowTask.getId(),
			new WorkflowTaskAssignToUser() {
				{
					assigneeId = TestPropsValues.getUserId();
				}
			});

		return workflowTask;
	}

	@Override
	protected Long
			testGetWorkflowInstanceWorkflowTasksAssignedToUserPage_getWorkflowInstanceId()
		throws Exception {

		return testGetWorkflowInstanceWorkflowTasksPage_getWorkflowInstanceId();
	}

	@Override
	protected WorkflowTask
			testGetWorkflowInstanceWorkflowTasksPage_addWorkflowTask(
				Long workflowInstanceId, WorkflowTask workflowTask)
		throws Exception {

		return testGetWorkflowTask_addWorkflowTask();
	}

	@Override
	protected Long
			testGetWorkflowInstanceWorkflowTasksPage_getWorkflowInstanceId()
		throws Exception {

		return _workflowInstance.getId();
	}

	@Override
	protected WorkflowTask testGetWorkflowTask_addWorkflowTask()
		throws Exception {

		WorkflowTask workflowTask = _workflowTasks.pop();

		workflowTaskResource.postWorkflowTaskAssignToMe(
			workflowTask.getId(), new WorkflowTaskAssignToMe());

		return workflowTask;
	}

	@Override
	protected WorkflowTask testGetWorkflowTasksAssignedToMePage_addWorkflowTask(
			WorkflowTask workflowTask)
		throws Exception {

		return testGetWorkflowTask_addWorkflowTask();
	}

	@Override
	protected WorkflowTask
			testGetWorkflowTasksAssignedToRolePage_addWorkflowTask(
				WorkflowTask workflowTask)
		throws Exception {

		return testGetWorkflowTask_addWorkflowTask();
	}

	@Override
	protected WorkflowTask
			testGetWorkflowTasksAssignedToUserPage_addWorkflowTask(
				WorkflowTask workflowTask)
		throws Exception {

		return testGetWorkflowInstanceWorkflowTasksAssignedToUserPage_addWorkflowTask(
			workflowTask.getWorkflowInstanceId(), workflowTask);
	}

	@Override
	protected WorkflowTask
			testGetWorkflowTasksAssignedToUserRolesPage_addWorkflowTask(
				WorkflowTask workflowTask)
		throws Exception {

		return testGetWorkflowTask_addWorkflowTask();
	}

	@Override
	protected WorkflowTask testGraphQLWorkflowTask_addWorkflowTask()
		throws Exception {

		return testGetWorkflowTask_addWorkflowTask();
	}

	private void _addListOthersWorkflowTasksPermission(User user)
		throws Exception {

		Role role = RoleTestUtil.addRole(RoleConstants.TYPE_REGULAR);

		RoleTestUtil.addResourcePermission(
			role, WorkflowConstants.RESOURCE_NAME,
			ResourceConstants.SCOPE_COMPANY,
			String.valueOf(TestPropsValues.getCompanyId()),
			WorkflowActionKeys.LIST_OTHERS_WORKFLOW_TASKS);

		_userLocalService.addRoleUser(role.getRoleId(), user);
	}

	private void _assertActions(
		boolean assignedToMe, WorkflowTask workflowTask) {

		Map<String, Map<String, String>> actions = workflowTask.getActions();

		if (!assignedToMe) {
			Assert.assertNull(actions.get("workflow_join"));

			return;
		}

		Assert.assertEquals(
			StringBundler.concat(
				"http://localhost:", PortalUtil.getPortalServerPort(false),
				"/o/headless-admin-workflow/v1.0/workflow-tasks/",
				workflowTask.getId(), "/change-transition"),
			MapUtil.getString(actions.get("workflow_join"), "href"));
		Assert.assertEquals(
			"Join", MapUtil.getString(actions.get("workflow_join"), "label"));
		Assert.assertEquals(
			"join", MapUtil.getString(actions.get("workflow_join"), "name"));
	}

	private void _testGetWorkflowInstanceWorkflowTasksPageWithPagination(
			UnsafeFunction<Pagination, Page<WorkflowTask>, Exception>
				unsafeFunction)
		throws Exception {

		Page<WorkflowTask> workflowTaskPage = unsafeFunction.apply(null);

		int totalCount = GetterUtil.getInteger(
			workflowTaskPage.getTotalCount());

		Page<WorkflowTask> page1 = unsafeFunction.apply(
			Pagination.of(1, totalCount));

		List<WorkflowTask> workflowTasks1 =
			(List<WorkflowTask>)page1.getItems();

		Assert.assertEquals(
			workflowTasks1.toString(), totalCount, workflowTasks1.size());

		Page<WorkflowTask> page2 = unsafeFunction.apply(
			Pagination.of(2, totalCount - 1));

		Assert.assertEquals(totalCount, page2.getTotalCount());

		List<WorkflowTask> workflowTasks2 =
			(List<WorkflowTask>)page2.getItems();

		Assert.assertEquals(
			workflowTasks2.toString(), 1, workflowTasks2.size());

		Page<WorkflowTask> page3 = unsafeFunction.apply(
			Pagination.of(1, totalCount));

		assertEquals(_workflowTasks, (List<WorkflowTask>)page3.getItems());
	}

	private void _testGetWorkflowTaskWithSLAResults() throws Exception {
		Bundle bundle = FrameworkUtil.getBundle(WorkflowTaskResourceTest.class);

		BundleContext bundleContext = bundle.getBundleContext();

		WorkflowTask workflowTask1 = testGetWorkflowTask_addWorkflowTask();

		long time = (System.currentTimeMillis() / Time.SECOND) * Time.SECOND;

		WorkflowMetricsSLATaskResult workflowMetricsSLATaskResult1 =
			new WorkflowMetricsSLATaskResult(
				true, new Date(time - Time.HOUR), RandomTestUtil.randomLong());
		WorkflowMetricsSLATaskResult workflowMetricsSLATaskResult2 =
			new WorkflowMetricsSLATaskResult(
				false, new Date(time + Time.HOUR), RandomTestUtil.randomLong());

		ServiceRegistration<WorkflowMetricsSLATaskResultProvider>
			serviceRegistration = bundleContext.registerService(
				WorkflowMetricsSLATaskResultProvider.class,
				workflowTaskId -> {
					if (workflowTaskId == workflowTask1.getId()) {
						return Arrays.asList(
							workflowMetricsSLATaskResult1,
							workflowMetricsSLATaskResult2);
					}

					return Collections.emptyList();
				},
				MapUtil.singletonDictionary(
					"service.ranking", Integer.MAX_VALUE));

		try {
			WorkflowTask getWorkflowTask = workflowTaskResource.getWorkflowTask(
				workflowTask1.getId());

			assertEquals(workflowTask1, getWorkflowTask);
			assertValid(getWorkflowTask);
			Assert.assertNull(getWorkflowTask.getSlaResults());

			WorkflowTaskResource slaResultsWorkflowTaskResource =
				WorkflowTaskResource.builder(
				).authentication(
					"test@liferay.com", PropsValues.DEFAULT_ADMIN_PASSWORD
				).endpoint(
					testCompany.getVirtualHostname(),
					PortalUtil.getPortalServerPort(false), "http"
				).locale(
					LocaleUtil.getDefault()
				).parameter(
					"nestedFields", "slaResults"
				).build();

			getWorkflowTask = slaResultsWorkflowTaskResource.getWorkflowTask(
				workflowTask1.getId());

			SLAResult[] slaResults = getWorkflowTask.getSlaResults();

			SLAResult slaResult = slaResults[0];

			Assert.assertTrue(slaResult.getBreached());
			Assert.assertEquals(
				workflowMetricsSLATaskResult1.getOverdueDate(),
				slaResult.getDateOverdue());
			Assert.assertEquals(
				Long.valueOf(
					workflowMetricsSLATaskResult1.getSLADefinitionId()),
				slaResult.getId());

			slaResult = slaResults[1];

			Assert.assertFalse(slaResult.getBreached());
			Assert.assertEquals(
				workflowMetricsSLATaskResult2.getOverdueDate(),
				slaResult.getDateOverdue());
			Assert.assertEquals(
				Long.valueOf(
					workflowMetricsSLATaskResult2.getSLADefinitionId()),
				slaResult.getId());

			Assert.assertEquals(
				Arrays.toString(slaResults), 2, slaResults.length);

			WorkflowTask workflowTask2 = testGetWorkflowTask_addWorkflowTask();

			getWorkflowTask = slaResultsWorkflowTaskResource.getWorkflowTask(
				workflowTask2.getId());

			slaResults = getWorkflowTask.getSlaResults();

			Assert.assertEquals(
				Arrays.toString(slaResults), 0, slaResults.length);
		}
		finally {
			serviceRegistration.unregister();
		}
	}

	private static WorkflowDefinition _workflowDefinition;

	@Inject
	private RoleLocalService _roleLocalService;

	private User _user;

	@Inject
	private UserLocalService _userLocalService;

	private WorkflowTaskResource _userWorkflowTaskResource;
	private WorkflowInstance _workflowInstance;

	@Inject
	private WorkflowTaskManager _workflowTaskManager;

	private final Stack<WorkflowTask> _workflowTasks = new Stack<>();

}