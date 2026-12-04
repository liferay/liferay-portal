/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.layout.seo.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.asset.display.page.constants.AssetDisplayPageConstants;
import com.liferay.asset.display.page.service.AssetDisplayPageEntryLocalService;
import com.liferay.info.item.InfoItemReference;
import com.liferay.journal.constants.JournalFolderConstants;
import com.liferay.journal.model.JournalArticle;
import com.liferay.journal.test.util.JournalTestUtil;
import com.liferay.layout.display.page.LayoutDisplayPageProvider;
import com.liferay.layout.display.page.constants.LayoutDisplayPageWebKeys;
import com.liferay.layout.page.template.model.LayoutPageTemplateEntry;
import com.liferay.layout.page.template.test.util.DisplayPageTemplateTestUtil;
import com.liferay.layout.seo.kernel.LayoutSEOLink;
import com.liferay.layout.seo.kernel.LayoutSEOLinkManager;
import com.liferay.layout.seo.service.LayoutSEOEntryLocalService;
import com.liferay.layout.test.util.LayoutFriendlyURLRandomizerBumper;
import com.liferay.layout.test.util.LayoutTestUtil;
import com.liferay.petra.function.UnsafeRunnable;
import com.liferay.petra.lang.SafeCloseable;
import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.configuration.test.util.ConfigurationTemporarySwapper;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.language.LanguageUtil;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.model.LayoutSet;
import com.liferay.portal.kernel.portlet.constants.FriendlyURLResolverConstants;
import com.liferay.portal.kernel.service.CompanyLocalService;
import com.liferay.portal.kernel.service.GroupLocalServiceUtil;
import com.liferay.portal.kernel.service.LayoutLocalService;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.service.ServiceContextThreadLocal;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.portlet.MockLiferayPortletRenderResponse;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.rule.DeleteAfterTestRun;
import com.liferay.portal.kernel.test.util.CompanyTestUtil;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.PrefsPropsTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.FriendlyURLNormalizerUtil;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.HashMapDictionaryBuilder;
import com.liferay.portal.kernel.util.JavaConstants;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.Portal;
import com.liferay.portal.kernel.util.PropsKeys;
import com.liferay.portal.kernel.util.UnicodeProperties;
import com.liferay.portal.kernel.util.Validator;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.portal.kernel.workflow.WorkflowConstants;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;

import jakarta.servlet.http.HttpServletRequest;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

/**
 * @author Cristina González
 */
