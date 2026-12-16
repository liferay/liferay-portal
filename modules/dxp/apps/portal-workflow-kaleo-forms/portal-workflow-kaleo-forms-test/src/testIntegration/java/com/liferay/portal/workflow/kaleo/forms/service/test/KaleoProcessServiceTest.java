/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.workflow.kaleo.forms.service.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.dynamic.data.mapping.model.DDMStructure;
import com.liferay.dynamic.data.mapping.model.DDMTemplate;
import com.liferay.dynamic.data.mapping.security.permission.DDMPermissionSupport;
import com.liferay.dynamic.data.mapping.test.util.DDMStructureTestUtil;
import com.liferay.dynamic.data.mapping.test.util.DDMTemplateTestUtil;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.ResourceConstants;
import com.liferay.portal.kernel.model.Role;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.model.role.RoleConstants;
import com.liferay.portal.kernel.security.auth.PrincipalException;
import com.liferay.portal.kernel.security.permission.ActionKeys;
import com.liferay.portal.kernel.service.GroupLocalService;
import com.liferay.portal.kernel.service.ResourcePermissionLocalService;
import com.liferay.portal.kernel.service.RoleLocalService;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.service.UserLocalService;
import com.liferay.portal.kernel.test.context.ContextUserReplace;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.rule.Sync;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.RoleTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.util.PortalUtil;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.workflow.kaleo.forms.constants.KaleoFormsActionKeys;
import com.liferay.portal.workflow.kaleo.forms.constants.KaleoFormsConstants;
import com.liferay.portal.workflow.kaleo.forms.model.KaleoProcess;
import com.liferay.portal.workflow.kaleo.forms.model.KaleoTaskFormPairs;
import com.liferay.portal.workflow.kaleo.forms.service.KaleoProcessService;
import com.liferay.portal.workflow.kaleo.forms.test.util.KaleoProcessTestUtil;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Inácio Nery
 */
