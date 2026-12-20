/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.cdn.internal.layout.response.header.contributor;

import com.liferay.asset.list.service.AssetListEntryAudienceEntryRelLocalService;
import com.liferay.asset.list.service.AssetListEntrySegmentsEntryRelLocalService;
import com.liferay.cdn.cache.tag.provider.ClassedModelCDNCacheTagProvider;
import com.liferay.cdn.configuration.CDNConfiguration;
import com.liferay.cdn.internal.cache.tag.provider.ClassedModelCDNCacheTagProviderRegistry;
import com.liferay.cdn.provider.CDNProvider;
import com.liferay.cdn.provider.CDNProviderRegistry;
import com.liferay.dynamic.data.mapping.constants.DDMPortletKeys;
import com.liferay.item.selector.criteria.InfoListItemSelectorReturnType;
import com.liferay.layout.constants.LayoutTypeSettingsConstants;
import com.liferay.layout.provider.LayoutStructureProvider;
import com.liferay.layout.service.LayoutClassedModelUsageLocalService;
import com.liferay.layout.util.structure.CollectionStyledLayoutStructureItem;
import com.liferay.layout.util.structure.LayoutStructure;
import com.liferay.layout.util.structure.LayoutStructureItem;
import com.liferay.petra.string.StringBundler;
import com.liferay.portal.configuration.module.configuration.ConfigurationProvider;
import com.liferay.portal.kernel.cookies.constants.CookiesConstants;
import com.liferay.portal.kernel.json.JSONUtil;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.model.PortletPreferences;
import com.liferay.portal.kernel.service.PortletPreferencesLocalService;
import com.liferay.portal.kernel.servlet.HttpMethods;
import com.liferay.portal.kernel.servlet.MetaInfoCacheServletResponse;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.PortletKeys;
import com.liferay.portal.kernel.util.PrefsProps;
import com.liferay.portal.kernel.util.PropsKeys;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.portal.test.rule.FeatureFlag;
import com.liferay.portal.test.rule.LiferayUnitTestRule;
import com.liferay.segments.service.SegmentsExperienceLocalService;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletResponse;

import java.util.Collections;

import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

import org.mockito.Mockito;

import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

/**
 * @author Gianmarco Brunialti Masera
 */
