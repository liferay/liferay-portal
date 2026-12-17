/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.depot.internal.security.permission.wrapper.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.depot.constants.DepotConstants;
import com.liferay.depot.constants.DepotRolesConstants;
import com.liferay.depot.model.DepotEntry;
import com.liferay.depot.service.DepotEntryGroupRelLocalService;
import com.liferay.depot.service.DepotEntryLocalService;
import com.liferay.depot.test.util.DepotTestUtil;
import com.liferay.document.library.kernel.model.DLFileEntry;
import com.liferay.document.library.kernel.model.DLFolder;
import com.liferay.document.library.kernel.model.DLFolderConstants;
import com.liferay.document.library.kernel.service.DLAppLocalService;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.feature.flag.FeatureFlagManagerUtil;
import com.liferay.portal.kernel.model.Company;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.GroupConstants;
import com.liferay.portal.kernel.model.ResourceConstants;
import com.liferay.portal.kernel.model.Role;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.model.role.RoleConstants;
import com.liferay.portal.kernel.repository.model.FileEntry;
import com.liferay.portal.kernel.repository.model.Folder;
import com.liferay.portal.kernel.security.permission.ActionKeys;
import com.liferay.portal.kernel.security.permission.PermissionChecker;
import com.liferay.portal.kernel.security.permission.PermissionCheckerFactory;
import com.liferay.portal.kernel.service.GroupLocalService;
import com.liferay.portal.kernel.service.RoleLocalService;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.service.UserLocalService;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.rule.DeleteAfterTestRun;
import com.liferay.portal.kernel.test.util.CompanyTestUtil;
import com.liferay.portal.kernel.test.util.FeatureFlagTestUtil;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.RoleTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.util.ContentTypes;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.test.rule.FeatureFlag;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Cristina González
 */
