/**
 * SPDX-FileCopyrightText: (c) 2023 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.depot.service.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.asset.kernel.model.AssetCategory;
import com.liferay.asset.kernel.model.AssetVocabulary;
import com.liferay.asset.kernel.service.AssetCategoryLocalService;
import com.liferay.asset.kernel.service.AssetTagLocalService;
import com.liferay.asset.kernel.service.AssetVocabularyLocalService;
import com.liferay.depot.constants.DepotConstants;
import com.liferay.depot.group.provider.SiteConnectedGroupGroupProvider;
import com.liferay.depot.model.DepotEntry;
import com.liferay.depot.service.DepotEntryGroupRelLocalService;
import com.liferay.depot.service.DepotEntryLocalService;
import com.liferay.document.library.kernel.model.DLFileEntry;
import com.liferay.document.library.kernel.model.DLFileEntryConstants;
import com.liferay.document.library.kernel.model.DLFileEntryTypeConstants;
import com.liferay.document.library.kernel.model.DLFolder;
import com.liferay.document.library.kernel.model.DLFolderConstants;
import com.liferay.document.library.kernel.service.DLAppService;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.ResourceConstants;
import com.liferay.portal.kernel.model.Role;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.model.role.RoleConstants;
import com.liferay.portal.kernel.repository.model.FileEntry;
import com.liferay.portal.kernel.repository.model.Folder;
import com.liferay.portal.kernel.security.permission.ActionKeys;
import com.liferay.portal.kernel.security.permission.PermissionCheckerFactoryUtil;
import com.liferay.portal.kernel.security.permission.resource.ModelResourcePermission;
import com.liferay.portal.kernel.service.GroupLocalService;
import com.liferay.portal.kernel.service.ResourcePermissionLocalService;
import com.liferay.portal.kernel.service.RoleLocalService;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.service.UserLocalService;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.rule.DeleteAfterTestRun;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.util.ArrayUtil;
import com.liferay.portal.kernel.util.ContentTypes;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Alicia García
 */
