/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.document.library.service.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.document.library.kernel.exception.InvalidFileEntryTypeException;
import com.liferay.document.library.kernel.model.DLFileEntry;
import com.liferay.document.library.kernel.model.DLFileEntryMetadata;
import com.liferay.document.library.kernel.model.DLFileEntryType;
import com.liferay.document.library.kernel.model.DLFileEntryTypeConstants;
import com.liferay.document.library.kernel.model.DLFileShortcut;
import com.liferay.document.library.kernel.model.DLFolder;
import com.liferay.document.library.kernel.model.DLFolderConstants;
import com.liferay.document.library.kernel.service.DLAppService;
import com.liferay.document.library.kernel.service.DLFileEntryTypeLocalService;
import com.liferay.document.library.kernel.service.DLFileEntryTypeService;
import com.liferay.document.library.kernel.service.DLFolderLocalService;
import com.liferay.document.library.kernel.service.DLFolderService;
import com.liferay.document.library.kernel.util.DLUtil;
import com.liferay.document.library.kernel.util.comparator.RepositoryModelReadCountComparator;
import com.liferay.document.library.kernel.util.comparator.RepositoryModelTitleComparator;
import com.liferay.document.library.test.util.DLTestUtil;
import com.liferay.dynamic.data.mapping.model.DDMStructure;
import com.liferay.dynamic.data.mapping.test.util.DDMStructureTestUtil;
import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.dao.orm.QueryUtil;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.ResourceConstants;
import com.liferay.portal.kernel.model.Role;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.model.WorkflowDefinitionLink;
import com.liferay.portal.kernel.model.role.RoleConstants;
import com.liferay.portal.kernel.repository.model.FileEntry;
import com.liferay.portal.kernel.repository.model.FileShortcut;
import com.liferay.portal.kernel.repository.model.Folder;
import com.liferay.portal.kernel.security.auth.PrincipalException;
import com.liferay.portal.kernel.security.permission.ActionKeys;
import com.liferay.portal.kernel.service.ClassNameLocalService;
import com.liferay.portal.kernel.service.ResourcePermissionLocalServiceUtil;
import com.liferay.portal.kernel.service.RoleLocalServiceUtil;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.service.WorkflowDefinitionLinkLocalService;
import com.liferay.portal.kernel.service.permission.ModelPermissionsFactory;
import com.liferay.portal.kernel.test.AssertUtils;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.context.ContextUserReplace;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.rule.DeleteAfterTestRun;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.RoleTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.util.ArrayUtil;
import com.liferay.portal.kernel.util.ContentTypes;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.ListUtil;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.SetUtil;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.kernel.view.count.ViewCountManager;
import com.liferay.portal.kernel.workflow.WorkflowConstants;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;
import com.liferay.portlet.documentlibrary.constants.DLConstants;
import com.liferay.ratings.kernel.service.RatingsEntryLocalService;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Samuel Trong Tran
 */
