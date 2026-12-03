/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.adaptive.media.document.library.web.internal.counter.test;

import com.liferay.adaptive.media.image.counter.AMImageCounter;
import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.blogs.constants.BlogsConstants;
import com.liferay.blogs.model.BlogsEntry;
import com.liferay.document.library.configuration.DLFileEntryConfiguration;
import com.liferay.document.library.kernel.model.DLFileEntryTable;
import com.liferay.document.library.kernel.model.DLFolderConstants;
import com.liferay.document.library.kernel.service.DLAppHelperLocalService;
import com.liferay.document.library.kernel.service.DLAppLocalService;
import com.liferay.document.library.kernel.service.DLTrashLocalService;
import com.liferay.portal.configuration.test.util.ConfigurationTestUtil;
import com.liferay.portal.kernel.dao.orm.FinderCacheUtil;
import com.liferay.portal.kernel.model.Company;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.portletfilerepository.PortletFileRepository;
import com.liferay.portal.kernel.repository.model.FileEntry;
import com.liferay.portal.kernel.repository.model.Folder;
import com.liferay.portal.kernel.service.CompanyLocalService;
import com.liferay.portal.kernel.service.GroupLocalService;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.test.constants.TestDataConstants;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.rule.DeleteAfterTestRun;
import com.liferay.portal.kernel.test.util.CompanyTestUtil;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.util.ContentTypes;
import com.liferay.portal.kernel.util.FileUtil;
import com.liferay.portal.kernel.util.HashMapDictionaryBuilder;
import com.liferay.portal.test.log.LogCapture;
import com.liferay.portal.test.log.LogEntry;
import com.liferay.portal.test.log.LoggerTestUtil;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;

import java.util.ArrayList;
import java.util.List;

import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Sergio González
 */
