/**
 * SPDX-FileCopyrightText: (c) 2024 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.document.library.internal.security.permission.resource.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.document.library.kernel.model.DLFileEntry;
import com.liferay.document.library.kernel.model.DLFileEntryTypeConstants;
import com.liferay.document.library.kernel.model.DLFileVersion;
import com.liferay.document.library.kernel.model.DLFolder;
import com.liferay.document.library.kernel.model.DLFolderConstants;
import com.liferay.document.library.kernel.model.DLVersionNumberIncrease;
import com.liferay.document.library.kernel.service.DLAppLocalService;
import com.liferay.document.library.kernel.service.DLFileEntryLocalService;
import com.liferay.document.library.kernel.service.DLFolderLocalService;
import com.liferay.document.library.test.util.DLAppTestUtil;
import com.liferay.document.library.test.util.DLTestUtil;
import com.liferay.petra.lang.SafeCloseable;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.Repository;
import com.liferay.portal.kernel.model.ResourceConstants;
import com.liferay.portal.kernel.model.Role;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.model.role.RoleConstants;
import com.liferay.portal.kernel.repository.model.FileEntry;
import com.liferay.portal.kernel.security.permission.ActionKeys;
import com.liferay.portal.kernel.security.permission.PermissionChecker;
import com.liferay.portal.kernel.security.permission.PermissionCheckerFactoryUtil;
import com.liferay.portal.kernel.security.permission.resource.ModelResourcePermission;
import com.liferay.portal.kernel.service.ResourcePermissionLocalService;
import com.liferay.portal.kernel.service.RoleLocalService;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.service.ServiceContextThreadLocal;
import com.liferay.portal.kernel.service.UserLocalService;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.constants.TestDataConstants;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.rule.DeleteAfterTestRun;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.PropsValuesTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.util.ContentTypes;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.kernel.util.Time;
import com.liferay.portal.kernel.workflow.WorkflowConstants;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;

import java.io.ByteArrayInputStream;

import java.util.Date;
import java.util.HashMap;
import java.util.Map;

import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

import org.springframework.mock.web.MockHttpServletRequest;

/**
 * @author Jürgen Kappler
 */
