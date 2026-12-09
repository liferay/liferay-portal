/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.dynamic.data.mapping.service.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.dynamic.data.mapping.constants.DDMActionKeys;
import com.liferay.dynamic.data.mapping.constants.DDMStructureConstants;
import com.liferay.dynamic.data.mapping.model.DDMFormInstance;
import com.liferay.dynamic.data.mapping.model.DDMFormInstanceRecord;
import com.liferay.dynamic.data.mapping.model.DDMFormInstanceRecordVersion;
import com.liferay.dynamic.data.mapping.model.DDMStructure;
import com.liferay.dynamic.data.mapping.service.DDMFormInstanceLocalService;
import com.liferay.dynamic.data.mapping.service.DDMFormInstanceRecordService;
import com.liferay.dynamic.data.mapping.storage.StorageType;
import com.liferay.dynamic.data.mapping.test.util.DDMFormInstanceRecordTestUtil;
import com.liferay.dynamic.data.mapping.test.util.DDMFormInstanceTestUtil;
import com.liferay.dynamic.data.mapping.test.util.DDMFormValuesTestUtil;
import com.liferay.petra.string.StringBundler;
import com.liferay.portal.kernel.dao.orm.QueryUtil;
import com.liferay.portal.kernel.model.ResourceConstants;
import com.liferay.portal.kernel.model.Role;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.model.WorkflowInstanceLink;
import com.liferay.portal.kernel.model.role.RoleConstants;
import com.liferay.portal.kernel.security.auth.PrincipalException;
import com.liferay.portal.kernel.security.auth.PrincipalThreadLocal;
import com.liferay.portal.kernel.security.permission.PermissionChecker;
import com.liferay.portal.kernel.security.permission.PermissionCheckerFactoryUtil;
import com.liferay.portal.kernel.security.permission.PermissionThreadLocal;
import com.liferay.portal.kernel.service.ResourcePermissionLocalService;
import com.liferay.portal.kernel.service.RoleLocalService;
import com.liferay.portal.kernel.service.UserLocalService;
import com.liferay.portal.kernel.service.WorkflowDefinitionLinkLocalService;
import com.liferay.portal.kernel.service.WorkflowInstanceLinkLocalService;
import com.liferay.portal.kernel.test.AssertUtils;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.rule.DeleteAfterTestRun;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.util.PortalUtil;
import com.liferay.portal.kernel.workflow.WorkflowConstants;
import com.liferay.portal.kernel.workflow.WorkflowInstance;
import com.liferay.portal.kernel.workflow.WorkflowInstanceManager;
import com.liferay.portal.kernel.workflow.WorkflowTask;
import com.liferay.portal.kernel.workflow.WorkflowTaskManager;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;

import java.util.List;

import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Carolina Barbosa
 */
@RunWith(Arquillian.class)
public class DDMFormInstanceRecordServiceTest extends BaseDDMServiceTestCase {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new LiferayIntegrationTestRule();

	@Before
	@Override
	public void setUp() throws Exception {
		super.setUp();

		DDMStructure ddmStructure = addStructure(
			0, PortalUtil.getClassNameId(DDMFormInstance.class), null,
			RandomTestUtil.randomString(), null,
			read("ddm-structure-text-field.xsd"),
			StorageType.DEFAULT.getValue(), DDMStructureConstants.TYPE_DEFAULT);

		_ddmFormInstance = _ddmFormInstanceLocalService.addFormInstance(
			TestPropsValues.getUserId(), ddmStructure.getGroupId(),
			ddmStructure.getStructureId(), ddmStructure.getNameMap(),
			ddmStructure.getNameMap(),
			DDMFormInstanceTestUtil.createSettingsDDMFormValues(),
			ServiceContextTestUtil.getServiceContext(
				group, TestPropsValues.getUserId()));

		_guestUser = _userLocalService.getGuestUser(
			TestPropsValues.getCompanyId());
		_originalName = PrincipalThreadLocal.getName();
		_originalPermissionChecker =
			PermissionThreadLocal.getPermissionChecker();
		_user = TestPropsValues.getUser();
	}

