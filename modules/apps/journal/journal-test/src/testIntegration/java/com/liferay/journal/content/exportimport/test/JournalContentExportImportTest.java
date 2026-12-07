/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.journal.content.exportimport.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.exportimport.kernel.lar.ExportImportThreadLocal;
import com.liferay.exportimport.kernel.service.StagingLocalServiceUtil;
import com.liferay.exportimport.test.util.lar.BasePortletExportImportTestCase;
import com.liferay.journal.constants.JournalContentPortletKeys;
import com.liferay.journal.model.JournalArticle;
import com.liferay.journal.service.JournalArticleLocalService;
import com.liferay.journal.test.util.JournalTestUtil;
import com.liferay.layout.exporter.PortletPreferencesPortletConfigurationExporter;
import com.liferay.layout.importer.PortletPreferencesPortletConfigurationImporter;
import com.liferay.layout.model.LayoutClassedModelUsage;
import com.liferay.layout.service.LayoutClassedModelUsageLocalService;
import com.liferay.layout.test.util.ContentLayoutTestUtil;
import com.liferay.layout.test.util.LayoutTestUtil;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.model.Portlet;
import com.liferay.portal.kernel.portlet.PortletIdCodec;
import com.liferay.portal.kernel.service.GroupLocalService;
import com.liferay.portal.kernel.service.LayoutLocalService;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.ListUtil;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.Portal;
import com.liferay.portal.kernel.util.UnicodeProperties;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;

import jakarta.portlet.PortletPreferences;

import java.util.List;
import java.util.Map;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Petteri Karttunen
 */