@RunWith(Arquillian.class)
public class DLAMImageCounterTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@Before
	public void setUp() throws Exception {
		_group = GroupTestUtil.addGroup();
	}

	@Test
	public void testCountExpectedAMImageEntries() throws Exception {
		_testCountExpectedAMImageEntries();
		_testCountExpectedAMImageEntriesWithCompanyPreviewableProcessorMaxSize();
		_testCountExpectedAMImageEntriesWithEmptyFileEntry();
		_testCountExpectedAMImageEntriesWithGroupPreviewableProcessorMaxSize();
		_testCountExpectedAMImageEntriesWithMultipleCompanies();
		_testCountExpectedAMImageEntriesWithMultipleGroups();
		_testCountExpectedAMImageEntriesWithPortletFileEntry();
		_testCountExpectedAMImageEntriesWithTrashedFileEntry();
		_testCountExpectedAMImageEntriesWithTrashedFolder();
		_testCountExpectedAMImageEntriesWithUnsupportedMimeType();
	}

	private FileEntry _addFileEntry(Group group) throws Exception {
		return _dlAppLocalService.addFileEntry(
			null, TestPropsValues.getUserId(), group.getGroupId(),
			DLFolderConstants.DEFAULT_PARENT_FOLDER_ID,
			RandomTestUtil.randomString() + ".jpg", ContentTypes.IMAGE_JPEG,
			_getImageBytes(), null, null, null,
			ServiceContextTestUtil.getServiceContext(
				group, TestPropsValues.getUserId()));
	}

	private String _createGroupConfiguration(
			Group group, long previewableProcessorMaxSize)
		throws Exception {

		return ConfigurationTestUtil.createFactoryConfiguration(
			DLFileEntryConfiguration.class.getName() + ".scoped",
			HashMapDictionaryBuilder.<String, Object>put(
				"companyId", group.getCompanyId()
			).put(
				"groupId", group.getGroupId()
			).put(
				"maxNumberOfPages", 1
			).put(
				"previewableProcessorMaxSize", previewableProcessorMaxSize
			).build());
	}

	private int _getDLFileEntrySelectSQLsCount() throws Exception {
		FinderCacheUtil.clearDSLQueryCache(
			DLFileEntryTable.INSTANCE.getTableName());

		try (LogCapture logCapture = LoggerTestUtil.configureLog4JLogger(
				"org.hibernate.SQL", LoggerTestUtil.DEBUG)) {

			_amImageCounter.countExpectedAMImageEntries(
				TestPropsValues.getCompanyId());

			int count = 0;

			for (LogEntry logEntry : logCapture.getLogEntries()) {
				String message = logEntry.getMessage();

				if (!message.startsWith("SELECT") ||
					!message.contains("FROM DLFileEntry")) {

					continue;
				}

				count++;
			}

			return count;
		}
	}

	private byte[] _getImageBytes() throws Exception {
		return FileUtil.getBytes(
			DLAMImageCounterTest.class, "dependencies/image.jpg");
	}

	private void _testCountExpectedAMImageEntries() throws Exception {
		int dlFileEntrySelectSQLsCount = _getDLFileEntrySelectSQLsCount();

		Assert.assertTrue(dlFileEntrySelectSQLsCount > 0);

		Group group = GroupTestUtil.addGroup();

		try {
			Assert.assertEquals(
				dlFileEntrySelectSQLsCount, _getDLFileEntrySelectSQLsCount());
		}
		finally {
			_groupLocalService.deleteGroup(group);
		}
	}

	private void _testCountExpectedAMImageEntriesWithCompanyPreviewableProcessorMaxSize()
		throws Exception {

		String pid = ConfigurationTestUtil.createFactoryConfiguration(
			DLFileEntryConfiguration.class.getName() + ".scoped",
			HashMapDictionaryBuilder.<String, Object>put(
				"companyId", TestPropsValues.getCompanyId()
			).put(
				"maxNumberOfPages", 1
			).put(
				"previewableProcessorMaxSize", _getImageBytes().length
			).build());

		try {
			int count = _amImageCounter.countExpectedAMImageEntries(
				TestPropsValues.getCompanyId());

			_addFileEntry(_group);

			Assert.assertEquals(
				count,
				_amImageCounter.countExpectedAMImageEntries(
					TestPropsValues.getCompanyId()));
		}
		finally {
			ConfigurationTestUtil.deleteConfiguration(pid);
		}
	}

	private void _testCountExpectedAMImageEntriesWithEmptyFileEntry()
		throws Exception {

		int count = _amImageCounter.countExpectedAMImageEntries(
			TestPropsValues.getCompanyId());

		_dlAppLocalService.addFileEntry(
			null, TestPropsValues.getUserId(), _group.getGroupId(),
			DLFolderConstants.DEFAULT_PARENT_FOLDER_ID,
			RandomTestUtil.randomString() + ".jpg", ContentTypes.IMAGE_JPEG,
			new byte[0], null, null, null,
			ServiceContextTestUtil.getServiceContext(
				_group, TestPropsValues.getUserId()));

		Assert.assertEquals(
			count,
			_amImageCounter.countExpectedAMImageEntries(
				TestPropsValues.getCompanyId()));
	}

	private void _testCountExpectedAMImageEntriesWithGroupPreviewableProcessorMaxSize()
		throws Exception {

		int count = _amImageCounter.countExpectedAMImageEntries(
			TestPropsValues.getCompanyId());

		Group group1 = GroupTestUtil.addGroup();
		Group group2 = GroupTestUtil.addGroup();
		Group group3 = GroupTestUtil.addGroup();

		List<String> pids = new ArrayList<>();

		try {
			pids.add(
				_createGroupConfiguration(group1, _getImageBytes().length));
			pids.add(
				_createGroupConfiguration(group2, _getImageBytes().length + 1));
			pids.add(_createGroupConfiguration(group3, 0));

			_addFileEntry(group1);
			_addFileEntry(group2);
			_addFileEntry(group3);

			Assert.assertEquals(
				count + 1,
				_amImageCounter.countExpectedAMImageEntries(
					TestPropsValues.getCompanyId()));
		}
		finally {
			for (String pid : pids) {
				ConfigurationTestUtil.deleteConfiguration(pid);
			}

			_groupLocalService.deleteGroup(group1);
			_groupLocalService.deleteGroup(group2);
			_groupLocalService.deleteGroup(group3);
		}
	}

	private void _testCountExpectedAMImageEntriesWithMultipleCompanies()
		throws Exception {

		int count = _amImageCounter.countExpectedAMImageEntries(
			TestPropsValues.getCompanyId());

		Company company = CompanyTestUtil.addCompany();

		try {
			int companyCount = _amImageCounter.countExpectedAMImageEntries(
				company.getCompanyId());

			_addFileEntry(_group);

			Assert.assertEquals(
				count + 1,
				_amImageCounter.countExpectedAMImageEntries(
					TestPropsValues.getCompanyId()));
			Assert.assertEquals(
				companyCount,
				_amImageCounter.countExpectedAMImageEntries(
					company.getCompanyId()));
		}
		finally {
			_companyLocalService.deleteCompany(company);
		}
	}

	private void _testCountExpectedAMImageEntriesWithMultipleGroups()
		throws Exception {

		int count = _amImageCounter.countExpectedAMImageEntries(
			TestPropsValues.getCompanyId());

		_addFileEntry(_group);

		Assert.assertEquals(
			count + 1,
			_amImageCounter.countExpectedAMImageEntries(
				TestPropsValues.getCompanyId()));

		Group group = GroupTestUtil.addGroup();

		try {
			_addFileEntry(group);

			Assert.assertEquals(
				count + 2,
				_amImageCounter.countExpectedAMImageEntries(
					TestPropsValues.getCompanyId()));
		}
		finally {
			_groupLocalService.deleteGroup(group);
		}
	}

	private void _testCountExpectedAMImageEntriesWithPortletFileEntry()
		throws Exception {

		int count = _amImageCounter.countExpectedAMImageEntries(
			TestPropsValues.getCompanyId());

		_addFileEntry(_group);

		_portletFileRepository.addPortletFileEntry(
			_group.getGroupId(), TestPropsValues.getUserId(),
			BlogsEntry.class.getName(), RandomTestUtil.randomLong(),
			BlogsConstants.SERVICE_NAME,
			DLFolderConstants.DEFAULT_PARENT_FOLDER_ID, _getImageBytes(),
			RandomTestUtil.randomString(), ContentTypes.IMAGE_JPEG, true);

		Assert.assertEquals(
			count + 1,
			_amImageCounter.countExpectedAMImageEntries(
				TestPropsValues.getCompanyId()));
	}

	private void _testCountExpectedAMImageEntriesWithTrashedFileEntry()
		throws Exception {

		int count = _amImageCounter.countExpectedAMImageEntries(
			TestPropsValues.getCompanyId());

		FileEntry fileEntry = _addFileEntry(_group);

		Assert.assertEquals(
			count + 1,
			_amImageCounter.countExpectedAMImageEntries(
				TestPropsValues.getCompanyId()));

		_dlTrashLocalService.moveFileEntryToTrash(
			TestPropsValues.getUserId(), _group.getGroupId(),
			fileEntry.getFileEntryId());

		Assert.assertEquals(
			count,
			_amImageCounter.countExpectedAMImageEntries(
				TestPropsValues.getCompanyId()));
	}

	private void _testCountExpectedAMImageEntriesWithTrashedFolder()
		throws Exception {

		int count = _amImageCounter.countExpectedAMImageEntries(
			TestPropsValues.getCompanyId());

		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext(
				_group, TestPropsValues.getUserId());

		Folder folder = _dlAppLocalService.addFolder(
			null, TestPropsValues.getUserId(), _group.getGroupId(),
			DLFolderConstants.DEFAULT_PARENT_FOLDER_ID,
			RandomTestUtil.randomString(), RandomTestUtil.randomString(),
			serviceContext);

		_dlAppLocalService.addFileEntry(
			null, TestPropsValues.getUserId(), _group.getGroupId(),
			folder.getFolderId(), RandomTestUtil.randomString() + ".jpg",
			ContentTypes.IMAGE_JPEG, _getImageBytes(), null, null, null,
			serviceContext);

		Assert.assertEquals(
			count + 1,
			_amImageCounter.countExpectedAMImageEntries(
				TestPropsValues.getCompanyId()));

		_dlAppHelperLocalService.moveFolderToTrash(
			TestPropsValues.getUserId(), folder);

		Assert.assertEquals(
			count,
			_amImageCounter.countExpectedAMImageEntries(
				TestPropsValues.getCompanyId()));
	}

	private void _testCountExpectedAMImageEntriesWithUnsupportedMimeType()
		throws Exception {

		int count = _amImageCounter.countExpectedAMImageEntries(
			TestPropsValues.getCompanyId());

		_addFileEntry(_group);

		_dlAppLocalService.addFileEntry(
			null, TestPropsValues.getUserId(), _group.getGroupId(),
			DLFolderConstants.DEFAULT_PARENT_FOLDER_ID,
			RandomTestUtil.randomString(),
			ContentTypes.APPLICATION_OCTET_STREAM,
			TestDataConstants.TEST_BYTE_ARRAY, null, null, null,
			ServiceContextTestUtil.getServiceContext(
				_group, TestPropsValues.getUserId()));

		Assert.assertEquals(
			count + 1,
			_amImageCounter.countExpectedAMImageEntries(
				TestPropsValues.getCompanyId()));
	}

	@Inject(
		filter = "adaptive.media.key=document-library",
		type = AMImageCounter.class
	)
	private AMImageCounter _amImageCounter;

	@Inject
	private CompanyLocalService _companyLocalService;

	@Inject
	private DLAppHelperLocalService _dlAppHelperLocalService;

	@Inject
	private DLAppLocalService _dlAppLocalService;

	@Inject
	private DLTrashLocalService _dlTrashLocalService;

	@DeleteAfterTestRun
	private Group _group;

	@Inject
	private GroupLocalService _groupLocalService;

	@Inject
	private PortletFileRepository _portletFileRepository;

}