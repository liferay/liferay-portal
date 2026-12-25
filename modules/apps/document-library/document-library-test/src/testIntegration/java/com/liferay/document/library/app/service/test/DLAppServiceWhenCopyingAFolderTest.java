/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.document.library.app.service.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.document.library.app.service.test.util.DLAppServiceTestUtil;
import com.liferay.document.library.kernel.exception.DuplicateFolderNameException;
import com.liferay.document.library.kernel.exception.InvalidFolderException;
import com.liferay.document.library.kernel.model.DLFileEntry;
import com.liferay.document.library.kernel.model.DLFileEntryConstants;
import com.liferay.document.library.kernel.model.DLFileShortcut;
import com.liferay.document.library.kernel.model.DLFolder;
import com.liferay.document.library.kernel.model.DLFolderConstants;
import com.liferay.document.library.kernel.service.DLFileShortcutLocalService;
import com.liferay.document.library.test.util.BaseDLAppTestCase;
import com.liferay.document.library.workflow.WorkflowHandlerInvocationCounter;
import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.model.ResourceConstants;
import com.liferay.portal.kernel.model.ResourcePermission;
import com.liferay.portal.kernel.model.Role;
import com.liferay.portal.kernel.model.role.RoleConstants;
import com.liferay.portal.kernel.repository.model.FileEntry;
import com.liferay.portal.kernel.repository.model.FileShortcut;
import com.liferay.portal.kernel.repository.model.Folder;
import com.liferay.portal.kernel.security.auth.PrincipalException;
import com.liferay.portal.kernel.security.permission.ActionKeys;
import com.liferay.portal.kernel.service.ResourcePermissionLocalService;
import com.liferay.portal.kernel.service.RoleLocalService;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.test.AssertUtils;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.context.ContextUserReplace;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.util.ContentTypes;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.ListUtil;
import com.liferay.portal.kernel.workflow.WorkflowConstants;
import com.liferay.portal.test.log.LogCapture;
import com.liferay.portal.test.log.LogEntry;
import com.liferay.portal.test.log.LoggerTestUtil;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Alexander Chow
 */
@RunWith(Arquillian.class)
public class DLAppServiceWhenCopyingAFolderTest extends BaseDLAppTestCase {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new LiferayIntegrationTestRule();

	@Test
	public void testShouldCallWorkflowHandler() throws Exception {
		try (WorkflowHandlerInvocationCounter<DLFileEntry>
				workflowHandlerInvocationCounter =
					new WorkflowHandlerInvocationCounter<>(
						DLFileEntryConstants.getClassName())) {

			ServiceContext serviceContext =
				ServiceContextTestUtil.getServiceContext(group.getGroupId());

			Folder folder = dlAppService.addFolder(
				null, group.getGroupId(), parentFolder.getFolderId(),
				RandomTestUtil.randomString(), StringPool.BLANK,
				serviceContext);

			DLAppServiceTestUtil.addFileEntry(
				group.getGroupId(), folder.getFolderId());

			Assert.assertEquals(
				1,
				workflowHandlerInvocationCounter.getCount(
					"updateStatus", Object.class, int.class, Map.class));

			dlAppService.copyFolder(
				folder.getRepositoryId(), folder.getFolderId(),
				parentFolder.getParentFolderId(), folder.getName(),
				folder.getDescription(), serviceContext);

			Assert.assertEquals(
				2,
				workflowHandlerInvocationCounter.getCount(
					"updateStatus", Object.class, int.class, Map.class));
		}
	}

	@Test
	public void testShouldFailIfDestinationIsSameFolder()
		throws PortalException {

		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext(group.getGroupId());

		try {
			dlAppService.copyFolder(
				group.getGroupId(), parentFolder.getFolderId(),
				group.getGroupId(), parentFolder.getFolderId(), new HashMap<>(),
				null, serviceContext);

			Assert.fail();
		}
		catch (InvalidFolderException invalidFolderException1) {
			InvalidFolderException invalidFolderException2 =
				new InvalidFolderException(
					InvalidFolderException.CANNOT_COPY_INTO_ITSELF,
					parentFolder.getFolderId());

			Assert.assertEquals(
				invalidFolderException1.getMessageKey(),
				invalidFolderException2.getMessageKey());
			Assert.assertEquals(
				invalidFolderException1.getFolderId(),
				invalidFolderException2.getFolderId());
		}
	}

