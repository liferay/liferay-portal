/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.cdn.internal.manager.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.asset.list.constants.AssetListEntryTypeConstants;
import com.liferay.asset.list.model.AssetListEntry;
import com.liferay.asset.list.service.AssetListEntryLocalService;
import com.liferay.blogs.model.BlogsEntry;
import com.liferay.blogs.service.BlogsEntryLocalService;
import com.liferay.blogs.test.util.BlogsTestUtil;
import com.liferay.cdn.manager.CDNPurgeManager;
import com.liferay.document.library.kernel.model.DLFileEntry;
import com.liferay.document.library.kernel.model.DLFolder;
import com.liferay.document.library.kernel.service.DLFileEntryLocalService;
import com.liferay.document.library.test.util.DLTestUtil;
import com.liferay.fragment.constants.FragmentConstants;
import com.liferay.fragment.model.FragmentEntry;
import com.liferay.fragment.service.FragmentEntryLocalService;
import com.liferay.journal.model.JournalArticle;
import com.liferay.journal.test.util.JournalTestUtil;
import com.liferay.layout.page.template.constants.LayoutPageTemplateEntryTypeConstants;
import com.liferay.layout.page.template.model.LayoutPageTemplateEntry;
import com.liferay.layout.page.template.service.LayoutPageTemplateEntryLocalService;
import com.liferay.layout.page.template.test.util.LayoutPageTemplateTestUtil;
import com.liferay.layout.test.util.ContentLayoutTestUtil;
import com.liferay.layout.test.util.LayoutTestUtil;
import com.liferay.layout.utility.page.kernel.constants.LayoutUtilityPageEntryConstants;
import com.liferay.layout.utility.page.model.LayoutUtilityPageEntry;
import com.liferay.layout.utility.page.service.LayoutUtilityPageEntryLocalService;
import com.liferay.object.constants.ObjectEntryFolderConstants;
import com.liferay.object.constants.ObjectFieldConstants;
import com.liferay.object.field.util.ObjectFieldUtil;
import com.liferay.object.model.ObjectDefinition;
import com.liferay.object.model.ObjectEntry;
import com.liferay.object.service.ObjectDefinitionLocalService;
import com.liferay.object.service.ObjectEntryLocalService;
import com.liferay.object.test.util.ObjectDefinitionTestUtil;
import com.liferay.object.test.util.ObjectEntryTestUtil;
import com.liferay.petra.io.StreamUtil;
import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.configuration.test.util.CompanyConfigurationTemporarySwapper;
import com.liferay.portal.kernel.json.JSONArray;
import com.liferay.portal.kernel.json.JSONFactoryUtil;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.json.JSONUtil;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.service.LayoutLocalService;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.transaction.Propagation;
import com.liferay.portal.kernel.transaction.TransactionConfig;
import com.liferay.portal.kernel.transaction.TransactionInvokerUtil;
import com.liferay.portal.kernel.util.HashMapDictionaryBuilder;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.SetUtil;
import com.liferay.portal.kernel.workflow.WorkflowConstants;
import com.liferay.portal.test.rule.FeatureFlag;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;
import com.liferay.segments.service.SegmentsExperienceLocalService;
import com.liferay.site.navigation.constants.SiteNavigationConstants;
import com.liferay.site.navigation.model.SiteNavigationMenu;
import com.liferay.site.navigation.service.SiteNavigationMenuLocalService;

import com.sun.net.httpserver.HttpServer;

import java.io.InputStream;

import java.net.InetSocketAddress;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Gianmarco Brunialti Masera
 */
