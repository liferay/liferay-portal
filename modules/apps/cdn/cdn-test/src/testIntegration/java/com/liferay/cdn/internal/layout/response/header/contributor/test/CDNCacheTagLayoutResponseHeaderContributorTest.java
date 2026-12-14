/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.cdn.internal.layout.response.header.contributor.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.fragment.entry.processor.constants.FragmentEntryProcessorConstants;
import com.liferay.friendly.url.provider.FriendlyURLSeparatorProvider;
import com.liferay.journal.constants.JournalContentPortletKeys;
import com.liferay.journal.model.JournalArticle;
import com.liferay.journal.test.util.JournalTestUtil;
import com.liferay.layout.page.template.model.LayoutPageTemplateEntry;
import com.liferay.layout.page.template.test.util.DisplayPageTemplateTestUtil;
import com.liferay.layout.test.util.ContentLayoutTestUtil;
import com.liferay.layout.test.util.LayoutTestUtil;
import com.liferay.layout.utility.page.kernel.constants.LayoutUtilityPageEntryConstants;
import com.liferay.layout.utility.page.model.LayoutUtilityPageEntry;
import com.liferay.layout.utility.page.service.LayoutUtilityPageEntryLocalService;
import com.liferay.petra.string.StringBundler;
import com.liferay.portal.configuration.test.util.CompanyConfigurationTemporarySwapper;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.json.JSONUtil;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.portlet.PortletIdCodec;
import com.liferay.portal.kernel.portlet.PortletLayoutListener;
import com.liferay.portal.kernel.portlet.constants.FriendlyURLResolverConstants;
import com.liferay.portal.kernel.service.LayoutLocalService;
import com.liferay.portal.kernel.service.ServiceContextThreadLocal;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.rule.DeleteAfterTestRun;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.util.Base64;
import com.liferay.portal.kernel.util.HashMapDictionaryBuilder;
import com.liferay.portal.kernel.util.Http;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.Portal;
import com.liferay.portal.kernel.util.PortalUtil;
import com.liferay.portal.kernel.util.SetUtil;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.kernel.util.Validator;
import com.liferay.portal.kernel.workflow.WorkflowConstants;
import com.liferay.portal.test.log.LogCapture;
import com.liferay.portal.test.log.LogEntry;
import com.liferay.portal.test.log.LoggerTestUtil;
import com.liferay.portal.test.rule.FeatureFlag;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.segments.service.SegmentsExperienceLocalService;
import com.liferay.site.navigation.constants.SiteNavigationConstants;
import com.liferay.site.navigation.constants.SiteNavigationMenuPortletKeys;
import com.liferay.site.navigation.model.SiteNavigationMenu;
import com.liferay.site.navigation.service.SiteNavigationMenuLocalService;

import jakarta.portlet.PortletPreferences;

