/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.journal.exportimport.data.handler.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.asset.display.page.constants.AssetDisplayPageConstants;
import com.liferay.asset.display.page.model.AssetDisplayPageEntry;
import com.liferay.asset.display.page.service.AssetDisplayPageEntryLocalService;
import com.liferay.document.library.kernel.model.DLFileEntry;
import com.liferay.document.library.kernel.model.DLFolder;
import com.liferay.document.library.kernel.model.DLFolderConstants;
import com.liferay.document.library.kernel.service.DLAppLocalService;
import com.liferay.document.library.kernel.service.DLFileEntryLocalService;
import com.liferay.document.library.kernel.service.DLFolderLocalService;
import com.liferay.document.library.kernel.service.DLTrashLocalService;
import com.liferay.document.library.test.util.DLTestUtil;
import com.liferay.dynamic.data.mapping.io.DDMFormDeserializer;
import com.liferay.dynamic.data.mapping.io.DDMFormDeserializerDeserializeRequest;
import com.liferay.dynamic.data.mapping.io.DDMFormDeserializerDeserializeResponse;
import com.liferay.dynamic.data.mapping.model.DDMStructure;
import com.liferay.dynamic.data.mapping.model.DDMTemplate;
import com.liferay.dynamic.data.mapping.service.DDMStructureLocalService;
import com.liferay.dynamic.data.mapping.service.DDMTemplateLocalServiceUtil;
import com.liferay.dynamic.data.mapping.test.util.DDMStructureTestUtil;
import com.liferay.dynamic.data.mapping.test.util.DDMTemplateTestUtil;
import com.liferay.exportimport.kernel.lar.ExportImportThreadLocal;
import com.liferay.exportimport.kernel.lar.PortletDataHandlerKeys;
import com.liferay.exportimport.kernel.lar.StagedModelDataHandlerUtil;
import com.liferay.exportimport.test.util.lar.BaseWorkflowedStagedModelDataHandlerTestCase;
import com.liferay.fragment.constants.FragmentConstants;
import com.liferay.fragment.model.FragmentEntryLink;
import com.liferay.fragment.service.FragmentEntryLinkLocalService;
import com.liferay.friendly.url.model.FriendlyURLEntry;
import com.liferay.friendly.url.service.FriendlyURLEntryLocalService;
import com.liferay.journal.constants.JournalArticleConstants;
import com.liferay.journal.constants.JournalConstants;
import com.liferay.journal.constants.JournalContentPortletKeys;
import com.liferay.journal.constants.JournalFolderConstants;
import com.liferay.journal.constants.JournalPortletKeys;
import com.liferay.journal.model.JournalArticle;
import com.liferay.journal.model.JournalArticleResource;
import com.liferay.journal.model.JournalFolder;
import com.liferay.journal.service.JournalArticleLocalService;
import com.liferay.journal.service.JournalArticleLocalServiceUtil;
import com.liferay.journal.service.JournalFolderLocalServiceUtil;
import com.liferay.journal.service.persistence.JournalArticleResourceUtil;
import com.liferay.journal.test.util.JournalTestUtil;
import com.liferay.layout.page.template.constants.LayoutPageTemplateEntryTypeConstants;
import com.liferay.layout.page.template.model.LayoutPageTemplateEntry;
import com.liferay.layout.page.template.model.LayoutPageTemplateStructure;
import com.liferay.layout.page.template.service.LayoutPageTemplateEntryLocalServiceUtil;
import com.liferay.layout.page.template.service.LayoutPageTemplateStructureLocalService;
import com.liferay.layout.page.template.test.util.DisplayPageTemplateTestUtil;
import com.liferay.layout.util.structure.LayoutStructure;
import com.liferay.petra.lang.SafeCloseable;
import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.json.JSONUtil;
import com.liferay.portal.kernel.model.Company;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.StagedModel;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.portlet.PortletPreferencesFactoryUtil;
import com.liferay.portal.kernel.repository.model.FileEntry;
import com.liferay.portal.kernel.service.CompanyLocalServiceUtil;
import com.liferay.portal.kernel.service.PortletLocalService;
import com.liferay.portal.kernel.service.PortletPreferencesLocalService;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.service.UserLocalServiceUtil;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.util.Constants;
import com.liferay.portal.kernel.util.ContentTypes;
import com.liferay.portal.kernel.util.MapUtil;
import com.liferay.portal.kernel.util.Portal;
import com.liferay.portal.kernel.util.PortalUtil;
import com.liferay.portal.kernel.util.PortletKeys;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.kernel.util.TempFileEntryUtil;
import com.liferay.portal.kernel.workflow.WorkflowConstants;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.segments.service.SegmentsExperienceLocalService;

import jakarta.portlet.PortletPreferences;

import java.io.InputStream;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Daniel Kocsis
 */