	@Test
	public void testShouldFailIfDestinationIsSubfolder()
		throws PortalException {

		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext(group.getGroupId());

		Folder folder = dlAppService.addFolder(
			null, group.getGroupId(), parentFolder.getFolderId(),
			RandomTestUtil.randomString(), StringPool.BLANK, serviceContext);

		try {
			dlAppService.copyFolder(
				group.getGroupId(), parentFolder.getFolderId(),
				group.getGroupId(), folder.getFolderId(), new HashMap<>(), null,
				serviceContext);

			Assert.fail();
		}
		catch (InvalidFolderException invalidFolderException1) {
			InvalidFolderException invalidFolderException2 =
				new InvalidFolderException(
					InvalidFolderException.CANNOT_COPY_INTO_CHILD_FOLDER,
					folder.getFolderId());

			Assert.assertEquals(
				invalidFolderException1.getMessageKey(),
				invalidFolderException2.getMessageKey());
			Assert.assertEquals(
				invalidFolderException1.getFolderId(),
				invalidFolderException2.getFolderId());
		}
	}

	@Test(expected = DuplicateFolderNameException.class)
	public void testShouldFailIfUsingSameNameAndDestinationIsParentFolder()
		throws PortalException {

		dlAppService.copyFolder(
			group.getGroupId(), parentFolder.getFolderId(), group.getGroupId(),
			parentFolder.getParentFolderId(), new HashMap<>(), null,
			ServiceContextTestUtil.getServiceContext(group.getGroupId()));
	}