@RunWith(Arquillian.class)
public class LayoutSEOLinkManagerTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new LiferayIntegrationTestRule();

	@Before
	public void setUp() throws Exception {
		_group = GroupTestUtil.addGroup();

		LayoutTestUtil.addTypePortletLayout(_group);
	}

	@After
	public void tearDown() {
		ServiceContextThreadLocal.popServiceContext();
	}

	@Test
	public void testGetClassicContentLocalizedLayoutSEOLinksWithDefaultLocale()
		throws Exception {

		_setupForTestingContentLocalizedLayoutSEOLinks();

		_testWithLayoutSEOCompanyConfiguration(
			"default-language-url",
			() -> _testWithSiteDefaultLanguage(
				_layout.getGroupId(), LocaleUtil.US,
				() -> _assertContentLocalizedLayoutSEOLinks(
					LocaleUtil.US, "default-language-url")));
	}

	@Test
	public void testGetClassicContentLocalizedLayoutSEOLinksWithNoDefaultLocale()
		throws Exception {

		_setupForTestingContentLocalizedLayoutSEOLinks();

		_testWithLayoutSEOCompanyConfiguration(
			"default-language-url",
			() -> _testWithSiteDefaultLanguage(
				_layout.getGroupId(), LocaleUtil.US,
				() -> _assertContentLocalizedLayoutSEOLinks(
					LocaleUtil.SPAIN, "default-language-url")));
	}

	@Test
	public void testGetClassicLayoutLocalizedLayoutSEOLinksWithDefaultLocale()
		throws Exception {

		_setUpForTestingLayoutLocalizedLayoutSEOLinks();

		_testWithLayoutSEOCompanyConfiguration(
			"default-language-url",
			() -> _testWithSiteDefaultLanguage(
				_layout.getGroupId(), LocaleUtil.US,
				() -> _assertLayoutLocalizedLayoutSEOLinks(
					LocaleUtil.US, "default-language-url")));
	}

	@Test
	public void testGetClassicLayoutLocalizedLayoutSEOLinksWithNoDefaultLocale()
		throws Exception {

		_setUpForTestingLayoutLocalizedLayoutSEOLinks();

		_testWithLayoutSEOCompanyConfiguration(
			"default-language-url",
			() -> _testWithSiteDefaultLanguage(
				_layout.getGroupId(), LocaleUtil.US,
				() -> _assertLayoutLocalizedLayoutSEOLinks(
					LocaleUtil.SPAIN, "default-language-url")));
	}

	@Test
	public void testGetDefaultContentLocalizedLayoutSEOLinksWithDefaultLocale()
		throws Exception {

		_setupForTestingContentLocalizedLayoutSEOLinks();

		_testWithLayoutSEOCompanyConfiguration(
			"localized-url",
			() -> _testWithSiteDefaultLanguage(
				_layout.getGroupId(), LocaleUtil.US,
				() -> _assertContentLocalizedLayoutSEOLinks(
					LocaleUtil.US, "localized-url")));
	}

	@Test
	public void testGetDefaultContentLocalizedLayoutSEOLinksWithNoDefaultLocale()
		throws Exception {

		_setupForTestingContentLocalizedLayoutSEOLinks();

		_testWithLayoutSEOCompanyConfiguration(
			"localized-url",
			() -> _testWithSiteDefaultLanguage(
				_layout.getGroupId(), LocaleUtil.US,
				() -> _assertContentLocalizedLayoutSEOLinks(
					LocaleUtil.SPAIN, "localized-url")));
	}

	@Test
	public void testGetDefaultLayoutLocalizedLayoutSEOLinksWithDefaultLocale()
		throws Exception {

		_setUpForTestingLayoutLocalizedLayoutSEOLinks();

		_testWithLayoutSEOCompanyConfiguration(
			"localized-url",
			() -> _testWithSiteDefaultLanguage(
				_layout.getGroupId(), LocaleUtil.US,
				() -> _assertLayoutLocalizedLayoutSEOLinks(
					LocaleUtil.US, "localized-url")));
	}

	@Test
	public void testGetDefaultLayoutLocalizedLayoutSEOLinksWithNoDefaultLocale()
		throws Exception {

		_setUpForTestingLayoutLocalizedLayoutSEOLinks();

		_testWithLayoutSEOCompanyConfiguration(
			"localized-url",
			() -> _testWithSiteDefaultLanguage(
				_layout.getGroupId(), LocaleUtil.US,
				() -> _assertLayoutLocalizedLayoutSEOLinks(
					LocaleUtil.SPAIN, "localized-url")));
	}

	@Test
	@TestInfo("LPD-44673")
	public void testGetLocalizedLayoutSEOLinksWithDefaultLocaleCanonical()
		throws Exception {

		_setUpForTestingLayoutLocalizedLayoutSEOLinks();

		Locale siteDefaultLocale = LocaleUtil.getSiteDefault();
		String canonicalURL = RandomTestUtil.randomString();

		_layoutSEOEntryLocalService.updateLayoutSEOEntry(
			TestPropsValues.getUserId(), _layout.getGroupId(), false,
			_layout.getLayoutId(), true,
			Collections.singletonMap(siteDefaultLocale, canonicalURL),
			ServiceContextTestUtil.getServiceContext(
				_layout.getGroupId(), TestPropsValues.getUserId()));

		String languageTag = siteDefaultLocale.toLanguageTag();

		for (LayoutSEOLink layoutSEOLink :
				_layoutSEOLinkManager.getLocalizedLayoutSEOLinks(
					_layout, siteDefaultLocale, _canonicalURL,
					_expectedFriendlyURLs.keySet())) {

			String hrefLang = layoutSEOLink.getHrefLang();

			if (Validator.isNull(hrefLang) || hrefLang.equals(languageTag) ||
				hrefLang.equals("x-default")) {

				Assert.assertEquals(canonicalURL, layoutSEOLink.getHref());
			}
			else {
				Assert.assertEquals(
					_getExpectedAlternateURL(
						LocaleUtil.fromLanguageId(hrefLang), StringPool.SLASH),
					layoutSEOLink.getHref());
			}
		}
	}

	@Test
	@TestInfo("LPD-77705")
	public void testGetLocalizedLayoutSEOLinksWithEmptyCanonicalURLMap()
		throws Exception {

		_setUpForTestingLayoutLocalizedLayoutSEOLinks();

		_layoutSEOEntryLocalService.updateLayoutSEOEntry(
			TestPropsValues.getUserId(), _layout.getGroupId(), false,
			_layout.getLayoutId(), true, Collections.emptyMap(),
			ServiceContextTestUtil.getServiceContext(
				_layout.getGroupId(), TestPropsValues.getUserId()));

		Locale siteDefaultLocale = LocaleUtil.getSiteDefault();

		String languageTag = siteDefaultLocale.toLanguageTag();

		for (LayoutSEOLink layoutSEOLink :
				_layoutSEOLinkManager.getLocalizedLayoutSEOLinks(
					_layout, siteDefaultLocale, _canonicalURL,
					_expectedFriendlyURLs.keySet())) {

			String hrefLang = layoutSEOLink.getHrefLang();

			if (Validator.isNull(hrefLang) || hrefLang.equals(languageTag) ||
				hrefLang.equals("x-default")) {

				Assert.assertEquals(_canonicalURL, layoutSEOLink.getHref());
			}
			else {
				Assert.assertEquals(
					_getExpectedAlternateURL(
						LocaleUtil.fromLanguageId(hrefLang), StringPool.SLASH),
					layoutSEOLink.getHref());
			}
		}
	}

	@Test
	@TestInfo("LPD-118687")
	public void testGetLocalizedLayoutSEOLinksWithSiteLocale()
		throws Exception {

		Set<Locale> availableLocales = LanguageUtil.getCompanyAvailableLocales(
			TestPropsValues.getCompanyId());
		Locale defaultLocale = LocaleUtil.getDefault();

		try (SafeCloseable safeCloseable =
				PrefsPropsTestUtil.swapWithSafeCloseable(
					TestPropsValues.getCompanyId(),
					PropsKeys.LOCALE_PREPEND_FRIENDLY_URL_STYLE, 2)) {

			CompanyTestUtil.resetCompanyLocales(
				TestPropsValues.getCompanyId(),
				Arrays.asList(
					LocaleUtil.BRAZIL, LocaleUtil.PORTUGAL, LocaleUtil.UK,
					LocaleUtil.US),
				LocaleUtil.US);

			_group = GroupTestUtil.updateDisplaySettings(
				_group.getGroupId(),
				Arrays.asList(
					LocaleUtil.PORTUGAL, LocaleUtil.UK, LocaleUtil.US),
				LocaleUtil.UK);

			Map<Locale, String> friendlyURLs = HashMapBuilder.put(
				LocaleUtil.PORTUGAL,
				FriendlyURLNormalizerUtil.normalize(
					RandomTestUtil.randomString(
						LayoutFriendlyURLRandomizerBumper.INSTANCE))
			).put(
				LocaleUtil.UK,
				FriendlyURLNormalizerUtil.normalize(
					RandomTestUtil.randomString(
						LayoutFriendlyURLRandomizerBumper.INSTANCE))
			).put(
				LocaleUtil.US,
				FriendlyURLNormalizerUtil.normalize(
					RandomTestUtil.randomString(
						LayoutFriendlyURLRandomizerBumper.INSTANCE))
			).build();

			_layout = _setUpLayoutJournalArticleDefaultDisplayPageTemplate(
				friendlyURLs);

			_groupFriendlyURL = _portal.getGroupFriendlyURL(
				_group.getPublicLayoutSet(), _themeDisplay, false, false);

			List<LayoutSEOLink> layoutSEOLinks =
				_layoutSEOLinkManager.getLocalizedLayoutSEOLinks(
					_layout, LocaleUtil.UK,
					StringBundler.concat(
						_getPortalURL(), _groupFriendlyURL,
						FriendlyURLResolverConstants.
							URL_SEPARATOR_JOURNAL_ARTICLE,
						friendlyURLs.get(LocaleUtil.UK)),
					friendlyURLs.keySet());

			_assertAlternateLayoutSEOLinkHref(
				friendlyURLs, "/en", layoutSEOLinks, LocaleUtil.UK);
			_assertAlternateLayoutSEOLinkHref(
				friendlyURLs, "/en-US", layoutSEOLinks, LocaleUtil.US);
			_assertAlternateLayoutSEOLinkHref(
				friendlyURLs, "/pt", layoutSEOLinks, LocaleUtil.PORTUGAL);
		}
		finally {
			CompanyTestUtil.resetCompanyLocales(
				TestPropsValues.getCompanyId(), availableLocales,
				defaultLocale);
		}
	}

	private void _assertAlternateLayoutSEOLink(
		Locale locale, List<LayoutSEOLink> layoutSEOLinks, String urlPrefix) {

		LayoutSEOLink layoutSEOLink = _getAlternateLayoutSEOLink(
			locale, layoutSEOLinks);

		Assert.assertNotNull(layoutSEOLink);

		Assert.assertEquals(
			_getExpectedAlternateURL(locale, urlPrefix),
			layoutSEOLink.getHref());
		Assert.assertEquals(
			LocaleUtil.toW3cLanguageId(locale), layoutSEOLink.getHrefLang());
		Assert.assertEquals(
			layoutSEOLink.getRelationship(),
			LayoutSEOLink.Relationship.ALTERNATE);
	}

	private void _assertAlternateLayoutSEOLinkHref(
		Map<Locale, String> friendlyURLs, String i18nPath,
		List<LayoutSEOLink> layoutSEOLinks, Locale locale) {

		LayoutSEOLink layoutSEOLink = _getAlternateLayoutSEOLink(
			locale, layoutSEOLinks);

		Assert.assertNotNull(layoutSEOLink);

		Assert.assertEquals(
			StringBundler.concat(
				_getPortalURL(), i18nPath, _groupFriendlyURL,
				FriendlyURLResolverConstants.URL_SEPARATOR_JOURNAL_ARTICLE,
				friendlyURLs.get(locale)),
			layoutSEOLink.getHref());
	}

	private void _assertAlternateLayoutSEOLinks(
		List<LayoutSEOLink> layoutSEOLinks, String urlPrefix) {

		for (Locale locale : _expectedFriendlyURLs.keySet()) {
			_assertAlternateLayoutSEOLink(locale, layoutSEOLinks, urlPrefix);
		}

		_assertXDefaultAlternateLayoutSEOLink(layoutSEOLinks);
	}

	private void _assertCanonicalLayoutSEOLink(
		List<LayoutSEOLink> layoutSEOLinks, Locale locale,
		String canonicalURLConfiguration, String urlPrefix) {

		String canonicalURL = _getExpectedCanonicalURL(
			locale, canonicalURLConfiguration, urlPrefix);

		LayoutSEOLink layoutSEOLink = _getCanonicalLayoutSEOLink(
			layoutSEOLinks);

		Assert.assertNotNull(canonicalURL);
		Assert.assertEquals(canonicalURL, layoutSEOLink.getHref());
		Assert.assertNull(layoutSEOLink.getHrefLang());
		Assert.assertEquals(
			layoutSEOLink.getRelationship(),
			LayoutSEOLink.Relationship.CANONICAL);
	}

	private void _assertContentLocalizedLayoutSEOLinks(
			Locale locale, String canonicalURLConfiguration)
		throws PortalException {

		_assertLocalizedLayoutSEOLinks(
			locale, canonicalURLConfiguration,
			FriendlyURLResolverConstants.URL_SEPARATOR_JOURNAL_ARTICLE);
	}

	private void _assertLayoutLocalizedLayoutSEOLinks(
			Locale locale, String canonicalURLConfiguration)
		throws PortalException {

		_assertLocalizedLayoutSEOLinks(
			locale, canonicalURLConfiguration, StringPool.SLASH);
	}

	private void _assertLocalizedLayoutSEOLinks(
			Locale locale, String canonicalURLConfiguration, String urlPrefix)
		throws PortalException {

		List<LayoutSEOLink> layoutSEOLinks =
			_layoutSEOLinkManager.getLocalizedLayoutSEOLinks(
				_layout, locale, _canonicalURL, _expectedFriendlyURLs.keySet());

		Assert.assertEquals(
			layoutSEOLinks.toString(), _expectedFriendlyURLs.size() + 2,
			layoutSEOLinks.size());

		_assertAlternateLayoutSEOLinks(layoutSEOLinks, urlPrefix);

		_assertCanonicalLayoutSEOLink(
			layoutSEOLinks, locale, canonicalURLConfiguration, urlPrefix);
	}

	private void _assertXDefaultAlternateLayoutSEOLink(
		List<LayoutSEOLink> layoutSEOLinks) {

		LayoutSEOLink layoutSEOLink = _getXDefaultAlternateLayoutSEOLink(
			layoutSEOLinks);

		Assert.assertNotNull(layoutSEOLink);
		Assert.assertEquals(_canonicalURL, layoutSEOLink.getHref());
		Assert.assertEquals("x-default", layoutSEOLink.getHrefLang());
		Assert.assertEquals(
			layoutSEOLink.getRelationship(),
			LayoutSEOLink.Relationship.ALTERNATE);
	}

	private LayoutSEOLink _getAlternateLayoutSEOLink(
		Locale locale, List<LayoutSEOLink> layoutSEOLinks) {

		for (LayoutSEOLink layoutSEOLink : layoutSEOLinks) {
			String hrefLang = layoutSEOLink.getHrefLang();

			if ((layoutSEOLink.getRelationship() ==
					LayoutSEOLink.Relationship.ALTERNATE) &&
				(hrefLang != null) &&
				Objects.equals(hrefLang, LocaleUtil.toW3cLanguageId(locale))) {

				return layoutSEOLink;
			}
		}

		return null;
	}

	private LayoutSEOLink _getCanonicalLayoutSEOLink(
		List<LayoutSEOLink> layoutSEOLinks) {

		for (LayoutSEOLink layoutSEOLink : layoutSEOLinks) {
			if (layoutSEOLink.getRelationship() ==
					LayoutSEOLink.Relationship.CANONICAL) {

				return layoutSEOLink;
			}
		}

		return null;
	}

	private String _getExpectedAlternateURL(Locale locale, String urlPrefix) {
		String expectedLanguagePath = StringPool.BLANK;

		if (!Objects.equals(LocaleUtil.US, locale)) {
			expectedLanguagePath = StringPool.SLASH + locale.getLanguage();
		}

		return StringBundler.concat(
			_getPortalURL(), expectedLanguagePath, _groupFriendlyURL, urlPrefix,
			_expectedFriendlyURLs.get(locale));
	}

	private String _getExpectedCanonicalURL(
		Locale locale, String canonicalURLConfiguration, String urlPrefix) {

		Locale canonicalLocale = locale;

		if (Objects.equals(canonicalURLConfiguration, "default-language-url")) {
			canonicalLocale = LocaleUtil.getDefault();
		}

		return _getExpectedAlternateURL(canonicalLocale, urlPrefix);
	}

	private HttpServletRequest _getHttpServletRequest(Layout layout)
		throws Exception {

		MockHttpServletRequest mockHttpServletRequest =
			new MockHttpServletRequest();

		mockHttpServletRequest.setAttribute(
			JavaConstants.JAKARTA_PORTLET_RESPONSE,
			new MockLiferayPortletRenderResponse());

		_themeDisplay = new ThemeDisplay();

		_themeDisplay.setCompany(
			_companyLocalService.getCompany(layout.getCompanyId()));
		_themeDisplay.setLayout(layout);

		LayoutSet layoutSet = _group.getPublicLayoutSet();

		_themeDisplay.setLayoutSet(layoutSet);
		_themeDisplay.setLookAndFeel(
			layoutSet.getTheme(), layoutSet.getColorScheme());

		_themeDisplay.setPortalDomain("localhost");
		_themeDisplay.setRealUser(TestPropsValues.getUser());
		_themeDisplay.setRequest(mockHttpServletRequest);
		_themeDisplay.setResponse(new MockHttpServletResponse());
		_themeDisplay.setScopeGroupId(_group.getGroupId());
		_themeDisplay.setServerName("localhost");
		_themeDisplay.setServerPort(_portal.getPortalServerPort(false));
		_themeDisplay.setSiteGroupId(_group.getGroupId());
		_themeDisplay.setUser(TestPropsValues.getUser());

		mockHttpServletRequest.setAttribute(
			WebKeys.THEME_DISPLAY, _themeDisplay);

		return mockHttpServletRequest;
	}

	private String _getPortalURL() {
		return "http://localhost:" + _portal.getPortalServerPort(false);
	}

	private LayoutSEOLink _getXDefaultAlternateLayoutSEOLink(
		List<LayoutSEOLink> layoutSEOLinks) {

		for (LayoutSEOLink layoutSEOLink : layoutSEOLinks) {
			String hrefLang = layoutSEOLink.getHrefLang();

			if ((hrefLang != null) && Objects.equals(hrefLang, "x-default")) {
				return layoutSEOLink;
			}
		}

		return null;
	}

	private void _setUpForTestingLayoutLocalizedLayoutSEOLinks()
		throws Exception {

		_layout = LayoutTestUtil.addTypePortletLayout(_group);

		for (Map.Entry<Locale, String> entry :
				_expectedFriendlyURLs.entrySet()) {

			_layout = _layoutLocalService.updateFriendlyURL(
				TestPropsValues.getUserId(), _layout.getPlid(),
				StringPool.SLASH + entry.getValue(),
				LocaleUtil.toLanguageId(entry.getKey()));
		}

		ServiceContext serviceContext = new ServiceContext();

		serviceContext.setRequest(_getHttpServletRequest(_layout));

		ServiceContextThreadLocal.pushServiceContext(serviceContext);

		_groupFriendlyURL = _portal.getGroupFriendlyURL(
			_group.getPublicLayoutSet(), _themeDisplay, false, false);

		_canonicalURL = StringBundler.concat(
			_getPortalURL(), _groupFriendlyURL, StringPool.SLASH,
			_expectedFriendlyURLs.get(LocaleUtil.US));
	}

	private Layout _setUpLayoutJournalArticleDefaultDisplayPageTemplate(
			Map<Locale, String> friendlyURLs)
		throws Exception {

		JournalArticle journalArticle = JournalTestUtil.addArticle(
			_group.getGroupId(),
			JournalFolderConstants.DEFAULT_PARENT_FOLDER_ID, friendlyURLs);

		LayoutPageTemplateEntry layoutPageTemplateEntry =
			DisplayPageTemplateTestUtil.addDisplayPageTemplate(
				_group.getGroupId(),
				_portal.getClassNameId(JournalArticle.class.getName()),
				journalArticle.getDDMStructureKey(), true,
				WorkflowConstants.STATUS_APPROVED);

		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext(_group.getGroupId());

		_assetDisplayPageEntryLocalService.addAssetDisplayPageEntry(
			journalArticle.getUserId(), _group.getGroupId(),
			_portal.getClassNameId(JournalArticle.class.getName()),
			journalArticle.getResourcePrimKey(),
			layoutPageTemplateEntry.getLayoutPageTemplateEntryId(),
			AssetDisplayPageConstants.TYPE_DEFAULT, serviceContext);

		Layout layout = _layoutLocalService.getLayout(
			layoutPageTemplateEntry.getPlid());

		HttpServletRequest httpServletRequest = _getHttpServletRequest(layout);

		httpServletRequest.setAttribute(
			LayoutDisplayPageWebKeys.LAYOUT_DISPLAY_PAGE_OBJECT_PROVIDER,
			_layoutDisplayPageProvider.getLayoutDisplayPageObjectProvider(
				new InfoItemReference(
					JournalArticle.class.getName(),
					journalArticle.getResourcePrimKey())));

		serviceContext.setRequest(httpServletRequest);

		ServiceContextThreadLocal.pushServiceContext(serviceContext);

		return layout;
	}

	private void _setupForTestingContentLocalizedLayoutSEOLinks()
		throws Exception {

		_layout = _setUpLayoutJournalArticleDefaultDisplayPageTemplate(
			_expectedFriendlyURLs);

		_groupFriendlyURL = _portal.getGroupFriendlyURL(
			_group.getPublicLayoutSet(), _themeDisplay, false, false);

		_canonicalURL = StringBundler.concat(
			_getPortalURL(), _groupFriendlyURL,
			FriendlyURLResolverConstants.URL_SEPARATOR_JOURNAL_ARTICLE,
			_expectedFriendlyURLs.get(LocaleUtil.US));
	}

	private void _testWithLayoutSEOCompanyConfiguration(
			String canonicalURL, UnsafeRunnable<Exception> unsafeRunnable)
		throws Exception {

		try (ConfigurationTemporarySwapper configurationTemporarySwapper =
				new ConfigurationTemporarySwapper(
					_LAYOUT_SEO_CONFIGURATION_PID,
					HashMapDictionaryBuilder.<String, Object>put(
						"canonicalURL", canonicalURL
					).build())) {

			unsafeRunnable.run();
		}
	}

	private void _testWithSiteDefaultLanguage(
			long groupId, Locale locale,
			UnsafeRunnable<Exception> unsafeRunnable)
		throws Exception {

		Group group = GroupLocalServiceUtil.getGroup(groupId);

		UnicodeProperties unicodeProperties = group.getTypeSettingsProperties();

		String oldLanguageId = unicodeProperties.getProperty("languageId");

		try {
			unicodeProperties.setProperty(
				"languageId", LocaleUtil.toLanguageId(locale));

			GroupLocalServiceUtil.updateGroup(
				groupId, unicodeProperties.toString());

			unsafeRunnable.run();
		}
		finally {
			unicodeProperties.setProperty("languageId", oldLanguageId);

			GroupLocalServiceUtil.updateGroup(
				groupId, unicodeProperties.toString());
		}
	}

	private static final String _LAYOUT_SEO_CONFIGURATION_PID =
		"com.liferay.layout.seo.internal.configuration." +
			"LayoutSEOCompanyConfiguration";

	@Inject
	private AssetDisplayPageEntryLocalService
		_assetDisplayPageEntryLocalService;

	private String _canonicalURL;

	@Inject
	private CompanyLocalService _companyLocalService;

	private final Map<Locale, String> _expectedFriendlyURLs =
		HashMapBuilder.put(
			LocaleUtil.GERMANY,
			FriendlyURLNormalizerUtil.normalize(
				RandomTestUtil.randomString(
					LayoutFriendlyURLRandomizerBumper.INSTANCE))
		).put(
			LocaleUtil.SPAIN,
			FriendlyURLNormalizerUtil.normalize(
				RandomTestUtil.randomString(
					LayoutFriendlyURLRandomizerBumper.INSTANCE))
		).put(
			LocaleUtil.US,
			FriendlyURLNormalizerUtil.normalize(
				RandomTestUtil.randomString(
					LayoutFriendlyURLRandomizerBumper.INSTANCE))
		).build();

	@DeleteAfterTestRun
	private Group _group;

	private String _groupFriendlyURL;
	private Layout _layout;

	@Inject(
		filter = "component.name=com.liferay.journal.web.internal.layout.display.page.JournalArticleLayoutDisplayPageProvider"
	)
	private LayoutDisplayPageProvider<JournalArticle>
		_layoutDisplayPageProvider;

	@Inject
	private LayoutLocalService _layoutLocalService;

	@Inject
	private LayoutSEOEntryLocalService _layoutSEOEntryLocalService;

	@Inject
	private LayoutSEOLinkManager _layoutSEOLinkManager;

	@Inject
	private Portal _portal;

	private ThemeDisplay _themeDisplay;

}