@RunWith(Arquillian.class)
public class JournalArticleStagedModelDataHandlerTest
	extends BaseWorkflowedStagedModelDataHandlerTestCase {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new LiferayIntegrationTestRule();

	@Override
	public boolean isAssetPrioritySupported() {
		return true;
	}

	@Test
	public void testArticleKeepsExternalReferenceCode() throws Exception {
		initExport();

		JournalArticle journalArticle = JournalTestUtil.addArticle(
			stagingGroup.getGroupId(),
			JournalFolderConstants.DEFAULT_PARENT_FOLDER_ID);

		StagedModelDataHandlerUtil.exportStagedModel(
			portletDataContext, journalArticle);

		try (SafeCloseable safeCloseable = initImportWithSafeCloseable()) {
			StagedModel exportedStagedModel = readExportedStagedModel(
				journalArticle);

			Assert.assertNotNull(exportedStagedModel);

			boolean portletImportInProcess =
				ExportImportThreadLocal.isPortletImportInProcess();

			try {
				ExportImportThreadLocal.setPortletImportInProcess(true);

				StagedModelDataHandlerUtil.importStagedModel(
					portletDataContext, exportedStagedModel);
			}
			finally {
				ExportImportThreadLocal.setPortletImportInProcess(
					portletImportInProcess);
			}

			JournalArticle importedJournalArticle =
				JournalArticleLocalServiceUtil.
					fetchJournalArticleByUuidAndGroupId(
						journalArticle.getUuid(), liveGroup.getGroupId());

			Assert.assertEquals(
				journalArticle.getExternalReferenceCode(),
				importedJournalArticle.getExternalReferenceCode());
		}

		initExport();

		journalArticle = JournalTestUtil.updateArticle(
			journalArticle, RandomTestUtil.randomString());

		StagedModelDataHandlerUtil.exportStagedModel(
			portletDataContext, journalArticle);

		try (SafeCloseable safeCloseable = initImportWithSafeCloseable()) {
			StagedModel exportedStagedModel = readExportedStagedModel(
				journalArticle);

			Assert.assertNotNull(exportedStagedModel);

			boolean portletImportInProcess =
				ExportImportThreadLocal.isPortletImportInProcess();

			try {
				ExportImportThreadLocal.setPortletImportInProcess(true);

				StagedModelDataHandlerUtil.importStagedModel(
					portletDataContext, exportedStagedModel);
			}
			finally {
				ExportImportThreadLocal.setPortletImportInProcess(
					portletImportInProcess);
			}

			JournalArticle importedJournalArticle =
				JournalArticleLocalServiceUtil.
					fetchJournalArticleByUuidAndGroupId(
						journalArticle.getUuid(), liveGroup.getGroupId());

			Assert.assertEquals(
				journalArticle.getExternalReferenceCode(),
				importedJournalArticle.getExternalReferenceCode());
		}
	}

	@Test
	public void testArticleRecoversExternalReferenceCode() throws Exception {
		initExport();

		JournalArticle journalArticle = JournalTestUtil.addArticle(
			stagingGroup.getGroupId(),
			JournalFolderConstants.DEFAULT_PARENT_FOLDER_ID);

		User user = UserTestUtil.addUser(
			RandomTestUtil.randomString(4), liveGroup.getGroupId());

		journalArticle.setStatusByUserId(user.getUserId());
		journalArticle.setStatusByUserName(user.getFullName());

		StagedModelDataHandlerUtil.exportStagedModel(
			portletDataContext, journalArticle);

		try (SafeCloseable safeCloseable = initImportWithSafeCloseable()) {
			StagedModel exportedStagedModel = readExportedStagedModel(
				journalArticle);

			Assert.assertNotNull(exportedStagedModel);

			try {
				ExportImportThreadLocal.setPortletImportInProcess(true);

				StagedModelDataHandlerUtil.importStagedModel(
					portletDataContext, exportedStagedModel);
			}
			finally {
				ExportImportThreadLocal.setPortletImportInProcess(false);
			}

			JournalArticle importJournalArticle =
				JournalArticleLocalServiceUtil.
					fetchJournalArticleByUuidAndGroupId(
						journalArticle.getUuid(), liveGroup.getGroupId());

			importJournalArticle.setExternalReferenceCode(
				RandomTestUtil.randomString());

			importJournalArticle =
				_journalArticleLocalService.updateJournalArticle(
					importJournalArticle);

			Assert.assertNotEquals(
				journalArticle,
				importJournalArticle.getExternalReferenceCode());
		}

		initExport();

		StagedModelDataHandlerUtil.exportStagedModel(
			portletDataContext, journalArticle);

		try (SafeCloseable safeCloseable = initImportWithSafeCloseable()) {
			StagedModel exportedStagedModel = readExportedStagedModel(
				journalArticle);

			Assert.assertNotNull(exportedStagedModel);

			try {
				ExportImportThreadLocal.setPortletImportInProcess(true);

				StagedModelDataHandlerUtil.importStagedModel(
					portletDataContext, exportedStagedModel);
			}
			finally {
				ExportImportThreadLocal.setPortletImportInProcess(false);
			}

			JournalArticle importJournalArticle =
				JournalArticleLocalServiceUtil.
					fetchJournalArticleByUuidAndGroupId(
						journalArticle.getUuid(), liveGroup.getGroupId());

			Assert.assertEquals(
				journalArticle.getExternalReferenceCode(),
				importJournalArticle.getExternalReferenceCode());
		}
	}

	@Test
	@TestInfo({"LPD-21420", "LPD-123106"})
	public void testArticleWithAssetDisplayPageEntry() throws Exception {
		JournalArticle journalArticle = JournalTestUtil.addArticle(
			stagingGroup.getGroupId(),
			JournalFolderConstants.DEFAULT_PARENT_FOLDER_ID);

		LayoutPageTemplateEntry layoutPageTemplateEntry =
			DisplayPageTemplateTestUtil.addDisplayPageTemplate(
				stagingGroup.getGroupId(),
				_portal.getClassNameId(JournalArticle.class),
				journalArticle.getDDMStructureKey(), true,
				WorkflowConstants.STATUS_APPROVED);

		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext(stagingGroup.getGroupId());

		AssetDisplayPageEntry assetDisplayPageEntry =
			_assetDisplayPageEntryLocalService.addAssetDisplayPageEntry(
				journalArticle.getUserId(), stagingGroup.getGroupId(),
				_portal.getClassNameId(JournalArticle.class),
				journalArticle.getResourcePrimKey(),
				layoutPageTemplateEntry.getLayoutPageTemplateEntryId(),
				AssetDisplayPageConstants.TYPE_SPECIFIC, serviceContext);

		LayoutPageTemplateStructure layoutPageTemplateStructure =
			_layoutPageTemplateStructureLocalService.
				fetchLayoutPageTemplateStructure(
					stagingGroup.getGroupId(),
					layoutPageTemplateEntry.getPlid());

		LayoutStructure layoutStructure = LayoutStructure.of(
			layoutPageTemplateStructure.getDefaultSegmentsExperienceData());

		long defaultSegmentsExperienceId =
			_segmentsExperienceLocalService.fetchDefaultSegmentsExperienceId(
				layoutPageTemplateStructure.getPlid());

		FragmentEntryLink fragmentEntryLink =
			_fragmentEntryLinkLocalService.addFragmentEntryLink(
				null, layoutPageTemplateStructure.getUserId(),
				stagingGroup.getGroupId(), null, null, null,
				defaultSegmentsExperienceId,
				layoutPageTemplateStructure.getPlid(), StringPool.BLANK,
				StringPool.BLANK, StringPool.BLANK, StringPool.BLANK,
				JSONUtil.put(
					"instanceId", StringUtil.randomId()
				).put(
					"portletId", JournalContentPortletKeys.JOURNAL_CONTENT
				).toString(),
				StringPool.BLANK, 0, StringPool.BLANK,
				FragmentConstants.TYPE_PORTLET, serviceContext);

		layoutStructure.addFragmentStyledLayoutStructureItem(
			fragmentEntryLink.getFragmentEntryLinkId(),
			layoutStructure.getMainItemId(), 0);

		_layoutPageTemplateStructureLocalService.
			updateLayoutPageTemplateStructureData(
				TestPropsValues.getUserId(),
				layoutPageTemplateStructure.getGroupId(),
				layoutPageTemplateStructure.getPlid(),
				defaultSegmentsExperienceId, layoutStructure.toString());

		PortletPreferences portletPreferences =
			_portletPreferencesLocalService.getPreferences(
				stagingGroup.getCompanyId(), PortletKeys.PREFS_OWNER_ID_DEFAULT,
				PortletKeys.PREFS_OWNER_TYPE_ARCHIVED, 0,
				JournalContentPortletKeys.JOURNAL_CONTENT);

		portletPreferences.setValue(
			"articleExternalReferenceCode",
			journalArticle.getExternalReferenceCode());
		portletPreferences.setValue(
			"groupExternalReferenceCode",
			stagingGroup.getExternalReferenceCode());

		_portletPreferencesLocalService.addPortletPreferences(
			stagingGroup.getCompanyId(), PortletKeys.PREFS_OWNER_ID_DEFAULT,
			PortletKeys.PREFS_OWNER_TYPE_LAYOUT,
			layoutPageTemplateStructure.getPlid(),
			JournalContentPortletKeys.JOURNAL_CONTENT,
			_portletLocalService.fetchPortletById(
				stagingGroup.getCompanyId(),
				JournalContentPortletKeys.JOURNAL_CONTENT),
			PortletPreferencesFactoryUtil.toXML(portletPreferences));

		LayoutPageTemplateEntryLocalServiceUtil.addLayoutPageTemplateEntry(
			layoutPageTemplateEntry.getExternalReferenceCode(),
			TestPropsValues.getUserId(), liveGroup.getGroupId(), 0, null,
			_portal.getClassNameId(JournalArticle.class), null,
			RandomTestUtil.randomString(),
			LayoutPageTemplateEntryTypeConstants.DISPLAY_PAGE, 0, true, 0, 0, 0,
			WorkflowConstants.STATUS_APPROVED,
			ServiceContextTestUtil.getServiceContext(
				liveGroup.getGroupId(), TestPropsValues.getUserId()));

		_publishArticle(journalArticle);

		Assert.assertNotNull(_fetchLiveAssetDisplayPageEntry(journalArticle));

		assetDisplayPageEntry.setModifiedDate(new Date(0));

		assetDisplayPageEntry =
			_assetDisplayPageEntryLocalService.updateAssetDisplayPageEntry(
				assetDisplayPageEntry);

		_publishArticles(
			Collections.singletonMap(
				"_journal_referenced-content-behavior",
				new String[] {"include-if-modified"}),
			journalArticle);

		Assert.assertNotNull(_fetchLiveAssetDisplayPageEntry(journalArticle));

		JournalArticle updatedJournalArticle = JournalTestUtil.updateArticle(
			journalArticle);

		JournalTestUtil.updateArticle(updatedJournalArticle);

		_publishArticles(
			Collections.emptyMap(), journalArticle, updatedJournalArticle);

		Assert.assertNotNull(_fetchLiveAssetDisplayPageEntry(journalArticle));

		assetDisplayPageEntry =
			_assetDisplayPageEntryLocalService.fetchAssetDisplayPageEntry(
				assetDisplayPageEntry.getAssetDisplayPageEntryId());

		Assert.assertEquals(
			journalArticle.getResourcePrimKey(),
			assetDisplayPageEntry.getClassPK());

		_assetDisplayPageEntryLocalService.deleteAssetDisplayPageEntry(
			assetDisplayPageEntry);

		_publishArticle(journalArticle);

		Assert.assertNull(_fetchLiveAssetDisplayPageEntry(journalArticle));
	}

	@Test
	public void testArticleWithDeletedSmallImage() throws Exception {
		FileEntry fileEntry = _dlAppLocalService.addFileEntry(
			null, TestPropsValues.getUserId(), stagingGroup.getGroupId(),
			DLFolderConstants.DEFAULT_PARENT_FOLDER_ID,
			RandomTestUtil.randomString(), ContentTypes.TEXT_PLAIN,
			RandomTestUtil.randomBytes(), null, null, null,
			ServiceContextTestUtil.getServiceContext(
				stagingGroup.getGroupId()));

		_dlTrashLocalService.moveFileEntryToTrash(
			TestPropsValues.getUserId(), fileEntry.getRepositoryId(),
			fileEntry.getFileEntryId());

		_testArticleWithDeletedSmallImage(fileEntry.getFileEntryId());

		_dlAppLocalService.deleteFileEntry(fileEntry.getFileEntryId());

		_testArticleWithDeletedSmallImage(fileEntry.getFileEntryId());
	}

	@Test
	public void testArticleWithSmallImageURL() throws Exception {
		JournalArticle journalArticle = JournalTestUtil.addArticle(
			stagingGroup.getGroupId(),
			JournalFolderConstants.DEFAULT_PARENT_FOLDER_ID);

		journalArticle.setSmallImage(true);
		journalArticle.setSmallImageURL(RandomTestUtil.randomString());

		journalArticle = JournalTestUtil.updateArticle(journalArticle);

		exportImportStagedModel(journalArticle);
	}

	@Test
	public void testArticlesWithSameResourceUUID() throws Exception {
		initExport();

		JournalArticle journalArticle = JournalTestUtil.addArticle(
			stagingGroup.getGroupId(),
			JournalFolderConstants.DEFAULT_PARENT_FOLDER_ID);

		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext(liveGroup.getGroupId());

		serviceContext.setAttribute(
			"articleResourceUuid", journalArticle.getArticleResourceUuid());
		serviceContext.setCommand(Constants.ADD);
		serviceContext.setLayoutFullURL("http://localhost");

		JournalArticle importJournalArticle = JournalTestUtil.addArticle(
			liveGroup.getGroupId(), journalArticle.getFolderId(),
			serviceContext);

		Assert.assertEquals(
			journalArticle.getArticleResourceUuid(),
			importJournalArticle.getArticleResourceUuid());
		Assert.assertEquals(
			liveGroup.getGroupId(), importJournalArticle.getGroupId());
		Assert.assertNotEquals(
			journalArticle.getUuid(), importJournalArticle.getUuid());

		StagedModelDataHandlerUtil.exportStagedModel(
			portletDataContext, journalArticle);

		try (SafeCloseable safeCloseable = initImportWithSafeCloseable()) {
			StagedModel exportedStagedModel = readExportedStagedModel(
				journalArticle);

			Assert.assertNotNull(exportedStagedModel);

			ExportImportThreadLocal.setPortletImportInProcess(true);

			try {
				StagedModelDataHandlerUtil.importStagedModel(
					portletDataContext, exportedStagedModel);
			}
			finally {
				ExportImportThreadLocal.setPortletImportInProcess(false);
			}

			importJournalArticle =
				JournalArticleLocalServiceUtil.
					fetchJournalArticleByUuidAndGroupId(
						journalArticle.getUuid(), liveGroup.getGroupId());

			Assert.assertNotNull(importJournalArticle);
			Assert.assertEquals(
				journalArticle.getVersion(), importJournalArticle.getVersion(),
				0D);
		}
	}

	@Override
	@Test
	public void testCleanAssetCategoriesAndTags() throws Exception {
		ExportImportThreadLocal.setLayoutImportInProcess(true);

		try {
			super.testCleanAssetCategoriesAndTags();
		}
		finally {
			ExportImportThreadLocal.setLayoutImportInProcess(false);
		}
	}

	@Test
	public void testCompanyScopeDependencies() throws Exception {
		initExport();

		Map<String, List<StagedModel>> dependentStagedModelsMap =
			addCompanyDependencies();

		StagedModel stagedModel = addStagedModel(
			stagingGroup, dependentStagedModelsMap);

		StagedModelDataHandlerUtil.exportStagedModel(
			portletDataContext, stagedModel);

		try (SafeCloseable safeCloseable = initImportWithSafeCloseable()) {
			StagedModel exportedStagedModel = readExportedStagedModel(
				stagedModel);

			Assert.assertNotNull(exportedStagedModel);

			StagedModelDataHandlerUtil.importStagedModel(
				portletDataContext, exportedStagedModel);

			validateCompanyDependenciesImport(
				dependentStagedModelsMap, liveGroup);
		}
	}

	@Test
	public void testCopyAsNewCreatesNewJournalArticle() throws Exception {
		initExport();

		JournalArticle journalArticle = JournalTestUtil.addArticle(
			stagingGroup.getGroupId(),
			JournalFolderConstants.DEFAULT_PARENT_FOLDER_ID);

		StagedModelDataHandlerUtil.exportStagedModel(
			portletDataContext, journalArticle);

		try (SafeCloseable safeCloseable = initImportWithSafeCloseable()) {
			StagedModel exportedStagedModel = readExportedStagedModel(
				journalArticle);

			portletDataContext.setDataStrategy(
				PortletDataHandlerKeys.DATA_STRATEGY_COPY_AS_NEW);

			StagedModelDataHandlerUtil.importStagedModel(
				portletDataContext, exportedStagedModel);
		}

		try (SafeCloseable safeCloseable = initImportWithSafeCloseable()) {
			StagedModel exportedStagedModel = readExportedStagedModel(
				journalArticle);

			portletDataContext.setDataStrategy(
				PortletDataHandlerKeys.DATA_STRATEGY_COPY_AS_NEW);

			StagedModelDataHandlerUtil.importStagedModel(
				portletDataContext, exportedStagedModel);

			List<JournalArticle> articles =
				_journalArticleLocalService.getArticles(liveGroup.getGroupId());

			Assert.assertEquals(articles.toString(), 2, articles.size());
		}
	}

	@Test
	@TestInfo("LPD-118779")
	public void testExpiredArticleWithApprovedVersion() throws Exception {
		JournalArticle article = JournalTestUtil.addArticle(
			stagingGroup.getGroupId(),
			JournalFolderConstants.DEFAULT_PARENT_FOLDER_ID);

		_publishArticle(article);

		JournalArticle latestArticle = JournalTestUtil.updateArticle(article);

		_publishArticle(latestArticle);

		latestArticle = JournalTestUtil.expireArticle(
			stagingGroup.getGroupId(), latestArticle,
			latestArticle.getVersion());

		try {
			ExportImportThreadLocal.setPortletStagingInProcess(true);

			_publishArticle(latestArticle);
		}
		finally {
			ExportImportThreadLocal.setPortletStagingInProcess(false);
		}

		JournalArticle liveArticle = _journalArticleLocalService.getArticle(
			liveGroup.getGroupId(), article.getArticleId(),
			article.getVersion());

		Assert.assertEquals(
			WorkflowConstants.STATUS_APPROVED, liveArticle.getStatus());
	}

	@Test
	public void testExpiredArticleWithLastVersionDraftStatus()
		throws Exception {

		initExport();

		JournalArticle journalArticle = JournalTestUtil.addArticleWithWorkflow(
			stagingGroup.getGroupId(), true);

		LayoutPageTemplateEntry layoutPageTemplateEntry =
			DisplayPageTemplateTestUtil.addDisplayPageTemplate(
				stagingGroup.getGroupId(),
				_portal.getClassNameId(JournalArticle.class),
				journalArticle.getDDMStructureKey(), true,
				WorkflowConstants.STATUS_APPROVED);

		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext(stagingGroup.getGroupId());

		_assetDisplayPageEntryLocalService.addAssetDisplayPageEntry(
			journalArticle.getUserId(), stagingGroup.getGroupId(),
			_portal.getClassNameId(JournalArticle.class),
			journalArticle.getResourcePrimKey(),
			layoutPageTemplateEntry.getLayoutPageTemplateEntryId(),
			AssetDisplayPageConstants.TYPE_DEFAULT, serviceContext);

		journalArticle = updateArticleStatus(
			journalArticle, WorkflowConstants.STATUS_APPROVED,
			journalArticle.getUserId());

		journalArticle = _journalArticleLocalService.expireArticle(
			journalArticle.getUserId(), stagingGroup.getGroupId(),
			journalArticle.getArticleId(), journalArticle.getVersion(),
			journalArticle.getUrlTitle(), serviceContext);

		// Do not assign to the "journalArticle" variable because the draft
		// status is not exportable

		updateArticleStatus(
			journalArticle, WorkflowConstants.STATUS_DRAFT,
			journalArticle.getUserId());

		portletDataContext.setPortletId(JournalPortletKeys.JOURNAL);

		StagedModelDataHandlerUtil.exportStagedModel(
			portletDataContext, journalArticle);

		try (SafeCloseable safeCloseable = initImportWithSafeCloseable()) {
			StagedModel exportedStagedModel = readExportedStagedModel(
				journalArticle);

			Assert.assertNotNull(exportedStagedModel);

			LayoutPageTemplateEntryLocalServiceUtil.addLayoutPageTemplateEntry(
				layoutPageTemplateEntry.getExternalReferenceCode(),
				TestPropsValues.getUserId(), liveGroup.getGroupId(), 0, null,
				_portal.getClassNameId(JournalArticle.class), null,
				RandomTestUtil.randomString(),
				LayoutPageTemplateEntryTypeConstants.DISPLAY_PAGE, 0, true, 0,
				0, 0, WorkflowConstants.STATUS_APPROVED,
				ServiceContextTestUtil.getServiceContext(
					liveGroup.getGroupId(), TestPropsValues.getUserId()));

			boolean portletImportInProcess =
				ExportImportThreadLocal.isPortletImportInProcess();

			try {
				ExportImportThreadLocal.setPortletImportInProcess(true);

				StagedModelDataHandlerUtil.importStagedModel(
					portletDataContext, exportedStagedModel);
			}
			finally {
				ExportImportThreadLocal.setPortletImportInProcess(
					portletImportInProcess);
			}

			JournalArticle importJournalArticle =
				JournalArticleLocalServiceUtil.
					fetchJournalArticleByUuidAndGroupId(
						journalArticle.getUuid(), liveGroup.getGroupId());

			Assert.assertNotNull(importJournalArticle);

			Assert.assertEquals(
				WorkflowConstants.STATUS_EXPIRED,
				importJournalArticle.getStatus());
		}
	}

	@Test
	@TestInfo("LPD-118779")
	public void testExpiredArticleWithoutApprovedVersion() throws Exception {
		JournalArticle article = JournalTestUtil.addArticle(
			stagingGroup.getGroupId(),
			JournalFolderConstants.DEFAULT_PARENT_FOLDER_ID);

		_publishArticle(article);

		JournalArticle updatedArticle = JournalTestUtil.updateArticle(article);

		_publishArticle(updatedArticle);

		JournalArticle scheduledLiveArticle =
			_journalArticleLocalService.getArticle(
				liveGroup.getGroupId(), article.getArticleId(),
				updatedArticle.getVersion());

		scheduledLiveArticle.setStatus(WorkflowConstants.STATUS_SCHEDULED);

		_journalArticleLocalService.updateJournalArticle(scheduledLiveArticle);

		JournalTestUtil.updateArticle(updatedArticle);

		JournalTestUtil.expireArticle(stagingGroup.getGroupId(), article);

		try {
			ExportImportThreadLocal.setPortletStagingInProcess(true);

			_publishArticle(
				_journalArticleLocalService.getLatestArticle(
					stagingGroup.getGroupId(), article.getArticleId()));
		}
		finally {
			ExportImportThreadLocal.setPortletStagingInProcess(false);
		}

		List<JournalArticle> liveArticles =
			_journalArticleLocalService.getArticles(
				liveGroup.getGroupId(), article.getArticleId());

		Assert.assertEquals(liveArticles.toString(), 3, liveArticles.size());

		for (JournalArticle liveArticle : liveArticles) {
			Assert.assertEquals(
				String.valueOf(liveArticle.getVersion()),
				WorkflowConstants.STATUS_EXPIRED, liveArticle.getStatus());
		}
	}

	@Test
	public void testFileEntryFriendlyURLRetained() throws Exception {
		initExport();

		DLFolder dlFolder = DLTestUtil.addDLFolder(stagingGroup.getGroupId());

		DLFileEntry dlFileEntry = DLTestUtil.addDLFileEntry(
			dlFolder.getFolderId());

		_dlFileEntryLocalService.updateStatus(
			TestPropsValues.getUserId(), dlFileEntry,
			dlFileEntry.getLatestFileVersion(true),
			WorkflowConstants.STATUS_APPROVED,
			ServiceContextTestUtil.getServiceContext(dlFolder.getGroupId()),
			new HashMap<>());

		FriendlyURLEntry mainFriendlyURLEntry =
			_friendlyURLEntryLocalService.getMainFriendlyURLEntry(
				_portal.getClassNameId(FileEntry.class),
				dlFileEntry.getFileEntryId());

		String stagingGroupDLFileEntryFriendlyURL = StringBundler.concat(
			"http://localhost:", PortalUtil.getPortalServerPort(false),
			"/documents/d", stagingGroup.getFriendlyURL(), StringPool.SLASH,
			mainFriendlyURLEntry.getUrlTitle());

		JournalArticle journalArticle = JournalTestUtil.addArticle(
			stagingGroup.getGroupId(),
			JournalFolderConstants.DEFAULT_PARENT_FOLDER_ID,
			RandomTestUtil.randomString(),
			"<a href=\"" + stagingGroupDLFileEntryFriendlyURL + "\">Link</a>");

		StagedModelDataHandlerUtil.exportStagedModel(
			portletDataContext, journalArticle);

		try (SafeCloseable safeCloseable = initImportWithSafeCloseable()) {
			StagedModel exportedStagedModel = readExportedStagedModel(
				journalArticle);

			Assert.assertNotNull(exportedStagedModel);

			ExportImportThreadLocal.setPortletImportInProcess(true);

			try {
				StagedModelDataHandlerUtil.importStagedModel(
					portletDataContext, exportedStagedModel);
			}
			finally {
				ExportImportThreadLocal.setPortletImportInProcess(false);
			}

			JournalArticle importedJournalArticle =
				JournalArticleLocalServiceUtil.
					fetchJournalArticleByUuidAndGroupId(
						journalArticle.getUuid(), liveGroup.getGroupId());

			Assert.assertNotNull(importedJournalArticle);

			String content = journalArticle.getContent();

			String liveGroupDLFileEntryFriendlyURL = StringBundler.concat(
				"http://localhost:", PortalUtil.getPortalServerPort(false),
				"/documents/d", liveGroup.getFriendlyURL(), StringPool.SLASH,
				mainFriendlyURLEntry.getUrlTitle());

			Assert.assertEquals(
				content.replaceAll(
					stagingGroupDLFileEntryFriendlyURL,
					liveGroupDLFileEntryFriendlyURL),
				importedJournalArticle.getContent());
		}
	}

	@Test
	public void testPreloadedArticlesWithDifferentResourceUUID()
		throws Exception {

		initExport();

		User guestUser = UserLocalServiceUtil.getGuestUser(
			TestPropsValues.getCompanyId());

		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext(
				stagingGroup.getGroupId(), guestUser.getUserId());

		serviceContext.setCommand(Constants.ADD);
		serviceContext.setLayoutFullURL("http://localhost");

		JournalArticle journalArticle = JournalTestUtil.addArticle(
			stagingGroup.getGroupId(),
			JournalFolderConstants.DEFAULT_PARENT_FOLDER_ID,
			RandomTestUtil.randomString(), false, serviceContext);

		JournalTestUtil.addArticle(
			liveGroup.getGroupId(), journalArticle.getFolderId(),
			journalArticle.getArticleId(), false);

		User user = UserTestUtil.addUser();

		journalArticle.setUserId(user.getUserId());

		journalArticle = JournalTestUtil.updateArticle(journalArticle);

		StagedModelDataHandlerUtil.exportStagedModel(
			portletDataContext, journalArticle);

		try (SafeCloseable safeCloseable = initImportWithSafeCloseable()) {
			StagedModel exportedStagedModel = readExportedStagedModel(
				journalArticle);

			Assert.assertNotNull(exportedStagedModel);

			ExportImportThreadLocal.setPortletImportInProcess(true);

			try {
				StagedModelDataHandlerUtil.importStagedModel(
					portletDataContext, exportedStagedModel);
			}
			finally {
				ExportImportThreadLocal.setPortletImportInProcess(false);
			}

			JournalArticle importJournalArticle =
				JournalArticleLocalServiceUtil.
					fetchJournalArticleByUuidAndGroupId(
						journalArticle.getUuid(), liveGroup.getGroupId());

			Assert.assertNotNull(importJournalArticle);
			Assert.assertEquals(
				journalArticle.getArticleId(),
				importJournalArticle.getArticleId());
			Assert.assertNotEquals(
				journalArticle.getArticleResourceUuid(),
				importJournalArticle.getArticleResourceUuid());
		}
	}

	@Test
	public void testRenameDLFolder() throws Exception {
		initExport();

		JournalArticle journalArticle = null;

		Class<?> clazz = getClass();

		DDMFormDeserializerDeserializeRequest.Builder builder =
			DDMFormDeserializerDeserializeRequest.Builder.newBuilder(
				JSONUtil.put(
					"availableLanguageIds", JSONUtil.putAll("en_US")
				).put(
					"defaultLanguageId", "en_US"
				).put(
					"fields",
					JSONUtil.putAll(
						JSONUtil.put(
							"dataType", "image"
						).put(
							"name", "image"
						).put(
							"type", "image"
						))
				).toString());

		DDMFormDeserializerDeserializeResponse
			ddmFormDeserializerDeserializeResponse =
				_ddmFormDeserializer.deserialize(builder.build());

		DDMStructure ddmStructure = DDMStructureTestUtil.addStructure(
			stagingGroup.getGroupId(), JournalArticle.class.getName(),
			ddmFormDeserializerDeserializeResponse.getDDMForm());

		try (InputStream inputStream = clazz.getResourceAsStream(
				"/com/liferay/journal/dependencies/liferay.png")) {

			FileEntry tempFileEntry = TempFileEntryUtil.addTempFileEntry(
				String.valueOf(UUID.randomUUID()), stagingGroup.getGroupId(),
				TestPropsValues.getUserId(), JournalArticle.class.getName(),
				"image.png", inputStream, ContentTypes.IMAGE_PNG);

			StringBundler sb = new StringBundler(12);

			sb.append("<?xml version=\"1.0\"?>");
			sb.append("<root available-locales=\"en_US,es_ES\" ");
			sb.append("default-locale=\"en_US\">");
			sb.append("<dynamic-element index-type=\"text\" ");
			sb.append("instance-id=\"dqqn\" name=\"image\" ");
			sb.append("type=\"image\">");
			sb.append("<dynamic-content language-id=\"en_US\">");
			sb.append("<![CDATA[{\"alt\": \"alt text\",\"groupId\": \"");
			sb.append(String.valueOf(stagingGroup.getGroupId()));
			sb.append("\",\"uuid\": \"");
			sb.append(tempFileEntry.getUuid());
			sb.append("\"}]]></dynamic-content></dynamic-element></root>");

			journalArticle = JournalTestUtil.addArticleWithXMLContent(
				stagingGroup.getGroupId(), sb.toString(),
				ddmStructure.getStructureKey(), null);
		}

		StagedModelDataHandlerUtil.exportStagedModel(
			portletDataContext, journalArticle);

		try (SafeCloseable safeCloseable = initImportWithSafeCloseable()) {
			StagedModel exportedStagedModel = readExportedStagedModel(
				journalArticle);

			ExportImportThreadLocal.setPortletImportInProcess(true);

			try {
				StagedModelDataHandlerUtil.importStagedModel(
					portletDataContext, exportedStagedModel);
			}
			finally {
				ExportImportThreadLocal.setPortletImportInProcess(false);
			}

			JournalArticle importedJournalArticle =
				_journalArticleLocalService.fetchJournalArticleByUuidAndGroupId(
					journalArticle.getUuid(), liveGroup.getGroupId());

			Assert.assertNotNull(importedJournalArticle);
			Assert.assertNotEquals(
				journalArticle.getResourcePrimKey(),
				importedJournalArticle.getResourcePrimKey());

			DLFolder defaultParentDLFolder = _dlFolderLocalService.getFolder(
				importedJournalArticle.getGroupId(),
				JournalFolderConstants.DEFAULT_PARENT_FOLDER_ID,
				JournalConstants.RESOURCE_NAME);

			DLFolder renamedDLFolder = _dlFolderLocalService.fetchFolder(
				liveGroup.getGroupId(), defaultParentDLFolder.getFolderId(),
				String.valueOf(importedJournalArticle.getResourcePrimKey()));

			Assert.assertNotNull(renamedDLFolder);

			DLFolder existingDLFolder = _dlFolderLocalService.fetchFolder(
				liveGroup.getGroupId(), defaultParentDLFolder.getFolderId(),
				String.valueOf(journalArticle.getResourcePrimKey()));

			Assert.assertNull(existingDLFolder);
		}
	}

	@Test
	public void testStatusByUserIdAndStatusByUserName() throws Exception {
		initExport();

		JournalArticle journalArticle = JournalTestUtil.addArticle(
			stagingGroup.getGroupId(),
			JournalFolderConstants.DEFAULT_PARENT_FOLDER_ID);

		User user = UserTestUtil.addUser(
			RandomTestUtil.randomString(4), liveGroup.getGroupId());

		journalArticle.setStatusByUserId(user.getUserId());
		journalArticle.setStatusByUserName(user.getFullName());

		StagedModelDataHandlerUtil.exportStagedModel(
			portletDataContext, journalArticle);

		try (SafeCloseable safeCloseable = initImportWithSafeCloseable()) {
			StagedModel exportedStagedModel = readExportedStagedModel(
				journalArticle);

			Assert.assertNotNull(exportedStagedModel);

			try {
				ExportImportThreadLocal.setPortletImportInProcess(true);

				StagedModelDataHandlerUtil.importStagedModel(
					portletDataContext, exportedStagedModel);
			}
			finally {
				ExportImportThreadLocal.setPortletImportInProcess(false);
			}

			JournalArticle importJournalArticle =
				JournalArticleLocalServiceUtil.
					fetchJournalArticleByUuidAndGroupId(
						journalArticle.getUuid(), liveGroup.getGroupId());

			Assert.assertEquals(
				journalArticle.getStatusByUserId(),
				importJournalArticle.getStatusByUserId());
			Assert.assertEquals(
				journalArticle.getStatusByUserName(),
				importJournalArticle.getStatusByUserName());
		}
	}

	protected Map<String, List<StagedModel>> addCompanyDependencies()
		throws Exception {

		Map<String, List<StagedModel>> dependentStagedModelsMap =
			new HashMap<>();

		Company company = CompanyLocalServiceUtil.fetchCompany(
			stagingGroup.getCompanyId());

		Group companyGroup = company.getGroup();

		DDMStructure ddmStructure = DDMStructureTestUtil.addStructure(
			companyGroup.getGroupId(), JournalArticle.class.getName());

		addDependentStagedModel(
			dependentStagedModelsMap, DDMStructure.class, ddmStructure);

		DDMTemplate ddmTemplate = DDMTemplateTestUtil.addTemplate(
			companyGroup.getGroupId(), ddmStructure.getStructureId(),
			_portal.getClassNameId(JournalArticle.class));

		addDependentStagedModel(
			dependentStagedModelsMap, DDMTemplate.class, ddmTemplate);

		JournalFolder folder = JournalTestUtil.addFolder(
			stagingGroup.getGroupId(), RandomTestUtil.randomString());

		addDependentStagedModel(
			dependentStagedModelsMap, JournalFolder.class, folder);

		return dependentStagedModelsMap;
	}

	@Override
	protected Map<String, List<StagedModel>> addDependentStagedModelsMap(
			Group group)
		throws Exception {

		Map<String, List<StagedModel>> dependentStagedModelsMap =
			new LinkedHashMap<>();

		DDMStructure ddmStructure = DDMStructureTestUtil.addStructure(
			group.getGroupId(), JournalArticle.class.getName());

		DDMTemplate ddmTemplate = DDMTemplateTestUtil.addTemplate(
			group.getGroupId(), ddmStructure.getStructureId(),
			_portal.getClassNameId(JournalArticle.class));

		addDependentStagedModel(
			dependentStagedModelsMap, DDMTemplate.class, ddmTemplate);

		addDependentStagedModel(
			dependentStagedModelsMap, DDMStructure.class, ddmStructure);

		JournalFolder folder = JournalTestUtil.addFolder(
			group.getGroupId(), RandomTestUtil.randomString());

		addDependentStagedModel(
			dependentStagedModelsMap, JournalFolder.class, folder);

		return dependentStagedModelsMap;
	}

	@Override
	protected StagedModel addStagedModel(
			Group group,
			Map<String, List<StagedModel>> dependentStagedModelsMap)
		throws Exception {

		List<StagedModel> folderDependentStagedModels =
			dependentStagedModelsMap.get(JournalFolder.class.getSimpleName());

		JournalFolder folder = (JournalFolder)folderDependentStagedModels.get(
			0);

		List<StagedModel> ddmStructureDependentStagedModels =
			dependentStagedModelsMap.get(DDMStructure.class.getSimpleName());

		DDMStructure ddmStructure =
			(DDMStructure)ddmStructureDependentStagedModels.get(0);

		List<StagedModel> ddmTemplateDependentStagedModels =
			dependentStagedModelsMap.get(DDMTemplate.class.getSimpleName());

		DDMTemplate ddmTemplate =
			(DDMTemplate)ddmTemplateDependentStagedModels.get(0);

		return JournalTestUtil.addArticleWithXMLContent(
			group.getGroupId(), folder.getFolderId(),
			JournalArticleConstants.CLASS_NAME_ID_DEFAULT,
			DDMStructureTestUtil.getSampleStructuredContent(),
			ddmStructure.getStructureKey(), ddmTemplate.getTemplateKey());
	}

	@Override
	protected List<StagedModel> addWorkflowedStagedModels(Group group)
		throws Exception {

		List<StagedModel> stagedModels = new ArrayList<>();

		stagedModels.add(
			JournalTestUtil.addArticleWithWorkflow(group.getGroupId(), true));

		stagedModels.add(
			JournalTestUtil.addArticleWithWorkflow(group.getGroupId(), false));

		JournalArticle expiredArticle = JournalTestUtil.addArticleWithWorkflow(
			group.getGroupId(), true);

		expiredArticle = JournalArticleLocalServiceUtil.expireArticle(
			TestPropsValues.getUserId(), group.getGroupId(),
			expiredArticle.getArticleId(), expiredArticle.getVersion(),
			expiredArticle.getUrlTitle(),
			ServiceContextTestUtil.getServiceContext());

		stagedModels.add(expiredArticle);

		return stagedModels;
	}

	@Override
	protected StagedModel getStagedModel(String uuid, Group group)
		throws PortalException {

		return JournalArticleLocalServiceUtil.getJournalArticleByUuidAndGroupId(
			uuid, group.getGroupId());
	}

	@Override
	protected Class<? extends StagedModel> getStagedModelClass() {
		return JournalArticle.class;
	}

	@Override
	protected boolean isCommentableStagedModel() {
		return true;
	}

	protected JournalArticle updateArticleStatus(
			JournalArticle article, int status, long userId)
		throws Exception {

		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext();

		if (status == WorkflowConstants.STATUS_DRAFT) {
			serviceContext.setWorkflowAction(
				WorkflowConstants.ACTION_SAVE_DRAFT);
		}
		else {
			serviceContext.setWorkflowAction(WorkflowConstants.ACTION_PUBLISH);
		}

		return JournalTestUtil.updateArticle(
			userId, article, article.getTitleMap(), article.getContent(), false,
			true, serviceContext);
	}

	protected void validateCompanyDependenciesImport(
			Map<String, List<StagedModel>> dependentStagedModelsMap,
			Group group)
		throws Exception {

		List<StagedModel> ddmStructureDependentStagedModels =
			dependentStagedModelsMap.get(DDMStructure.class.getSimpleName());

		DDMStructure ddmStructure =
			(DDMStructure)ddmStructureDependentStagedModels.get(0);

		Assert.assertNull(
			"Company DDM structure dependency should not be imported",
			_ddmStructureLocalService.fetchDDMStructureByUuidAndGroupId(
				ddmStructure.getUuid(), group.getGroupId()));

		Assert.assertEquals(
			ddmStructureDependentStagedModels.toString(), 1,
			ddmStructureDependentStagedModels.size());

		List<StagedModel> ddmTemplateDependentStagedModels =
			dependentStagedModelsMap.get(DDMTemplate.class.getSimpleName());

		DDMTemplate ddmTemplate =
			(DDMTemplate)ddmTemplateDependentStagedModels.get(0);

		Assert.assertNull(
			"Company DDM template dependency should not be imported",
			DDMTemplateLocalServiceUtil.fetchDDMTemplateByUuidAndGroupId(
				ddmTemplate.getUuid(), group.getGroupId()));

		Assert.assertEquals(
			ddmTemplateDependentStagedModels.toString(), 1,
			ddmTemplateDependentStagedModels.size());

		List<StagedModel> folderDependentStagedModels =
			dependentStagedModelsMap.get(JournalFolder.class.getSimpleName());

		JournalFolder folder = (JournalFolder)folderDependentStagedModels.get(
			0);

		JournalFolderLocalServiceUtil.getJournalFolderByUuidAndGroupId(
			folder.getUuid(), group.getGroupId());

		Assert.assertEquals(
			folderDependentStagedModels.toString(), 1,
			folderDependentStagedModels.size());
	}

	@Override
	protected void validateImport(
			Map<String, List<StagedModel>> dependentStagedModelsMap,
			Group group)
		throws Exception {

		List<StagedModel> ddmStructureDependentStagedModels =
			dependentStagedModelsMap.get(DDMStructure.class.getSimpleName());

		DDMStructure ddmStructure =
			(DDMStructure)ddmStructureDependentStagedModels.get(0);

		_ddmStructureLocalService.getDDMStructureByUuidAndGroupId(
			ddmStructure.getUuid(), group.getGroupId());

		Assert.assertEquals(
			ddmStructureDependentStagedModels.toString(), 1,
			ddmStructureDependentStagedModels.size());

		List<StagedModel> ddmTemplateDependentStagedModels =
			dependentStagedModelsMap.get(DDMTemplate.class.getSimpleName());

		DDMTemplate ddmTemplate =
			(DDMTemplate)ddmTemplateDependentStagedModels.get(0);

		DDMTemplateLocalServiceUtil.getDDMTemplateByUuidAndGroupId(
			ddmTemplate.getUuid(), group.getGroupId());

		Assert.assertEquals(
			ddmTemplateDependentStagedModels.toString(), 1,
			ddmTemplateDependentStagedModels.size());

		List<StagedModel> folderDependentStagedModels =
			dependentStagedModelsMap.get(JournalFolder.class.getSimpleName());

		JournalFolder folder = (JournalFolder)folderDependentStagedModels.get(
			0);

		JournalFolderLocalServiceUtil.getJournalFolderByUuidAndGroupId(
			folder.getUuid(), group.getGroupId());

		Assert.assertEquals(
			folderDependentStagedModels.toString(), 1,
			folderDependentStagedModels.size());
	}

	@Override
	protected void validateImport(
			StagedModel stagedModel, StagedModelAssets stagedModelAssets,
			Map<String, List<StagedModel>> dependentStagedModelsMap,
			Group group)
		throws Exception {

		JournalArticle article = (JournalArticle)stagedModel;

		JournalArticleResource articleResource =
			JournalArticleResourceUtil.fetchByUUID_G(
				article.getArticleResourceUuid(), group.getGroupId());

		Assert.assertNotNull(articleResource);

		JournalArticle importedArticle =
			JournalArticleLocalServiceUtil.getLatestArticle(
				articleResource.getResourcePrimKey(), article.getStatus(),
				false);

		_validateDDMStructureId(importedArticle, article);

		validateAssets(importedArticle, stagedModelAssets, group);

		validateComments(article, importedArticle, group);

		validateImport(dependentStagedModelsMap, group);
	}

	@Override
	protected void validateImportedStagedModel(
			StagedModel stagedModel, StagedModel importedStagedModel)
		throws Exception {

		super.validateImportedStagedModel(stagedModel, importedStagedModel);

		JournalArticle article = (JournalArticle)stagedModel;
		JournalArticle importedArticle = (JournalArticle)importedStagedModel;

		Assert.assertEquals(
			article.getExternalReferenceCode(),
			importedArticle.getExternalReferenceCode());
		Assert.assertEquals(
			article.getUrlTitle(), importedArticle.getUrlTitle());
		Assert.assertEquals(
			article.getDescription(), importedArticle.getDescription());
		Assert.assertEquals(
			article.getDisplayDate(), importedArticle.getDisplayDate());
		Assert.assertEquals(
			article.getExpirationDate(), importedArticle.getExpirationDate());
		Assert.assertEquals(
			article.getReviewDate(), importedArticle.getReviewDate());
		Assert.assertEquals(
			article.isIndexable(), importedArticle.isIndexable());
		Assert.assertEquals(
			article.isSmallImage(), importedArticle.isSmallImage());
		Assert.assertEquals(
			article.getSmallImageURL(), importedArticle.getSmallImageURL());
	}

	private AssetDisplayPageEntry _fetchLiveAssetDisplayPageEntry(
		JournalArticle journalArticle) {

		JournalArticle liveJournalArticle =
			_journalArticleLocalService.fetchJournalArticleByUuidAndGroupId(
				journalArticle.getUuid(), liveGroup.getGroupId());

		return _assetDisplayPageEntryLocalService.fetchAssetDisplayPageEntry(
			liveGroup.getGroupId(),
			_portal.getClassNameId(JournalArticle.class),
			liveJournalArticle.getResourcePrimKey());
	}

	private void _publishArticle(JournalArticle article) throws Exception {
		_publishArticles(Collections.emptyMap(), article);
	}

	private void _publishArticles(
			Map<String, String[]> parameterMap,
			JournalArticle... journalArticles)
		throws Exception {

		initExport();

		MapUtil.merge(parameterMap, portletDataContext.getParameterMap());

		portletDataContext.setPortletId(JournalPortletKeys.JOURNAL);

		for (JournalArticle journalArticle : journalArticles) {
			StagedModelDataHandlerUtil.exportStagedModel(
				portletDataContext, journalArticle);
		}

		boolean portletImportInProcess =
			ExportImportThreadLocal.isPortletImportInProcess();

		try (SafeCloseable safeCloseable = initImportWithSafeCloseable()) {
			ExportImportThreadLocal.setPortletImportInProcess(true);

			for (JournalArticle journalArticle : journalArticles) {
				StagedModelDataHandlerUtil.importStagedModel(
					portletDataContext,
					readExportedStagedModel(journalArticle));
			}
		}
		finally {
			ExportImportThreadLocal.setPortletImportInProcess(
				portletImportInProcess);
		}
	}

	private void _testArticleWithDeletedSmallImage(long smallImageId)
		throws Exception {

		JournalArticle journalArticle = JournalTestUtil.addArticle(
			stagingGroup.getGroupId(),
			JournalFolderConstants.DEFAULT_PARENT_FOLDER_ID);

		journalArticle.setSmallImage(true);
		journalArticle.setSmallImageId(smallImageId);
		journalArticle.setSmallImageSource(
			JournalArticleConstants.SMALL_IMAGE_SOURCE_DOCUMENTS_AND_MEDIA);

		journalArticle = _journalArticleLocalService.updateJournalArticle(
			journalArticle);

		exportImportStagedModel(journalArticle);

		JournalArticle importedJournalArticle =
			_journalArticleLocalService.fetchJournalArticleByUuidAndGroupId(
				journalArticle.getUuid(), liveGroup.getGroupId());

		Assert.assertFalse(importedJournalArticle.isSmallImage());
		Assert.assertEquals(0, importedJournalArticle.getSmallImageId());
	}

	private void _validateDDMStructureId(
			JournalArticle importedJournalArticle,
			JournalArticle stagedJournalArticle)
		throws Exception {

		DDMStructure stagedDDMStructure =
			_ddmStructureLocalService.getDDMStructure(
				stagedJournalArticle.getDDMStructureId());

		Assert.assertEquals(
			_portal.getSiteGroupId(stagedJournalArticle.getGroupId()),
			stagedDDMStructure.getGroupId());

		DDMStructure importedDDMStructure =
			_ddmStructureLocalService.getDDMStructure(
				importedJournalArticle.getDDMStructureId());

		Assert.assertEquals(
			_portal.getSiteGroupId(importedJournalArticle.getGroupId()),
			importedDDMStructure.getGroupId());
	}

	@Inject
	private AssetDisplayPageEntryLocalService
		_assetDisplayPageEntryLocalService;

	@Inject(filter = "ddm.form.deserializer.type=json")
	private DDMFormDeserializer _ddmFormDeserializer;

	@Inject
	private DDMStructureLocalService _ddmStructureLocalService;

	@Inject
	private DLAppLocalService _dlAppLocalService;

	@Inject
	private DLFileEntryLocalService _dlFileEntryLocalService;

	@Inject
	private DLFolderLocalService _dlFolderLocalService;

	@Inject
	private DLTrashLocalService _dlTrashLocalService;

	@Inject
	private FragmentEntryLinkLocalService _fragmentEntryLinkLocalService;

	@Inject
	private FriendlyURLEntryLocalService _friendlyURLEntryLocalService;

	@Inject
	private JournalArticleLocalService _journalArticleLocalService;

	@Inject
	private LayoutPageTemplateStructureLocalService
		_layoutPageTemplateStructureLocalService;

	@Inject
	private Portal _portal;

	@Inject
	private PortletLocalService _portletLocalService;

	@Inject
	private PortletPreferencesLocalService _portletPreferencesLocalService;

	@Inject
	private SegmentsExperienceLocalService _segmentsExperienceLocalService;

}