@RunWith(Arquillian.class)
public class JournalContentExportImportTest
	extends BasePortletExportImportTestCase {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@Override
	public String getPortletId() throws Exception {
		return PortletIdCodec.encode(
			JournalContentPortletKeys.JOURNAL_CONTENT,
			RandomTestUtil.randomString());
	}

	@Override
	@Test
	public void testExportImportAssetLinks() throws Exception {
	}

	@Test
	@TestInfo({"LPD-98716", "LPD-119516"})
	public void testExportImportGroupExternalReferenceCodeFromStagedGroup()
		throws Exception {

		StagingLocalServiceUtil.enableLocalStaging(
			TestPropsValues.getUserId(), group, false, false,
			new ServiceContext());

		Group stagingGroup = group.getStagingGroup();

		PortletPreferences portletPreferences = getImportedPortletPreferences(
			HashMapBuilder.put(
				"articleExternalReferenceCode",
				new String[] {RandomTestUtil.randomString()}
			).put(
				"groupExternalReferenceCode",
				new String[] {stagingGroup.getExternalReferenceCode()}
			).build());

		Assert.assertEquals(
			group.getExternalReferenceCode(),
			portletPreferences.getValue("groupExternalReferenceCode", null));

		JournalArticle article = JournalTestUtil.addArticle(
			stagingGroup.getGroupId(), 0);

		portletPreferences = getImportedPortletPreferences(
			HashMapBuilder.put(
				"articleId", new String[] {article.getArticleId()}
			).put(
				"groupId",
				new String[] {String.valueOf(stagingGroup.getGroupId())}
			).build());

		Assert.assertEquals(
			article.getExternalReferenceCode(),
			portletPreferences.getValue("articleExternalReferenceCode", null));
		Assert.assertNull(portletPreferences.getValue("articleId", null));
		Assert.assertEquals(
			group.getExternalReferenceCode(),
			portletPreferences.getValue("groupExternalReferenceCode", null));
		Assert.assertNull(portletPreferences.getValue("groupId", null));

		portletPreferences = getImportedPortletPreferences(
			HashMapBuilder.put(
				"articleExternalReferenceCode",
				new String[] {RandomTestUtil.randomString()}
			).put(
				"articleId", new String[] {article.getArticleId()}
			).put(
				"groupId",
				new String[] {String.valueOf(stagingGroup.getGroupId())}
			).build());

		Assert.assertEquals(
			article.getExternalReferenceCode(),
			portletPreferences.getValue("articleExternalReferenceCode", null));
		Assert.assertNull(portletPreferences.getValue("articleId", null));
		Assert.assertEquals(
			group.getExternalReferenceCode(),
			portletPreferences.getValue("groupExternalReferenceCode", null));
		Assert.assertNull(portletPreferences.getValue("groupId", null));

		String articleId = RandomTestUtil.randomString();

		portletPreferences = getImportedPortletPreferences(
			HashMapBuilder.put(
				"articleId", new String[] {articleId}
			).put(
				"groupId",
				new String[] {String.valueOf(stagingGroup.getGroupId())}
			).build());

		Assert.assertNull(
			portletPreferences.getValue("articleExternalReferenceCode", null));
		Assert.assertEquals(
			articleId, portletPreferences.getValue("articleId", null));
		Assert.assertEquals(
			String.valueOf(stagingGroup.getGroupId()),
			portletPreferences.getValue("groupId", null));
	}

	@Test
	@TestInfo("LPD-98716")
	public void testExportImportGroupExternalReferenceCodeWithoutStaging()
		throws Exception {

		StagingLocalServiceUtil.enableLocalStaging(
			TestPropsValues.getUserId(), group, false, false,
			new ServiceContext());

		Group stagingGroup = group.getStagingGroup();

		PortletPreferences portletPreferences = getImportedPortletPreferences(
			HashMapBuilder.put(
				"articleExternalReferenceCode",
				new String[] {RandomTestUtil.randomString()}
			).put(
				"groupExternalReferenceCode",
				new String[] {stagingGroup.getExternalReferenceCode()}
			).build(),
			false);

		Assert.assertEquals(
			stagingGroup.getExternalReferenceCode(),
			portletPreferences.getValue("groupExternalReferenceCode", null));
	}

	@Test
	@TestInfo("LPD-105197")
	public void testExportImportLayoutsLayoutClassedModelUsage()
		throws Exception {

		JournalArticle article = JournalTestUtil.addArticle(
			group.getGroupId(), 0);

		String portletId = _addPortletToLayout(article);

		exportImportLayouts(
			new long[] {layout.getLayoutId()}, getImportParameterMap());

		_assertLayoutClassedModelUsage(
			article, _getImportedPlid(layout), portletId);
	}

	@Test
	@TestInfo("LPD-105197")
	public void testExportImportLayoutsLayoutClassedModelUsageWithContentLayout()
		throws Exception {

		Layout contentLayout = LayoutTestUtil.addTypeContentLayout(group);

		Layout draftLayout = contentLayout.fetchDraftLayout();

		JSONObject processAddPortletJSONObject =
			ContentLayoutTestUtil.addPortletToLayout(
				draftLayout, JournalContentPortletKeys.JOURNAL_CONTENT);

		JSONObject fragmentEntryLinkJSONObject =
			processAddPortletJSONObject.getJSONObject("fragmentEntryLink");

		JSONObject editableValuesJSONObject =
			fragmentEntryLinkJSONObject.getJSONObject("editableValues");

		String portletId = PortletIdCodec.encode(
			editableValuesJSONObject.getString("portletId"),
			editableValuesJSONObject.getString("instanceId"));

		JournalArticle article = JournalTestUtil.addArticle(
			group.getGroupId(), 0);

		LayoutTestUtil.updateLayoutPortletPreferences(
			draftLayout, portletId,
			HashMapBuilder.put(
				"articleExternalReferenceCode",
				article.getExternalReferenceCode()
			).build());

		ContentLayoutTestUtil.publishLayout(draftLayout, contentLayout);

		exportImportLayouts(
			new long[] {contentLayout.getLayoutId()}, getImportParameterMap());

		_assertLayoutClassedModelUsage(
			article, _getImportedPlid(contentLayout), portletId);
	}

	@Test
	@TestInfo("LPD-105197")
	public void testExportImportLayoutsLayoutClassedModelUsageWithUpdatedPortletPreferences()
		throws Exception {

		JournalArticle article1 = JournalTestUtil.addArticle(
			group.getGroupId(), 0);

		String portletId = _addPortletToLayout(article1);

		exportImportLayouts(
			new long[] {layout.getLayoutId()}, getImportParameterMap());

		JournalArticle article2 = JournalTestUtil.addArticle(
			group.getGroupId(), 0);

		LayoutTestUtil.updateLayoutPortletPreferences(
			layout, portletId,
			HashMapBuilder.put(
				"articleExternalReferenceCode",
				article2.getExternalReferenceCode()
			).build());

		exportImportLayouts(
			new long[] {layout.getLayoutId()}, getImportParameterMap());

		JournalArticle importedArticle = _fetchImportedArticle(article1);

		Assert.assertEquals(
			0,
			_layoutClassedModelUsageLocalService.
				getLayoutClassedModelUsagesCount(
					_portal.getClassNameId(JournalArticle.class),
					importedArticle.getResourcePrimKey()));

		_assertLayoutClassedModelUsage(
			article2, _getImportedPlid(layout), portletId);
	}

	@Test
	@TestInfo("LPD-105197")
	public void testExportImportPortletLayoutClassedModelUsage()
		throws Exception {

		JournalArticle article = JournalTestUtil.addArticle(
			group.getGroupId(), 0);

		String portletId = _addPortletToLayout(article);

		exportImportPortlet(portletId);

		_assertLayoutClassedModelUsage(
			article, importedLayout.getPlid(), portletId);
	}

	@Test
	@TestInfo("LPD-103207")
	public void testExportImportSelectedArticleWithLayoutStaging()
		throws Exception {

		JournalArticle article = JournalTestUtil.addArticle(
			group.getGroupId(), 0);

		ExportImportThreadLocal.setLayoutStagingInProcess(true);

		try {
			_exportImportSelectedArticle(article, false);
		}
		finally {
			ExportImportThreadLocal.setLayoutStagingInProcess(false);
		}

		Assert.assertNull(_fetchImportedArticle(article));
	}

	@Test
	@TestInfo("LPD-103207")
	public void testExportImportSelectedArticleWithPortletStaging()
		throws Exception {

		JournalArticle article = JournalTestUtil.addArticle(
			group.getGroupId(), 0);

		_exportImportSelectedArticle(article, true);

		JournalArticle importedArticle = _fetchImportedArticle(article);

		Assert.assertEquals(
			article.getTitle(LocaleUtil.getSiteDefault()),
			importedArticle.getTitle(LocaleUtil.getSiteDefault()));
		Assert.assertEquals(article.getContent(), importedArticle.getContent());
	}

	@Test
	@TestInfo({"LPD-103207", "LPD-119516"})
	public void testExportImportSelectedArticleWithoutStaging()
		throws Exception {

		JournalArticle article = JournalTestUtil.addArticle(
			group.getGroupId(), 0);

		_exportImportSelectedArticle(article, false);

		Assert.assertNotNull(_fetchImportedArticle(article));

		article = JournalTestUtil.addArticle(group.getGroupId(), 0);

		exportImportPortlet(
			LayoutTestUtil.addPortletToLayout(
				TestPropsValues.getUserId(), layout, getPortletId(), "column-1",
				HashMapBuilder.put(
					"articleId", new String[] {article.getArticleId()}
				).put(
					"groupId", new String[] {String.valueOf(group.getGroupId())}
				).build()),
			false);

		Assert.assertNotNull(_fetchImportedArticle(article));
	}

	@Test
	@TestInfo("LPD-109596")
	public void testGetPortletConfigurationWithCompanyGroup() throws Exception {
		Group companyGroup = _groupLocalService.getCompanyGroup(
			group.getCompanyId());

		ExportImportThreadLocal.setPortletStagingInProcess(true);

		try {
			Assert.assertEquals(
				companyGroup.getExternalReferenceCode(),
				_getExportedGroupExternalReferenceCode(
					companyGroup.getExternalReferenceCode()));
		}
		finally {
			ExportImportThreadLocal.setPortletStagingInProcess(false);
		}
	}

	@Test
	@TestInfo({"LPD-98716", "LPD-119516"})
	public void testGetPortletConfigurationWithLocalStaging() throws Exception {
		StagingLocalServiceUtil.enableLocalStaging(
			TestPropsValues.getUserId(), group, false, false,
			new ServiceContext());

		Group stagingGroup = group.getStagingGroup();

		ExportImportThreadLocal.setPortletStagingInProcess(true);

		try {
			Assert.assertEquals(
				group.getExternalReferenceCode(),
				_getExportedGroupExternalReferenceCode(
					stagingGroup.getExternalReferenceCode()));

			JournalArticle article = JournalTestUtil.addArticle(
				stagingGroup.getGroupId(), 0);

			Map<String, Object> portletConfiguration =
				_getExportedPortletConfiguration(
					HashMapBuilder.put(
						"articleId", new String[] {article.getArticleId()}
					).put(
						"groupId",
						new String[] {String.valueOf(stagingGroup.getGroupId())}
					).build());

			Assert.assertEquals(
				article.getExternalReferenceCode(),
				portletConfiguration.get("articleExternalReferenceCode"));
			Assert.assertNull(portletConfiguration.get("articleId"));
			Assert.assertEquals(
				group.getExternalReferenceCode(),
				portletConfiguration.get("groupExternalReferenceCode"));
			Assert.assertNull(portletConfiguration.get("groupId"));
		}
		finally {
			ExportImportThreadLocal.setPortletStagingInProcess(false);
		}
	}

	@Test
	@TestInfo("LPD-98716")
	public void testGetPortletConfigurationWithLocalStagingFromDifferentGroup()
		throws Exception {

		Group contentGroup = GroupTestUtil.addGroup();

		StagingLocalServiceUtil.enableLocalStaging(
			TestPropsValues.getUserId(), contentGroup, false, false,
			new ServiceContext());

		Group stagingGroup = contentGroup.getStagingGroup();

		ExportImportThreadLocal.setPortletStagingInProcess(true);

		try {
			Assert.assertEquals(
				contentGroup.getExternalReferenceCode(),
				_getExportedGroupExternalReferenceCode(
					stagingGroup.getExternalReferenceCode()));
		}
		finally {
			ExportImportThreadLocal.setPortletStagingInProcess(false);
		}

		GroupTestUtil.deleteGroup(contentGroup);
	}

	@Test
	@TestInfo("LPD-98716")
	public void testGetPortletConfigurationWithRemoteStaging()
		throws Exception {

		String remoteGroupExternalReferenceCode = RandomTestUtil.randomString();

		UnicodeProperties typeSettingsUnicodeProperties =
			group.getTypeSettingsProperties();

		typeSettingsUnicodeProperties.setProperty(
			"remoteGroupExternalReferenceCode",
			remoteGroupExternalReferenceCode);
		typeSettingsUnicodeProperties.setProperty("staged", "true");
		typeSettingsUnicodeProperties.setProperty("stagedRemotely", "true");

		_groupLocalService.updateGroup(
			group.getGroupId(), typeSettingsUnicodeProperties.toString());

		ExportImportThreadLocal.setPortletStagingInProcess(true);

		try {
			Assert.assertEquals(
				remoteGroupExternalReferenceCode,
				_getExportedGroupExternalReferenceCode(
					group.getExternalReferenceCode()));
		}
		finally {
			ExportImportThreadLocal.setPortletStagingInProcess(false);
		}
	}

	@Test
	@TestInfo("LPD-98716")
	public void testGetPortletConfigurationWithoutStaging() throws Exception {
		StagingLocalServiceUtil.enableLocalStaging(
			TestPropsValues.getUserId(), group, false, false,
			new ServiceContext());

		Group stagingGroup = group.getStagingGroup();

		Assert.assertEquals(
			stagingGroup.getExternalReferenceCode(),
			_getExportedGroupExternalReferenceCode(
				stagingGroup.getExternalReferenceCode()));
	}

	@Test
	@TestInfo("LPD-109596")
	public void testImportPortletConfigurationWithCompanyGroup()
		throws Exception {

		Group companyGroup = _groupLocalService.getCompanyGroup(
			group.getCompanyId());

		String portletId = LayoutTestUtil.addPortletToLayout(
			TestPropsValues.getUserId(), layout, getPortletId(), "column-1",
			HashMapBuilder.put(
				"groupExternalReferenceCode",
				new String[] {companyGroup.getExternalReferenceCode()}
			).build());

		ExportImportThreadLocal.setPortletStagingInProcess(true);

		try {
			Map<String, Object> portletConfiguration =
				_portletPreferencesPortletConfigurationExporter.
					getPortletConfiguration(layout.getPlid(), portletId);

			Assert.assertEquals(
				companyGroup.getExternalReferenceCode(),
				portletConfiguration.get("groupExternalReferenceCode"));

			importedLayout = LayoutTestUtil.addTypePortletLayout(importedGroup);

			_portletPreferencesPortletConfigurationImporter.
				importPortletConfiguration(
					importedLayout.getPlid(), portletId, portletConfiguration);
		}
		finally {
			ExportImportThreadLocal.setPortletStagingInProcess(false);
		}

		PortletPreferences portletPreferences =
			LayoutTestUtil.getPortletPreferences(importedLayout, portletId);

		Assert.assertEquals(
			companyGroup.getExternalReferenceCode(),
			portletPreferences.getValue("groupExternalReferenceCode", null));
	}

	private String _addPortletToLayout(JournalArticle article)
		throws Exception {

		return LayoutTestUtil.addPortletToLayout(
			TestPropsValues.getUserId(), layout, getPortletId(), "column-1",
			HashMapBuilder.put(
				"articleExternalReferenceCode",
				new String[] {article.getExternalReferenceCode()}
			).build());
	}

	private void _assertLayoutClassedModelUsage(
		JournalArticle article, long plid, String portletId) {

		JournalArticle importedArticle = _fetchImportedArticle(article);

		List<LayoutClassedModelUsage> layoutClassedModelUsages =
			ListUtil.filter(
				_layoutClassedModelUsageLocalService.
					getLayoutClassedModelUsages(
						_portal.getClassNameId(JournalArticle.class),
						importedArticle.getResourcePrimKey()),
				layoutClassedModelUsage ->
					layoutClassedModelUsage.getPlid() == plid);

		LayoutClassedModelUsage layoutClassedModelUsage =
			layoutClassedModelUsages.get(0);

		Assert.assertEquals(
			portletId, layoutClassedModelUsage.getContainerKey());
		Assert.assertEquals(
			_portal.getClassNameId(Portlet.class),
			layoutClassedModelUsage.getContainerType());

		Assert.assertEquals(
			layoutClassedModelUsages.toString(), 1,
			layoutClassedModelUsages.size());
	}

	private void _exportImportSelectedArticle(
			JournalArticle article, boolean portletStagingInProcess)
		throws Exception {

		exportImportPortlet(
			_addPortletToLayout(article), portletStagingInProcess);
	}

	private JournalArticle _fetchImportedArticle(JournalArticle article) {
		return _journalArticleLocalService.
			fetchLatestArticleByExternalReferenceCode(
				importedGroup.getGroupId(), article.getExternalReferenceCode());
	}

	private Object _getExportedGroupExternalReferenceCode(
			String groupExternalReferenceCode)
		throws Exception {

		Map<String, Object> portletConfiguration =
			_getExportedPortletConfiguration(
				HashMapBuilder.put(
					"groupExternalReferenceCode",
					new String[] {groupExternalReferenceCode}
				).build());

		return portletConfiguration.get("groupExternalReferenceCode");
	}

	private Map<String, Object> _getExportedPortletConfiguration(
			Map<String, String[]> preferenceMap)
		throws Exception {

		String portletId = LayoutTestUtil.addPortletToLayout(
			TestPropsValues.getUserId(), layout, getPortletId(), "column-1",
			preferenceMap);

		return _portletPreferencesPortletConfigurationExporter.
			getPortletConfiguration(layout.getPlid(), portletId);
	}

	private long _getImportedPlid(Layout exportedLayout) throws Exception {
		Layout importedLayout = _layoutLocalService.getLayoutByUuidAndGroupId(
			exportedLayout.getUuid(), importedGroup.getGroupId(), false);

		return importedLayout.getPlid();
	}

	@Inject
	private GroupLocalService _groupLocalService;

	@Inject
	private JournalArticleLocalService _journalArticleLocalService;

	@Inject
	private LayoutClassedModelUsageLocalService
		_layoutClassedModelUsageLocalService;

	@Inject
	private LayoutLocalService _layoutLocalService;

	@Inject
	private Portal _portal;

	@Inject
	private PortletPreferencesPortletConfigurationExporter
		_portletPreferencesPortletConfigurationExporter;

	@Inject
	private PortletPreferencesPortletConfigurationImporter
		_portletPreferencesPortletConfigurationImporter;

}