@RunWith(Arquillian.class)
public class DLFileEntryModelResourcePermissionTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new LiferayIntegrationTestRule();

	@Before
	public void setUp() throws Exception {
		_group = GroupTestUtil.addGroup();

		_user = UserTestUtil.addUser();

		_permissionChecker = PermissionCheckerFactoryUtil.create(_user);

		_serviceContext = ServiceContextTestUtil.getServiceContext(
			_group.getGroupId(), TestPropsValues.getUserId());

		_serviceContext.setRequest(new MockHttpServletRequest());

		ServiceContextThreadLocal.pushServiceContext(_serviceContext);
	}

	@After
	public void tearDown() throws Exception {
		ServiceContextThreadLocal.popServiceContext();
	}

	@Test
	public void testCheckWithPermissionsViewDynamicInheritanceAndWithNoParentFolderPermission()
		throws Exception {

		Role guestRole = _roleLocalService.getRole(
			_group.getCompanyId(), RoleConstants.GUEST);

		DLFolder dlFolder = DLTestUtil.addDLFolder(_group.getGroupId());

		_removeResourcePermissions(dlFolder, _group, guestRole);

		Assert.assertFalse(
			_dlFolderModelResourcePermission.contains(
				_permissionChecker, dlFolder, ActionKeys.VIEW));

		DLFileEntry dlFileEntry = DLTestUtil.addDLFileEntry(
			dlFolder.getFolderId());

		try (SafeCloseable safeCloseable =
				PropsValuesTestUtil.swapWithSafeCloseable(
					"PERMISSIONS_VIEW_DYNAMIC_INHERITANCE", true, false)) {

			_clearPermissionChecksMap();

			Assert.assertFalse(
				_dlFileEntryModelResourcePermission.contains(
					_permissionChecker, dlFileEntry, ActionKeys.VIEW));
		}
	}

	@Test
	public void testCheckWithPermissionsViewDynamicInheritanceWithNoParentFolderPermissionAndWithClassName()
		throws Exception {

		Repository repository = DLAppTestUtil.addRepository(
			_group.getGroupId());

		DLFolder dlFolder = _dlFolderLocalService.addFolder(
			null, TestPropsValues.getUserId(), _group.getGroupId(),
			repository.getRepositoryId(), false,
			DLFolderConstants.DEFAULT_PARENT_FOLDER_ID,
			RandomTestUtil.randomString(), RandomTestUtil.randomString(), true,
			_serviceContext);

		Assert.assertTrue(
			_dlFolderModelResourcePermission.contains(
				_permissionChecker, dlFolder, ActionKeys.VIEW));

		Role guestRole = _roleLocalService.getRole(
			_group.getCompanyId(), RoleConstants.GUEST);

		_removeResourcePermissions(dlFolder, _group, guestRole);

		DLFileEntry dlFileEntry = DLTestUtil.addDLFileEntry(
			dlFolder.getFolderId());

		dlFileEntry = _dlFileEntryLocalService.updateStatus(
			TestPropsValues.getUserId(), dlFileEntry,
			dlFileEntry.getLatestFileVersion(true),
			WorkflowConstants.STATUS_APPROVED,
			ServiceContextTestUtil.getServiceContext(dlFolder.getGroupId()),
			new HashMap<>());

		_resourcePermissionLocalService.setResourcePermissions(
			_group.getCompanyId(), DLFileEntry.class.getName(),
			ResourceConstants.SCOPE_INDIVIDUAL,
			String.valueOf(dlFileEntry.getFileEntryId()), guestRole.getRoleId(),
			new String[] {ActionKeys.VIEW});

		try (SafeCloseable safeCloseable =
				PropsValuesTestUtil.swapWithSafeCloseable(
					"PERMISSIONS_VIEW_DYNAMIC_INHERITANCE", true, false)) {

			_clearPermissionChecksMap();

			Assert.assertFalse(
				_dlFileEntryModelResourcePermission.contains(
					_permissionChecker, dlFileEntry, ActionKeys.VIEW));
		}

		dlFileEntry.setClassName(User.class.getName());
		dlFileEntry.setClassPK(_user.getUserId());

		dlFileEntry = _dlFileEntryLocalService.updateDLFileEntry(dlFileEntry);

		try (SafeCloseable safeCloseable =
				PropsValuesTestUtil.swapWithSafeCloseable(
					"PERMISSIONS_VIEW_DYNAMIC_INHERITANCE", true, false)) {

			_clearPermissionChecksMap();

			Assert.assertTrue(
				_dlFileEntryModelResourcePermission.contains(
					_permissionChecker, dlFileEntry, ActionKeys.VIEW));
		}
	}

	@Test
	@TestInfo("LPD-121848")
	public void testContainsWithPendingFirstFileVersionAndRegularUser()
		throws Exception {

		DLFolder dlFolder = DLTestUtil.addDLFolder(_group.getGroupId());

		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext(_group.getGroupId());

		serviceContext.setAttribute(
			"restrictionType", DLFolderConstants.RESTRICTION_TYPE_WORKFLOW);
		serviceContext.setAttribute(
			"workflowDefinition" +
				DLFileEntryTypeConstants.FILE_ENTRY_TYPE_ID_ALL,
			"Single Approver@1");

		_dlAppLocalService.updateFolder(
			dlFolder.getFolderId(), dlFolder.getParentFolderId(),
			dlFolder.getName(), StringPool.BLANK, serviceContext);

		FileEntry fileEntry = _dlAppLocalService.addFileEntry(
			null, TestPropsValues.getUserId(), _group.getGroupId(),
			dlFolder.getFolderId(), StringUtil.randomString() + ".txt",
			ContentTypes.TEXT_PLAIN, TestDataConstants.TEST_BYTE_ARRAY, null,
			null, null, serviceContext);

		DLFileEntry dlFileEntry = (DLFileEntry)fileEntry.getModel();

		Role role = _roleLocalService.addRole(
			null, TestPropsValues.getUserId(), null, 0,
			RandomTestUtil.randomString(), null, null,
			RoleConstants.TYPE_REGULAR, null, serviceContext);

		_resourcePermissionLocalService.setResourcePermissions(
			_group.getCompanyId(), DLFileEntry.class.getName(),
			ResourceConstants.SCOPE_INDIVIDUAL,
			String.valueOf(dlFileEntry.getFileEntryId()), role.getRoleId(),
			new String[] {ActionKeys.VIEW});

		_userLocalService.addRoleUser(role.getRoleId(), _user.getUserId());

		_permissionChecker = PermissionCheckerFactoryUtil.create(_user);

		Assert.assertFalse(
			_dlFileEntryModelResourcePermission.contains(
				_permissionChecker, dlFileEntry, ActionKeys.VIEW));
	}

	@Test
	@TestInfo("LPD-121848")
	public void testContainsWithPendingLaterFileVersionAndRegularUser()
		throws Exception {

		DLFolder dlFolder = DLTestUtil.addDLFolder(_group.getGroupId());

		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext(_group.getGroupId());

		serviceContext.setAttribute(
			"restrictionType", DLFolderConstants.RESTRICTION_TYPE_WORKFLOW);
		serviceContext.setAttribute(
			"workflowDefinition" +
				DLFileEntryTypeConstants.FILE_ENTRY_TYPE_ID_ALL,
			"Single Approver@1");

		_dlAppLocalService.updateFolder(
			dlFolder.getFolderId(), dlFolder.getParentFolderId(),
			dlFolder.getName(), StringPool.BLANK, serviceContext);

		FileEntry fileEntry = _dlAppLocalService.addFileEntry(
			null, TestPropsValues.getUserId(), _group.getGroupId(),
			dlFolder.getFolderId(), StringUtil.randomString() + ".txt",
			ContentTypes.TEXT_PLAIN, TestDataConstants.TEST_BYTE_ARRAY, null,
			null, null, serviceContext);

		DLFileEntry dlFileEntry = (DLFileEntry)fileEntry.getModel();

		_dlFileEntryLocalService.updateStatus(
			TestPropsValues.getUserId(), dlFileEntry,
			dlFileEntry.getLatestFileVersion(true),
			WorkflowConstants.STATUS_APPROVED, serviceContext, new HashMap<>());

		fileEntry = _dlAppLocalService.updateFileEntry(
			TestPropsValues.getUserId(), fileEntry.getFileEntryId(),
			fileEntry.getFileName(), ContentTypes.TEXT_PLAIN,
			StringUtil.randomString(), StringUtil.randomString(),
			StringPool.BLANK, StringPool.BLANK, DLVersionNumberIncrease.MINOR,
			TestDataConstants.TEST_BYTE_ARRAY, null, null, null,
			serviceContext);

		dlFileEntry = _dlFileEntryLocalService.getDLFileEntry(
			fileEntry.getFileEntryId());

		Role role = _roleLocalService.addRole(
			null, TestPropsValues.getUserId(), null, 0,
			RandomTestUtil.randomString(), null, null,
			RoleConstants.TYPE_REGULAR, null, serviceContext);

		_resourcePermissionLocalService.setResourcePermissions(
			_group.getCompanyId(), DLFileEntry.class.getName(),
			ResourceConstants.SCOPE_INDIVIDUAL,
			String.valueOf(dlFileEntry.getFileEntryId()), role.getRoleId(),
			new String[] {ActionKeys.UPDATE, ActionKeys.VIEW});

		_userLocalService.addRoleUser(role.getRoleId(), _user.getUserId());

		_permissionChecker = PermissionCheckerFactoryUtil.create(_user);

		Assert.assertFalse(
			_dlFileEntryModelResourcePermission.contains(
				_permissionChecker, dlFileEntry, ActionKeys.UPDATE));
		Assert.assertTrue(
			_dlFileEntryModelResourcePermission.contains(
				_permissionChecker, dlFileEntry, ActionKeys.VIEW));
	}

	@Test
	public void testContainsWithScheduledFileEntryAndRegularUser()
		throws Exception {

		DLFileEntry dlFileEntry = _dlFileEntryLocalService.addFileEntry(
			null, TestPropsValues.getUserId(), _group.getGroupId(),
			_group.getGroupId(), DLFolderConstants.DEFAULT_PARENT_FOLDER_ID,
			StringUtil.randomString(), ContentTypes.TEXT_PLAIN,
			StringUtil.randomString(), StringUtil.randomString(),
			StringPool.BLANK, StringPool.BLANK, -1, new HashMap<>(), null,
			new ByteArrayInputStream(new byte[0]), 0,
			new Date(System.currentTimeMillis() + Time.MONTH),
			new Date(System.currentTimeMillis() + Time.YEAR), new Date(),
			_serviceContext);

		DLFileVersion dlFileVersion = dlFileEntry.getFileVersion();

		_dlFileEntryLocalService.updateStatus(
			TestPropsValues.getUserId(), dlFileVersion.getFileVersionId(),
			WorkflowConstants.STATUS_SCHEDULED, _serviceContext,
			new HashMap<>());

		Assert.assertFalse(
			_dlFileEntryModelResourcePermission.contains(
				_permissionChecker, dlFileEntry, ActionKeys.DOWNLOAD));
		Assert.assertFalse(
			_dlFileEntryModelResourcePermission.contains(
				_permissionChecker, dlFileEntry, ActionKeys.VIEW));
	}

	private void _clearPermissionChecksMap() {
		Map<Object, Object> permissionChecksMap =
			_permissionChecker.getPermissionChecksMap();

		permissionChecksMap.clear();
	}

	private void _removeResourcePermissions(
			DLFolder dlFolder, Group group, Role guestRole)
		throws Exception {

		_resourcePermissionLocalService.removeResourcePermission(
			group.getCompanyId(), DLFolder.class.getName(),
			ResourceConstants.SCOPE_INDIVIDUAL,
			String.valueOf(dlFolder.getFolderId()), guestRole.getRoleId(),
			ActionKeys.ACCESS);
		_resourcePermissionLocalService.removeResourcePermission(
			group.getCompanyId(), DLFolder.class.getName(),
			ResourceConstants.SCOPE_INDIVIDUAL,
			String.valueOf(dlFolder.getFolderId()), guestRole.getRoleId(),
			ActionKeys.VIEW);
	}

	@Inject
	private DLAppLocalService _dlAppLocalService;

	@Inject
	private DLFileEntryLocalService _dlFileEntryLocalService;

	@Inject(
		filter = "model.class.name=com.liferay.document.library.kernel.model.DLFileEntry"
	)
	private ModelResourcePermission<DLFileEntry>
		_dlFileEntryModelResourcePermission;

	@Inject
	private DLFolderLocalService _dlFolderLocalService;

	@Inject(
		filter = "model.class.name=com.liferay.document.library.kernel.model.DLFolder"
	)
	private ModelResourcePermission<DLFolder> _dlFolderModelResourcePermission;

	@DeleteAfterTestRun
	private Group _group;

	private PermissionChecker _permissionChecker;

	@Inject
	private ResourcePermissionLocalService _resourcePermissionLocalService;

	@Inject
	private RoleLocalService _roleLocalService;

	private ServiceContext _serviceContext;

	@DeleteAfterTestRun
	private User _user;

	@Inject
	private UserLocalService _userLocalService;

}