@FeatureFlag("LPD-107638")
public class CDNCacheTagLayoutResponseHeaderContributorTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Before
	public void setUp() throws Exception {
		_setCDNConfiguration();
		_setUpLayout();

		ReflectionTestUtil.setFieldValue(
			_cdnCacheTagLayoutResponseHeaderContributor, "_cdnProviderRegistry",
			_cdnProviderRegistry);
		ReflectionTestUtil.setFieldValue(
			_cdnCacheTagLayoutResponseHeaderContributor,
			"_classedModelCDNCacheTagProviderRegistry",
			_mockClassedModelCDNCacheTagProviderRegistry());
		ReflectionTestUtil.setFieldValue(
			_cdnCacheTagLayoutResponseHeaderContributor,
			"_configurationProvider", _configurationProvider);
		ReflectionTestUtil.setFieldValue(
			_cdnCacheTagLayoutResponseHeaderContributor,
			"_layoutClassedModelUsageLocalService",
			_layoutClassedModelUsageLocalService);
		ReflectionTestUtil.setFieldValue(
			_cdnCacheTagLayoutResponseHeaderContributor,
			"_assetListEntryAudienceEntryRelLocalService",
			_assetListEntryAudienceEntryRelLocalService);
		ReflectionTestUtil.setFieldValue(
			_cdnCacheTagLayoutResponseHeaderContributor,
			"_assetListEntrySegmentsEntryRelLocalService",
			_assetListEntrySegmentsEntryRelLocalService);
		ReflectionTestUtil.setFieldValue(
			_cdnCacheTagLayoutResponseHeaderContributor,
			"_layoutStructureProvider", _layoutStructureProvider);
		ReflectionTestUtil.setFieldValue(
			_cdnCacheTagLayoutResponseHeaderContributor,
			"_portletPreferencesLocalService", _portletPreferencesLocalService);
		ReflectionTestUtil.setFieldValue(
			_cdnCacheTagLayoutResponseHeaderContributor, "_prefsProps",
			_prefsProps);
		ReflectionTestUtil.setFieldValue(
			_cdnCacheTagLayoutResponseHeaderContributor,
			"_segmentsExperienceLocalService", _segmentsExperienceLocalService);

		_mockHttpServletRequest.setAttribute(
			WebKeys.THEME_DISPLAY, _themeDisplay);

		_themeDisplay.setLanguageId("en_US");
		_themeDisplay.setSiteDefaultLocale(LocaleUtil.US);

		Mockito.when(
			_layoutClassedModelUsageLocalService.
				getLayoutClassedModelUsagesByPlid(_PLID)
		).thenReturn(
			Collections.emptyList()
		);

		_setLocalePrependFriendlyURLStyle(3);

		Mockito.when(
			_layoutStructureProvider.getLayoutStructure(
				Mockito.eq(_PLID), Mockito.anyLong())
		).thenReturn(
			new LayoutStructure()
		);

		Mockito.when(
			_segmentsExperienceLocalService.getSegmentsExperiencesCount(
				_GROUP_ID, _PLID)
		).thenReturn(
			1
		);
	}

	@Test
	@TestInfo({"LPD-115489", "LPD-120956"})
	public void testContribute() throws Exception {
		String cacheTags = StringBundler.concat(
			_NAMESPACE, "company", _COMPANY_ID, " ", _NAMESPACE, "group",
			_GROUP_ID, " ", _NAMESPACE, "layout", _PLID);

		Assert.assertEquals(cacheTags, _contribute(HttpMethods.GET, false));

		long masterLayoutPlid = RandomTestUtil.randomLong();

		Mockito.when(
			_layout.getMasterLayoutPlid()
		).thenReturn(
			masterLayoutPlid
		);

		Mockito.when(
			_layoutClassedModelUsageLocalService.
				getLayoutClassedModelUsagesByPlid(masterLayoutPlid)
		).thenReturn(
			Collections.emptyList()
		);

		Assert.assertEquals(
			StringBundler.concat(
				cacheTags, " ", _NAMESPACE, "layout", masterLayoutPlid),
			_contribute(HttpMethods.GET, false));

		Mockito.verify(
			_layoutClassedModelUsageLocalService, Mockito.atLeastOnce()
		).getLayoutClassedModelUsagesByPlid(
			_PLID
		);

		Mockito.verify(
			_layoutClassedModelUsageLocalService
		).getLayoutClassedModelUsagesByPlid(
			masterLayoutPlid
		);

		Assert.assertNull(_contribute(HttpMethods.GET, true));
		Assert.assertNull(_contribute(HttpMethods.POST, false));

		Mockito.when(
			_cdnConfiguration.emitCacheTags()
		).thenReturn(
			false
		);

		Assert.assertNull(_contribute(HttpMethods.GET, false));

		Mockito.when(
			_cdnProviderRegistry.fetchCDNProvider(_COMPANY_ID)
		).thenReturn(
			null
		);

		Assert.assertNull(_contribute(HttpMethods.GET, false));
	}

	@Test
	@TestInfo("LPD-118071")
	public void testContributeCDNCacheControlHeader() throws Exception {
		int cacheControlMaxAge = RandomTestUtil.randomInt();

		Mockito.when(
			_cdnConfiguration.cacheControlMaxAge()
		).thenReturn(
			cacheControlMaxAge
		);

		String cdnCacheControlHeaderValue = "max-age=" + cacheControlMaxAge;

		Assert.assertEquals(
			cdnCacheControlHeaderValue,
			_getCDNCacheControlHeaderValue(new MockHttpServletResponse()));

		_setLocalePrependFriendlyURLStyle(0);

		Assert.assertNull(
			_getCDNCacheControlHeaderValue(new MockHttpServletResponse()));

		_themeDisplay.setI18nLanguageId("es_ES");
		_themeDisplay.setLanguageId("es_ES");

		Assert.assertEquals(
			cdnCacheControlHeaderValue,
			_getCDNCacheControlHeaderValue(new MockHttpServletResponse()));

		_setLocalePrependFriendlyURLStyle(3);

		_themeDisplay.setI18nLanguageId("en_US");

		Assert.assertNull(
			_getCDNCacheControlHeaderValue(new MockHttpServletResponse()));

		_themeDisplay.setI18nLanguageId(null);

		Assert.assertNull(
			_getCDNCacheControlHeaderValue(new MockHttpServletResponse()));

		_themeDisplay.setLanguageId("en_US");
		_themeDisplay.setSignedIn(true);

		Assert.assertNull(
			_getCDNCacheControlHeaderValue(new MockHttpServletResponse()));

		_themeDisplay.setSignedIn(false);

		MockHttpServletResponse mockHttpServletResponse =
			new MockHttpServletResponse();

		mockHttpServletResponse.setStatus(HttpServletResponse.SC_NOT_FOUND);

		Assert.assertNull(
			_getCDNCacheControlHeaderValue(mockHttpServletResponse));

		mockHttpServletResponse = new MockHttpServletResponse();

		mockHttpServletResponse.setStatus(
			HttpServletResponse.SC_MOVED_TEMPORARILY);

		Assert.assertNull(
			_getCDNCacheControlHeaderValue(mockHttpServletResponse));

		mockHttpServletResponse = new MockHttpServletResponse();

		mockHttpServletResponse.addCookie(
			new Cookie(
				RandomTestUtil.randomString(), RandomTestUtil.randomString()));

		Assert.assertNull(
			_getCDNCacheControlHeaderValue(mockHttpServletResponse));
		Assert.assertNull(
			_getCDNCacheControlHeaderValue(
				new MetaInfoCacheServletResponse(mockHttpServletResponse)));

		mockHttpServletResponse = new MockHttpServletResponse();

		mockHttpServletResponse.addCookie(
			new Cookie(
				CookiesConstants.NAME_JSESSIONID,
				RandomTestUtil.randomString()));

		MetaInfoCacheServletResponse metaInfoCacheServletResponse =
			new MetaInfoCacheServletResponse(mockHttpServletResponse);

		metaInfoCacheServletResponse.addCookie(
			new Cookie(
				CookiesConstants.NAME_COOKIE_SUPPORT,
				RandomTestUtil.randomString()));
		metaInfoCacheServletResponse.addCookie(
			new Cookie(
				CookiesConstants.NAME_GUEST_LANGUAGE_ID,
				RandomTestUtil.randomString()));

		Assert.assertEquals(
			cdnCacheControlHeaderValue,
			_getCDNCacheControlHeaderValue(metaInfoCacheServletResponse));

		mockHttpServletResponse = new MockHttpServletResponse();

		mockHttpServletResponse.addCookie(
			new Cookie(
				CookiesConstants.NAME_JSESSIONID,
				RandomTestUtil.randomString()));
		mockHttpServletResponse.addCookie(
			new Cookie(
				RandomTestUtil.randomString(), RandomTestUtil.randomString()));

		Assert.assertNull(
			_getCDNCacheControlHeaderValue(
				new MetaInfoCacheServletResponse(mockHttpServletResponse)));

		_themeDisplay.setAddSessionIdToURL(true);

		Assert.assertNull(
			_getCDNCacheControlHeaderValue(new MockHttpServletResponse()));

		_themeDisplay.setAddSessionIdToURL(false);

		Mockito.when(
			_cdnConfiguration.emitCacheTags()
		).thenReturn(
			false
		);

		mockHttpServletResponse = new MockHttpServletResponse();

		Assert.assertNull(
			_getCDNCacheControlHeaderValue(mockHttpServletResponse));

		Mockito.when(
			_cdnConfiguration.emitCacheTags()
		).thenReturn(
			true
		);

		Mockito.when(
			_cdnConfiguration.cacheControlMaxAge()
		).thenReturn(
			0
		);

		Assert.assertNull(
			_getCDNCacheControlHeaderValue(new MockHttpServletResponse()));

		Mockito.when(
			_cdnConfiguration.cacheControlMaxAge()
		).thenReturn(
			cacheControlMaxAge
		);

		Mockito.when(
			_cdnProviderRegistry.fetchCDNProvider(_COMPANY_ID)
		).thenReturn(
			null
		);

		Assert.assertNull(
			_getCDNCacheControlHeaderValue(new MockHttpServletResponse()));
	}

	@Test
	@TestInfo("LPD-118085")
	public void testContributeCDNCacheControlHeaderWithForms()
		throws Exception {

		Mockito.when(
			_cdnConfiguration.cacheControlMaxAge()
		).thenReturn(
			RandomTestUtil.randomInt()
		);

		Assert.assertNotNull(
			_getCDNCacheControlHeaderValue(new MockHttpServletResponse()));

		PortletPreferences portletPreferences = Mockito.mock(
			PortletPreferences.class);

		Mockito.when(
			portletPreferences.getPortletId()
		).thenReturn(
			DDMPortletKeys.DYNAMIC_DATA_MAPPING_FORM
		);

		Mockito.when(
			_portletPreferencesLocalService.getPortletPreferences(
				PortletKeys.PREFS_OWNER_ID_DEFAULT,
				PortletKeys.PREFS_OWNER_TYPE_LAYOUT, _PLID)
		).thenReturn(
			Collections.singletonList(portletPreferences)
		);

		Assert.assertNull(
			_getCDNCacheControlHeaderValue(new MockHttpServletResponse()));

		Mockito.when(
			_portletPreferencesLocalService.getPortletPreferences(
				PortletKeys.PREFS_OWNER_ID_DEFAULT,
				PortletKeys.PREFS_OWNER_TYPE_LAYOUT, _PLID)
		).thenReturn(
			Collections.emptyList()
		);

		LayoutStructure layoutStructure = new LayoutStructure();

		LayoutStructureItem rootLayoutStructureItem =
			layoutStructure.addRootLayoutStructureItem();

		_setLayoutStructure(layoutStructure);

		Assert.assertNotNull(
			_getCDNCacheControlHeaderValue(new MockHttpServletResponse()));

		layoutStructure.addFormStyledLayoutStructureItem(
			rootLayoutStructureItem.getItemId(), 0);

		Assert.assertNull(
			_getCDNCacheControlHeaderValue(new MockHttpServletResponse()));

		_setLayoutStructure(null);

		Assert.assertNull(
			_getCDNCacheControlHeaderValue(new MockHttpServletResponse()));
	}

	@Test
	@TestInfo("LPD-118071")
	public void testContributeCDNCacheControlHeaderWithStaleDirectives()
		throws Exception {

		int cacheControlMaxAge = RandomTestUtil.randomInt();

		Mockito.when(
			_cdnConfiguration.cacheControlMaxAge()
		).thenReturn(
			cacheControlMaxAge
		);

		int cacheControlStaleIfError = RandomTestUtil.randomInt();

		Mockito.when(
			_cdnConfiguration.cacheControlStaleIfError()
		).thenReturn(
			cacheControlStaleIfError
		);

		int cacheControlStaleWhileRevalidate = RandomTestUtil.randomInt();

		Mockito.when(
			_cdnConfiguration.cacheControlStaleWhileRevalidate()
		).thenReturn(
			cacheControlStaleWhileRevalidate
		);

		Assert.assertEquals(
			StringBundler.concat(
				"max-age=", cacheControlMaxAge, ", stale-while-revalidate=",
				cacheControlStaleWhileRevalidate, ", stale-if-error=",
				cacheControlStaleIfError),
			_getCDNCacheControlHeaderValue(new MockHttpServletResponse()));

		Mockito.when(
			_cdnConfiguration.cacheControlStaleWhileRevalidate()
		).thenReturn(
			0
		);

		Assert.assertEquals(
			StringBundler.concat(
				"max-age=", cacheControlMaxAge, ", stale-if-error=",
				cacheControlStaleIfError),
			_getCDNCacheControlHeaderValue(new MockHttpServletResponse()));

		Mockito.when(
			_cdnConfiguration.cacheControlStaleIfError()
		).thenReturn(
			0
		);

		Mockito.when(
			_cdnConfiguration.cacheControlStaleWhileRevalidate()
		).thenReturn(
			cacheControlStaleWhileRevalidate
		);

		Assert.assertEquals(
			StringBundler.concat(
				"max-age=", cacheControlMaxAge, ", stale-while-revalidate=",
				cacheControlStaleWhileRevalidate),
			_getCDNCacheControlHeaderValue(new MockHttpServletResponse()));

		Mockito.when(
			_cdnConfiguration.cacheControlMaxAge()
		).thenReturn(
			0
		);

		Assert.assertNull(
			_getCDNCacheControlHeaderValue(new MockHttpServletResponse()));
	}

	@Test
	@TestInfo("LPD-118085")
	public void testContributeCDNCacheControlHeaderWithTargeting()
		throws Exception {

		long assetListEntryId = RandomTestUtil.randomLong();

		CollectionStyledLayoutStructureItem
			collectionStyledLayoutStructureItem = Mockito.mock(
				CollectionStyledLayoutStructureItem.class);

		Mockito.when(
			collectionStyledLayoutStructureItem.getCollectionJSONObject()
		).thenReturn(
			JSONUtil.put(
				"classPK", assetListEntryId
			).put(
				"type", InfoListItemSelectorReturnType.class.getName()
			)
		);

		LayoutStructure layoutStructure = Mockito.mock(LayoutStructure.class);

		Mockito.when(
			layoutStructure.getLayoutStructureItems()
		).thenReturn(
			Collections.singletonList(collectionStyledLayoutStructureItem)
		);

		_setLayoutStructure(layoutStructure);

		_setAssetListEntryAudienceEntryRelsCount(assetListEntryId, 0);
		_setAssetListEntrySegmentsEntryRelsCount(assetListEntryId, 1);

		Assert.assertNotNull(
			_getCDNCacheControlHeaderValue(new MockHttpServletResponse()));

		_setAssetListEntrySegmentsEntryRelsCount(assetListEntryId, 2);

		Assert.assertNull(
			_getCDNCacheControlHeaderValue(new MockHttpServletResponse()));

		_setAssetListEntrySegmentsEntryRelsCount(assetListEntryId, 1);

		Assert.assertNotNull(
			_getCDNCacheControlHeaderValue(new MockHttpServletResponse()));

		_setAssetListEntryAudienceEntryRelsCount(assetListEntryId, 1);

		Assert.assertNull(
			_getCDNCacheControlHeaderValue(new MockHttpServletResponse()));
	}

	@Test
	@TestInfo("LPD-115489")
	public void testContributeWithUncacheableLayout() throws Exception {
		Mockito.when(
			_layout.isPrivateLayout()
		).thenReturn(
			true
		);

		Assert.assertNull(_contribute(HttpMethods.GET, false));

		Mockito.when(
			_layout.isPrivateLayout()
		).thenReturn(
			false
		);

		Mockito.when(
			_layout.isDraftLayout()
		).thenReturn(
			true
		);

		Assert.assertNull(_contribute(HttpMethods.GET, false));

		Mockito.when(
			_layout.isDraftLayout()
		).thenReturn(
			false
		);

		Mockito.when(
			_layout.isTypeContent()
		).thenReturn(
			false
		);

		Assert.assertNull(_contribute(HttpMethods.GET, false));

		Mockito.when(
			_layout.isTypeContent()
		).thenReturn(
			true
		);

		Layout unpublishedDraftLayout = Mockito.mock(Layout.class);

		Mockito.when(
			_layout.fetchDraftLayout()
		).thenReturn(
			unpublishedDraftLayout
		);

		Assert.assertNull(_contribute(HttpMethods.GET, false));

		Layout publishedDraftLayout = Mockito.mock(Layout.class);

		Mockito.when(
			publishedDraftLayout.getTypeSettingsProperty(
				LayoutTypeSettingsConstants.KEY_PUBLISHED)
		).thenReturn(
			"true"
		);

		Mockito.when(
			_layout.fetchDraftLayout()
		).thenReturn(
			publishedDraftLayout
		);

		Mockito.when(
			_segmentsExperienceLocalService.getSegmentsExperiencesCount(
				_GROUP_ID, _PLID)
		).thenReturn(
			2
		);

		Assert.assertNull(_contribute(HttpMethods.GET, false));
	}

	private String _contribute(String method, boolean signedIn)
		throws Exception {

		MockHttpServletRequest mockHttpServletRequest =
			new MockHttpServletRequest(method, RandomTestUtil.randomString());

		ThemeDisplay themeDisplay = new ThemeDisplay();

		themeDisplay.setSignedIn(signedIn);

		mockHttpServletRequest.setAttribute(
			WebKeys.THEME_DISPLAY, themeDisplay);

		MockHttpServletResponse mockHttpServletResponse =
			new MockHttpServletResponse();

		_cdnCacheTagLayoutResponseHeaderContributor.contribute(
			mockHttpServletRequest, mockHttpServletResponse, _layout);

		return mockHttpServletResponse.getHeader(_CACHE_TAG_HEADER_NAME);
	}

	private String _getCDNCacheControlHeaderValue(
			HttpServletResponse httpServletResponse)
		throws Exception {

		_cdnCacheTagLayoutResponseHeaderContributor.contribute(
			_mockHttpServletRequest, httpServletResponse, _layout);

		return httpServletResponse.getHeader(_CDN_CACHE_CONTROL_HEADER_NAME);
	}

	private ClassedModelCDNCacheTagProviderRegistry
		_mockClassedModelCDNCacheTagProviderRegistry() {

		ClassedModelCDNCacheTagProviderRegistry
			classedModelCDNCacheTagProviderRegistry = Mockito.mock(
				ClassedModelCDNCacheTagProviderRegistry.class);

		Mockito.when(
			classedModelCDNCacheTagProviderRegistry.
				getClassedModelCDNCacheTagProvider(Layout.class.getName())
		).thenAnswer(
			invocation -> (ClassedModelCDNCacheTagProvider)() -> "layout"
		);

		return classedModelCDNCacheTagProviderRegistry;
	}

	private void _setAssetListEntryAudienceEntryRelsCount(
		long assetListEntryId, int assetListEntryAudienceEntryRelsCount) {

		Mockito.when(
			_assetListEntryAudienceEntryRelLocalService.
				getAssetListEntryAudienceEntryRelsCount(assetListEntryId)
		).thenReturn(
			assetListEntryAudienceEntryRelsCount
		);
	}

	private void _setAssetListEntrySegmentsEntryRelsCount(
		long assetListEntryId, int assetListEntrySegmentsEntryRelsCount) {

		Mockito.when(
			_assetListEntrySegmentsEntryRelLocalService.
				getAssetListEntrySegmentsEntryRelsCount(assetListEntryId)
		).thenReturn(
			assetListEntrySegmentsEntryRelsCount
		);
	}

	private void _setCDNConfiguration() throws Exception {
		Mockito.when(
			_cdnConfiguration.emitCacheTags()
		).thenReturn(
			true
		);

		Mockito.when(
			_cdnConfiguration.namespace()
		).thenReturn(
			_NAMESPACE
		);

		Mockito.when(
			_cdnProvider.getCacheTagHeaderName()
		).thenReturn(
			_CACHE_TAG_HEADER_NAME
		);

		Mockito.when(
			_cdnProvider.getCacheTagHeaderSeparator()
		).thenReturn(
			" "
		);

		Mockito.when(
			_cdnProvider.getCDNCacheControlHeaderName()
		).thenReturn(
			_CDN_CACHE_CONTROL_HEADER_NAME
		);

		Mockito.when(
			_cdnProviderRegistry.fetchCDNProvider(_COMPANY_ID)
		).thenReturn(
			_cdnProvider
		);

		Mockito.when(
			_configurationProvider.getCompanyConfiguration(
				CDNConfiguration.class, _COMPANY_ID)
		).thenReturn(
			_cdnConfiguration
		);
	}

	private void _setLayoutStructure(LayoutStructure layoutStructure) {
		Mockito.when(
			_layoutStructureProvider.getLayoutStructure(
				Mockito.eq(_PLID), Mockito.anyLong())
		).thenReturn(
			layoutStructure
		);
	}

	private void _setLocalePrependFriendlyURLStyle(
		int localePrependFriendlyURLStyle) {

		Mockito.when(
			_prefsProps.getInteger(
				Mockito.anyLong(),
				Mockito.eq(PropsKeys.LOCALE_PREPEND_FRIENDLY_URL_STYLE))
		).thenReturn(
			localePrependFriendlyURLStyle
		);
	}

	private void _setUpLayout() {
		Mockito.when(
			_layout.getCompanyId()
		).thenReturn(
			_COMPANY_ID
		);

		Mockito.when(
			_layout.getGroupId()
		).thenReturn(
			_GROUP_ID
		);

		Mockito.when(
			_layout.getPlid()
		).thenReturn(
			_PLID
		);

		Mockito.when(
			_layout.isTypeContent()
		).thenReturn(
			true
		);

		Layout draftLayout = Mockito.mock(Layout.class);

		Mockito.when(
			draftLayout.getTypeSettingsProperty(
				LayoutTypeSettingsConstants.KEY_PUBLISHED)
		).thenReturn(
			"true"
		);

		Mockito.when(
			_layout.fetchDraftLayout()
		).thenReturn(
			draftLayout
		);
	}

	private static final String _CACHE_TAG_HEADER_NAME =
		RandomTestUtil.randomString();

	private static final String _CDN_CACHE_CONTROL_HEADER_NAME =
		RandomTestUtil.randomString();

	private static final long _COMPANY_ID = RandomTestUtil.randomLong();

	private static final long _GROUP_ID = RandomTestUtil.randomLong();

	private static final String _NAMESPACE = RandomTestUtil.randomString();

	private static final long _PLID = RandomTestUtil.randomLong();

	private final AssetListEntryAudienceEntryRelLocalService
		_assetListEntryAudienceEntryRelLocalService = Mockito.mock(
			AssetListEntryAudienceEntryRelLocalService.class);
	private final AssetListEntrySegmentsEntryRelLocalService
		_assetListEntrySegmentsEntryRelLocalService = Mockito.mock(
			AssetListEntrySegmentsEntryRelLocalService.class);
	private final CDNCacheTagLayoutResponseHeaderContributor
		_cdnCacheTagLayoutResponseHeaderContributor =
			new CDNCacheTagLayoutResponseHeaderContributor();
	private final CDNConfiguration _cdnConfiguration = Mockito.mock(
		CDNConfiguration.class);
	private final CDNProvider _cdnProvider = Mockito.mock(CDNProvider.class);
	private final CDNProviderRegistry _cdnProviderRegistry = Mockito.mock(
		CDNProviderRegistry.class);
	private final ConfigurationProvider _configurationProvider = Mockito.mock(
		ConfigurationProvider.class);
	private final Layout _layout = Mockito.mock(Layout.class);
	private final LayoutClassedModelUsageLocalService
		_layoutClassedModelUsageLocalService = Mockito.mock(
			LayoutClassedModelUsageLocalService.class);
	private final LayoutStructureProvider _layoutStructureProvider =
		Mockito.mock(LayoutStructureProvider.class);
	private final MockHttpServletRequest _mockHttpServletRequest =
		new MockHttpServletRequest(
			HttpMethods.GET, RandomTestUtil.randomString());
	private final PortletPreferencesLocalService
		_portletPreferencesLocalService = Mockito.mock(
			PortletPreferencesLocalService.class);
	private final PrefsProps _prefsProps = Mockito.mock(PrefsProps.class);
	private final SegmentsExperienceLocalService
		_segmentsExperienceLocalService = Mockito.mock(
			SegmentsExperienceLocalService.class);
	private final ThemeDisplay _themeDisplay = new ThemeDisplay();

}