import java.util.List;
import java.util.Set;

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
public class CDNCacheTagLayoutResponseHeaderContributorTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new LiferayIntegrationTestRule();

	@Before
	public void setUp() throws Exception {
		_group = GroupTestUtil.addGroup();

		UserTestUtil.setUser(TestPropsValues.getUser());

		_companyConfigurationTemporarySwapper =
			new CompanyConfigurationTemporarySwapper(
				TestPropsValues.getCompanyId(),
				"com.liferay.cdn.configuration.CDNConfiguration",
				HashMapDictionaryBuilder.<String, Object>put(
					"emitCacheTags", true
				).put(
					"enabled", true
				).put(
					"providerKey", "webhook"
				).build());
	}

	@After
	public void tearDown() throws Exception {
		_companyConfigurationTemporarySwapper.close();
	}

	@Test
	@TestInfo({"LPD-115489", "LPD-120869", "LPD-120955"})
	public void testContribute() throws Exception {
		_testContributeAssetDisplayLayout();
		_testContributeContentLayout();
		_testContributeContentLayoutWithoutDraft();
		_testContributeUtilityLayout();
	}

	@FeatureFlag(enable = false, value = "LPD-107638")
	@Test
	@TestInfo("LPD-115489")
	public void testContributeWithFeatureFlagDisabled() throws Exception {
		Layout layout = LayoutTestUtil.addTypeContentPublishedLayout(
			_group, RandomTestUtil.randomString(),
			WorkflowConstants.STATUS_APPROVED);

		Assert.assertNull(_getCacheTags(layout, false));
	}

	private Set<String> _getCacheTags(Layout layout, boolean signedIn)
		throws Exception {

		return _getCacheTags(
			StringBundler.concat(
				"http://localhost:", PortalUtil.getPortalServerPort(false),
				"/web", _group.getFriendlyURL(), layout.getFriendlyURL()),
			signedIn);
	}

	private Set<String> _getCacheTags(String location, boolean signedIn)
		throws Exception {

		Http.Options options = new Http.Options();

		options.setCookieSpec(Http.CookieSpec.IGNORE_COOKIES);
		options.setLocation(location);

		if (signedIn) {
			options.addHeader(
				"Authorization",
				"Basic " + Base64.encode("test@liferay.com:test".getBytes()));
		}

		_http.URLtoString(options);

		Http.Response response = options.getResponse();

		String cacheTagHeaderValue = response.getHeader("Cache-Tag");

		if (cacheTagHeaderValue == null) {
			return null;
		}

		return SetUtil.fromArray(StringUtil.split(cacheTagHeaderValue));
	}

	private void _testContributeAssetDisplayLayout() throws Exception {
		JournalArticle journalArticle = JournalTestUtil.addArticle(
			_group.getGroupId(), 0);

		LayoutPageTemplateEntry layoutPageTemplateEntry =
			DisplayPageTemplateTestUtil.addDisplayPageTemplate(
				_group.getGroupId(),
				_portal.getClassNameId(JournalArticle.class.getName()),
				journalArticle.getDDMStructureKey(), true,
				WorkflowConstants.STATUS_APPROVED);

		String friendlyURLSeparator =
			_friendlyURLSeparatorProvider.getFriendlyURLSeparator(
				TestPropsValues.getCompanyId(), JournalArticle.class.getName());

		if (Validator.isNull(friendlyURLSeparator)) {
			friendlyURLSeparator =
				FriendlyURLResolverConstants.URL_SEPARATOR_JOURNAL_ARTICLE;
		}

		Assert.assertEquals(
			SetUtil.fromArray(
				"lfr-company" + TestPropsValues.getCompanyId(),
				"lfr-group" + _group.getGroupId(),
				"lfr-journal-article" + journalArticle.getResourcePrimKey(),
				"lfr-layout" + layoutPageTemplateEntry.getPlid()),
			_getCacheTags(
				StringBundler.concat(
					"http://localhost:", PortalUtil.getPortalServerPort(false),
					"/web", _group.getFriendlyURL(), friendlyURLSeparator,
					journalArticle.getUrlTitle()),
				false));
	}

	private void _testContributeContentLayout() throws Exception {
		Layout layout = LayoutTestUtil.addTypeContentLayout(_group);

		Layout draftLayout = layout.fetchDraftLayout();

		JournalArticle journalArticle1 = JournalTestUtil.addArticle(
			_group.getGroupId(), 0);

		long segmentsExperienceId =
			_segmentsExperienceLocalService.fetchDefaultSegmentsExperienceId(
				draftLayout.getPlid());

		ContentLayoutTestUtil.addFragmentEntryLinkToLayout(
			JSONUtil.put(
				FragmentEntryProcessorConstants.
					KEY_EDITABLE_FRAGMENT_ENTRY_PROCESSOR,
				JSONUtil.put(
					RandomTestUtil.randomString(),
					JSONUtil.put(
						LocaleUtil.toLanguageId(LocaleUtil.US),
						JSONUtil.put(
							"classNameId",
							_portal.getClassNameId(
								JournalArticle.class.getName())
						).put(
							"classPK",
							String.valueOf(journalArticle1.getResourcePrimKey())
						)))
			).toString(),
			draftLayout, segmentsExperienceId);

		JSONObject addPortletJSONObject =
			ContentLayoutTestUtil.addPortletToLayout(
				draftLayout, JournalContentPortletKeys.JOURNAL_CONTENT);

		JSONObject editableValuesJSONObject =
			addPortletJSONObject.getJSONObject(
				"fragmentEntryLink"
			).getJSONObject(
				"editableValues"
			);

		String portletId = PortletIdCodec.encode(
			editableValuesJSONObject.getString("portletId"),
			editableValuesJSONObject.getString("instanceId"));

		JournalArticle journalArticle2 = JournalTestUtil.addArticle(
			_group.getGroupId(), 0);
		PortletPreferences portletPreferences =
			LayoutTestUtil.getPortletPreferences(draftLayout, portletId);

		portletPreferences.setValue(
			"articleExternalReferenceCode",
			journalArticle2.getExternalReferenceCode());
		portletPreferences.setValue(
			"articleId", journalArticle2.getArticleId());
		portletPreferences.setValue(
			"groupId", String.valueOf(_group.getGroupId()));

		portletPreferences.store();

		ServiceContextThreadLocal.pushServiceContext(
			ServiceContextTestUtil.getServiceContext(
				_group.getGroupId(), TestPropsValues.getUserId()));

		try {
			_journalContentPortletLayoutListener.onSetup(
				portletId, draftLayout.getPlid());
		}
		finally {
			ServiceContextThreadLocal.popServiceContext();
		}

		SiteNavigationMenu siteNavigationMenu1 =
			_siteNavigationMenuLocalService.addSiteNavigationMenu(
				null, TestPropsValues.getUserId(), _group.getGroupId(),
				RandomTestUtil.randomString(),
				SiteNavigationConstants.TYPE_PRIMARY,
				ServiceContextTestUtil.getServiceContext(
					_group.getGroupId(), TestPropsValues.getUserId()));

		_addFragmentEntryLinkToLayout(
			draftLayout, _menuDisplayFragmentRenderer,
			JSONUtil.put(
				FragmentEntryProcessorConstants.
					KEY_FREEMARKER_FRAGMENT_ENTRY_PROCESSOR,
				JSONUtil.put(
					"source",
					JSONUtil.put(
						"siteNavigationMenuId",
						siteNavigationMenu1.getSiteNavigationMenuId()
					).toString())
			).toString());

		SiteNavigationMenu siteNavigationMenu2 =
			_siteNavigationMenuLocalService.addSiteNavigationMenu(
				null, TestPropsValues.getUserId(), _group.getGroupId(),
				RandomTestUtil.randomString(),
				SiteNavigationConstants.TYPE_PRIMARY,
				ServiceContextTestUtil.getServiceContext(
					_group.getGroupId(), TestPropsValues.getUserId()));

		_addPortletToLayout(
			draftLayout, SiteNavigationMenuPortletKeys.SITE_NAVIGATION_MENU,
			HashMapBuilder.put(
				"siteNavigationMenuExternalReferenceCode",
				new String[] {siteNavigationMenu2.getExternalReferenceCode()}
			).build());

		_addPortletToLayout(
			draftLayout, SiteNavigationMenuPortletKeys.SITE_NAVIGATION_MENU,
			HashMapBuilder.put(
				"siteNavigationMenuType", new String[] {"-1"}
			).build());

		Group group = GroupTestUtil.addGroup();

		SiteNavigationMenu siteNavigationMenu3 =
			_siteNavigationMenuLocalService.addSiteNavigationMenu(
				null, TestPropsValues.getUserId(), group.getGroupId(),
				RandomTestUtil.randomString(),
				SiteNavigationConstants.TYPE_PRIMARY,
				ServiceContextTestUtil.getServiceContext(
					group.getGroupId(), TestPropsValues.getUserId()));

		_addPortletToLayout(
			draftLayout, SiteNavigationMenuPortletKeys.SITE_NAVIGATION_MENU,
			HashMapBuilder.put(
				"siteNavigationMenuExternalReferenceCode",
				new String[] {siteNavigationMenu3.getExternalReferenceCode()}
			).put(
				"siteNavigationMenuGroupExternalReferenceCode",
				new String[] {group.getExternalReferenceCode()}
			).build());

		Assert.assertNull(_getCacheTags(layout, false));
		Assert.assertNull(_getCacheTags(draftLayout, false));

		ContentLayoutTestUtil.publishLayout(draftLayout, layout);

		layout = _layoutLocalService.getLayout(layout.getPlid());

		Assert.assertEquals(
			SetUtil.fromArray(
				"lfr-company" + TestPropsValues.getCompanyId(),
				"lfr-group" + _group.getGroupId(),
				"lfr-journal-article" + journalArticle1.getResourcePrimKey(),
				"lfr-journal-article" + journalArticle2.getResourcePrimKey(),
				"lfr-layout" + layout.getPlid(),
				"lfr-site-navigation-menu" +
					siteNavigationMenu1.getSiteNavigationMenuId(),
				"lfr-site-navigation-menu" +
					siteNavigationMenu2.getSiteNavigationMenuId(),
				"lfr-site-navigation-menu" +
					siteNavigationMenu3.getSiteNavigationMenuId()),
			_getCacheTags(layout, false));

		try (CompanyConfigurationTemporarySwapper
				companyConfigurationTemporarySwapper =
					new CompanyConfigurationTemporarySwapper(
						TestPropsValues.getCompanyId(),
						"com.liferay.portal.security.auto.login.basic.auth." +
							"header",
						HashMapDictionaryBuilder.<String, Object>put(
							"enabled", true
						).build())) {

			Assert.assertNull(_getCacheTags(layout, true));
		}
	}

	private void _testContributeContentLayoutWithoutDraft() throws Exception {
		Layout layout = LayoutTestUtil.addTypeContentPublishedLayout(
			_group, RandomTestUtil.randomString(),
			WorkflowConstants.STATUS_APPROVED);

		Layout draftLayout = layout.fetchDraftLayout();

		_layoutLocalService.deleteLayout(draftLayout.getPlid());

		layout = _layoutLocalService.getLayout(layout.getPlid());

		Assert.assertNull(layout.fetchDraftLayout());

		try (LogCapture logCapture = LoggerTestUtil.configureLog4JLogger(
				"com.liferay.portal.action.LayoutAction",
				LoggerTestUtil.ERROR)) {

			Assert.assertNull(_getCacheTags(layout, false));

			List<LogEntry> logEntries = logCapture.getLogEntries();

			Assert.assertTrue(logEntries.isEmpty());
		}
	}

	private void _testContributeUtilityLayout() throws Exception {
		LayoutUtilityPageEntry layoutUtilityPageEntry =
			_layoutUtilityPageEntryLocalService.addLayoutUtilityPageEntry(
				null, TestPropsValues.getUserId(), _group.getGroupId(), 0, 0,
				true, RandomTestUtil.randomString(),
				LayoutUtilityPageEntryConstants.TYPE_SC_NOT_FOUND, null,
				ServiceContextTestUtil.getServiceContext(
					_group.getGroupId(), TestPropsValues.getUserId()));

		Layout layout = _layoutLocalService.getLayout(
			layoutUtilityPageEntry.getPlid());

		Assert.assertEquals(
			SetUtil.fromArray(
				"lfr-company" + TestPropsValues.getCompanyId(),
				"lfr-group" + _group.getGroupId(),
				"lfr-layout" + layout.getPlid()),
			_getCacheTags(layout, false));
	}

	private CompanyConfigurationTemporarySwapper
		_companyConfigurationTemporarySwapper;

	@Inject
	private FriendlyURLSeparatorProvider _friendlyURLSeparatorProvider;

	@DeleteAfterTestRun
	private Group _group;

	@Inject
	private Http _http;

	@Inject(
		filter = "(&(component.name=com.liferay.journal.content.web.internal.JournalContentPortletLayoutListener))"
	)
	private PortletLayoutListener _journalContentPortletLayoutListener;

	@Inject
	private LayoutLocalService _layoutLocalService;

	@Inject
	private LayoutUtilityPageEntryLocalService
		_layoutUtilityPageEntryLocalService;

	@Inject(
		filter = "(&(component.name=com.liferay.fragment.renderer.menu.display.internal.MenuDisplayFragmentRenderer))"
	)
	private FragmentRenderer _menuDisplayFragmentRenderer;

	@Inject
	private Portal _portal;

	@Inject
	private SegmentsExperienceLocalService _segmentsExperienceLocalService;

	@Inject
	private SiteNavigationMenuLocalService _siteNavigationMenuLocalService;

}