@FeatureFlag("LPD-107638")
@RunWith(Arquillian.class)
public class CDNPurgeManagerImplTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@Before
	public void setUp() throws Exception {
		_httpServer = HttpServer.create(
			new InetSocketAddress("127.0.0.1", 0), 0);

		_httpServer.createContext(
			"/purge",
			httpExchange -> {
				try (InputStream inputStream = httpExchange.getRequestBody()) {
					_bodies.add(
						new String(StreamUtil.toByteArray(inputStream)));
				}

				httpExchange.sendResponseHeaders(200, -1);

				httpExchange.close();
			});

		_httpServer.start();

		_companyConfigurationTemporarySwapper =
			_getCDNCompanyConfigurationTemporarySwapper();

		_group = GroupTestUtil.addGroup();
	}

	@After
	public void tearDown() throws Exception {
		_companyConfigurationTemporarySwapper.close();

		_httpServer.stop(0);
	}

	@Test
	@TestInfo("LPD-118900")
	public void testPurgeByCacheTags() throws Throwable {
		long companyId = TestPropsValues.getCompanyId();

		Assert.assertTrue(_cdnPurgeManager.isEnabled(companyId));

		String cacheTag1 = RandomTestUtil.randomString();
		String cacheTag2 = RandomTestUtil.randomString();

		TransactionInvokerUtil.invoke(
			_transactionConfig,
			() -> {
				_cdnPurgeManager.purgeByCacheTags(
					Arrays.asList(cacheTag1), companyId);
				_cdnPurgeManager.purgeByCacheTags(
					Arrays.asList(cacheTag2), companyId);

				Assert.assertNull(_bodies.poll(1, TimeUnit.SECONDS));

				return null;
			});

		JSONObject jsonObject = JSONFactoryUtil.createJSONObject(
			_bodies.poll(30, TimeUnit.SECONDS));

		JSONArray jsonArray = jsonObject.getJSONArray("tags");

		Assert.assertEquals(cacheTag1, jsonArray.getString(0));
		Assert.assertEquals(cacheTag2, jsonArray.getString(1));

		Assert.assertNull(_bodies.poll(2, TimeUnit.SECONDS));

		String cacheTag3 = RandomTestUtil.randomString();

		Assert.assertThrows(
			IllegalStateException.class,
			() -> TransactionInvokerUtil.invoke(
				_transactionConfig,
				() -> {
					_cdnPurgeManager.purgeByCacheTags(
						Arrays.asList(cacheTag3), companyId);

					throw new IllegalStateException();
				}));

		Assert.assertNull(_bodies.poll(2, TimeUnit.SECONDS));
	}

	@FeatureFlag(enable = false, value = "LPD-107638")
	@Test
	@TestInfo("LPD-118900")
	public void testPurgeByCacheTagsWithFeatureFlagDisabled() throws Exception {
		long companyId = TestPropsValues.getCompanyId();

		Assert.assertFalse(_cdnPurgeManager.isEnabled(companyId));

		_cdnPurgeManager.purgeByCacheTags(
			Arrays.asList(RandomTestUtil.randomString()), companyId);

		Assert.assertNull(_bodies.poll(2, TimeUnit.SECONDS));
	}

	@Test
	@TestInfo("LPD-123067")
	public void testPurgeOnAssetListEntryUpdate() throws Exception {
		AssetListEntry assetListEntry =
			_assetListEntryLocalService.addAssetListEntry(
				null, TestPropsValues.getUserId(), _group.getGroupId(),
				RandomTestUtil.randomString(),
				AssetListEntryTypeConstants.TYPE_MANUAL,
				ServiceContextTestUtil.getServiceContext(
					_group.getGroupId(), TestPropsValues.getUserId()));

		_pollBodies();

		_assetListEntryLocalService.updateAssetListEntry(
			assetListEntry.getAssetListEntryId(),
			RandomTestUtil.randomString());

		_assertPurge(
			true, "asset-list-entry" + assetListEntry.getAssetListEntryId());
	}

	@Test
	@TestInfo({"LPD-120955", "LPD-122406"})
	public void testPurgeOnBlogsEntryUpdate() throws Exception {
		BlogsEntry blogsEntry = BlogsTestUtil.addEntry(
			TestPropsValues.getUserId(), RandomTestUtil.randomString(),
			RandomTestUtil.randomString(),
			ServiceContextTestUtil.getServiceContext(
				_group.getGroupId(), TestPropsValues.getUserId()));

		_pollBodies();

		_blogsEntryLocalService.updateEntry(
			TestPropsValues.getUserId(), blogsEntry.getEntryId(),
			RandomTestUtil.randomString(), blogsEntry.getContent(),
			ServiceContextTestUtil.getServiceContext(
				_group.getGroupId(), TestPropsValues.getUserId()));

		_assertPurge(true, "blogs-entry" + blogsEntry.getEntryId());
	}

	@Test
	@TestInfo({"LPD-120955", "LPD-122406"})
	public void testPurgeOnDLFileEntryUpdate() throws Exception {
		DLFolder dlFolder = DLTestUtil.addDLFolder(_group.getGroupId());

		DLFileEntry dlFileEntry = DLTestUtil.addDLFileEntry(
			dlFolder.getFolderId());

		_pollBodies();

		dlFileEntry.setDescription(RandomTestUtil.randomString());

		dlFileEntry = _dlFileEntryLocalService.updateDLFileEntry(dlFileEntry);

		_assertPurge(true, "file-entry" + dlFileEntry.getFileEntryId());
	}

	@Test
	@TestInfo("LPD-120667")
	public void testPurgeOnFragmentEntryLinkUpdate() throws Exception {
		FragmentEntry fragmentEntry =
			_fragmentEntryLocalService.addFragmentEntry(
				null, TestPropsValues.getUserId(), _group.getGroupId(), 0,
				RandomTestUtil.randomString(), RandomTestUtil.randomString(),
				StringPool.BLANK,
				"<div>" + RandomTestUtil.randomString() + "</div>",
				StringPool.BLANK, false, "{fieldSets: []}", null, 0, false,
				false, FragmentConstants.TYPE_COMPONENT, null,
				WorkflowConstants.STATUS_APPROVED,
				ServiceContextTestUtil.getServiceContext(
					_group.getGroupId(), TestPropsValues.getUserId()));

		Layout layout = LayoutTestUtil.addTypeContentPublishedLayout(
			_group, RandomTestUtil.randomString(),
			WorkflowConstants.STATUS_APPROVED);

		Layout draftLayout = layout.fetchDraftLayout();

		_addFragmentEntryLinkToLayout(fragmentEntry, draftLayout);

		_pollBodies();

		try (CompanyConfigurationTemporarySwapper
				companyConfigurationTemporarySwapper =
					new CompanyConfigurationTemporarySwapper(
						TestPropsValues.getCompanyId(),
						"com.liferay.fragment.configuration." +
							"FragmentServiceConfiguration",
						HashMapDictionaryBuilder.<String, Object>put(
							"propagateChanges", true
						).build())) {

			FragmentEntry draftFragmentEntry =
				_fragmentEntryLocalService.getDraft(fragmentEntry);

			draftFragmentEntry.setHtml(
				"<div>" + RandomTestUtil.randomString() + "</div>");

			draftFragmentEntry = _fragmentEntryLocalService.updateDraft(
				draftFragmentEntry);

			_fragmentEntryLocalService.publishDraft(draftFragmentEntry);

			_assertPurge(false, false, layout);

			ContentLayoutTestUtil.publishLayout(draftLayout, layout);

			_assertPurge(false, true, layout);

			draftFragmentEntry = _fragmentEntryLocalService.getDraft(
				fragmentEntry);

			draftFragmentEntry.setHtml(
				"<div>" + RandomTestUtil.randomString() + "</div>");

			_pollBodies();

			draftFragmentEntry = _fragmentEntryLocalService.updateDraft(
				draftFragmentEntry);

			_assertPurge(false, false, layout);

			_fragmentEntryLocalService.publishDraft(draftFragmentEntry);

			_assertPurge(false, true, layout);
		}
	}

	@Test
	@TestInfo({"LPD-120955", "LPD-122406"})
	public void testPurgeOnJournalArticleUpdate() throws Exception {
		JournalArticle journalArticle = JournalTestUtil.addArticle(
			_group.getGroupId(), 0);

		_pollBodies();

		JournalTestUtil.updateArticle(
			journalArticle, RandomTestUtil.randomString(),
			journalArticle.getContent(), false, true,
			ServiceContextTestUtil.getServiceContext(
				_group.getGroupId(), TestPropsValues.getUserId()));

		_assertPurge(
			true, "journal-article" + journalArticle.getResourcePrimKey());
	}

	@Test
	@TestInfo({"LPD-120667", "LPD-120925"})
	public void testPurgeOnLayoutDelete() throws Exception {
		String groupCacheTag = "group" + _group.getGroupId();

		Layout contentLayout = LayoutTestUtil.addTypeContentPublishedLayout(
			_group, RandomTestUtil.randomString(),
			WorkflowConstants.STATUS_APPROVED);

		_pollBodies();

		_layoutLocalService.deleteLayout(contentLayout);

		_assertPurge(false, "layout" + contentLayout.getPlid(), groupCacheTag);

		Layout layout = LayoutTestUtil.addTypePortletLayout(_group);

		_assertPurge(true, groupCacheTag);

		_pollBodies();

		_layoutLocalService.deleteLayout(layout);

		_assertPurge(false, "layout" + layout.getPlid(), groupCacheTag);
	}

	@Test
	@TestInfo({"LPD-118900", "LPD-123190"})
	public void testPurgeOnLayoutUpdate() throws Exception {
		Layout contentLayout = LayoutTestUtil.addTypeContentLayout(_group);

		_testPurgeOnLayoutUpdate(contentLayout, false);

		ContentLayoutTestUtil.publishLayout(
			contentLayout.fetchDraftLayout(), contentLayout);

		_assertPurge(
			true, "layout" + contentLayout.getPlid(),
			"group" + _group.getGroupId());

		_testPurgeOnLayoutUpdate(contentLayout, true);

		Layout privateContentLayout = LayoutTestUtil.addTypeContentLayout(
			_group, true, false);

		_testPurgeOnLayoutUpdate(privateContentLayout, false);

		ContentLayoutTestUtil.publishLayout(
			privateContentLayout.fetchDraftLayout(), privateContentLayout);

		_testPurgeOnLayoutUpdate(privateContentLayout, false);

		_testPurgeOnLayoutUpdate(
			LayoutTestUtil.addTypePortletLayout(_group), true);
		_testPurgeOnLayoutUpdate(
			LayoutTestUtil.addTypePortletLayout(_group, true), false);

		LayoutPageTemplateEntry basicLayoutPageTemplateEntry =
			LayoutPageTemplateTestUtil.addLayoutPageTemplateEntry(
				_group.getGroupId(), LayoutPageTemplateEntryTypeConstants.BASIC,
				WorkflowConstants.STATUS_APPROVED);

		_testPurgeOnLayoutUpdate(
			_layoutLocalService.getLayout(
				basicLayoutPageTemplateEntry.getPlid()),
			false);

		LayoutPageTemplateEntry displayPageLayoutPageTemplateEntry =
			LayoutPageTemplateTestUtil.addLayoutPageTemplateEntry(
				_group.getGroupId(),
				LayoutPageTemplateEntryTypeConstants.DISPLAY_PAGE,
				WorkflowConstants.STATUS_APPROVED);

		_testPurgeOnLayoutUpdate(
			_layoutLocalService.getLayout(
				displayPageLayoutPageTemplateEntry.getPlid()),
			true);

		_layoutPageTemplateEntryLocalService.updateLayoutPageTemplateEntry(
			displayPageLayoutPageTemplateEntry.getLayoutPageTemplateEntryId(),
			true);

		_assertPurge(
			true, "layout" + displayPageLayoutPageTemplateEntry.getPlid());

		LayoutPageTemplateEntry defaultDisplayPageLayoutPageTemplateEntry =
			LayoutPageTemplateTestUtil.addLayoutPageTemplateEntry(
				_group.getGroupId(),
				LayoutPageTemplateEntryTypeConstants.DISPLAY_PAGE,
				WorkflowConstants.STATUS_APPROVED);

		_pollBodies();

		_layoutPageTemplateEntryLocalService.updateLayoutPageTemplateEntry(
			defaultDisplayPageLayoutPageTemplateEntry.
				getLayoutPageTemplateEntryId(),
			true);

		_assertPurge(
			true,
			"layout" + defaultDisplayPageLayoutPageTemplateEntry.getPlid(),
			"layout" + displayPageLayoutPageTemplateEntry.getPlid());

		_layoutPageTemplateEntryLocalService.updateLayoutPageTemplateEntry(
			defaultDisplayPageLayoutPageTemplateEntry.
				getLayoutPageTemplateEntryId(),
			false);

		_assertPurge(
			true,
			"layout" + defaultDisplayPageLayoutPageTemplateEntry.getPlid());

		LayoutPageTemplateEntry masterLayoutPageTemplateEntry =
			LayoutPageTemplateTestUtil.addLayoutPageTemplateEntry(
				_group.getGroupId(),
				LayoutPageTemplateEntryTypeConstants.MASTER_LAYOUT,
				WorkflowConstants.STATUS_APPROVED);

		_testPurgeOnLayoutUpdate(
			_layoutLocalService.getLayout(
				masterLayoutPageTemplateEntry.getPlid()),
			true);

		LayoutPageTemplateEntry widgetPageLayoutPageTemplateEntry =
			LayoutPageTemplateTestUtil.addLayoutPageTemplateEntry(
				_group.getGroupId(),
				LayoutPageTemplateEntryTypeConstants.WIDGET_PAGE,
				WorkflowConstants.STATUS_APPROVED);

		_testPurgeOnLayoutUpdate(
			_layoutLocalService.getLayout(
				widgetPageLayoutPageTemplateEntry.getPlid()),
			false);

		LayoutUtilityPageEntry layoutUtilityPageEntry =
			_layoutUtilityPageEntryLocalService.addLayoutUtilityPageEntry(
				null, TestPropsValues.getUserId(), _group.getGroupId(), 0, 0,
				true, RandomTestUtil.randomString(),
				LayoutUtilityPageEntryConstants.TYPE_SC_INTERNAL_SERVER_ERROR,
				null, null, ServiceContextTestUtil.getServiceContext());

		_testPurgeOnLayoutUpdate(
			_layoutLocalService.getLayout(layoutUtilityPageEntry.getPlid()),
			true);

		layoutUtilityPageEntry.setDefaultLayoutUtilityPageEntry(false);

		layoutUtilityPageEntry =
			_layoutUtilityPageEntryLocalService.updateLayoutUtilityPageEntry(
				layoutUtilityPageEntry);

		_assertPurge(true, "group" + _group.getGroupId());

		_layoutUtilityPageEntryLocalService.setDefaultLayoutUtilityPageEntry(
			layoutUtilityPageEntry.getLayoutUtilityPageEntryId());

		_assertPurge(true, "group" + _group.getGroupId());
	}

	@Test
	@TestInfo({"LPD-120955", "LPD-122406"})
	public void testPurgeOnObjectEntryUpdate() throws Exception {
		ObjectDefinition objectDefinition =
			ObjectDefinitionTestUtil.addCustomObjectDefinition(
				Collections.singletonList(
					ObjectFieldUtil.createObjectField(
						ObjectFieldConstants.BUSINESS_TYPE_TEXT,
						ObjectFieldConstants.DB_TYPE_STRING,
						"a" + RandomTestUtil.randomString())));

		objectDefinition =
			_objectDefinitionLocalService.publishCustomObjectDefinition(
				TestPropsValues.getUserId(),
				objectDefinition.getObjectDefinitionId());

		try {
			ObjectEntry objectEntry = ObjectEntryTestUtil.addObjectEntry(
				objectDefinition);

			_pollBodies();

			_objectEntryLocalService.updateObjectEntry(
				TestPropsValues.getUserId(), objectEntry.getObjectEntryId(),
				ObjectEntryFolderConstants.
					PARENT_OBJECT_ENTRY_FOLDER_ID_DEFAULT,
				Collections.emptyMap(),
				ServiceContextTestUtil.getServiceContext(
					_group.getGroupId(), TestPropsValues.getUserId()));

			_assertPurge(true, "object-entry" + objectEntry.getObjectEntryId());
		}
		finally {
			_objectDefinitionLocalService.deleteObjectDefinition(
				objectDefinition);
		}
	}

	@Test
	@TestInfo({"LPD-115753", "LPD-120955"})
	public void testPurgeOnSiteNavigationMenuUpdate() throws Exception {
		SiteNavigationMenu defaultSiteNavigationMenu =
			_siteNavigationMenuLocalService.addSiteNavigationMenu(
				null, TestPropsValues.getUserId(), _group.getGroupId(),
				RandomTestUtil.randomString(),
				SiteNavigationConstants.TYPE_DEFAULT,
				ServiceContextTestUtil.getServiceContext(
					_group.getGroupId(), TestPropsValues.getUserId()));
		SiteNavigationMenu primarySiteNavigationMenu =
			_siteNavigationMenuLocalService.addSiteNavigationMenu(
				null, TestPropsValues.getUserId(), _group.getGroupId(),
				RandomTestUtil.randomString(),
				SiteNavigationConstants.TYPE_PRIMARY,
				ServiceContextTestUtil.getServiceContext(
					_group.getGroupId(), TestPropsValues.getUserId()));

		_pollBodies();

		_siteNavigationMenuLocalService.updateSiteNavigationMenu(
			TestPropsValues.getUserId(),
			defaultSiteNavigationMenu.getSiteNavigationMenuId(),
			RandomTestUtil.randomString(),
			ServiceContextTestUtil.getServiceContext(
				_group.getGroupId(), TestPropsValues.getUserId()));

		_assertPurge(
			true,
			"site-navigation-menu" +
				defaultSiteNavigationMenu.getSiteNavigationMenuId());

		_siteNavigationMenuLocalService.updateSiteNavigationMenu(
			TestPropsValues.getUserId(),
			primarySiteNavigationMenu.getSiteNavigationMenuId(),
			RandomTestUtil.randomString(),
			ServiceContextTestUtil.getServiceContext(
				_group.getGroupId(), TestPropsValues.getUserId()));

		_assertPurge(
			true, "group" + _group.getGroupId(),
			"site-navigation-menu" +
				primarySiteNavigationMenu.getSiteNavigationMenuId());
	}

	private void _addFragmentEntryLinkToLayout(
			FragmentEntry fragmentEntry, Layout layout)
		throws Exception {

		ContentLayoutTestUtil.addFragmentEntryLinkToLayout(
			StringPool.BLANK, fragmentEntry.getCss(),
			fragmentEntry.getConfiguration(),
			fragmentEntry.getExternalReferenceCode(), null,
			fragmentEntry.getHtml(), fragmentEntry.getJs(), layout,
			fragmentEntry.getFragmentEntryKey(),
			_segmentsExperienceLocalService.fetchDefaultSegmentsExperienceId(
				layout.getPlid()),
			fragmentEntry.getType());
	}

	private void _assertPurge(
			boolean expectGroupTag, boolean expectPurge, Layout layout)
		throws Exception {

		String body = _bodies.poll(2, TimeUnit.SECONDS);

		if (!expectPurge) {
			Assert.assertNull(body);

			return;
		}

		JSONObject jsonObject = JSONFactoryUtil.createJSONObject(body);

		Assert.assertTrue(jsonObject.getBoolean("soft"));

		JSONArray jsonArray = jsonObject.getJSONArray("tags");

		Assert.assertEquals(
			_NAMESPACE + "layout" + layout.getPlid(), jsonArray.getString(0));

		if (!expectGroupTag || layout.isPrivateLayout() || layout.isSystem()) {
			Assert.assertEquals(1, jsonArray.length());

			return;
		}

		Assert.assertEquals(
			_NAMESPACE + "group" + layout.getGroupId(), jsonArray.getString(1));
		Assert.assertEquals(2, jsonArray.length());
	}

	private void _assertPurge(boolean soft, String... cacheTags)
		throws Exception {

		String body = _bodies.poll(30, TimeUnit.SECONDS);

		Assert.assertNotNull(body);

		JSONObject jsonObject = JSONFactoryUtil.createJSONObject(body);

		Assert.assertEquals(soft, jsonObject.getBoolean("soft"));

		Set<String> expectedCacheTags = new HashSet<>();

		for (String cacheTag : cacheTags) {
			expectedCacheTags.add(_NAMESPACE + cacheTag);
		}

		Assert.assertEquals(
			expectedCacheTags,
			SetUtil.fromList(
				JSONUtil.toStringList(jsonObject.getJSONArray("tags"))));
	}

	private CompanyConfigurationTemporarySwapper
			_getCDNCompanyConfigurationTemporarySwapper()
		throws Exception {

		InetSocketAddress inetSocketAddress = _httpServer.getAddress();

		return new CompanyConfigurationTemporarySwapper(
			TestPropsValues.getCompanyId(),
			"com.liferay.cdn.configuration.CDNConfiguration",
			HashMapDictionaryBuilder.<String, Object>put(
				"coalesceWindow", 100L
			).put(
				"enabled", true
			).put(
				"endpoint",
				StringBundler.concat(
					"http://127.0.0.1:", inetSocketAddress.getPort(), "/purge")
			).put(
				"namespace", _NAMESPACE
			).put(
				"providerKey", "webhook"
			).build());
	}

	private void _pollBodies() throws Exception {
		while (_bodies.poll(500, TimeUnit.MILLISECONDS) != null);
	}

	private void _testPurgeOnLayoutUpdate(Layout layout, boolean expectPurge)
		throws Exception {

		_pollBodies();

		layout = _layoutLocalService.updateName(
			_layoutLocalService.getLayout(layout.getPlid()),
			RandomTestUtil.randomString(),
			LocaleUtil.toLanguageId(LocaleUtil.getSiteDefault()));

		_assertPurge(true, expectPurge, layout);

		layout.setThemeId(RandomTestUtil.randomString());

		layout = _layoutLocalService.updateLayout(layout);

		_assertPurge(false, expectPurge, layout);

		LayoutPageTemplateEntry layoutPageTemplateEntry =
			_layoutPageTemplateEntryLocalService.
				fetchLayoutPageTemplateEntryByPlid(layout.getPlid());

		if (layout.isTypeAssetDisplay() || layout.isTypeUtility() ||
			(layoutPageTemplateEntry != null)) {

			return;
		}

		layout.setHidden(true);

		layout = _layoutLocalService.updateLayout(layout);

		_assertPurge(true, expectPurge, layout);

		layout.setHidden(false);

		layout = _layoutLocalService.updateLayout(layout);

		_assertPurge(true, expectPurge, layout);

		Layout parentLayout = LayoutTestUtil.addTypePortletLayout(
			layout.getGroup());

		_pollBodies();

		_layoutLocalService.updateParentLayoutId(
			layout.getPlid(), parentLayout.getPlid());

		_assertPurge(true, expectPurge, layout);
	}

	private static final String _NAMESPACE = RandomTestUtil.randomString();

	private static final TransactionConfig _transactionConfig =
		TransactionConfig.Factory.create(
			Propagation.REQUIRED, new Class<?>[] {Exception.class});

	@Inject
	private AssetListEntryLocalService _assetListEntryLocalService;

	@Inject
	private BlogsEntryLocalService _blogsEntryLocalService;

	private final BlockingQueue<String> _bodies = new LinkedBlockingQueue<>();

	@Inject
	private CDNPurgeManager _cdnPurgeManager;

	private CompanyConfigurationTemporarySwapper
		_companyConfigurationTemporarySwapper;

	@Inject
	private DLFileEntryLocalService _dlFileEntryLocalService;

	@Inject
	private FragmentEntryLocalService _fragmentEntryLocalService;

	private Group _group;
	private HttpServer _httpServer;

	@Inject
	private LayoutLocalService _layoutLocalService;

	@Inject
	private LayoutPageTemplateEntryLocalService
		_layoutPageTemplateEntryLocalService;

	@Inject
	private LayoutUtilityPageEntryLocalService
		_layoutUtilityPageEntryLocalService;

	@Inject
	private ObjectDefinitionLocalService _objectDefinitionLocalService;

	@Inject
	private ObjectEntryLocalService _objectEntryLocalService;

	@Inject
	private SegmentsExperienceLocalService _segmentsExperienceLocalService;

	@Inject
	private SiteNavigationMenuLocalService _siteNavigationMenuLocalService;

}