	@Test
	@TestInfo("LPD-120552")
	public void testShouldFailToMoveBetweenDifferentSitesWithNoDownloadPermission()
		throws Exception {

		Folder folder = _addFolder();

		FileEntry fileEntry = DLAppServiceTestUtil.addFileEntry(
			group.getGroupId(), folder.getFolderId());

		_removeResourcePermission(
			ActionKeys.DOWNLOAD, fileEntry.getFileEntryId(),
			RoleConstants.GUEST, RoleConstants.SITE_MEMBER);

		Folder destinationFolder = dlAppService.addFolder(
			null, targetGroup.getGroupId(),
			DLFolderConstants.DEFAULT_PARENT_FOLDER_ID,
			RandomTestUtil.randomString(), StringPool.BLANK,
			ServiceContextTestUtil.getServiceContext(targetGroup.getGroupId()));

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				UserTestUtil.addUser(
					group.getGroupId(), targetGroup.getGroupId()))) {

			dlAppService.moveFolder(
				folder.getFolderId(), destinationFolder.getFolderId(),
				ServiceContextTestUtil.getServiceContext(
					targetGroup.getGroupId()));

			Assert.fail();
		}
		catch (PrincipalException.MustHavePermission principalException) {
			Assert.assertArrayEquals(
				new String[] {ActionKeys.DOWNLOAD},
				principalException.actionId);
		}

		fileEntry = dlAppService.getFileEntry(fileEntry.getFileEntryId());

		Assert.assertEquals(folder.getFolderId(), fileEntry.getFolderId());
	}

	@Test
	@TestInfo("LPD-120552")
	public void testShouldSkipDraftFileEntryOfAnotherUser() throws Exception {
		Folder folder = _addFolder();

		FileEntry fileEntry = DLAppServiceTestUtil.addFileEntry(
			group.getGroupId(), folder.getFolderId());

		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext(group.getGroupId());

		serviceContext.setWorkflowAction(WorkflowConstants.ACTION_SAVE_DRAFT);

		FileEntry draftFileEntry = dlAppService.addFileEntry(
			null, group.getGroupId(), folder.getFolderId(),
			RandomTestUtil.randomString(), ContentTypes.TEXT_PLAIN,
			RandomTestUtil.randomString(), null, StringPool.BLANK,
			StringPool.BLANK, CONTENT.getBytes(), null, null, null,
			serviceContext);

		Folder destinationFolder = _addFolder();

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				UserTestUtil.addGroupUser(group, RoleConstants.SITE_MEMBER))) {

			_assertCopyFolderSkipsFileEntry(
				destinationFolder, fileEntry, folder, draftFileEntry);
		}
	}

	@Test
	@TestInfo("LPD-120552")
	public void testShouldSkipFileEntryWithNoDownloadPermission()
		throws Exception {

		Folder folder = _addFolder();

		FileEntry fileEntry = DLAppServiceTestUtil.addFileEntry(
			group.getGroupId(), folder.getFolderId());

		FileEntry restrictedFileEntry = DLAppServiceTestUtil.addFileEntry(
			group.getGroupId(), folder.getFolderId(),
			RandomTestUtil.randomString());

		_removeResourcePermission(
			ActionKeys.DOWNLOAD, restrictedFileEntry.getFileEntryId(),
			RoleConstants.GUEST, RoleConstants.SITE_MEMBER);

		Folder destinationFolder = _addFolder();

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				UserTestUtil.addGroupUser(group, RoleConstants.SITE_MEMBER))) {

			_assertCopyFolderSkipsFileEntry(
				destinationFolder, fileEntry, folder, restrictedFileEntry);
		}
	}

	@Test
	@TestInfo("LPD-123082")
	public void testShouldSucceedBetweenDifferentSites() throws Exception {
		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext(group.getGroupId());

		Map<String, List<String>> fileNamesMap = _createFileNamesMap(3);

		_addFoldersAndFileEntries(fileNamesMap, serviceContext);

		Folder folder = dlAppService.copyFolder(
			group.getGroupId(), parentFolder.getFolderId(),
			targetGroup.getGroupId(),
			DLFolderConstants.DEFAULT_PARENT_FOLDER_ID, new HashMap<>(), null,
			serviceContext);

		Assert.assertEquals(parentFolder.getName(), folder.getName());
		AssertUtils.assertEquals(fileNamesMap, _getFileNamesMap(folder));

		_testShouldKeepResourcePermissions();
	}

	@Test
	@TestInfo("LPD-120552")
	public void testShouldSucceedWithDownloadPermission() throws Exception {
		Folder folder = _addFolder();

		FileEntry fileEntry = DLAppServiceTestUtil.addFileEntry(
			group.getGroupId(), folder.getFolderId());

		Folder destinationFolder = _addFolder();

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				UserTestUtil.addGroupUser(group, RoleConstants.SITE_MEMBER))) {

			Folder copiedFolder = dlAppService.copyFolder(
				group.getGroupId(), folder.getFolderId(), group.getGroupId(),
				destinationFolder.getFolderId(), new HashMap<>(), null,
				ServiceContextTestUtil.getServiceContext(group.getGroupId()));

			List<FileEntry> fileEntries = dlAppService.getFileEntries(
				group.getGroupId(), copiedFolder.getFolderId());

			FileEntry copiedFileEntry = fileEntries.get(0);

			Assert.assertEquals(
				fileEntry.getFileName(), copiedFileEntry.getFileName());

			Assert.assertEquals(fileEntries.toString(), 1, fileEntries.size());
		}
	}

	private Folder _addFolder() throws Exception {
		return dlAppService.addFolder(
			null, group.getGroupId(), parentFolder.getFolderId(),
			RandomTestUtil.randomString(), StringPool.BLANK,
			ServiceContextTestUtil.getServiceContext(group.getGroupId()));
	}

	private void _addFoldersAndFileEntries(
			Map<String, List<String>> fileNamesMap,
			ServiceContext serviceContext)
		throws Exception {

		for (Map.Entry<String, List<String>> entry : fileNamesMap.entrySet()) {
			Folder folder = dlAppService.addFolder(
				null, group.getGroupId(), parentFolder.getFolderId(),
				entry.getKey(), StringPool.BLANK, serviceContext);

			for (String fileName : entry.getValue()) {
				DLAppServiceTestUtil.addFileEntry(
					group.getGroupId(), folder.getFolderId(), fileName);
			}
		}
	}

	private void _assertCopyFolderSkipsFileEntry(
			Folder destinationFolder, FileEntry fileEntry, Folder folder,
			FileEntry skippedFileEntry)
		throws Exception {

		try (LogCapture logCapture = LoggerTestUtil.configureLog4JLogger(
				"com.liferay.portlet.documentlibrary.service.impl." +
					"DLAppServiceImpl",
				LoggerTestUtil.ERROR)) {

			Folder copiedFolder = dlAppService.copyFolder(
				group.getGroupId(), folder.getFolderId(), group.getGroupId(),
				destinationFolder.getFolderId(), new HashMap<>(), null,
				ServiceContextTestUtil.getServiceContext(group.getGroupId()));

			List<FileEntry> fileEntries = dlAppService.getFileEntries(
				group.getGroupId(), copiedFolder.getFolderId());

			FileEntry copiedFileEntry = fileEntries.get(0);

			Assert.assertEquals(
				fileEntry.getFileName(), copiedFileEntry.getFileName());

			Assert.assertEquals(fileEntries.toString(), 1, fileEntries.size());

			List<LogEntry> logEntries = logCapture.getLogEntries();

			LogEntry logEntry = logEntries.get(0);

			Assert.assertEquals(
				StringBundler.concat(
					"Unable to copy file entry ",
					skippedFileEntry.getFileEntryId(), " without ",
					ActionKeys.DOWNLOAD, " permission"),
				logEntry.getMessage());

			Assert.assertEquals(logEntries.toString(), 1, logEntries.size());
		}
	}

	private Map<String, List<String>> _createFileNamesMap(int foldersCount) {
		Map<String, List<String>> fileNamesMap = HashMap.newHashMap(
			foldersCount);

		List<String> folderNames = ListUtil.fromArray(
			RandomTestUtil.randomStrings(foldersCount));

		for (int i = 0; i < foldersCount; i++) {
			List<String> fileNames = new ArrayList<>(i);

			if (i > 0) {
				Collections.addAll(fileNames, RandomTestUtil.randomStrings(i));
			}

			Collections.sort(fileNames);
			fileNamesMap.put(folderNames.get(i), fileNames);
		}

		return fileNamesMap;
	}

	private Map<Long, Long> _getActionIdsMap(Class<?> clazz, long primaryKey) {
		Map<Long, Long> actionIdsMap = new HashMap<>();

		for (ResourcePermission resourcePermission :
				_resourcePermissionLocalService.getResourcePermissions(
					group.getCompanyId(), clazz.getName(),
					ResourceConstants.SCOPE_INDIVIDUAL,
					String.valueOf(primaryKey))) {

			actionIdsMap.put(
				resourcePermission.getRoleId(),
				resourcePermission.getActionIds());
		}

		return actionIdsMap;
	}

	private List<Map<Long, Long>> _getActionIdsMaps(Folder parentFolder)
		throws Exception {

		List<Map<Long, Long>> actionIdsMaps = new ArrayList<>();

		actionIdsMaps.add(
			_getActionIdsMap(DLFolder.class, parentFolder.getFolderId()));

		for (Folder folder :
				dlAppService.getFolders(
					parentFolder.getRepositoryId(),
					parentFolder.getFolderId())) {

			actionIdsMaps.add(
				_getActionIdsMap(DLFolder.class, folder.getFolderId()));

			for (DLFileShortcut dlFileShortcut :
					_dlFileShortcutLocalService.getFileShortcuts(
						folder.getGroupId(), folder.getFolderId())) {

				actionIdsMaps.add(
					_getActionIdsMap(
						DLFileShortcut.class,
						dlFileShortcut.getFileShortcutId()));
			}
		}

		return actionIdsMaps;
	}

	private Map<String, List<String>> _getFileNamesMap(Folder parentFolder)
		throws Exception {

		Map<String, List<String>> fileNamesMap = new HashMap<>();

		List<Folder> folders = dlAppService.getFolders(
			parentFolder.getRepositoryId(), parentFolder.getFolderId());

		for (Folder folder : folders) {
			List<FileEntry> fileEntries = dlAppService.getFileEntries(
				parentFolder.getRepositoryId(), folder.getFolderId());

			List<String> fileNames = new ArrayList<>();

			fileEntries.forEach(
				fileEntry -> fileNames.add(fileEntry.getFileName()));

			Collections.sort(fileNames);
			fileNamesMap.put(folder.getName(), fileNames);
		}

		return fileNamesMap;
	}

	private void _removeResourcePermission(
			String actionId, long fileEntryId, String... roleNames)
		throws Exception {

		for (String roleName : roleNames) {
			Role role = _roleLocalService.getRole(
				group.getCompanyId(), roleName);

			_resourcePermissionLocalService.removeResourcePermission(
				group.getCompanyId(), DLFileEntry.class.getName(),
				ResourceConstants.SCOPE_INDIVIDUAL, String.valueOf(fileEntryId),
				role.getRoleId(), actionId);
		}
	}

	private void _setResourcePermissions(
			Class<?> clazz, long primaryKey, String... actionIds)
		throws Exception {

		Role guestRole = _roleLocalService.getRole(
			group.getCompanyId(), RoleConstants.GUEST);
		Role powerUserRole = _roleLocalService.getRole(
			group.getCompanyId(), RoleConstants.POWER_USER);

		_resourcePermissionLocalService.setResourcePermissions(
			group.getCompanyId(), clazz.getName(),
			ResourceConstants.SCOPE_INDIVIDUAL, String.valueOf(primaryKey),
			HashMapBuilder.put(
				guestRole.getRoleId(), new String[0]
			).put(
				powerUserRole.getRoleId(), actionIds
			).build());
	}

	private void _testShouldKeepResourcePermissions() throws Exception {
		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext(group.getGroupId());

		Folder sourceFolder = _addFolder();

		FileEntry fileEntry = DLAppServiceTestUtil.addFileEntry(
			group.getGroupId(), DLFolderConstants.DEFAULT_PARENT_FOLDER_ID);

		Folder folder = dlAppService.addFolder(
			null, group.getGroupId(), sourceFolder.getFolderId(),
			RandomTestUtil.randomString(), StringPool.BLANK, serviceContext);

		FileShortcut fileShortcut = dlAppService.addFileShortcut(
			null, group.getGroupId(), folder.getFolderId(),
			fileEntry.getFileEntryId(), serviceContext);

		_setResourcePermissions(
			DLFileShortcut.class, fileShortcut.getFileShortcutId(),
			ActionKeys.DELETE, ActionKeys.VIEW);

		_setResourcePermissions(
			DLFolder.class, folder.getFolderId(), ActionKeys.UPDATE,
			ActionKeys.VIEW);
		_setResourcePermissions(
			DLFolder.class, sourceFolder.getFolderId(), ActionKeys.VIEW);

		List<Map<Long, Long>> actionIdsMaps = _getActionIdsMaps(sourceFolder);

		Assert.assertEquals(actionIdsMaps.toString(), 3, actionIdsMaps.size());

		Assert.assertEquals(
			actionIdsMaps,
			_getActionIdsMaps(
				dlAppService.copyFolder(
					group.getGroupId(), sourceFolder.getFolderId(),
					group.getGroupId(),
					DLFolderConstants.DEFAULT_PARENT_FOLDER_ID, new HashMap<>(),
					null, serviceContext)));

		ServiceContext targetServiceContext =
			ServiceContextTestUtil.getServiceContext(targetGroup.getGroupId());

		Folder targetFolder = dlAppService.copyFolder(
			group.getGroupId(), sourceFolder.getFolderId(),
			targetGroup.getGroupId(),
			DLFolderConstants.DEFAULT_PARENT_FOLDER_ID, new HashMap<>(), null,
			targetServiceContext);

		Assert.assertEquals(actionIdsMaps, _getActionIdsMaps(targetFolder));

		Assert.assertEquals(
			actionIdsMaps.subList(0, 2),
			_getActionIdsMaps(
				dlAppService.copyFolder(
					group.getGroupId(), sourceFolder.getFolderId(),
					DLFolderConstants.DEFAULT_PARENT_FOLDER_ID,
					RandomTestUtil.randomString(), StringPool.BLANK,
					serviceContext)));

		Assert.assertEquals(
			actionIdsMaps,
			_getActionIdsMaps(
				dlAppService.moveFolder(
					sourceFolder.getFolderId(), targetFolder.getFolderId(),
					targetServiceContext)));
	}

	@Inject
	private DLFileShortcutLocalService _dlFileShortcutLocalService;

	@Inject
	private ResourcePermissionLocalService _resourcePermissionLocalService;

	@Inject
	private RoleLocalService _roleLocalService;

}