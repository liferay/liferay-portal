/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.ratings.internal.exportimport.data.handler.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.blogs.model.BlogsEntry;
import com.liferay.blogs.test.util.BlogsTestUtil;
import com.liferay.exportimport.kernel.lar.PortletDataContext;
import com.liferay.exportimport.kernel.lar.PortletDataContextFactoryUtil;
import com.liferay.exportimport.kernel.lar.StagedModelDataHandlerUtil;
import com.liferay.exportimport.test.util.TestUserIdStrategy;
import com.liferay.journal.constants.JournalFolderConstants;
import com.liferay.journal.model.JournalArticle;
import com.liferay.journal.test.util.JournalTestUtil;
import com.liferay.layout.test.util.LayoutTestUtil;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.service.GroupLocalService;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.rule.DeleteAfterTestRun;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.xml.Document;
import com.liferay.portal.kernel.xml.Element;
import com.liferay.portal.kernel.xml.SAXReaderUtil;
import com.liferay.portal.kernel.zip.ZipReader;
import com.liferay.portal.kernel.zip.ZipWriter;
import com.liferay.portal.test.log.LogCapture;
import com.liferay.portal.test.log.LogEntry;
import com.liferay.portal.test.log.LoggerTestUtil;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.ratings.kernel.model.RatingsEntry;
import com.liferay.ratings.kernel.service.RatingsEntryLocalService;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Jorge Avalos
 */