@RunWith(Arquillian.class)
public class DLFolderServiceTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@Before
	public void setUp() throws Exception {
		_group = GroupTestUtil.addGroup();

		_parentFolder = _dlAppService.addFolder(
			null, _group.getGroupId(),
			DLFolderConstants.DEFAULT_PARENT_FOLDER_ID, "Test Folder",
			RandomTestUtil.randomString(),
			ServiceContextTestUtil.getServiceContext(
				_group.getGroupId(), TestPropsValues.getUserId()));

		_ddmStructure = DDMStructureTestUtil.addStructure(
			_group.getGroupId(), DLFileEntryMetadata.class.getName());

		_dlFileEntryType = _dlFileEntryTypeService.addFileEntryType(
			null, _group.getGroupId(), _ddmStructure.getStructureId(), null,
			Collections.singletonMap(LocaleUtil.US, "New File Entry Type"),
			Collections.singletonMap(LocaleUtil.US, "New File Entry Type"),
			ServiceContextTestUtil.getServiceContext(_group.getGroupId()));

		_alternativeGroup = GroupTestUtil.addGroup();
	}

	@Test
	public void testGetFoldersByRating() throws Exception {
		DLFolder dlFolder1 = _addDLFolder();
		DLFolder dlFolder2 = _addDLFolder();
		DLFolder dlFolder3 = _addDLFolder();

		_ratingsEntryLocalService.updateEntry(
			TestPropsValues.getUserId(), DLFolder.class.getName(),
			dlFolder1.getFolderId(), 1.0,
			ServiceContextTestUtil.getServiceContext(_group.getGroupId()));

		_ratingsEntryLocalService.updateEntry(
			TestPropsValues.getUserId(), DLFolder.class.getName(),
			dlFolder2.getFolderId(), 1.0,
			ServiceContextTestUtil.getServiceContext(_group.getGroupId()));

		_ratingsEntryLocalService.updateEntry(
			TestPropsValues.getUserId(), DLFolder.class.getName(),
			dlFolder3.getFolderId(), 0.5,
			ServiceContextTestUtil.getServiceContext(_group.getGroupId()));

		Assert.assertEquals(
			2, _dlFolderService.getFoldersCount(_group.getGroupId(), 1.0));
		Assert.assertEquals(
			Arrays.asList(dlFolder2, dlFolder1),
			_dlFolderService.getFolders(
				_group.getGroupId(), 1.0, QueryUtil.ALL_POS,
				QueryUtil.ALL_POS));

		_ratingsEntryLocalService.updateEntry(
			TestPropsValues.getUserId(), DLFolder.class.getName(),
			dlFolder1.getFolderId(), 1.0,
			ServiceContextTestUtil.getServiceContext(_group.getGroupId()));

		Assert.assertEquals(
			2, _dlFolderService.getFoldersCount(_group.getGroupId(), 1.0));
		Assert.assertEquals(
			Arrays.asList(dlFolder1, dlFolder2),
			_dlFolderService.getFolders(
				_group.getGroupId(), 1.0, QueryUtil.ALL_POS,
				QueryUtil.ALL_POS));
	}

	@Test
	public void testMoveFolderToRootFolderWhenItemGroupHasAddPermission()
		throws Exception {

		DLFolder dlFolder = DLTestUtil.addDLFolder(
			_group.getGroupId(), _parentFolder.getFolderId(), false,
			ServiceContextTestUtil.getServiceContext(_group.getGroupId()));

		_user = _addUser(dlFolder.getFolderId(), _group);

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				_user)) {

			_dlFolderService.moveFolder(
				dlFolder.getFolderId(),
				DLFolderConstants.DEFAULT_PARENT_FOLDER_ID,
				ServiceContextTestUtil.getServiceContext(
					_alternativeGroup.getGroupId(), _user.getUserId()));
		}

		dlFolder = _dlFolderLocalService.getFolder(dlFolder.getFolderId());

		Assert.assertEquals(
			DLFolderConstants.DEFAULT_PARENT_FOLDER_ID,
			dlFolder.getParentFolderId());
		Assert.assertEquals(_group.getGroupId(), dlFolder.getGroupId());
	}

	@Test
	public void testMoveFolderToRootFolderWhenOnlyScopeGroupHasAddPermission()
		throws Exception {

		DLFolder dlFolder = DLTestUtil.addDLFolder(
			_group.getGroupId(), _parentFolder.getFolderId(), false,
			ServiceContextTestUtil.getServiceContext(_group.getGroupId()));

		long folderId = dlFolder.getFolderId();

		_user = _addUser(folderId, _alternativeGroup);

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				_user)) {

			PrincipalException.MustHavePermission mustHavePermission =
				Assert.assertThrows(
					PrincipalException.MustHavePermission.class,
					() -> _dlFolderService.moveFolder(
						folderId, DLFolderConstants.DEFAULT_PARENT_FOLDER_ID,
						ServiceContextTestUtil.getServiceContext(
							_alternativeGroup.getGroupId(),
							_user.getUserId())));

			Assert.assertEquals(
				DLConstants.RESOURCE_NAME, mustHavePermission.resourceName);
			Assert.assertEquals(
				_group.getGroupId(), mustHavePermission.resourceId);
			Assert.assertArrayEquals(
				new String[] {ActionKeys.ADD_FOLDER},
				mustHavePermission.actionId);
		}

		dlFolder = _dlFolderLocalService.getFolder(folderId);

		Assert.assertEquals(
			_parentFolder.getFolderId(), dlFolder.getParentFolderId());
	}

	@Test
	public void testShouldNotReturnContentOfFolderNotInGroup()
		throws Exception {

		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext(_group.getGroupId());

		serviceContext.setAttribute(
			"fileEntryTypeId", _dlFileEntryType.getFileEntryTypeId());

		_dlAppService.addFileEntry(
			null, _group.getGroupId(), _parentFolder.getFolderId(),
			StringUtil.randomString() + ".jpg", ContentTypes.IMAGE_JPEG,
			"title1", StringUtil.randomString(), StringUtil.randomString(),
			StringPool.BLANK, (byte[])null, null, null, null, serviceContext);
		_dlAppService.addFileEntry(
			null, _group.getGroupId(), _parentFolder.getFolderId(),
			StringUtil.randomString(), ContentTypes.APPLICATION_OCTET_STREAM,
			"title2", StringUtil.randomString(), StringUtil.randomString(),
			StringPool.BLANK, (byte[])null, null, null, null, serviceContext);

		Assert.assertEquals(
			0,
			_dlFolderService.getFoldersAndFileEntriesAndFileShortcutsCount(
				_alternativeGroup.getGroupId(), _parentFolder.getFolderId(),
				WorkflowConstants.STATUS_APPROVED,
				ArrayUtil.toStringArray(DLUtil.getAllMediaGalleryMimeTypes()),
				false));
	}

	@Test
	public void testShouldReturnOnlyAcceptedMimeTypes() throws Exception {
		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext(_group.getGroupId());

		serviceContext.setAttribute(
			"fileEntryTypeId", _dlFileEntryType.getFileEntryTypeId());

		List<FileEntry> expectedFileEntries = new ArrayList<>();

		_dlAppService.addFileEntry(
			null, _group.getGroupId(), _parentFolder.getFolderId(),
			StringUtil.randomString(), ContentTypes.APPLICATION_OCTET_STREAM,
			"title2", StringUtil.randomString(), StringUtil.randomString(),
			StringPool.BLANK, (byte[])null, null, null, null, serviceContext);
		_dlAppService.addFileEntry(
			null, _group.getGroupId(), _parentFolder.getFolderId(),
			StringUtil.randomString(), ContentTypes.APPLICATION_OCTET_STREAM,
			"title1", StringUtil.randomString(), StringUtil.randomString(),
			StringPool.BLANK, (byte[])null, null, null, null, serviceContext);

		FileEntry fileEntry = _dlAppService.addFileEntry(
			null, _group.getGroupId(), _parentFolder.getFolderId(),
			StringUtil.randomString() + ".jpg", ContentTypes.IMAGE_JPEG,
			"title3", StringUtil.randomString(), StringUtil.randomString(),
			StringPool.BLANK, (byte[])null, null, null, null, serviceContext);

		expectedFileEntries.add(fileEntry);

		List<Object> actualFoldersAndFileEntriesAndFileShortcuts =
			_dlFolderService.getFoldersAndFileEntriesAndFileShortcuts(
				_group.getGroupId(), _parentFolder.getFolderId(),
				ArrayUtil.toStringArray(DLUtil.getAllMediaGalleryMimeTypes()),
				_dlFileEntryType.getFileEntryTypeId(), false,
				WorkflowConstants.STATUS_APPROVED, QueryUtil.ALL_POS,
				QueryUtil.ALL_POS,
				new RepositoryModelTitleComparator<FileEntry>(true));

		Assert.assertEquals(
			actualFoldersAndFileEntriesAndFileShortcuts.toString(), 1,
			actualFoldersAndFileEntriesAndFileShortcuts.size());

		Assert.assertEquals(
			actualFoldersAndFileEntriesAndFileShortcuts.toString(),
			expectedFileEntries.size(),
			actualFoldersAndFileEntriesAndFileShortcuts.size());

		FileEntry expectedFileEntry = expectedFileEntries.get(0);
		DLFileEntry actualDLFileEntry =
			(DLFileEntry)actualFoldersAndFileEntriesAndFileShortcuts.get(0);

		Assert.assertEquals(
			expectedFileEntry.getFileEntryId(),
			actualDLFileEntry.getFileEntryId());
	}

	@Test
	public void testShouldReturnOnlyAcceptedMimeTypesAndFolders()
		throws Exception {

		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext(_group.getGroupId());

		List<FileEntry> expectedFileEntries = new ArrayList<>();

		FileEntry fileEntry = _dlAppService.addFileEntry(
			null, _group.getGroupId(), _parentFolder.getFolderId(),
			StringUtil.randomString() + ".jpg", ContentTypes.IMAGE_JPEG,
			"title", StringUtil.randomString(), StringUtil.randomString(),
			StringPool.BLANK, (byte[])null, null, null, null, serviceContext);

		expectedFileEntries.add(fileEntry);

		Folder folder = _dlAppService.addFolder(
			null, _group.getGroupId(), _parentFolder.getFolderId(),
			StringUtil.randomString(), RandomTestUtil.randomString(),
			ServiceContextTestUtil.getServiceContext(
				_group.getGroupId(), TestPropsValues.getUserId()));

		_dlAppService.addFileEntry(
			null, _group.getGroupId(), folder.getFolderId(),
			StringUtil.randomString(), ContentTypes.APPLICATION_OCTET_STREAM,
			"title2", StringUtil.randomString(), StringUtil.randomString(),
			StringPool.BLANK, (byte[])null, null, null, null, serviceContext);
		_dlAppService.addFileEntry(
			null, _group.getGroupId(), folder.getFolderId(),
			StringUtil.randomString(), ContentTypes.APPLICATION_OCTET_STREAM,
			"title1", StringUtil.randomString(), StringUtil.randomString(),
			StringPool.BLANK, (byte[])null, null, null, null, serviceContext);
		_dlAppService.addFileEntry(
			null, _group.getGroupId(), folder.getFolderId(),
			StringUtil.randomString() + ".jpg", ContentTypes.IMAGE_JPEG,
			"title3", StringUtil.randomString(), StringUtil.randomString(),
			StringPool.BLANK, (byte[])null, null, null, null, serviceContext);

		List<Object> actualFoldersAndFileEntriesAndFileShortcuts =
			_dlFolderService.getFoldersAndFileEntriesAndFileShortcuts(
				_group.getGroupId(), _parentFolder.getFolderId(),
				ArrayUtil.toStringArray(DLUtil.getAllMediaGalleryMimeTypes()),
				false, WorkflowConstants.STATUS_APPROVED, QueryUtil.ALL_POS,
				QueryUtil.ALL_POS,
				new RepositoryModelTitleComparator<FileEntry>(true));

		Assert.assertEquals(
			actualFoldersAndFileEntriesAndFileShortcuts.toString(), 2,
			actualFoldersAndFileEntriesAndFileShortcuts.size());

		List<DLFileEntry> actualDLFileEntries = new ArrayList<>();
		int actualDLFoldersCount = 0;

		for (Object actualFoldersAndFileEntriesAndFileShortcut :
				actualFoldersAndFileEntriesAndFileShortcuts) {

			if (actualFoldersAndFileEntriesAndFileShortcut instanceof
					DLFileEntry) {

				actualDLFileEntries.add(
					(DLFileEntry)actualFoldersAndFileEntriesAndFileShortcut);
			}
			else if (actualFoldersAndFileEntriesAndFileShortcut instanceof
						DLFolder) {

				actualDLFoldersCount++;
			}
		}

		Assert.assertEquals(actualDLFoldersCount, 1, actualDLFoldersCount);

		Assert.assertEquals(
			actualDLFileEntries.size(), 1, actualDLFileEntries.size());

		Assert.assertEquals(
			expectedFileEntries.toString(), expectedFileEntries.size(),
			actualDLFileEntries.size());

		FileEntry expectedFileEntry = expectedFileEntries.get(0);
		DLFileEntry actualDLFileEntry = actualDLFileEntries.get(0);

		Assert.assertEquals(
			expectedFileEntry.getFileEntryId(),
			actualDLFileEntry.getFileEntryId());
	}

	@Test
	public void testShouldReturnOrderedByReadCount() throws Exception {
		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext(_group.getGroupId());

		serviceContext.setAttribute(
			"fileEntryTypeId", _dlFileEntryType.getFileEntryTypeId());

		List<Object> expectedFoldersAndFileEntriesAndFileShortcuts =
			new ArrayList<>();

		FileEntry fileEntry1 = _dlAppService.addFileEntry(
			null, _group.getGroupId(), _parentFolder.getFolderId(),
			StringUtil.randomString(), ContentTypes.APPLICATION_OCTET_STREAM,
			"title1", StringUtil.randomString(), StringUtil.randomString(),
			StringPool.BLANK, (byte[])null, null, null, null, serviceContext);

		_viewCountManager.incrementViewCount(
			fileEntry1.getCompanyId(),
			_classNameLocalService.getClassNameId(DLFileEntry.class),
			fileEntry1.getFileEntryId(), 2);

		FileEntry fileEntry2 = _dlAppService.addFileEntry(
			null, _group.getGroupId(), _parentFolder.getFolderId(),
			StringUtil.randomString(), ContentTypes.APPLICATION_OCTET_STREAM,
			"title2", StringUtil.randomString(), StringUtil.randomString(),
			StringPool.BLANK, (byte[])null, null, null, null, serviceContext);

		_viewCountManager.incrementViewCount(
			fileEntry2.getCompanyId(),
			_classNameLocalService.getClassNameId(DLFileEntry.class),
			fileEntry2.getFileEntryId(), 1);

		FileEntry fileEntry3 = _dlAppService.addFileEntry(
			null, _group.getGroupId(), _parentFolder.getFolderId(),
			StringUtil.randomString(), ContentTypes.APPLICATION_OCTET_STREAM,
			"title3", StringUtil.randomString(), StringUtil.randomString(),
			StringPool.BLANK, (byte[])null, null, null, null, serviceContext);

		_viewCountManager.incrementViewCount(
			fileEntry3.getCompanyId(),
			_classNameLocalService.getClassNameId(DLFileEntry.class),
			fileEntry3.getFileEntryId(), 4);

		Folder hiddenFolder = _dlAppService.addFolder(
			null, _group.getGroupId(),
			DLFolderConstants.DEFAULT_PARENT_FOLDER_ID, "Hidden Folder",
			RandomTestUtil.randomString(),
			ServiceContextTestUtil.getServiceContext(
				_group.getGroupId(), TestPropsValues.getUserId()));

		FileEntry fileEntry4 = _dlAppService.addFileEntry(
			null, _group.getGroupId(), hiddenFolder.getFolderId(),
			StringUtil.randomString(), ContentTypes.APPLICATION_OCTET_STREAM,
			"title4", StringUtil.randomString(), StringUtil.randomString(),
			StringPool.BLANK, (byte[])null, null, null, null, serviceContext);

		_viewCountManager.incrementViewCount(
			fileEntry4.getCompanyId(),
			_classNameLocalService.getClassNameId(DLFileEntry.class),
			fileEntry4.getFileEntryId(), 5);

		FileShortcut fileShortcut1 = _dlAppService.addFileShortcut(
			null, _group.getGroupId(), _parentFolder.getFolderId(),
			fileEntry4.getFileEntryId(), serviceContext);

		FileEntry fileEntry5 = _dlAppService.addFileEntry(
			null, _group.getGroupId(), hiddenFolder.getFolderId(),
			StringUtil.randomString(), ContentTypes.APPLICATION_OCTET_STREAM,
			"title5", StringUtil.randomString(), StringUtil.randomString(),
			StringPool.BLANK, (byte[])null, null, null, null, serviceContext);

		_viewCountManager.incrementViewCount(
			fileEntry5.getCompanyId(),
			_classNameLocalService.getClassNameId(DLFileEntry.class),
			fileEntry5.getFileEntryId(), 3);

		FileShortcut fileShortcut2 = _dlAppService.addFileShortcut(
			null, _group.getGroupId(), _parentFolder.getFolderId(),
			fileEntry5.getFileEntryId(), serviceContext);

		expectedFoldersAndFileEntriesAndFileShortcuts.add(fileEntry2);
		expectedFoldersAndFileEntriesAndFileShortcuts.add(fileEntry1);
		expectedFoldersAndFileEntriesAndFileShortcuts.add(fileShortcut2);
		expectedFoldersAndFileEntriesAndFileShortcuts.add(fileEntry3);
		expectedFoldersAndFileEntriesAndFileShortcuts.add(fileShortcut1);

		List<Object> actualFoldersAndFileEntriesAndFileShortcuts =
			_dlFolderService.getFoldersAndFileEntriesAndFileShortcuts(
				_group.getGroupId(), _parentFolder.getFolderId(), null,
				_dlFileEntryType.getFileEntryTypeId(), false,
				WorkflowConstants.STATUS_APPROVED, QueryUtil.ALL_POS,
				QueryUtil.ALL_POS,
				new RepositoryModelReadCountComparator<>(true));

		for (int i = 0; i < 5; i++) {
			if (expectedFoldersAndFileEntriesAndFileShortcuts.get(i) instanceof
					FileEntry) {

				FileEntry expectedFileEntry =
					(FileEntry)
						expectedFoldersAndFileEntriesAndFileShortcuts.get(i);
				DLFileEntry actualDLFileEntry =
					(DLFileEntry)
						actualFoldersAndFileEntriesAndFileShortcuts.get(i);

				Assert.assertEquals(
					expectedFileEntry.getFileEntryId(),
					actualDLFileEntry.getFileEntryId());
			}
			else {
				DLFileShortcut actualDLFileShortcut =
					(DLFileShortcut)
						actualFoldersAndFileEntriesAndFileShortcuts.get(i);
				FileShortcut expectedFileShortcut =
					(FileShortcut)
						expectedFoldersAndFileEntriesAndFileShortcuts.get(i);

				Assert.assertEquals(
					expectedFileShortcut.getFileShortcutId(),
					actualDLFileShortcut.getFileShortcutId());
			}
		}

		Assert.assertEquals(
			actualFoldersAndFileEntriesAndFileShortcuts.toString(), 5,
			actualFoldersAndFileEntriesAndFileShortcuts.size());
	}

	@Test
	public void testShouldReturnOrderedByTitle() throws Exception {
		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext(_group.getGroupId());

		serviceContext.setAttribute(
			"fileEntryTypeId", _dlFileEntryType.getFileEntryTypeId());

		List<FileEntry> expectedFileEntries = new ArrayList<>();

		FileEntry fileEntry1 = _dlAppService.addFileEntry(
			null, _group.getGroupId(), _parentFolder.getFolderId(),
			StringUtil.randomString(), ContentTypes.APPLICATION_OCTET_STREAM,
			"title2", StringUtil.randomString(), StringUtil.randomString(),
			StringPool.BLANK, (byte[])null, null, null, null, serviceContext);

		FileEntry fileEntry2 = _dlAppService.addFileEntry(
			null, _group.getGroupId(), _parentFolder.getFolderId(),
			StringUtil.randomString(), ContentTypes.APPLICATION_OCTET_STREAM,
			"title1", StringUtil.randomString(), StringUtil.randomString(),
			StringPool.BLANK, (byte[])null, null, null, null, serviceContext);

		expectedFileEntries.add(fileEntry2);

		expectedFileEntries.add(fileEntry1);

		FileEntry fileEntry3 = _dlAppService.addFileEntry(
			null, _group.getGroupId(), _parentFolder.getFolderId(),
			StringUtil.randomString(), ContentTypes.APPLICATION_OCTET_STREAM,
			"title3", StringUtil.randomString(), StringUtil.randomString(),
			StringPool.BLANK, (byte[])null, null, null, null, serviceContext);

		expectedFileEntries.add(fileEntry3);

		List<Object> actualFoldersAndFileEntriesAndFileShortcuts =
			_dlFolderService.getFoldersAndFileEntriesAndFileShortcuts(
				_group.getGroupId(), _parentFolder.getFolderId(), null,
				_dlFileEntryType.getFileEntryTypeId(), false,
				WorkflowConstants.STATUS_APPROVED, QueryUtil.ALL_POS,
				QueryUtil.ALL_POS,
				new RepositoryModelTitleComparator<FileEntry>(true));

		for (int i = 0; i < 3; i++) {
			FileEntry expectedFileEntry = expectedFileEntries.get(i);
			DLFileEntry actualDLFileEntry =
				(DLFileEntry)actualFoldersAndFileEntriesAndFileShortcuts.get(i);

			Assert.assertEquals(
				expectedFileEntry.getFileEntryId(),
				actualDLFileEntry.getFileEntryId());
		}

		Assert.assertEquals(
			actualFoldersAndFileEntriesAndFileShortcuts.toString(), 3,
			actualFoldersAndFileEntriesAndFileShortcuts.size());
	}

	@Test
	@TestInfo({"LPD-110146", "LPD-120739"})
	public void testUpdateFolder() throws Exception {
		DLFolder dlFolder = _addDLFolder(ActionKeys.UPDATE, ActionKeys.VIEW);

		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext(_group.getGroupId());

		serviceContext.setAttribute(
			"workflowDefinition" + _dlFileEntryType.getFileEntryTypeId(),
			"Single Approver@1");

		dlFolder = _dlFolderService.updateFolder(
			dlFolder.getFolderId(), dlFolder.getName(),
			dlFolder.getDescription(), _dlFileEntryType.getFileEntryTypeId(),
			Collections.singletonList(_dlFileEntryType.getFileEntryTypeId()),
			DLFolderConstants.RESTRICTION_TYPE_FILE_ENTRY_TYPES_AND_WORKFLOW,
			serviceContext);

		User user = UserTestUtil.addUser(_group.getGroupId());

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				user)) {

			String name = StringUtil.randomString();

			dlFolder = _dlFolderService.updateFolder(
				dlFolder.getFolderId(), name, StringPool.BLANK, 0,
				Collections.emptyList(),
				DLFolderConstants.RESTRICTION_TYPE_INHERIT,
				ServiceContextTestUtil.getServiceContext(
					_group.getGroupId(), user.getUserId()));

			_assertDLFolder(
				_dlFileEntryType.getFileEntryTypeId(), dlFolder, name,
				DLFolderConstants.
					RESTRICTION_TYPE_FILE_ENTRY_TYPES_AND_WORKFLOW);

			name = StringUtil.randomString();

			dlFolder = _dlFolderService.updateFolder(
				dlFolder.getFolderId(), dlFolder.getParentFolderId(), name,
				StringPool.BLANK, 0, Collections.emptyList(),
				DLFolderConstants.RESTRICTION_TYPE_INHERIT,
				ServiceContextTestUtil.getServiceContext(
					_group.getGroupId(), user.getUserId()));

			_assertDLFolder(
				_dlFileEntryType.getFileEntryTypeId(), dlFolder, name,
				DLFolderConstants.
					RESTRICTION_TYPE_FILE_ENTRY_TYPES_AND_WORKFLOW);
		}

		String name = StringUtil.randomString();

		dlFolder = _dlFolderService.updateFolder(
			dlFolder.getFolderId(), name, StringPool.BLANK, 0,
			Collections.emptyList(), DLFolderConstants.RESTRICTION_TYPE_INHERIT,
			ServiceContextTestUtil.getServiceContext(_group.getGroupId()));

		_assertDLFolder(
			0, dlFolder, name, DLFolderConstants.RESTRICTION_TYPE_INHERIT);

		_testUpdateFolderWithFileEntryTypeFromAnotherGroup();
	}

	@Test
	@TestInfo("LPD-110146")
	public void testUpdateFolderToRootFolderWhenOnlyScopeGroupHasAddPermission()
		throws Exception {

		DLFolder dlFolder = DLTestUtil.addDLFolder(
			_group.getGroupId(), _parentFolder.getFolderId(), false,
			ServiceContextTestUtil.getServiceContext(_group.getGroupId()));

		_user = _addUser(dlFolder.getFolderId(), _alternativeGroup);

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				_user)) {

			PrincipalException.MustHavePermission mustHavePermission =
				Assert.assertThrows(
					PrincipalException.MustHavePermission.class,
					() -> _dlFolderService.updateFolder(
						dlFolder.getFolderId(),
						DLFolderConstants.DEFAULT_PARENT_FOLDER_ID,
						dlFolder.getName(), StringPool.BLANK, 0,
						Collections.emptyList(),
						DLFolderConstants.RESTRICTION_TYPE_INHERIT,
						ServiceContextTestUtil.getServiceContext(
							_alternativeGroup.getGroupId(),
							_user.getUserId())));

			Assert.assertEquals(
				DLConstants.RESOURCE_NAME, mustHavePermission.resourceName);
			Assert.assertEquals(
				_group.getGroupId(), mustHavePermission.resourceId);
			Assert.assertArrayEquals(
				new String[] {ActionKeys.ADD_FOLDER},
				mustHavePermission.actionId);
		}

		DLFolder currentDLFolder = _dlFolderLocalService.getFolder(
			dlFolder.getFolderId());

		Assert.assertEquals(
			_parentFolder.getFolderId(), currentDLFolder.getParentFolderId());
	}

	@Test
	@TestInfo("LPD-110146")
	public void testUpdateFolderWithOnlyAdvancedUpdatePermission()
		throws Exception {

		DLFolder dlFolder = _addDLFolder(
			ActionKeys.ADVANCED_UPDATE, ActionKeys.VIEW);
		DLFolder parentDLFolder = _addDLFolder(
			ActionKeys.ADD_SUBFOLDER, ActionKeys.VIEW);

		User user = UserTestUtil.addUser(_group.getGroupId());

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				user)) {

			ServiceContext serviceContext =
				ServiceContextTestUtil.getServiceContext(
					_group.getGroupId(), user.getUserId());

			serviceContext.setAttribute(
				"workflowDefinition" + _dlFileEntryType.getFileEntryTypeId(),
				"Single Approver@1");

			DLFolder updatedDLFolder = _dlFolderService.updateFolder(
				dlFolder.getFolderId(), parentDLFolder.getFolderId(),
				StringUtil.randomString(), StringUtil.randomString(),
				_dlFileEntryType.getFileEntryTypeId(),
				Collections.singletonList(
					_dlFileEntryType.getFileEntryTypeId()),
				DLFolderConstants.
					RESTRICTION_TYPE_FILE_ENTRY_TYPES_AND_WORKFLOW,
				serviceContext);

			Assert.assertEquals(
				dlFolder.getDescription(), updatedDLFolder.getDescription());
			Assert.assertEquals(
				dlFolder.getParentFolderId(),
				updatedDLFolder.getParentFolderId());

			_assertDLFolder(
				_dlFileEntryType.getFileEntryTypeId(), updatedDLFolder,
				dlFolder.getName(),
				DLFolderConstants.
					RESTRICTION_TYPE_FILE_ENTRY_TYPES_AND_WORKFLOW);
		}
	}

	@Test
	@TestInfo("LPD-110146")
	public void testUpdateFolderWithParentFolderId() throws Exception {
		DLFolder dlFolder = _addDLFolder(ActionKeys.UPDATE, ActionKeys.VIEW);
		DLFolder parentDLFolder1 = _addDLFolder(ActionKeys.VIEW);
		DLFolder parentDLFolder2 = _addDLFolder(
			ActionKeys.ADD_SUBFOLDER, ActionKeys.VIEW);

		User user = UserTestUtil.addUser(_group.getGroupId());

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				user)) {

			PrincipalException.MustHavePermission mustHavePermission =
				Assert.assertThrows(
					PrincipalException.MustHavePermission.class,
					() -> _dlFolderService.updateFolder(
						dlFolder.getFolderId(), parentDLFolder1.getFolderId(),
						dlFolder.getName(), dlFolder.getDescription(), 0,
						Collections.emptyList(),
						DLFolderConstants.RESTRICTION_TYPE_INHERIT,
						ServiceContextTestUtil.getServiceContext(
							_group.getGroupId(), user.getUserId())));

			Assert.assertEquals(
				DLFolder.class.getName(), mustHavePermission.resourceName);
			Assert.assertEquals(
				parentDLFolder1.getFolderId(), mustHavePermission.resourceId);
			Assert.assertArrayEquals(
				new String[] {ActionKeys.ADD_FOLDER},
				mustHavePermission.actionId);

			DLFolder currentDLFolder = _dlFolderService.getFolder(
				dlFolder.getFolderId());

			Assert.assertEquals(
				DLFolderConstants.DEFAULT_PARENT_FOLDER_ID,
				currentDLFolder.getParentFolderId());

			DLFolder updatedDLFolder = _dlFolderService.updateFolder(
				dlFolder.getFolderId(), parentDLFolder2.getFolderId(),
				dlFolder.getName(), dlFolder.getDescription(), 0,
				Collections.emptyList(),
				DLFolderConstants.RESTRICTION_TYPE_INHERIT,
				ServiceContextTestUtil.getServiceContext(
					_group.getGroupId(), user.getUserId()));

			Assert.assertEquals(
				parentDLFolder2.getFolderId(),
				updatedDLFolder.getParentFolderId());
		}
	}

	private DLFolder _addDLFolder() throws Exception {
		return _dlFolderService.addFolder(
			null, _group.getGroupId(), _group.getGroupId(), false,
			DLFolderConstants.DEFAULT_PARENT_FOLDER_ID,
			StringUtil.randomString(), StringPool.BLANK,
			ServiceContextTestUtil.getServiceContext(_group.getGroupId()));
	}

	private DLFolder _addDLFolder(String... siteMemberActionIds)
		throws Exception {

		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext(_group.getGroupId());

		serviceContext.setAddGroupPermissions(false);
		serviceContext.setAddGuestPermissions(false);
		serviceContext.setModelPermissions(
			ModelPermissionsFactory.create(
				HashMapBuilder.put(
					RoleConstants.SITE_MEMBER, siteMemberActionIds
				).build(),
				DLFolder.class.getName()));

		return _dlFolderService.addFolder(
			null, _group.getGroupId(), _group.getGroupId(), false,
			DLFolderConstants.DEFAULT_PARENT_FOLDER_ID,
			StringUtil.randomString(), StringPool.BLANK, serviceContext);
	}

	private User _addUser(long folderId, Group group) throws Exception {
		User user = UserTestUtil.addGroupUser(group, RoleConstants.SITE_MEMBER);

		_role = RoleTestUtil.addRole(RoleConstants.TYPE_REGULAR);

		ResourcePermissionLocalServiceUtil.setResourcePermissions(
			_role.getCompanyId(), DLFolder.class.getName(),
			ResourceConstants.SCOPE_INDIVIDUAL, String.valueOf(folderId),
			_role.getRoleId(),
			new String[] {ActionKeys.UPDATE, ActionKeys.VIEW});

		RoleLocalServiceUtil.addUserRoles(
			user.getUserId(), new long[] {_role.getRoleId()});

		return user;
	}

	private void _assertDLFolder(
			long defaultFileEntryTypeId, DLFolder dlFolder, String name,
			int restrictionType)
		throws Exception {

		Assert.assertEquals(
			defaultFileEntryTypeId, dlFolder.getDefaultFileEntryTypeId());
		Assert.assertEquals(name, dlFolder.getName());
		Assert.assertEquals(restrictionType, dlFolder.getRestrictionType());

		List<Long> fileEntryTypeIds = new ArrayList<>();
		WorkflowDefinitionLink workflowDefinitionLink =
			_workflowDefinitionLinkLocalService.fetchWorkflowDefinitionLink(
				dlFolder.getCompanyId(), dlFolder.getGroupId(),
				DLFolder.class.getName(), dlFolder.getFolderId(),
				_dlFileEntryType.getFileEntryTypeId(), true);

		if (restrictionType ==
				DLFolderConstants.
					RESTRICTION_TYPE_FILE_ENTRY_TYPES_AND_WORKFLOW) {

			fileEntryTypeIds.add(_dlFileEntryType.getFileEntryTypeId());

			Assert.assertEquals(
				"Single Approver",
				workflowDefinitionLink.getWorkflowDefinitionName());
		}
		else {
			Assert.assertNull(workflowDefinitionLink);
		}

		Assert.assertEquals(
			fileEntryTypeIds,
			ListUtil.toList(
				_dlFileEntryTypeLocalService.getFolderFileEntryTypes(
					new long[] {_group.getGroupId()}, dlFolder.getFolderId(),
					false),
				DLFileEntryType.FILE_ENTRY_TYPE_ID_ACCESSOR));
	}

	private void _testUpdateFolderWithFileEntryTypeFromAnotherGroup()
		throws Exception {

		DDMStructure ddmStructure = DDMStructureTestUtil.addStructure(
			_alternativeGroup.getGroupId(),
			DLFileEntryMetadata.class.getName());

		DLFileEntryType dlFileEntryType =
			_dlFileEntryTypeService.addFileEntryType(
				null, _alternativeGroup.getGroupId(),
				ddmStructure.getStructureId(), null,
				RandomTestUtil.randomLocaleStringMap(),
				RandomTestUtil.randomLocaleStringMap(),
				ServiceContextTestUtil.getServiceContext(
					_alternativeGroup.getGroupId()));

		DLFolder dlFolder = _addDLFolder();

		String message = StringBundler.concat(
			"Invalid file entry type ", dlFileEntryType.getFileEntryTypeId(),
			" for folder ", dlFolder.getFolderId());

		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext(_group.getGroupId());

		AssertUtils.assertFailure(
			InvalidFileEntryTypeException.class, message,
			() -> _dlFolderService.updateFolder(
				dlFolder.getFolderId(), dlFolder.getName(),
				dlFolder.getDescription(), dlFolder.getDefaultFileEntryTypeId(),
				Collections.singletonList(dlFileEntryType.getFileEntryTypeId()),
				DLFolderConstants.
					RESTRICTION_TYPE_FILE_ENTRY_TYPES_AND_WORKFLOW,
				serviceContext));

		_dlFileEntryTypeLocalService.updateFolderFileEntryTypes(
			dlFolder,
			Collections.singletonList(dlFileEntryType.getFileEntryTypeId()),
			dlFolder.getDefaultFileEntryTypeId(), serviceContext);

		AssertUtils.assertFailure(
			InvalidFileEntryTypeException.class, message,
			() -> _dlFolderService.updateFolder(
				dlFolder.getFolderId(), dlFolder.getName(),
				dlFolder.getDescription(), dlFileEntryType.getFileEntryTypeId(),
				Collections.singletonList(dlFileEntryType.getFileEntryTypeId()),
				DLFolderConstants.
					RESTRICTION_TYPE_FILE_ENTRY_TYPES_AND_WORKFLOW,
				serviceContext));

		List<Long> fileEntryTypeIds = Arrays.asList(
			DLFileEntryTypeConstants.FILE_ENTRY_TYPE_ID_BASIC_DOCUMENT,
			_dlFileEntryType.getFileEntryTypeId(),
			dlFileEntryType.getFileEntryTypeId());

		_dlFolderService.updateFolder(
			dlFolder.getFolderId(), dlFolder.getName(),
			dlFolder.getDescription(), dlFolder.getDefaultFileEntryTypeId(),
			fileEntryTypeIds,
			DLFolderConstants.RESTRICTION_TYPE_FILE_ENTRY_TYPES_AND_WORKFLOW,
			serviceContext);

		Assert.assertEquals(
			SetUtil.fromList(fileEntryTypeIds),
			SetUtil.fromList(
				ListUtil.toList(
					_dlFileEntryTypeLocalService.getDLFolderDLFileEntryTypes(
						dlFolder.getFolderId()),
					DLFileEntryType.FILE_ENTRY_TYPE_ID_ACCESSOR)));
	}

	@DeleteAfterTestRun
	private Group _alternativeGroup;

	@Inject
	private ClassNameLocalService _classNameLocalService;

	@DeleteAfterTestRun
	private DDMStructure _ddmStructure;

	@Inject
	private DLAppService _dlAppService;

	@DeleteAfterTestRun
	private DLFileEntryType _dlFileEntryType;

	@Inject
	private DLFileEntryTypeLocalService _dlFileEntryTypeLocalService;

	@Inject
	private DLFileEntryTypeService _dlFileEntryTypeService;

	@Inject
	private DLFolderLocalService _dlFolderLocalService;

	@Inject
	private DLFolderService _dlFolderService;

	@DeleteAfterTestRun
	private Group _group;

	private Folder _parentFolder;

	@Inject
	private RatingsEntryLocalService _ratingsEntryLocalService;

	@DeleteAfterTestRun
	private Role _role;

	@DeleteAfterTestRun
	private User _user;

	@Inject
	private ViewCountManager _viewCountManager;

	@Inject
	private WorkflowDefinitionLinkLocalService
		_workflowDefinitionLinkLocalService;

}