@RunWith(Arquillian.class)
public class DepotPermissionCheckerWrapperTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@Before
	public void setUp() throws Exception {
		FeatureFlagTestUtil.invokeFeatureFlagListeners(
			TestPropsValues.getCompanyId(),
			FeatureFlagManagerUtil.isEnabled(
				TestPropsValues.getCompanyId(), "LPD-57283"),
			"LPD-57283");

		_group = GroupTestUtil.addGroup();
	}

	@Test
	public void testAssetLibraryAdminIsContentReviewer() throws Exception {
		DepotEntry depotEntry = _addDepotEntry(TestPropsValues.getUserId());

		DepotTestUtil.withAssetLibraryAdministrator(
			depotEntry,
			user -> {
				PermissionChecker permissionChecker =
					_permissionCheckerFactory.create(user);

				Assert.assertTrue(
					permissionChecker.isContentReviewer(
						depotEntry.getCompanyId(), depotEntry.getGroupId()));
			});
	}

	@Test
	public void testHasPermissionForADepotGroupDoesNotDelegateToDepotForUnsupportedPermissions()
		throws Exception {

		DepotEntry depotEntry = _addDepotEntry(TestPropsValues.getUserId());

		DepotTestUtil.withRegularUser(
			(user, role) -> {
				PermissionChecker permissionChecker =
					_permissionCheckerFactory.create(user);

				Assert.assertFalse(
					permissionChecker.hasPermission(
						depotEntry.getGroup(), Group.class.getName(),
						depotEntry.getGroupId(), ActionKeys.MANAGE_LAYOUTS));

				RoleTestUtil.addResourcePermission(
					role, Group.class.getName(),
					ResourceConstants.SCOPE_COMPANY,
					String.valueOf(TestPropsValues.getCompanyId()),
					ActionKeys.MANAGE_LAYOUTS);

				Assert.assertFalse(
					permissionChecker.hasPermission(
						depotEntry.getGroup(), Group.class.getName(),
						depotEntry.getGroupId(), ActionKeys.MANAGE_LAYOUTS));
			});
	}

	@Test
	public void testHasPermissionReturnsTrueForAssetLibraryOwners()
		throws Exception {

		DepotTestUtil.withRegularUser(
			(user, role) -> {
				DepotEntry depotEntry = _addDepotEntry(user.getUserId());

				PermissionChecker permissionChecker =
					_permissionCheckerFactory.create(user);

				Assert.assertTrue(
					permissionChecker.hasPermission(
						depotEntry.getGroup(), DLFileEntry.class.getName(),
						DLFileEntry.class.getName(), ActionKeys.UPDATE));
			});
	}

	@Test
	public void testHasPermissionWithDepotGroup() throws Exception {
		DepotEntry depotEntry = _addDepotEntry(TestPropsValues.getUserId());

		_testHasPermissionWithDepotGroup(ActionKeys.ASSIGN_MEMBERS, depotEntry);
		_testHasPermissionWithDepotGroup(
			ActionKeys.ASSIGN_USER_ROLES, depotEntry);
		_testHasPermissionWithDepotGroup(ActionKeys.VIEW, depotEntry);
		_testHasPermissionWithDepotGroup(ActionKeys.VIEW_MEMBERS, depotEntry);
		_testHasPermissionWithDepotGroup(
			ActionKeys.VIEW_SITE_ADMINISTRATION, depotEntry);
	}

	@Test
	@TestInfo("LPD-117654")
	public void testHasPermissionWithDepotGroupAndGroupPermissions()
		throws Exception {

		DepotEntry depotEntry = _addDepotEntry(TestPropsValues.getUserId());

		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext(depotEntry.getGroupId());

		serviceContext.setAddGroupPermissions(true);
		serviceContext.setAddGuestPermissions(false);

		Folder folder = _dlAppLocalService.addFolder(
			null, TestPropsValues.getUserId(), depotEntry.getGroupId(),
			DLFolderConstants.DEFAULT_PARENT_FOLDER_ID,
			StringUtil.randomString(), StringUtil.randomString(),
			serviceContext);

		FileEntry fileEntry = _dlAppLocalService.addFileEntry(
			null, TestPropsValues.getUserId(), depotEntry.getGroupId(),
			folder.getFolderId(), StringUtil.randomString(),
			ContentTypes.APPLICATION_OCTET_STREAM, StringUtil.randomString(),
			StringUtil.randomString(), StringUtil.randomString(),
			StringUtil.randomString(), new byte[0], null, null, null,
			serviceContext);

		PermissionChecker guestPermissionChecker =
			_permissionCheckerFactory.create(
				_userLocalService.getGuestUser(TestPropsValues.getCompanyId()));

		Assert.assertFalse(
			guestPermissionChecker.hasPermission(
				fileEntry.getGroupId(), DLFileEntry.class.getName(),
				fileEntry.getFileEntryId(), ActionKeys.VIEW));

		DepotTestUtil.withRegularUser(
			(user, role) -> {
				PermissionChecker permissionChecker =
					_permissionCheckerFactory.create(user);

				Assert.assertTrue(
					permissionChecker.hasPermission(
						fileEntry.getGroupId(), DLFileEntry.class.getName(),
						fileEntry.getFileEntryId(), ActionKeys.VIEW));
				Assert.assertTrue(
					permissionChecker.hasPermission(
						folder.getGroupId(), DLFolder.class.getName(),
						folder.getFolderId(), ActionKeys.ADD_DOCUMENT));
			});
	}

	@Test
	@TestInfo({"LPD-117654", "LPS-151756", "LPS-151760"})
	public void testHasPermissionWithDepotGroupAndStagingEnabled()
		throws Exception {

		DepotTestUtil.withLocalStagingEnabled(
			_addDepotEntry(TestPropsValues.getUserId()),
			stagingDepotEntry -> {
				_testHasPermissionWithDepotGroup(
					ActionKeys.PUBLISH_STAGING, stagingDepotEntry);
				_testHasPermissionWithDepotGroup(
					ActionKeys.VIEW_STAGING, stagingDepotEntry);
			});
	}

	@Test
	@TestInfo("LPD-120997")
	public void testHasPermissionWithRole() throws Exception {
		DepotEntry depotEntry = _addDepotEntry(TestPropsValues.getUserId());

		DepotTestUtil.withAssetLibraryAdministrator(
			depotEntry,
			user -> {
				PermissionChecker permissionChecker =
					_permissionCheckerFactory.create(user);

				Role role = _roleLocalService.getRole(
					TestPropsValues.getCompanyId(),
					DepotRolesConstants.ASSET_LIBRARY_MEMBER);

				Assert.assertTrue(
					permissionChecker.hasPermission(
						depotEntry.getGroupId(), Role.class.getName(),
						role.getRoleId(), ActionKeys.ASSIGN_MEMBERS));

				Assert.assertFalse(
					permissionChecker.hasPermission(
						0, Role.class.getName(), role.getRoleId(),
						ActionKeys.DELETE));
				Assert.assertFalse(
					permissionChecker.hasPermission(
						0, Role.class.getName(), role.getRoleId(),
						ActionKeys.UPDATE));

				Role ownerRole = _roleLocalService.getRole(
					TestPropsValues.getCompanyId(),
					DepotRolesConstants.ASSET_LIBRARY_OWNER);

				Assert.assertFalse(
					permissionChecker.hasPermission(
						depotEntry.getGroupId(), Role.class.getName(),
						ownerRole.getRoleId(), ActionKeys.ASSIGN_MEMBERS));
			});

		DepotTestUtil.withAssetLibraryAdministrator(
			depotEntry,
			user -> _testHasPermissionWithRole(
				depotEntry, DepotRolesConstants.ASSET_LIBRARY_MEMBER, user));
		DepotTestUtil.withAssetLibraryOwner(
			depotEntry,
			user -> _testHasPermissionWithRole(
				depotEntry, DepotRolesConstants.ASSET_LIBRARY_MEMBER, user));

		DepotEntry projectDepotEntry = _addProjectDepotEntry(
			TestPropsValues.getUserId());

		DepotTestUtil.withProjectManager(
			projectDepotEntry,
			user -> _testHasPermissionWithRole(
				projectDepotEntry, DepotRolesConstants.PROJECT_MANAGER, user));
	}

	@Test
	@TestInfo("LPD-118883")
	public void testHasPermissionWithRoleOfAnotherCompanyAndCMSAdministrator()
		throws Exception {

		_user = UserTestUtil.addUser();

		_roleLocalService.addUserRole(
			_user.getUserId(),
			_roleLocalService.getRole(
				TestPropsValues.getCompanyId(),
				RoleConstants.CMS_ADMINISTRATOR));

		PermissionChecker permissionChecker = _permissionCheckerFactory.create(
			_user);

		_company = CompanyTestUtil.addCompany();

		Role role = _roleLocalService.getRole(
			_company.getCompanyId(), DepotRolesConstants.ASSET_LIBRARY_MEMBER);

		_assertHasPermissionFails(
			permissionChecker, role, ActionKeys.ASSIGN_MEMBERS);
		_assertHasPermissionFails(permissionChecker, role, ActionKeys.DELETE);
		_assertHasPermissionFails(permissionChecker, role, ActionKeys.UPDATE);
		_assertHasPermissionFails(permissionChecker, role, ActionKeys.VIEW);
	}

	@Test
	public void testHasPermissionWithSiteAndAssetLibraryAdministrator()
		throws Exception {

		DepotEntry depotEntry = _addDepotEntry(TestPropsValues.getUserId());

		_connectedGroup = _addPrivateGroup();

		_depotEntryGroupRelLocalService.addDepotEntryGroupRel(
			depotEntry.getDepotEntryId(), _connectedGroup.getGroupId());

		_privateGroup = _addPrivateGroup();

		DepotTestUtil.withAssetLibraryAdministrator(
			depotEntry,
			user -> {
				PermissionChecker permissionChecker =
					_permissionCheckerFactory.create(user);

				Assert.assertTrue(
					permissionChecker.hasPermission(
						_connectedGroup.getGroupId(), Group.class.getName(),
						_connectedGroup.getGroupId(), ActionKeys.VIEW));

				Assert.assertFalse(
					permissionChecker.hasPermission(
						_privateGroup.getGroupId(), Group.class.getName(),
						_privateGroup.getGroupId(), ActionKeys.VIEW));
			});
	}

	@Test
	public void testHasPermissionWithSiteAndAssetLibraryOwner()
		throws Exception {

		DepotEntry depotEntry = _addDepotEntry(TestPropsValues.getUserId());

		_connectedGroup = _addPrivateGroup();

		_depotEntryGroupRelLocalService.addDepotEntryGroupRel(
			depotEntry.getDepotEntryId(), _connectedGroup.getGroupId());

		_privateGroup = _addPrivateGroup();

		DepotTestUtil.withAssetLibraryOwner(
			depotEntry,
			user -> {
				PermissionChecker permissionChecker =
					_permissionCheckerFactory.create(user);

				Assert.assertTrue(
					permissionChecker.hasPermission(
						_connectedGroup.getGroupId(), Group.class.getName(),
						_connectedGroup.getGroupId(), ActionKeys.VIEW));
				Assert.assertFalse(
					permissionChecker.hasPermission(
						_privateGroup.getGroupId(), Group.class.getName(),
						_privateGroup.getGroupId(), ActionKeys.VIEW));
			});
	}

	@Test
	public void testHasPermissionWithUserAndAssetLibraryAdministrator()
		throws Exception {

		_user = UserTestUtil.addUser();

		DepotEntry depotEntry = _addDepotEntry(TestPropsValues.getUserId());

		DepotTestUtil.withAssetLibraryMember(
			depotEntry,
			assetLibraryMemberUser ->
				DepotTestUtil.withAssetLibraryAdministrator(
					depotEntry,
					user -> {
						PermissionChecker permissionChecker =
							_permissionCheckerFactory.create(user);

						Assert.assertFalse(
							permissionChecker.hasPermission(
								null, User.class.getName(), _user.getUserId(),
								ActionKeys.DELETE));
						Assert.assertFalse(
							permissionChecker.hasPermission(
								null, User.class.getName(), _user.getUserId(),
								ActionKeys.IMPERSONATE));
						Assert.assertFalse(
							permissionChecker.hasPermission(
								null, User.class.getName(), _user.getUserId(),
								ActionKeys.UPDATE));
						Assert.assertFalse(
							permissionChecker.hasPermission(
								null, User.class.getName(), _user.getUserId(),
								ActionKeys.VIEW));
						Assert.assertFalse(
							permissionChecker.hasPermission(
								depotEntry.getGroupId(), User.class.getName(),
								_user.getUserId(), ActionKeys.VIEW));
						Assert.assertTrue(
							permissionChecker.hasPermission(
								null, User.class.getName(),
								assetLibraryMemberUser.getUserId(),
								ActionKeys.VIEW));
						Assert.assertTrue(
							permissionChecker.hasPermission(
								depotEntry.getGroupId(), User.class.getName(),
								assetLibraryMemberUser.getUserId(),
								ActionKeys.VIEW));
					}));
	}

	@Test
	public void testHasPermissionsWithDepotGroupAndAssetLibraryAdmin()
		throws Exception {

		DepotEntry depotEntry = _addDepotEntry(TestPropsValues.getUserId());

		DepotTestUtil.withAssetLibraryAdministrator(
			depotEntry,
			user -> {
				PermissionChecker permissionChecker =
					_permissionCheckerFactory.create(user);

				Assert.assertTrue(
					permissionChecker.hasPermission(
						depotEntry.getGroup(), Group.class.getName(),
						depotEntry.getGroupId(), ActionKeys.ASSIGN_MEMBERS));
				Assert.assertTrue(
					permissionChecker.hasPermission(
						depotEntry.getGroup(), Group.class.getName(),
						depotEntry.getGroupId(), ActionKeys.DELETE));
				Assert.assertTrue(
					permissionChecker.hasPermission(
						depotEntry.getGroup(), Group.class.getName(),
						depotEntry.getGroupId(), ActionKeys.UPDATE));
				Assert.assertTrue(
					permissionChecker.hasPermission(
						depotEntry.getGroup(), Group.class.getName(),
						depotEntry.getGroupId(), ActionKeys.VIEW));
				Assert.assertTrue(
					permissionChecker.hasPermission(
						depotEntry.getGroup(), Group.class.getName(),
						depotEntry.getGroupId(), ActionKeys.VIEW_MEMBERS));
				Assert.assertTrue(
					permissionChecker.hasPermission(
						depotEntry.getGroup(), Group.class.getName(),
						depotEntry.getGroupId(),
						ActionKeys.VIEW_SITE_ADMINISTRATION));
			});
	}

	@FeatureFlag("LPD-57283")
	@Test
	public void testHasPermissionsWithDepotGroupAndDesignLibraryAdministrator()
		throws Exception {

		DepotEntry depotEntry = _addDesignLibraryDepotEntry(
			TestPropsValues.getUserId());

		DepotTestUtil.withDesignLibraryAdministrator(
			depotEntry,
			user -> {
				PermissionChecker permissionChecker =
					_permissionCheckerFactory.create(user);

				Assert.assertTrue(
					permissionChecker.hasPermission(
						depotEntry.getGroup(), Group.class.getName(),
						depotEntry.getGroupId(), ActionKeys.ASSIGN_MEMBERS));
				Assert.assertTrue(
					permissionChecker.hasPermission(
						depotEntry.getGroup(), Group.class.getName(),
						depotEntry.getGroupId(), ActionKeys.UPDATE));
				Assert.assertTrue(
					permissionChecker.hasPermission(
						depotEntry.getGroup(), Group.class.getName(),
						depotEntry.getGroupId(), ActionKeys.VIEW));
				Assert.assertTrue(
					permissionChecker.hasPermission(
						depotEntry.getGroup(), Group.class.getName(),
						depotEntry.getGroupId(), ActionKeys.VIEW_MEMBERS));
			});
	}

	@Test
	public void testHasPermissionsWithDepotGroupAndProjectManager()
		throws Exception {

		DepotEntry depotEntry = _addProjectDepotEntry(
			TestPropsValues.getUserId());

		DepotTestUtil.withProjectManager(
			depotEntry,
			user -> {
				PermissionChecker permissionChecker =
					_permissionCheckerFactory.create(user);

				Assert.assertTrue(
					permissionChecker.hasPermission(
						depotEntry.getGroup(), Group.class.getName(),
						depotEntry.getGroupId(), ActionKeys.ASSIGN_MEMBERS));
				Assert.assertTrue(
					permissionChecker.hasPermission(
						depotEntry.getGroup(), Group.class.getName(),
						depotEntry.getGroupId(), ActionKeys.UPDATE));
				Assert.assertTrue(
					permissionChecker.hasPermission(
						depotEntry.getGroup(), Group.class.getName(),
						depotEntry.getGroupId(), ActionKeys.VIEW));
				Assert.assertTrue(
					permissionChecker.hasPermission(
						depotEntry.getGroup(), Group.class.getName(),
						depotEntry.getGroupId(), ActionKeys.VIEW_MEMBERS));
			});
	}

	@Test
	public void testHasStagingPermissionReturnsTrueForAssetLibraryOwners()
		throws Exception {

		DepotTestUtil.withRegularUser(
			(user, role) -> DepotTestUtil.withLocalStagingEnabled(
				_addDepotEntry(user.getUserId()),
				stagingDepotEntry -> {
					PermissionChecker permissionChecker =
						_permissionCheckerFactory.create(user);

					Assert.assertTrue(
						permissionChecker.hasPermission(
							stagingDepotEntry.getGroup(), Group.class.getName(),
							Group.class.getName(), ActionKeys.PUBLISH_STAGING));
				}));
	}

	@Test
	public void testIsContentReviewerWithAssetLibraryAdministrator()
		throws Exception {

		DepotEntry depotEntry = _addDepotEntry(TestPropsValues.getUserId());

		DepotTestUtil.withAssetLibraryAdministrator(
			depotEntry,
			user -> {
				PermissionChecker permissionChecker =
					_permissionCheckerFactory.create(user);

				Assert.assertTrue(
					permissionChecker.isContentReviewer(
						user.getCompanyId(), depotEntry.getGroupId()));
			});
	}

	@Test
	public void testIsContentReviewerWithAssetLibraryContentReviewer()
		throws Exception {

		DepotEntry depotEntry = _addDepotEntry(TestPropsValues.getUserId());

		DepotTestUtil.withAssetLibraryContentReviewer(
			depotEntry,
			user -> {
				PermissionChecker permissionChecker =
					_permissionCheckerFactory.create(user);

				Assert.assertTrue(
					permissionChecker.isContentReviewer(
						user.getCompanyId(), depotEntry.getGroupId()));
			});
	}

	@FeatureFlag("LPD-57283")
	@Test
	public void testIsContentReviewerWithDesignLibraryContentReviewer()
		throws Exception {

		DepotEntry depotEntry = _addDesignLibraryDepotEntry(
			TestPropsValues.getUserId());

		DepotTestUtil.withDesignLibraryContentReviewer(
			depotEntry,
			user -> {
				PermissionChecker permissionChecker =
					_permissionCheckerFactory.create(user);

				Assert.assertTrue(
					permissionChecker.isContentReviewer(
						user.getCompanyId(), depotEntry.getGroupId()));
			});
	}

	@Test
	public void testIsContentReviewerWithStagingEnabled() throws Exception {
		DepotEntry depotEntry = _addDepotEntry(TestPropsValues.getUserId());

		DepotTestUtil.withLocalStagingEnabled(
			depotEntry,
			stagingDepotEntry -> DepotTestUtil.withAssetLibraryContentReviewer(
				depotEntry,
				user -> {
					PermissionChecker permissionChecker =
						_permissionCheckerFactory.create(user);

					Assert.assertTrue(
						permissionChecker.isContentReviewer(
							user.getCompanyId(),
							stagingDepotEntry.getGroupId()));
				}));
	}

	@Test
	public void testIsGroupAdminWithDepotGroupAndAssetLibraryMember()
		throws Exception {

		DepotEntry depotEntry = _addDepotEntry(TestPropsValues.getUserId());

		DepotTestUtil.withRegularUser(
			(user, role) -> {
				_userLocalService.addGroupUsers(
					depotEntry.getGroupId(), new long[] {user.getUserId()});

				PermissionChecker permissionChecker =
					_permissionCheckerFactory.create(user);

				Assert.assertFalse(
					permissionChecker.isGroupAdmin(depotEntry.getGroupId()));
			});
	}

	@Test
	public void testIsGroupAdminWithDepotGroupAndAssetLibraryOwner()
		throws Exception {

		DepotTestUtil.withRegularUser(
			(user, role) -> {
				DepotEntry depotEntry = _addDepotEntry(user.getUserId());

				PermissionChecker permissionChecker =
					_permissionCheckerFactory.create(user);

				Assert.assertTrue(
					permissionChecker.isGroupAdmin(depotEntry.getGroupId()));
			});
	}

	@FeatureFlag("LPD-57283")
	@Test
	public void testIsGroupAdminWithDepotGroupAndDesignLibraryAdministrator()
		throws Exception {

		DepotEntry depotEntry = _addDesignLibraryDepotEntry(
			TestPropsValues.getUserId());

		DepotTestUtil.withDesignLibraryAdministrator(
			depotEntry,
			user -> {
				PermissionChecker permissionChecker =
					_permissionCheckerFactory.create(user);

				Assert.assertTrue(
					permissionChecker.isGroupAdmin(depotEntry.getGroupId()));
			});
	}

	@Test
	public void testIsGroupAdminWithDepotGroupAndProjectManager()
		throws Exception {

		DepotEntry depotEntry = _addProjectDepotEntry(
			TestPropsValues.getUserId());

		DepotTestUtil.withProjectManager(
			depotEntry,
			user -> {
				PermissionChecker permissionChecker =
					_permissionCheckerFactory.create(user);

				Assert.assertTrue(
					permissionChecker.isGroupAdmin(depotEntry.getGroupId()));
			});
	}

	@Test
	public void testIsGroupAdminWithGroup0AndNoOmniadmin() throws Exception {
		DepotTestUtil.withRegularUser(
			(user, role) -> {
				PermissionChecker permissionChecker =
					_permissionCheckerFactory.create(user);

				Assert.assertFalse(permissionChecker.isGroupAdmin(0));
			});
	}

	@Test
	public void testIsGroupAdminWithGuestUser() throws PortalException {
		User user = _userLocalService.getGuestUser(
			TestPropsValues.getCompanyId());

		PermissionChecker permissionChecker = _permissionCheckerFactory.create(
			user);

		Assert.assertFalse(
			permissionChecker.isGroupAdmin(TestPropsValues.getGroupId()));
	}

	@Test
	public void testIsGroupAdminWithOmniadmin() throws PortalException {
		PermissionChecker permissionChecker = _permissionCheckerFactory.create(
			TestPropsValues.getUser());

		Assert.assertTrue(permissionChecker.isGroupAdmin(0));
	}

	@Test
	public void testIsGroupAdminWithSiteOwner() throws PortalException {
		PermissionChecker permissionChecker = _permissionCheckerFactory.create(
			TestPropsValues.getUser());

		Assert.assertTrue(
			permissionChecker.isGroupAdmin(TestPropsValues.getGroupId()));
	}

	@Test
	public void testIsGroupAdminWithStagingEnabled() throws Exception {
		DepotEntry depotEntry = _addDepotEntry(TestPropsValues.getUserId());

		DepotTestUtil.withLocalStagingEnabled(
			depotEntry,
			stagingDepotEntry -> DepotTestUtil.withAssetLibraryAdministrator(
				depotEntry,
				user -> {
					PermissionChecker permissionChecker =
						_permissionCheckerFactory.create(user);

					Assert.assertTrue(
						permissionChecker.isGroupAdmin(
							stagingDepotEntry.getGroupId()));
				}));
	}

	@Test
	public void testIsGroupMemberWithDepotGroupAndAssetLibraryAdmin()
		throws Exception {

		DepotEntry depotEntry = _addDepotEntry(TestPropsValues.getUserId());

		DepotTestUtil.withAssetLibraryAdministrator(
			depotEntry,
			user -> {
				PermissionChecker permissionChecker =
					_permissionCheckerFactory.create(user);

				Assert.assertTrue(
					permissionChecker.isGroupMember(depotEntry.getGroupId()));
			});
	}

	@Test
	public void testIsGroupMemberWithDepotGroupAndAssetLibraryMember()
		throws Exception {

		DepotEntry depotEntry = _addDepotEntry(TestPropsValues.getUserId());

		DepotTestUtil.withRegularUser(
			(user, role) -> {
				_userLocalService.addGroupUsers(
					depotEntry.getGroupId(), new long[] {user.getUserId()});

				PermissionChecker permissionChecker =
					_permissionCheckerFactory.create(user);

				Assert.assertTrue(
					permissionChecker.isGroupMember(depotEntry.getGroupId()));
			});
	}

	@Test
	public void testIsGroupMemberWithDepotGroupAndAssetLibraryOwner()
		throws Exception {

		DepotTestUtil.withRegularUser(
			(user, role) -> {
				DepotEntry depotEntry = _addDepotEntry(user.getUserId());

				PermissionChecker permissionChecker =
					_permissionCheckerFactory.create(user);

				Assert.assertTrue(
					permissionChecker.isGroupMember(depotEntry.getGroupId()));
			});
	}

	@FeatureFlag("LPD-57283")
	@Test
	public void testIsGroupMemberWithDepotGroupAndDesignLibraryMember()
		throws Exception {

		DepotEntry depotEntry = _addDesignLibraryDepotEntry(
			TestPropsValues.getUserId());

		DepotTestUtil.withDesignLibraryMember(
			depotEntry,
			user -> {
				PermissionChecker permissionChecker =
					_permissionCheckerFactory.create(user);

				Assert.assertTrue(
					permissionChecker.isGroupMember(depotEntry.getGroupId()));
			});
	}

	@Test
	public void testIsGroupMemberWithDepotGroupAndProjectMember()
		throws Exception {

		DepotEntry depotEntry = _addProjectDepotEntry(
			TestPropsValues.getUserId());

		DepotTestUtil.withProjectMember(
			depotEntry,
			user -> {
				PermissionChecker permissionChecker =
					_permissionCheckerFactory.create(user);

				Assert.assertTrue(
					permissionChecker.isGroupMember(depotEntry.getGroupId()));
			});
	}

	@Test
	public void testIsGroupMemberWithGroup0AndNoOmniadmin() throws Exception {
		DepotTestUtil.withRegularUser(
			(user, role) -> {
				PermissionChecker permissionChecker =
					_permissionCheckerFactory.create(user);

				Assert.assertFalse(permissionChecker.isGroupMember(0));
			});
	}

	@Test
	public void testIsGroupMemberWithGuestUser() throws PortalException {
		User user = _userLocalService.getGuestUser(
			TestPropsValues.getCompanyId());

		PermissionChecker permissionChecker = _permissionCheckerFactory.create(
			user);

		Assert.assertFalse(
			permissionChecker.isGroupMember(TestPropsValues.getGroupId()));
	}

	@Test
	public void testIsGroupMemberWithOmniadmin() throws PortalException {
		PermissionChecker permissionChecker = _permissionCheckerFactory.create(
			TestPropsValues.getUser());

		Assert.assertFalse(permissionChecker.isGroupMember(0));
	}

	@Test
	public void testIsGroupMemberWithSiteOwner() throws PortalException {
		PermissionChecker permissionChecker = _permissionCheckerFactory.create(
			TestPropsValues.getUser());

		Assert.assertTrue(
			permissionChecker.isGroupMember(TestPropsValues.getGroupId()));
	}

	@Test
	public void testIsGroupMemberWithStagingEnabled() throws Exception {
		DepotEntry depotEntry = _addDepotEntry(TestPropsValues.getUserId());

		DepotTestUtil.withLocalStagingEnabled(
			depotEntry,
			stagingDepotEntry -> DepotTestUtil.withRegularUser(
				(user, role) -> {
					_userLocalService.addGroupUsers(
						depotEntry.getGroupId(), new long[] {user.getUserId()});

					PermissionChecker permissionChecker =
						_permissionCheckerFactory.create(user);

					Assert.assertTrue(
						permissionChecker.isGroupMember(
							stagingDepotEntry.getGroupId()));
				}));
	}

	@Test
	public void testIsGroupOwnerWithDepotGroupAndAssetLibraryAdmin()
		throws Exception {

		DepotEntry depotEntry = _addDepotEntry(TestPropsValues.getUserId());

		DepotTestUtil.withAssetLibraryAdministrator(
			depotEntry,
			user -> {
				PermissionChecker permissionChecker =
					_permissionCheckerFactory.create(user);

				Assert.assertFalse(
					permissionChecker.isGroupOwner(depotEntry.getGroupId()));
			});
	}

	@Test
	public void testIsGroupOwnerWithDepotGroupAndAssetLibraryMember()
		throws Exception {

		DepotEntry depotEntry = _addDepotEntry(TestPropsValues.getUserId());

		DepotTestUtil.withRegularUser(
			(user, role) -> {
				_userLocalService.addGroupUsers(
					depotEntry.getGroupId(), new long[] {user.getUserId()});

				PermissionChecker permissionChecker =
					_permissionCheckerFactory.create(user);

				Assert.assertFalse(
					permissionChecker.isGroupOwner(depotEntry.getGroupId()));
			});
	}

	@Test
	public void testIsGroupOwnerWithDepotGroupAndAssetLibraryOwner()
		throws Exception {

		DepotTestUtil.withRegularUser(
			(user, role) -> {
				DepotEntry depotEntry = _addDepotEntry(user.getUserId());

				PermissionChecker permissionChecker =
					_permissionCheckerFactory.create(user);

				Assert.assertTrue(
					permissionChecker.isGroupOwner(depotEntry.getGroupId()));
			});
	}

	@FeatureFlag("LPD-57283")
	@Test
	public void testIsGroupOwnerWithDepotGroupAndDesignLibraryOwner()
		throws Exception {

		DepotEntry depotEntry = _addDesignLibraryDepotEntry(
			TestPropsValues.getUserId());

		DepotTestUtil.withDesignLibraryOwner(
			depotEntry,
			user -> {
				PermissionChecker permissionChecker =
					_permissionCheckerFactory.create(user);

				Assert.assertTrue(
					permissionChecker.isGroupOwner(depotEntry.getGroupId()));
			});
	}

	@Test
	public void testIsGroupOwnerWithGroup0AndNoOmniadmin() throws Exception {
		DepotTestUtil.withRegularUser(
			(user, role) -> {
				PermissionChecker permissionChecker =
					_permissionCheckerFactory.create(user);

				Assert.assertFalse(permissionChecker.isGroupOwner(0));
			});
	}

	@Test
	public void testIsGroupOwnerWithGuestUser() throws PortalException {
		User user = _userLocalService.getGuestUser(
			TestPropsValues.getCompanyId());

		PermissionChecker permissionChecker = _permissionCheckerFactory.create(
			user);

		Assert.assertFalse(
			permissionChecker.isGroupOwner(TestPropsValues.getGroupId()));
	}

	@Test
	public void testIsGroupOwnerWithOmniadmin() throws PortalException {
		PermissionChecker permissionChecker = _permissionCheckerFactory.create(
			TestPropsValues.getUser());

		Assert.assertTrue(permissionChecker.isGroupOwner(0));
	}

	@Test
	public void testIsGroupOwnerWithSiteOwner() throws PortalException {
		PermissionChecker permissionChecker = _permissionCheckerFactory.create(
			TestPropsValues.getUser());

		Assert.assertTrue(
			permissionChecker.isGroupOwner(TestPropsValues.getGroupId()));
	}

	@Test
	public void testIsGroupOwnerWithStagingEnabled() throws Exception {
		DepotTestUtil.withRegularUser(
			(user, role) -> DepotTestUtil.withLocalStagingEnabled(
				_addDepotEntry(user.getUserId()),
				stagingDepotEntry -> {
					PermissionChecker permissionChecker =
						_permissionCheckerFactory.create(user);

					Assert.assertTrue(
						permissionChecker.isGroupOwner(
							stagingDepotEntry.getGroupId()));
				}));
	}

	@Test
	public void testNonconnectedSiteMemberDoesNotHaveDepotConnectedSiteMemberUpdatePermission()
		throws Exception {

		DepotEntry depotEntry = _addDepotEntry(TestPropsValues.getUserId());

		FileEntry fileEntry = _addFileEntry(depotEntry);

		DepotTestUtil.withAssetLibraryPermissions(
			depotEntry, DepotRolesConstants.ASSET_LIBRARY_CONNECTED_SITE_MEMBER,
			DLFileEntry.class.getName(), ActionKeys.UPDATE,
			() -> DepotTestUtil.withGroupPermissions(
				_group, RoleConstants.SITE_MEMBER, DLFileEntry.class.getName(),
				ActionKeys.UPDATE,
				() -> DepotTestUtil.withSiteMember(
					_group,
					user -> {
						PermissionChecker permissionChecker =
							_permissionCheckerFactory.create(user);

						Assert.assertFalse(
							permissionChecker.hasPermission(
								fileEntry.getGroupId(),
								DLFileEntry.class.getName(),
								fileEntry.getFileEntryId(), ActionKeys.UPDATE));
					})));
	}

	@Test
	public void testProjectManagerDoesNotHaveAssignMembersPermissionOnAssetLibraryOwnerRole()
		throws Exception {

		DepotEntry depotEntry = _addProjectDepotEntry(
			TestPropsValues.getUserId());

		DepotTestUtil.withProjectManager(
			depotEntry,
			user -> {
				PermissionChecker permissionChecker =
					_permissionCheckerFactory.create(user);

				Role role = _roleLocalService.getRole(
					TestPropsValues.getCompanyId(),
					DepotRolesConstants.ASSET_LIBRARY_OWNER);

				Assert.assertFalse(
					permissionChecker.hasPermission(
						depotEntry.getGroupId(), Role.class.getName(),
						role.getRoleId(), ActionKeys.ASSIGN_MEMBERS));
			});
	}

	@Test
	public void testProjectManagerHasAssignMembersPermissionOnProjectManagerRole()
		throws Exception {

		DepotEntry depotEntry = _addProjectDepotEntry(
			TestPropsValues.getUserId());

		DepotTestUtil.withProjectManager(
			depotEntry,
			user -> {
				PermissionChecker permissionChecker =
					_permissionCheckerFactory.create(user);

				Role role = _roleLocalService.getRole(
					TestPropsValues.getCompanyId(),
					DepotRolesConstants.PROJECT_MANAGER);

				Assert.assertTrue(
					permissionChecker.hasPermission(
						depotEntry.getGroupId(), Role.class.getName(),
						role.getRoleId(), ActionKeys.ASSIGN_MEMBERS));
			});
	}

	@Test
	public void testSiteMemberDoesNotHaveDepotConnectedSiteMemberUpdatePermission()
		throws Exception {

		DepotEntry depotEntry = _addDepotEntry(TestPropsValues.getUserId());

		_depotEntryGroupRelLocalService.addDepotEntryGroupRel(
			depotEntry.getDepotEntryId(), _group.getGroupId());

		FileEntry fileEntry = _addFileEntry(depotEntry);

		DepotTestUtil.withAssetLibraryPermissions(
			depotEntry, DepotRolesConstants.ASSET_LIBRARY_CONNECTED_SITE_MEMBER,
			DLFileEntry.class.getName(), ActionKeys.VIEW,
			() -> DepotTestUtil.withGroupPermissions(
				_group, RoleConstants.SITE_MEMBER, DLFileEntry.class.getName(),
				ActionKeys.UPDATE,
				() -> DepotTestUtil.withSiteMember(
					_group,
					user -> {
						PermissionChecker permissionChecker =
							_permissionCheckerFactory.create(user);

						Assert.assertFalse(
							permissionChecker.hasPermission(
								fileEntry.getGroupId(),
								DLFileEntry.class.getName(),
								fileEntry.getFileEntryId(), ActionKeys.UPDATE));
					})));
	}

	@Test
	public void testSiteMemberHasDepotConnectedSiteMemberUpdatePermission()
		throws Exception {

		DepotEntry depotEntry = _addDepotEntry(TestPropsValues.getUserId());

		_depotEntryGroupRelLocalService.addDepotEntryGroupRel(
			depotEntry.getDepotEntryId(), _group.getGroupId());

		FileEntry fileEntry = _addFileEntry(depotEntry);

		DepotTestUtil.withAssetLibraryPermissions(
			depotEntry, DepotRolesConstants.ASSET_LIBRARY_CONNECTED_SITE_MEMBER,
			DLFileEntry.class.getName(), ActionKeys.UPDATE,
			() -> DepotTestUtil.withGroupPermissions(
				_group, RoleConstants.SITE_MEMBER, DLFileEntry.class.getName(),
				ActionKeys.UPDATE,
				() -> DepotTestUtil.withSiteMember(
					_group,
					user -> {
						PermissionChecker permissionChecker =
							_permissionCheckerFactory.create(user);

						Assert.assertTrue(
							permissionChecker.hasPermission(
								fileEntry.getGroupId(),
								DLFileEntry.class.getName(),
								fileEntry.getFileEntryId(), ActionKeys.UPDATE));
					})));
	}

	private DepotEntry _addDepotEntry(long userId) throws PortalException {
		DepotEntry depotEntry = _depotEntryLocalService.addDepotEntry(
			userId,
			HashMapBuilder.put(
				LocaleUtil.getDefault(), RandomTestUtil.randomString()
			).build(),
			Collections.emptyMap(), DepotConstants.TYPE_ASSET_LIBRARY,
			ServiceContextTestUtil.getServiceContext(
				TestPropsValues.getGroupId(), userId));

		_depotEntries.add(depotEntry);

		return depotEntry;
	}

	private DepotEntry _addDesignLibraryDepotEntry(long userId)
		throws Exception {

		DepotEntry depotEntry = _depotEntryLocalService.addDepotEntry(
			userId,
			HashMapBuilder.put(
				LocaleUtil.getDefault(), RandomTestUtil.randomString()
			).build(),
			Collections.emptyMap(), DepotConstants.TYPE_DESIGN_LIBRARY,
			ServiceContextTestUtil.getServiceContext(
				TestPropsValues.getGroupId(), userId));

		_depotEntries.add(depotEntry);

		return depotEntry;
	}

	private FileEntry _addFileEntry(DepotEntry depotEntry) throws Exception {
		return _dlAppLocalService.addFileEntry(
			null, TestPropsValues.getUserId(), depotEntry.getGroupId(),
			DLFolderConstants.DEFAULT_PARENT_FOLDER_ID,
			StringUtil.randomString(), ContentTypes.APPLICATION_OCTET_STREAM,
			StringUtil.randomString(), StringUtil.randomString(),
			StringUtil.randomString(), StringUtil.randomString(), new byte[0],
			null, null, null,
			ServiceContextTestUtil.getServiceContext(_group.getGroupId()));
	}

	private Group _addPrivateGroup() throws Exception {
		Group group = GroupTestUtil.addGroup();

		group.setType(GroupConstants.TYPE_SITE_PRIVATE);

		return _groupLocalService.updateGroup(group);
	}

	private DepotEntry _addProjectDepotEntry(long userId) throws Exception {
		DepotEntry depotEntry = _depotEntryLocalService.addDepotEntry(
			userId,
			HashMapBuilder.put(
				LocaleUtil.getDefault(), RandomTestUtil.randomString()
			).build(),
			Collections.emptyMap(), DepotConstants.TYPE_PROJECT,
			ServiceContextTestUtil.getServiceContext(
				TestPropsValues.getGroupId(), userId));

		_depotEntries.add(depotEntry);

		return depotEntry;
	}

	private void _assertHasPermissionFails(
		PermissionChecker permissionChecker, Role role, String actionId) {

		try {
			permissionChecker.hasPermission(
				0, Role.class.getName(), role.getRoleId(), actionId);

			Assert.fail();
		}
		catch (IllegalArgumentException illegalArgumentException) {
			String message = illegalArgumentException.getMessage();

			Assert.assertTrue(
				message.startsWith(
					"Someone may be trying to circumvent the permission " +
						"checker"));
		}
	}

	private void _testHasPermissionWithDepotGroup(
			String actionId, DepotEntry depotEntry)
		throws Exception {

		DepotTestUtil.withRegularUser(
			(user, role) -> {
				PermissionChecker permissionChecker =
					_permissionCheckerFactory.create(user);

				Assert.assertFalse(
					permissionChecker.hasPermission(
						depotEntry.getGroup(), Group.class.getName(),
						depotEntry.getGroupId(), actionId));

				RoleTestUtil.addResourcePermission(
					role, Group.class.getName(),
					ResourceConstants.SCOPE_COMPANY,
					String.valueOf(TestPropsValues.getCompanyId()), actionId);

				Assert.assertFalse(
					permissionChecker.hasPermission(
						depotEntry.getGroup(), Group.class.getName(),
						depotEntry.getGroupId(), actionId));

				RoleTestUtil.addResourcePermission(
					role, DepotEntry.class.getName(),
					ResourceConstants.SCOPE_COMPANY,
					String.valueOf(TestPropsValues.getCompanyId()), actionId);

				Assert.assertTrue(
					permissionChecker.hasPermission(
						depotEntry.getGroup(), Group.class.getName(),
						depotEntry.getGroupId(), actionId));
			});
	}

	private void _testHasPermissionWithRole(
			DepotEntry depotEntry, String roleName, User user)
		throws Exception {

		PermissionChecker permissionChecker = _permissionCheckerFactory.create(
			user);
		Role role = _roleLocalService.getRole(
			TestPropsValues.getCompanyId(), roleName);

		Assert.assertFalse(
			permissionChecker.hasPermission(
				0, Role.class.getName(), role.getRoleId(),
				ActionKeys.ASSIGN_MEMBERS));
		Assert.assertTrue(
			permissionChecker.hasPermission(
				0, Role.class.getName(), role.getRoleId(), ActionKeys.VIEW));
		Assert.assertTrue(
			permissionChecker.hasPermission(
				depotEntry.getGroupId(), Role.class.getName(), role.getRoleId(),
				ActionKeys.ASSIGN_MEMBERS));
	}

	@DeleteAfterTestRun
	private Company _company;

	@DeleteAfterTestRun
	private Group _connectedGroup;

	@DeleteAfterTestRun
	private final List<DepotEntry> _depotEntries = new ArrayList<>();

	@Inject
	private DepotEntryGroupRelLocalService _depotEntryGroupRelLocalService;

	@Inject
	private DepotEntryLocalService _depotEntryLocalService;

	@Inject
	private DLAppLocalService _dlAppLocalService;

	@DeleteAfterTestRun
	private Group _group;

	@Inject
	private GroupLocalService _groupLocalService;

	@Inject
	private PermissionCheckerFactory _permissionCheckerFactory;

	@DeleteAfterTestRun
	private Group _privateGroup;

	@Inject
	private RoleLocalService _roleLocalService;

	@DeleteAfterTestRun
	private User _user;

	@Inject
	private UserLocalService _userLocalService;

}