	@After
	public void tearDown() {
		PermissionThreadLocal.setPermissionChecker(_originalPermissionChecker);

		PrincipalThreadLocal.setName(_originalName);
	}

	@Test
	public void testGetFormInstanceRecords1() throws Exception {
		try {
			_setUser(_guestUser);

			_ddmFormInstanceRecordService.getFormInstanceRecords(
				_ddmFormInstance.getFormInstanceId());

			Assert.fail();
		}
		catch (PrincipalException.MustHavePermission principalException) {
			String message = principalException.getMessage();

			Assert.assertTrue(
				message.contains(
					"User " + _guestUser.getUserId() +
						" must have VIEW permission for"));
		}

		_setUser(_user);

		_ddmFormInstanceRecordService.getFormInstanceRecords(
			_ddmFormInstance.getFormInstanceId());
	}

	@Test
	public void testGetFormInstanceRecords2() throws Exception {
		try {
			_setUser(_guestUser);

			_ddmFormInstanceRecordService.getFormInstanceRecords(
				_ddmFormInstance.getFormInstanceId(),
				WorkflowConstants.STATUS_ANY, QueryUtil.ALL_POS,
				QueryUtil.ALL_POS, null);

			Assert.fail();
		}
		catch (PrincipalException.MustHavePermission principalException) {
			String message = principalException.getMessage();

			Assert.assertTrue(
				message.contains(
					"User " + _guestUser.getUserId() +
						" must have VIEW permission for"));
		}

		_setUser(_user);

		_ddmFormInstanceRecordService.getFormInstanceRecords(
			_ddmFormInstance.getFormInstanceId(), WorkflowConstants.STATUS_ANY,
			QueryUtil.ALL_POS, QueryUtil.ALL_POS, null);
	}

	@Test
	public void testGetFormInstanceRecordsCount() throws Exception {
		try {
			_setUser(_guestUser);

			_ddmFormInstanceRecordService.getFormInstanceRecordsCount(
				_ddmFormInstance.getFormInstanceId());

			Assert.fail();
		}
		catch (PrincipalException.MustHavePermission principalException) {
			String message = principalException.getMessage();

			Assert.assertTrue(
				message.contains(
					"User " + _guestUser.getUserId() +
						" must have VIEW permission for"));
		}

		_setUser(_user);

		_ddmFormInstanceRecordService.getFormInstanceRecordsCount(
			_ddmFormInstance.getFormInstanceId());
	}

	@Test
	public void testRevertFormInstanceRecord() throws Exception {
		_setResourcePermissions(_ddmFormInstance);

		User user = UserTestUtil.addUser(group.getGroupId());

		DDMFormInstanceRecord ddmFormInstanceRecord =
			DDMFormInstanceRecordTestUtil.
				addDDMFormInstanceRecordWithRandomValues(
					_ddmFormInstance, group, user.getUserId());

		AssertUtils.assertFailure(
			PrincipalException.MustHavePermission.class,
			StringBundler.concat(
				"User ", user.getUserId(), " must have UPDATE permission for ",
				DDMFormInstance.class.getName(), " ",
				_ddmFormInstance.getFormInstanceId()),
			() -> _revertFormInstanceRecord(ddmFormInstanceRecord, user));

		_revertFormInstanceRecord(ddmFormInstanceRecord, _user);
	}