@RunWith(Arquillian.class)
public class
	DepotEntryDLAppServiceWhenCopyingWithAssetCategoriesAndAssetTagsTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@Before
	public void setUp() throws Exception {
		_depotEntry = _addDepotEntry();

		_depotGroup = _groupLocalService.getGroup(_depotEntry.getGroupId());

		_depotParentFolder = _dlAppService.addFolder(
			null, _depotGroup.getGroupId(),
			DLFolderConstants.DEFAULT_PARENT_FOLDER_ID, "Test Folder",
			RandomTestUtil.randomString(),
			ServiceContextTestUtil.getServiceContext(
				_depotGroup.getGroupId(), TestPropsValues.getUserId()));

		_group = GroupTestUtil.addGroup();

		_groupParentFolder = _dlAppService.addFolder(
			null, _group.getGroupId(),
			DLFolderConstants.DEFAULT_PARENT_FOLDER_ID, "Target Test Folder",
			RandomTestUtil.randomString(),
			ServiceContextTestUtil.getServiceContext(
				_group.getGroupId(), TestPropsValues.getUserId()));

		AssetVocabulary assetVocabulary =
			_assetVocabularyLocalService.addVocabulary(
				TestPropsValues.getUserId(), _depotGroup.getGroupId(),
				"Vocabulary", new ServiceContext());

		_assetCategory = _assetCategoryLocalService.addCategory(
			TestPropsValues.getUserId(), _depotGroup.getGroupId(),
			RandomTestUtil.randomString(), assetVocabulary.getVocabularyId(),
			new ServiceContext());
	}

	@Test
	@TestInfo("LPD-123082")
	public void testCopyFileShouldCopyAssetCategoriesToRelatedGroup()
		throws Exception {

		_depotEntryGroupRelLocalService.addDepotEntryGroupRel(
			_depotEntry.getDepotEntryId(), _group.getGroupId());

		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext(_depotGroup.getGroupId());

		serviceContext.setAssetCategoryIds(
			new long[] {_assetCategory.getCategoryId()});

		FileEntry fileEntry1 = _dlAppService.addFileEntry(
			RandomTestUtil.randomString(), _depotGroup.getGroupId(),
			DLFolderConstants.DEFAULT_PARENT_FOLDER_ID, _FILE_NAME,
			ContentTypes.TEXT_PLAIN, _FILE_NAME, StringPool.BLANK,
			StringPool.BLANK, StringPool.BLANK, new byte[0], null, null, null,
			serviceContext);

		String className = DLFileEntryConstants.getClassName();

		Assert.assertArrayEquals(
			new long[] {_assetCategory.getCategoryId()},
			_assetCategoryLocalService.getCategoryIds(
				className, fileEntry1.getFileEntryId()));

		FileEntry fileEntry2 = _dlAppService.copyFileEntry(
			fileEntry1.getFileEntryId(), _groupParentFolder.getFolderId(),
			_groupParentFolder.getGroupId(),
			DLFileEntryTypeConstants.FILE_ENTRY_TYPE_ID_BASIC_DOCUMENT,
			_siteConnectedGroupGroupProvider.
				getCurrentAndAncestorSiteAndDepotGroupIds(
					_groupParentFolder.getGroupId()),
			ServiceContextTestUtil.getServiceContext(
				_groupParentFolder.getGroupId()));

		Assert.assertArrayEquals(
			_assetCategoryLocalService.getCategoryIds(
				className, fileEntry1.getFileEntryId()),
			_assetCategoryLocalService.getCategoryIds(
				className, fileEntry2.getFileEntryId()));

		_testCopyFileShouldMapResourcePermissionsOfGroupMembers();
	}

	@Test
	public void testCopyFileShouldCopyAssetTagsToRelatedGroup()
		throws Exception {

		_depotEntryGroupRelLocalService.addDepotEntryGroupRel(
			_depotEntry.getDepotEntryId(), _group.getGroupId());

		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext(_depotGroup.getGroupId());

		String assetTagName = RandomTestUtil.randomString();

		_addAssetTag(_depotGroup.getGroupId(), assetTagName);

		serviceContext.setAssetTagNames(new String[] {assetTagName});

		FileEntry fileEntry1 = _dlAppService.addFileEntry(
			RandomTestUtil.randomString(), _depotGroup.getGroupId(),
			DLFolderConstants.DEFAULT_PARENT_FOLDER_ID, _FILE_NAME,
			ContentTypes.TEXT_PLAIN, _FILE_NAME, StringPool.BLANK,
			StringPool.BLANK, StringPool.BLANK, new byte[0], null, null, null,
			serviceContext);

		String className = DLFileEntryConstants.getClassName();

		Assert.assertArrayEquals(
			new String[] {assetTagName},
			_assetTagLocalService.getTagNames(
				className, fileEntry1.getFileEntryId()));

		FileEntry fileEntry2 = _dlAppService.copyFileEntry(
			fileEntry1.getFileEntryId(), _groupParentFolder.getFolderId(),
			_groupParentFolder.getGroupId(),
			DLFileEntryTypeConstants.FILE_ENTRY_TYPE_ID_BASIC_DOCUMENT,
			_siteConnectedGroupGroupProvider.
				getCurrentAndAncestorSiteAndDepotGroupIds(
					_groupParentFolder.getGroupId()),
			ServiceContextTestUtil.getServiceContext(
				_groupParentFolder.getGroupId()));

		Assert.assertArrayEquals(
			_assetTagLocalService.getTagNames(
				className, fileEntry1.getFileEntryId()),
			_assetTagLocalService.getTagNames(
				className, fileEntry2.getFileEntryId()));
	}

	@Test
	public void testCopyFileShouldNotCopyAssetCategoriesToUnrelatedGroup()
		throws Exception {

		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext(_depotGroup.getGroupId());

		serviceContext.setAssetCategoryIds(
			new long[] {_assetCategory.getCategoryId()});

		FileEntry fileEntry1 = _dlAppService.addFileEntry(
			RandomTestUtil.randomString(), _depotGroup.getGroupId(),
			DLFolderConstants.DEFAULT_PARENT_FOLDER_ID, _FILE_NAME,
			ContentTypes.TEXT_PLAIN, _FILE_NAME, StringPool.BLANK,
			StringPool.BLANK, StringPool.BLANK, new byte[0], null, null, null,
			serviceContext);

		String className = DLFileEntryConstants.getClassName();

		Assert.assertArrayEquals(
			new long[] {_assetCategory.getCategoryId()},
			_assetCategoryLocalService.getCategoryIds(
				className, fileEntry1.getFileEntryId()));

		FileEntry fileEntry2 = _dlAppService.copyFileEntry(
			fileEntry1.getFileEntryId(), _groupParentFolder.getFolderId(),
			_groupParentFolder.getGroupId(),
			DLFileEntryTypeConstants.FILE_ENTRY_TYPE_ID_BASIC_DOCUMENT,
			_siteConnectedGroupGroupProvider.
				getCurrentAndAncestorSiteAndDepotGroupIds(
					_groupParentFolder.getGroupId()),
			ServiceContextTestUtil.getServiceContext(
				_groupParentFolder.getGroupId()));

		Assert.assertTrue(
			ArrayUtil.isEmpty(
				_assetCategoryLocalService.getCategoryIds(
					className, fileEntry2.getFileEntryId())));
	}

	@Test
	public void testCopyFileShouldNotCopyAssetTagsToUnrelatedGroup()
		throws Exception {

		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext(_depotGroup.getGroupId());

		String assetTagName = RandomTestUtil.randomString();

		_addAssetTag(_depotGroup.getGroupId(), assetTagName);

		serviceContext.setAssetTagNames(new String[] {assetTagName});

		FileEntry fileEntry1 = _dlAppService.addFileEntry(
			RandomTestUtil.randomString(), _depotGroup.getGroupId(),
			DLFolderConstants.DEFAULT_PARENT_FOLDER_ID, _FILE_NAME,
			ContentTypes.TEXT_PLAIN, _FILE_NAME, StringPool.BLANK,
			StringPool.BLANK, StringPool.BLANK, new byte[0], null, null, null,
			serviceContext);

		String className = DLFileEntryConstants.getClassName();

		Assert.assertArrayEquals(
			new String[] {assetTagName},
			_assetTagLocalService.getTagNames(
				className, fileEntry1.getFileEntryId()));

		FileEntry fileEntry2 = _dlAppService.copyFileEntry(
			fileEntry1.getFileEntryId(), _groupParentFolder.getFolderId(),
			_groupParentFolder.getGroupId(),
			DLFileEntryTypeConstants.FILE_ENTRY_TYPE_ID_BASIC_DOCUMENT,
			_siteConnectedGroupGroupProvider.
				getCurrentAndAncestorSiteAndDepotGroupIds(
					_groupParentFolder.getGroupId()),
			ServiceContextTestUtil.getServiceContext(
				_groupParentFolder.getGroupId()));

		Assert.assertTrue(
			ArrayUtil.isEmpty(
				_assetTagLocalService.getTagNames(
					className, fileEntry2.getFileEntryId())));
	}

	@Test
	@TestInfo("LPD-123082")
	public void testCopyFolderShouldCopyAssetCategoriesAndAssetTagsToRelatedGroup()
		throws Exception {

		_depotEntryGroupRelLocalService.addDepotEntryGroupRel(
			_depotEntry.getDepotEntryId(), _group.getGroupId());

		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext(_depotGroup.getGroupId());

		serviceContext.setAssetCategoryIds(
			new long[] {_assetCategory.getCategoryId()});

		String assetTagName = RandomTestUtil.randomString();

		_addAssetTag(_depotGroup.getGroupId(), assetTagName);

		serviceContext.setAssetTagNames(new String[] {assetTagName});

		FileEntry fileEntry1 = _dlAppService.addFileEntry(
			RandomTestUtil.randomString(), _depotGroup.getGroupId(),
			_depotParentFolder.getFolderId(), _FILE_NAME,
			ContentTypes.TEXT_PLAIN, _FILE_NAME, StringPool.BLANK,
			StringPool.BLANK, StringPool.BLANK, new byte[0], null, null, null,
			serviceContext);

		Folder folder = _dlAppService.copyFolder(
			_depotGroup.getGroupId(), _depotParentFolder.getFolderId(),
			_group.getGroupId(), _groupParentFolder.getFolderId(),
			new HashMap<>(),
			_siteConnectedGroupGroupProvider.
				getCurrentAndAncestorSiteAndDepotGroupIds(
					_groupParentFolder.getGroupId()),
			ServiceContextTestUtil.getServiceContext(_depotGroup.getGroupId()));

		List<FileEntry> fileEntries = _dlAppService.getFileEntries(
			_group.getGroupId(), folder.getFolderId());

		FileEntry fileEntry2 = fileEntries.get(0);

		Assert.assertEquals(fileEntries.toString(), 1, fileEntries.size());

		String className = DLFileEntryConstants.getClassName();

		Assert.assertArrayEquals(
			_assetCategoryLocalService.getCategoryIds(
				className, fileEntry1.getFileEntryId()),
			_assetCategoryLocalService.getCategoryIds(
				className, fileEntry2.getFileEntryId()));

		Assert.assertArrayEquals(
			_assetTagLocalService.getTagNames(
				className, fileEntry1.getFileEntryId()),
			_assetTagLocalService.getTagNames(
				className, fileEntry2.getFileEntryId()));

		_testCopyFolderShouldMapResourcePermissionsOfGroupMembers();
	}

	@Test
	public void testCopyFolderShouldNotCopyAssetCategoriesNorAssetTagsToUnrelatedGroup()
		throws Exception {

		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext(_depotGroup.getGroupId());

		serviceContext.setAssetCategoryIds(
			new long[] {_assetCategory.getCategoryId()});

		String assetTagName = RandomTestUtil.randomString();

		_addAssetTag(_depotGroup.getGroupId(), assetTagName);

		serviceContext.setAssetTagNames(new String[] {assetTagName});

		_dlAppService.addFileEntry(
			RandomTestUtil.randomString(), _depotGroup.getGroupId(),
			_depotParentFolder.getFolderId(), _FILE_NAME,
			ContentTypes.TEXT_PLAIN, _FILE_NAME, StringPool.BLANK,
			StringPool.BLANK, StringPool.BLANK, new byte[0], null, null, null,
			serviceContext);

		Folder folder = _dlAppService.copyFolder(
			_depotGroup.getGroupId(), _depotParentFolder.getFolderId(),
			_group.getGroupId(), _groupParentFolder.getFolderId(),
			new HashMap<>(),
			_siteConnectedGroupGroupProvider.
				getCurrentAndAncestorSiteAndDepotGroupIds(
					_groupParentFolder.getGroupId()),
			ServiceContextTestUtil.getServiceContext(_depotGroup.getGroupId()));

		List<FileEntry> fileEntries = _dlAppService.getFileEntries(
			_group.getGroupId(), folder.getFolderId());

		FileEntry fileEntry = fileEntries.get(0);

		Assert.assertEquals(fileEntries.toString(), 1, fileEntries.size());

		String className = DLFileEntryConstants.getClassName();

		Assert.assertTrue(
			ArrayUtil.isEmpty(
				_assetCategoryLocalService.getCategoryIds(
					className, fileEntry.getFileEntryId())));

		Assert.assertTrue(
			ArrayUtil.isEmpty(
				_assetTagLocalService.getTagNames(
					className, fileEntry.getFileEntryId())));
	}

	private void _addAssetTag(long groupId, String assetTagName)
		throws Exception {

		long userId = TestPropsValues.getUserId();

		_assetTagLocalService.addTag(
			null, userId, groupId, assetTagName,
			ServiceContextTestUtil.getServiceContext(groupId, userId));
	}

	private DepotEntry _addDepotEntry() throws Exception {
		DepotEntry depotEntry = _depotEntryLocalService.addDepotEntry(
			TestPropsValues.getUserId(),
			HashMapBuilder.put(
				LocaleUtil.getDefault(), "name"
			).build(),
			HashMapBuilder.put(
				LocaleUtil.getDefault(), "description"
			).build(),
			DepotConstants.TYPE_ASSET_LIBRARY,
			ServiceContextTestUtil.getServiceContext());

		_depotEntries.add(depotEntry);

		return depotEntry;
	}

	private FileEntry _addFileEntry(Folder folder) throws Exception {
		return _dlAppService.addFileEntry(
			null, folder.getGroupId(), folder.getFolderId(),
			RandomTestUtil.randomString(), ContentTypes.TEXT_PLAIN,
			RandomTestUtil.randomString(), StringPool.BLANK, StringPool.BLANK,
			StringPool.BLANK, new byte[0], null, null, null,
			ServiceContextTestUtil.getServiceContext(folder.getGroupId()));
	}

	private void _addUsers() throws Exception {
		_memberUser = UserTestUtil.addUser(_group.getGroupId());

		_userLocalService.addGroupUser(_depotGroup.getGroupId(), _memberUser);

		_user = UserTestUtil.addUser();
	}

	private void _assertPermission(
			String actionId, ModelResourcePermission<?> modelResourcePermission,
			long primaryKey)
		throws Exception {

		Assert.assertTrue(
			modelResourcePermission.contains(
				PermissionCheckerFactoryUtil.create(_memberUser), primaryKey,
				actionId));
		Assert.assertFalse(
			modelResourcePermission.contains(
				PermissionCheckerFactoryUtil.create(_user), primaryKey,
				actionId));
	}

	private void _setResourcePermissions(
			Class<?> clazz, long primaryKey, String roleName,
			String... actionIds)
		throws Exception {

		Role role = _roleLocalService.getRole(_group.getCompanyId(), roleName);

		_resourcePermissionLocalService.setResourcePermissions(
			_group.getCompanyId(), clazz.getName(),
			ResourceConstants.SCOPE_INDIVIDUAL, String.valueOf(primaryKey),
			role.getRoleId(), actionIds);
	}

	private void _testCopyFileShouldMapResourcePermissionsOfGroupMembers()
		throws Exception {

		FileEntry fileEntry = _addFileEntry(_groupParentFolder);

		_setResourcePermissions(
			DLFileEntry.class, fileEntry.getFileEntryId(), RoleConstants.GUEST);

		fileEntry = _dlAppService.copyFileEntry(
			fileEntry.getFileEntryId(), _depotParentFolder.getFolderId(),
			_depotGroup.getGroupId(),
			DLFileEntryTypeConstants.FILE_ENTRY_TYPE_ID_BASIC_DOCUMENT, null,
			ServiceContextTestUtil.getServiceContext(_depotGroup.getGroupId()));

		_addUsers();

		_assertPermission(
			ActionKeys.DOWNLOAD, _dlFileEntryModelResourcePermission,
			fileEntry.getFileEntryId());
	}

	private void _testCopyFolderShouldMapResourcePermissionsOfGroupMembers()
		throws Exception {

		_setResourcePermissions(
			DLFolder.class, _groupParentFolder.getFolderId(),
			RoleConstants.GUEST);
		_setResourcePermissions(
			DLFolder.class, _groupParentFolder.getFolderId(),
			RoleConstants.SITE_MEMBER, ActionKeys.DELETE, ActionKeys.VIEW);

		FileEntry fileEntry = _addFileEntry(_groupParentFolder);

		Folder folder = _dlAppService.moveFolder(
			_groupParentFolder.getFolderId(), _depotParentFolder.getFolderId(),
			ServiceContextTestUtil.getServiceContext(_depotGroup.getGroupId()));

		_addUsers();

		_assertPermission(
			ActionKeys.DELETE, _dlFolderModelResourcePermission,
			folder.getFolderId());
		_assertPermission(
			ActionKeys.VIEW, _dlFolderModelResourcePermission,
			folder.getFolderId());

		fileEntry = _dlAppService.getFileEntry(
			_depotGroup.getGroupId(), folder.getFolderId(),
			fileEntry.getTitle());

		_assertPermission(
			ActionKeys.DOWNLOAD, _dlFileEntryModelResourcePermission,
			fileEntry.getFileEntryId());

		folder = _dlAppService.copyFolder(
			_depotGroup.getGroupId(), _depotParentFolder.getFolderId(),
			_group.getGroupId(), DLFolderConstants.DEFAULT_PARENT_FOLDER_ID,
			new HashMap<>(), null,
			ServiceContextTestUtil.getServiceContext(_group.getGroupId()));

		_assertPermission(
			ActionKeys.ADD_DOCUMENT, _dlFolderModelResourcePermission,
			folder.getFolderId());

		folder = _dlAppService.getFolder(
			_group.getGroupId(), folder.getFolderId(),
			_groupParentFolder.getName());

		_assertPermission(
			ActionKeys.DELETE, _dlFolderModelResourcePermission,
			folder.getFolderId());
	}

	private static final String _FILE_NAME = "Title.txt";

	private AssetCategory _assetCategory;

	@Inject
	private AssetCategoryLocalService _assetCategoryLocalService;

	@Inject
	private AssetTagLocalService _assetTagLocalService;

	@Inject
	private AssetVocabularyLocalService _assetVocabularyLocalService;

	@DeleteAfterTestRun
	private final List<DepotEntry> _depotEntries = new ArrayList<>();

	private DepotEntry _depotEntry;

	@Inject
	private DepotEntryGroupRelLocalService _depotEntryGroupRelLocalService;

	@Inject
	private DepotEntryLocalService _depotEntryLocalService;

	@DeleteAfterTestRun
	private Group _depotGroup;

	private Folder _depotParentFolder;

	@Inject
	private DLAppService _dlAppService;

	@Inject(
		filter = "model.class.name=com.liferay.document.library.kernel.model.DLFileEntry"
	)
	private ModelResourcePermission<DLFileEntry>
		_dlFileEntryModelResourcePermission;

	@Inject(
		filter = "model.class.name=com.liferay.document.library.kernel.model.DLFolder"
	)
	private ModelResourcePermission<DLFolder> _dlFolderModelResourcePermission;

	@DeleteAfterTestRun
	private Group _group;

	@Inject
	private GroupLocalService _groupLocalService;

	private Folder _groupParentFolder;

	@DeleteAfterTestRun
	private User _memberUser;

	@Inject
	private ResourcePermissionLocalService _resourcePermissionLocalService;

	@Inject
	private RoleLocalService _roleLocalService;

	@Inject
	private SiteConnectedGroupGroupProvider _siteConnectedGroupGroupProvider;

	@DeleteAfterTestRun
	private User _user;

	@Inject
	private UserLocalService _userLocalService;

}