@RunWith(Arquillian.class)
public class RatingsEntryStagedModelDataHandlerTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new LiferayIntegrationTestRule();

	@Before
	public void setUp() throws Exception {
		_group = GroupTestUtil.addGroup();
		_otherGroup = GroupTestUtil.addGroup();
	}

	@Test
	@TestInfo("LPD-120746")
	public void testImportStagedModel() throws Exception {
		_testImportStagedModel();
		_testImportStagedModelWithCompanyScopeGroup();
		_testImportStagedModelWithJournalArticle();
		_testImportStagedModelWithJournalArticleInOtherGroup();
		_testImportStagedModelWithLayoutScopeGroup();
		_testImportStagedModelWithOtherGroup();
	}

	private BlogsEntry _addBlogsEntry(Group group) throws Exception {
		return BlogsTestUtil.addEntry(
			TestPropsValues.getUserId(), RandomTestUtil.randomString(),
			RandomTestUtil.randomString(),
			ServiceContextTestUtil.getServiceContext(group.getGroupId()));
	}

	private void _assertOutsideImportScope(List<LogEntry> logEntries) {
		LogEntry logEntry = logEntries.get(0);

		String message = logEntry.getMessage();

		Assert.assertTrue(
			message, message.endsWith(" is outside the import scope"));

		Assert.assertEquals(logEntries.toString(), 1, logEntries.size());
	}

	private List<LogEntry> _importRatingsEntry(
			String className, long classPK, long scopeGroupId)
		throws Exception {

		Map<String, String[]> parameterMap = new HashMap<>();
		ZipWriter zipWriter = new ZipWriter();

		PortletDataContext exportPortletDataContext =
			PortletDataContextFactoryUtil.createExportPortletDataContext(
				_group.getCompanyId(), _group.getGroupId(), parameterMap, null,
				null, zipWriter);

		Element rootElement = SAXReaderUtil.createElement("root");

		exportPortletDataContext.setExportDataRootElement(rootElement);

		RatingsEntry ratingsEntry = _ratingsEntryLocalService.updateEntry(
			TestPropsValues.getUserId(), className, classPK,
			RandomTestUtil.randomDouble(),
			ServiceContextTestUtil.getServiceContext(_group.getGroupId()));

		StagedModelDataHandlerUtil.exportStagedModel(
			exportPortletDataContext, ratingsEntry);

		_ratingsEntryLocalService.deleteEntry(
			TestPropsValues.getUserId(), className, classPK);

		Document document = SAXReaderUtil.createDocument();

		Element manifestRootElement = document.addElement("root");

		manifestRootElement.addElement("header");

		zipWriter.addEntry("/manifest.xml", document.asXML());

		try (LogCapture logCapture = LoggerTestUtil.configureLog4JLogger(
				"com.liferay.ratings.internal.exportimport.data.handler." +
					"RatingsEntryStagedModelDataHandler",
				LoggerTestUtil.WARN);
			ZipReader zipReader = new ZipReader(zipWriter.getFile())) {

			PortletDataContext importPortletDataContext =
				PortletDataContextFactoryUtil.createImportPortletDataContext(
					_group.getCompanyId(), _group.getGroupId(), parameterMap,
					new TestUserIdStrategy(), zipReader);

			importPortletDataContext.setImportDataRootElement(rootElement);
			importPortletDataContext.setScopeGroupId(scopeGroupId);

			StagedModelDataHandlerUtil.importStagedModel(
				importPortletDataContext, ratingsEntry);

			return logCapture.getLogEntries();
		}
	}

	private void _testImportStagedModel() throws Exception {
		BlogsEntry blogsEntry = _addBlogsEntry(_group);

		_importRatingsEntry(
			BlogsEntry.class.getName(), blogsEntry.getEntryId(),
			_group.getGroupId());

		Assert.assertNotNull(
			_ratingsEntryLocalService.fetchEntry(
				TestPropsValues.getUserId(), BlogsEntry.class.getName(),
				blogsEntry.getEntryId()));
	}

	private void _testImportStagedModelWithCompanyScopeGroup()
		throws Exception {

		Group companyGroup = _groupLocalService.getCompanyGroup(
			_group.getCompanyId());

		JournalArticle journalArticle = JournalTestUtil.addArticle(
			companyGroup.getGroupId(),
			JournalFolderConstants.DEFAULT_PARENT_FOLDER_ID);

		_importRatingsEntry(
			JournalArticle.class.getName(), journalArticle.getResourcePrimKey(),
			companyGroup.getGroupId());

		Assert.assertNotNull(
			_ratingsEntryLocalService.fetchEntry(
				TestPropsValues.getUserId(), JournalArticle.class.getName(),
				journalArticle.getResourcePrimKey()));
	}

	private void _testImportStagedModelWithJournalArticle() throws Exception {
		JournalArticle journalArticle = JournalTestUtil.addArticle(
			_group.getGroupId(),
			JournalFolderConstants.DEFAULT_PARENT_FOLDER_ID);

		_importRatingsEntry(
			JournalArticle.class.getName(), journalArticle.getResourcePrimKey(),
			_group.getGroupId());

		Assert.assertNotNull(
			_ratingsEntryLocalService.fetchEntry(
				TestPropsValues.getUserId(), JournalArticle.class.getName(),
				journalArticle.getResourcePrimKey()));
	}

	private void _testImportStagedModelWithJournalArticleInOtherGroup()
		throws Exception {

		JournalArticle journalArticle = JournalTestUtil.addArticle(
			_otherGroup.getGroupId(),
			JournalFolderConstants.DEFAULT_PARENT_FOLDER_ID);

		_assertOutsideImportScope(
			_importRatingsEntry(
				JournalArticle.class.getName(),
				journalArticle.getResourcePrimKey(), _group.getGroupId()));

		Assert.assertNull(
			_ratingsEntryLocalService.fetchEntry(
				TestPropsValues.getUserId(), JournalArticle.class.getName(),
				journalArticle.getResourcePrimKey()));
	}

	private void _testImportStagedModelWithLayoutScopeGroup() throws Exception {
		Group layoutScopeGroup = GroupTestUtil.addGroup(
			TestPropsValues.getUserId(),
			LayoutTestUtil.addTypePortletLayout(_group));

		BlogsEntry blogsEntry = _addBlogsEntry(layoutScopeGroup);

		_importRatingsEntry(
			BlogsEntry.class.getName(), blogsEntry.getEntryId(),
			_group.getGroupId());

		Assert.assertNotNull(
			_ratingsEntryLocalService.fetchEntry(
				TestPropsValues.getUserId(), BlogsEntry.class.getName(),
				blogsEntry.getEntryId()));
	}

	private void _testImportStagedModelWithOtherGroup() throws Exception {
		BlogsEntry blogsEntry = _addBlogsEntry(_otherGroup);

		_assertOutsideImportScope(
			_importRatingsEntry(
				BlogsEntry.class.getName(), blogsEntry.getEntryId(),
				_group.getGroupId()));

		Assert.assertNull(
			_ratingsEntryLocalService.fetchEntry(
				TestPropsValues.getUserId(), BlogsEntry.class.getName(),
				blogsEntry.getEntryId()));
	}

	@DeleteAfterTestRun
	private Group _group;

	@Inject
	private GroupLocalService _groupLocalService;

	@DeleteAfterTestRun
	private Group _otherGroup;

	@Inject
	private RatingsEntryLocalService _ratingsEntryLocalService;

}