	@Test
	public void testUpdateFormInstanceRecord() throws Exception {
		_setResourcePermissions(_ddmFormInstance);

		User user1 = UserTestUtil.addUser(group.getGroupId());

		DDMFormInstanceRecord ddmFormInstanceRecord1 =
			DDMFormInstanceRecordTestUtil.
				addDDMFormInstanceRecordWithRandomValues(
					_ddmFormInstance, group, user1.getUserId());

		User user2 = UserTestUtil.addUser(group.getGroupId());

		AssertUtils.assertFailure(
			PrincipalException.MustHavePermission.class,
			StringBundler.concat(
				"User ", user2.getUserId(), " must have UPDATE permission for ",
				DDMFormInstanceRecord.class.getName(), " ",
				ddmFormInstanceRecord1.getFormInstanceRecordId()),
			() -> _updateFormInstanceRecord(ddmFormInstanceRecord1, user2));

		DDMFormInstanceRecord ddmFormInstanceRecord2 =
			DDMFormInstanceRecordTestUtil.
				addDDMFormInstanceRecordWithRandomValues(
					_ddmFormInstance, group, _guestUser.getUserId());

		AssertUtils.assertFailure(
			PrincipalException.MustHavePermission.class,
			StringBundler.concat(
				"User ", _guestUser.getUserId(),
				" must have UPDATE permission for ",
				DDMFormInstanceRecord.class.getName(), " ",
				ddmFormInstanceRecord2.getFormInstanceRecordId()),
			() -> _updateFormInstanceRecord(
				ddmFormInstanceRecord2, _guestUser));

		DDMFormInstance ddmFormInstance =
			DDMFormInstanceTestUtil.addDDMFormInstance(
				group, TestPropsValues.getUserId());

		_workflowDefinitionLinkLocalService.updateWorkflowDefinitionLink(
			TestPropsValues.getUserId(), TestPropsValues.getCompanyId(),
			group.getGroupId(), DDMFormInstance.class.getName(),
			ddmFormInstance.getFormInstanceId(), 0, "Single Approver@1");

		User user3 = UserTestUtil.addUser(group.getGroupId());

		DDMFormInstanceRecord ddmFormInstanceRecord3 =
			DDMFormInstanceRecordTestUtil.
				addDDMFormInstanceRecordWithRandomValues(
					ddmFormInstance, group, user3.getUserId());

		AssertUtils.assertFailure(
			PrincipalException.MustHavePermission.class,
			StringBundler.concat(
				"User ", user3.getUserId(), " must have UPDATE permission for ",
				DDMFormInstanceRecord.class.getName(), " ",
				ddmFormInstanceRecord3.getFormInstanceRecordId()),
			() -> _updateFormInstanceRecord(ddmFormInstanceRecord3, user3));

		User user4 = UserTestUtil.addGroupUser(
			group, RoleConstants.SITE_CONTENT_REVIEWER);

		AssertUtils.assertFailure(
			PrincipalException.MustHavePermission.class,
			StringBundler.concat(
				"User ", user4.getUserId(), " must have UPDATE permission for ",
				DDMFormInstanceRecord.class.getName(), " ",
				ddmFormInstanceRecord3.getFormInstanceRecordId()),
			() -> _updateFormInstanceRecord(ddmFormInstanceRecord3, user4));

		_setResourcePermissions(ddmFormInstance);

		DDMFormInstanceRecord ddmFormInstanceRecord4 =
			DDMFormInstanceRecordTestUtil.
				addDDMFormInstanceRecordWithRandomValues(
					ddmFormInstance, group, _guestUser.getUserId());

		_rejectWorkflowTask(ddmFormInstanceRecord4);

		AssertUtils.assertFailure(
			PrincipalException.MustHavePermission.class,
			StringBundler.concat(
				"User ", _guestUser.getUserId(),
				" must have UPDATE permission for ",
				DDMFormInstanceRecord.class.getName(), " ",
				ddmFormInstanceRecord4.getFormInstanceRecordId()),
			() -> _updateFormInstanceRecord(
				ddmFormInstanceRecord4, _guestUser));

		_updateFormInstanceRecord(ddmFormInstanceRecord1, user1);
		_updateFormInstanceRecord(ddmFormInstanceRecord3, user3);
		_updateFormInstanceRecord(ddmFormInstanceRecord3, user4);
	}