@RunWith(Arquillian.class)
@Sync
public class KaleoProcessServiceTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new LiferayIntegrationTestRule();

	@Test
	public void testAddKaleoProcess() throws Exception {
		Group group = GroupTestUtil.addGroup();

		DDMStructure ddmStructure = DDMStructureTestUtil.addStructure(
			group.getGroupId(), KaleoProcess.class.getName());

		DDMTemplate ddmTemplate = DDMTemplateTestUtil.addTemplate(
			group.getGroupId(), ddmStructure.getStructureId(),
			PortalUtil.getClassNameId(KaleoProcess.class.getName()));

		_removeResourcePermissions(ddmStructure, ddmTemplate);

		Role role = RoleTestUtil.addRole(RoleConstants.TYPE_REGULAR);

		RoleTestUtil.addResourcePermission(
			role, KaleoFormsConstants.RESOURCE_NAME,
			ResourceConstants.SCOPE_COMPANY,
			String.valueOf(TestPropsValues.getCompanyId()),
			KaleoFormsActionKeys.ADD_PROCESS);

		User user = UserTestUtil.addUser();

		_userLocalService.addRoleUser(role.getRoleId(), user);

		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext(group.getGroupId());

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				user)) {

			_assertAddKaleoProcessFailure(
				ddmStructure, ddmTemplate, group, serviceContext);

			RoleTestUtil.addResourcePermission(
				role,
				_ddmPermissionSupport.getStructureModelResourceName(
					KaleoProcess.class.getName()),
				ResourceConstants.SCOPE_COMPANY,
				String.valueOf(TestPropsValues.getCompanyId()),
				ActionKeys.VIEW);

			_assertAddKaleoProcessFailure(
				ddmStructure, ddmTemplate, group, serviceContext);
		}

		_groupLocalService.deleteGroup(group);
	}

	@Test
	public void testUpdateKaleoProcess() throws Exception {
		Group group = GroupTestUtil.addGroup();

		DDMStructure ddmStructure = DDMStructureTestUtil.addStructure(
			group.getGroupId(), KaleoProcess.class.getName());

		DDMTemplate ddmTemplate = DDMTemplateTestUtil.addTemplate(
			group.getGroupId(), ddmStructure.getStructureId(),
			PortalUtil.getClassNameId(KaleoProcess.class.getName()));

		_removeResourcePermissions(ddmStructure, ddmTemplate);

		Role role = RoleTestUtil.addRole(RoleConstants.TYPE_REGULAR);

		RoleTestUtil.addResourcePermission(
			role, KaleoProcess.class.getName(), ResourceConstants.SCOPE_COMPANY,
			String.valueOf(TestPropsValues.getCompanyId()), ActionKeys.UPDATE);

		User user = UserTestUtil.addUser();

		_userLocalService.addRoleUser(role.getRoleId(), user);

		KaleoProcess kaleoProcess = KaleoProcessTestUtil.addKaleoProcess(
			KaleoProcess.class.getName());
		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext(group.getGroupId());

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				user)) {

			_assertUpdateKaleoProcessFailure(
				ddmStructure, ddmTemplate, kaleoProcess, serviceContext);

			RoleTestUtil.addResourcePermission(
				role,
				_ddmPermissionSupport.getStructureModelResourceName(
					KaleoProcess.class.getName()),
				ResourceConstants.SCOPE_COMPANY,
				String.valueOf(TestPropsValues.getCompanyId()),
				ActionKeys.VIEW);

			_assertUpdateKaleoProcessFailure(
				ddmStructure, ddmTemplate, kaleoProcess, serviceContext);
		}

		_groupLocalService.deleteGroup(group);
	}

	private void _assertAddKaleoProcessFailure(
			DDMStructure ddmStructure, DDMTemplate ddmTemplate, Group group,
			ServiceContext serviceContext)
		throws Exception {

		PrincipalException.MustHavePermission principalException =
			Assert.assertThrows(
				PrincipalException.MustHavePermission.class,
				() -> _kaleoProcessService.addKaleoProcess(
					group.getGroupId(), ddmStructure.getStructureId(),
					RandomTestUtil.randomLocaleStringMap(),
					RandomTestUtil.randomLocaleStringMap(),
					ddmTemplate.getTemplateId(), RandomTestUtil.randomString(),
					RandomTestUtil.randomInt(), new KaleoTaskFormPairs(),
					serviceContext));

		Assert.assertArrayEquals(
			new String[] {ActionKeys.VIEW}, principalException.actionId);
	}

	private void _assertUpdateKaleoProcessFailure(
			DDMStructure ddmStructure, DDMTemplate ddmTemplate,
			KaleoProcess kaleoProcess, ServiceContext serviceContext)
		throws Exception {

		PrincipalException.MustHavePermission principalException =
			Assert.assertThrows(
				PrincipalException.MustHavePermission.class,
				() -> _kaleoProcessService.updateKaleoProcess(
					kaleoProcess.getKaleoProcessId(),
					ddmStructure.getStructureId(),
					RandomTestUtil.randomLocaleStringMap(),
					RandomTestUtil.randomLocaleStringMap(),
					ddmTemplate.getTemplateId(), RandomTestUtil.randomString(),
					RandomTestUtil.randomInt(), new KaleoTaskFormPairs(),
					serviceContext));

		Assert.assertArrayEquals(
			new String[] {ActionKeys.VIEW}, principalException.actionId);
	}

	private void _removeResourcePermission(
			long primKey, String resourceName, String roleName)
		throws Exception {

		Role role = _roleLocalService.getRole(
			TestPropsValues.getCompanyId(), roleName);

		_resourcePermissionLocalService.removeResourcePermission(
			TestPropsValues.getCompanyId(), resourceName,
			ResourceConstants.SCOPE_INDIVIDUAL, String.valueOf(primKey),
			role.getRoleId(), ActionKeys.VIEW);
	}

	private void _removeResourcePermissions(
			DDMStructure ddmStructure, DDMTemplate ddmTemplate)
		throws Exception {

		String className = KaleoProcess.class.getName();

		String structureModelResourceName =
			_ddmPermissionSupport.getStructureModelResourceName(className);
		String templateModelResourceName =
			_ddmPermissionSupport.getTemplateModelResourceName(className);

		_removeResourcePermission(
			ddmStructure.getStructureId(), structureModelResourceName,
			RoleConstants.GUEST);
		_removeResourcePermission(
			ddmStructure.getStructureId(), structureModelResourceName,
			RoleConstants.SITE_MEMBER);
		_removeResourcePermission(
			ddmTemplate.getTemplateId(), templateModelResourceName,
			RoleConstants.GUEST);
		_removeResourcePermission(
			ddmTemplate.getTemplateId(), templateModelResourceName,
			RoleConstants.SITE_MEMBER);
	}

	@Inject
	private DDMPermissionSupport _ddmPermissionSupport;

	@Inject
	private GroupLocalService _groupLocalService;

	@Inject
	private KaleoProcessService _kaleoProcessService;

	@Inject
	private ResourcePermissionLocalService _resourcePermissionLocalService;

	@Inject
	private RoleLocalService _roleLocalService;

	@Inject
	private UserLocalService _userLocalService;

}