	private void _rejectWorkflowTask(
			DDMFormInstanceRecord ddmFormInstanceRecord)
		throws Exception {

		_setUser(_user);

		DDMFormInstanceRecordVersion ddmFormInstanceRecordVersion =
			ddmFormInstanceRecord.getFormInstanceRecordVersion();

		WorkflowInstanceLink workflowInstanceLink =
			_workflowInstanceLinkLocalService.getWorkflowInstanceLink(
				TestPropsValues.getCompanyId(),
				ddmFormInstanceRecord.getGroupId(),
				DDMFormInstanceRecord.class.getName(),
				ddmFormInstanceRecordVersion.getFormInstanceRecordVersionId());

		WorkflowInstance workflowInstance =
			_workflowInstanceManager.getWorkflowInstance(
				TestPropsValues.getCompanyId(),
				workflowInstanceLink.getWorkflowInstanceId());

		List<WorkflowTask> workflowTasks =
			_workflowTaskManager.getWorkflowTasksByWorkflowInstance(
				TestPropsValues.getCompanyId(), null,
				workflowInstance.getWorkflowInstanceId(), false, 0, 1, null);

		WorkflowTask workflowTask = workflowTasks.get(0);

		_workflowTaskManager.assignWorkflowTaskToUser(
			TestPropsValues.getCompanyId(), TestPropsValues.getUserId(),
			workflowTask.getWorkflowTaskId(), TestPropsValues.getUserId(), null,
			null, workflowInstance.getWorkflowContext());

		_workflowTaskManager.completeWorkflowTask(
			TestPropsValues.getCompanyId(), TestPropsValues.getUserId(),
			workflowTask.getWorkflowTaskId(), "reject", null,
			workflowInstance.getWorkflowContext());
	}

	private void _revertFormInstanceRecord(
			DDMFormInstanceRecord ddmFormInstanceRecord, User user)
		throws Exception {

		_setUser(user);

		_ddmFormInstanceRecordService.revertFormInstanceRecord(
			ddmFormInstanceRecord.getFormInstanceRecordId(),
			ddmFormInstanceRecord.getVersion(),
			ServiceContextTestUtil.getServiceContext(group, user.getUserId()));
	}

	private void _setResourcePermissions(DDMFormInstance ddmFormInstance)
		throws Exception {

		Role role = _roleLocalService.getRole(
			TestPropsValues.getCompanyId(), RoleConstants.GUEST);

		_resourcePermissionLocalService.setResourcePermissions(
			TestPropsValues.getCompanyId(), DDMFormInstance.class.getName(),
			ResourceConstants.SCOPE_INDIVIDUAL,
			String.valueOf(ddmFormInstance.getFormInstanceId()),
			role.getRoleId(),
			new String[] {DDMActionKeys.ADD_FORM_INSTANCE_RECORD});
	}

	private void _setUser(User user) {
		PermissionThreadLocal.setPermissionChecker(
			PermissionCheckerFactoryUtil.create(user));

		PrincipalThreadLocal.setName(user.getUserId());
	}

	private void _updateFormInstanceRecord(
			DDMFormInstanceRecord ddmFormInstanceRecord, User user)
		throws Exception {

		_setUser(user);

		DDMFormInstance ddmFormInstance =
			ddmFormInstanceRecord.getFormInstance();

		_ddmFormInstanceRecordService.updateFormInstanceRecord(
			ddmFormInstanceRecord.getFormInstanceRecordId(), false,
			DDMFormValuesTestUtil.createDDMFormValuesWithRandomValues(
				ddmFormInstance.getDDMForm()),
			ServiceContextTestUtil.getServiceContext(group, user.getUserId()));
	}

	@DeleteAfterTestRun
	private DDMFormInstance _ddmFormInstance;

	@Inject
	private DDMFormInstanceLocalService _ddmFormInstanceLocalService;

	@Inject
	private DDMFormInstanceRecordService _ddmFormInstanceRecordService;

	private User _guestUser;
	private String _originalName;
	private PermissionChecker _originalPermissionChecker;

	@Inject
	private ResourcePermissionLocalService _resourcePermissionLocalService;

	@Inject
	private RoleLocalService _roleLocalService;

	private User _user;

	@Inject(type = UserLocalService.class)
	private UserLocalService _userLocalService;

	@Inject
	private WorkflowDefinitionLinkLocalService
		_workflowDefinitionLinkLocalService;

	@Inject
	private WorkflowInstanceLinkLocalService _workflowInstanceLinkLocalService;

	@Inject
	private WorkflowInstanceManager _workflowInstanceManager;

	@Inject
	private WorkflowTaskManager _workflowTaskManager;

}