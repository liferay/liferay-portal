/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.cdn.internal.layout.response.header.contributor;

import com.liferay.cdn.cache.tag.CDNCacheTagBuilder;
import com.liferay.cdn.cache.tag.contributor.LayoutCDNCacheTagsContributor;
import com.liferay.cdn.cache.tag.provider.ClassedModelCDNCacheTagProvider;
import com.liferay.cdn.configuration.CDNConfiguration;
import com.liferay.cdn.internal.cache.tag.provider.ClassedModelCDNCacheTagProviderRegistry;
import com.liferay.cdn.provider.CDNProvider;
import com.liferay.cdn.provider.CDNProviderRegistry;
import com.liferay.layout.constants.LayoutTypeSettingsConstants;
import com.liferay.osgi.service.tracker.collections.list.ServiceTrackerList;
import com.liferay.petra.string.StringBundler;
import com.liferay.portal.configuration.module.configuration.ConfigurationProvider;
import com.liferay.portal.kernel.cookies.constants.CookiesConstants;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.servlet.HttpMethods;
import com.liferay.portal.kernel.servlet.MetaInfoCacheServletResponse;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.PrefsProps;
import com.liferay.portal.kernel.util.PropsKeys;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.portal.test.rule.FeatureFlag;
import com.liferay.portal.test.rule.LiferayUnitTestRule;
import com.liferay.segments.service.SegmentsExperienceLocalService;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletResponse;

import java.util.Collections;
import java.util.List;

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
			_cdnCacheTagLayoutResponseHeaderContributor, "_prefsProps",
			_prefsProps);
		ReflectionTestUtil.setFieldValue(
			_cdnCacheTagLayoutResponseHeaderContributor,
			"_segmentsExperienceLocalService", _segmentsExperienceLocalService);
		ReflectionTestUtil.setFieldValue(
			_cdnCacheTagLayoutResponseHeaderContributor, "_serviceTrackerList",
			_serviceTrackerList);

		_mockHttpServletRequest.setAttribute(
			WebKeys.THEME_DISPLAY, _themeDisplay);

		_themeDisplay.setLanguageId(LocaleUtil.toLanguageId(LocaleUtil.US));
		_themeDisplay.setSiteDefaultLocale(LocaleUtil.US);

		Mockito.when(
			_layoutCDNCacheTagsContributor.isShareable(
				Mockito.anyLong(), Mockito.any(long[].class))
		).thenReturn(
			true
		);

		_setLocalePrependFriendlyURLStyle(3);

		Mockito.when(
			_segmentsExperienceLocalService.getSegmentsExperiencesCount(
				_GROUP_ID, _PLID)
		).thenReturn(
			1
		);

		Mockito.when(
			_serviceTrackerList.iterator()
		).thenAnswer(
			invocation -> {
				List<LayoutCDNCacheTagsContributor>
					layoutCDNCacheTagsContributors = Collections.singletonList(
						_layoutCDNCacheTagsContributor);

				return layoutCDNCacheTagsContributors.iterator();
			}
		);
	}

	@Test
	@TestInfo({"LPD-115489", "LPD-118085", "LPD-120956"})
	public void testContribute() throws Exception {
		String cacheTags = StringBundler.concat(
			_NAMESPACE, "company", _COMPANY_ID, " ", _NAMESPACE, "group",
			_GROUP_ID, " ", _NAMESPACE, "layout", _PLID);

		_testContribute(cacheTags);

		long masterLayoutPlid = RandomTestUtil.randomLong();

		Mockito.when(
			_layout.getMasterLayoutPlid()
		).thenReturn(
			masterLayoutPlid
		);

		_testContribute(
			StringBundler.concat(
				cacheTags, " ", _NAMESPACE, "layout", masterLayoutPlid));

		Mockito.verify(
			_layoutCDNCacheTagsContributor
		).contribute(
			Mockito.any(CDNCacheTagBuilder.class), Mockito.eq(_COMPANY_ID),
			Mockito.eq(new long[] {_PLID, masterLayoutPlid})
		);

		String cacheTag = RandomTestUtil.randomString();

		Mockito.doAnswer(
			invocation -> {
				CDNCacheTagBuilder cdnCacheTagBuilder = invocation.getArgument(
					0);

				cdnCacheTagBuilder.add(cacheTag);

				return null;
			}
		).when(
			_layoutCDNCacheTagsContributor
		).contribute(
			Mockito.any(CDNCacheTagBuilder.class), Mockito.anyLong(),
			Mockito.any(long[].class)
		);

		_testContribute(
			StringBundler.concat(
				cacheTags, " ", _NAMESPACE, "layout", masterLayoutPlid, " ",
				_NAMESPACE, cacheTag));

		_testContribute(null, HttpMethods.GET, true);
		_testContribute(null, HttpMethods.POST, false);

		Mockito.when(
			_cdnConfiguration.emitCacheTags()
		).thenReturn(
			false
		);

		_testContribute(null);

		Mockito.when(
			_cdnProviderRegistry.fetchCDNProvider(_COMPANY_ID)
		).thenReturn(
			null
		);

		_testContribute(null);
	}

	@Test
	@TestInfo("LPD-118071")
	public void testContributeCDNCacheControlHeader() throws Exception {
		_testContributeCDNCacheControlHeader(_CDN_CACHE_CONTROL_HEADER_VALUE);

		_setLocalePrependFriendlyURLStyle(0);

		_testContributeCDNCacheControlHeader(null);

		_setLocalePrependFriendlyURLStyle(3);

		_themeDisplay.setI18nLanguageId(
			LocaleUtil.toLanguageId(LocaleUtil.SPAIN));

		_testContributeCDNCacheControlHeader(null);

		_themeDisplay.setI18nLanguageId(null);
		_themeDisplay.setLanguageId(LocaleUtil.toLanguageId(LocaleUtil.SPAIN));

		_testContributeCDNCacheControlHeader(null);

		_themeDisplay.setLanguageId(LocaleUtil.toLanguageId(LocaleUtil.US));
		_themeDisplay.setSignedIn(true);

		_testContributeCDNCacheControlHeader(null);

		_themeDisplay.setSignedIn(false);

		_testContributeCDNCacheControlHeader(
			null, HttpServletResponse.SC_NOT_FOUND);

		_testContributeCDNCacheControlHeader(
			null, HttpServletResponse.SC_MOVED_TEMPORARILY);

		MockHttpServletResponse mockHttpServletResponse =
			new MockHttpServletResponse();

		mockHttpServletResponse.addCookie(
			new Cookie(
				RandomTestUtil.randomString(), RandomTestUtil.randomString()));

		_testContributeCDNCacheControlHeader(null, mockHttpServletResponse);
		_testContributeCDNCacheControlHeader(
			null, new MetaInfoCacheServletResponse(mockHttpServletResponse));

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

		_testContributeCDNCacheControlHeader(
			_CDN_CACHE_CONTROL_HEADER_VALUE, metaInfoCacheServletResponse);

		mockHttpServletResponse = new MockHttpServletResponse();

		mockHttpServletResponse.addCookie(
			new Cookie(
				CookiesConstants.NAME_JSESSIONID,
				RandomTestUtil.randomString()));
		mockHttpServletResponse.addCookie(
			new Cookie(
				RandomTestUtil.randomString(), RandomTestUtil.randomString()));

		_testContributeCDNCacheControlHeader(
			null, new MetaInfoCacheServletResponse(mockHttpServletResponse));

		_themeDisplay.setAddSessionIdToURL(true);

		_testContributeCDNCacheControlHeader(null);

		_themeDisplay.setAddSessionIdToURL(false);

		Mockito.when(
			_cdnConfiguration.emitCacheTags()
		).thenReturn(
			false
		);

		_testContributeCDNCacheControlHeader(null);

		Mockito.when(
			_cdnConfiguration.cacheControlMaxAge()
		).thenReturn(
			0
		);

		Mockito.when(
			_cdnConfiguration.emitCacheTags()
		).thenReturn(
			true
		);

		_testContributeCDNCacheControlHeader(null);

		Mockito.when(
			_cdnConfiguration.cacheControlMaxAge()
		).thenReturn(
			_CACHE_CONTROL_MAX_AGE
		);

		Mockito.when(
			_cdnProviderRegistry.fetchCDNProvider(_COMPANY_ID)
		).thenReturn(
			null
		);

		_testContributeCDNCacheControlHeader(null);
	}

	@Test
	@TestInfo("LPD-118071")
	public void testContributeCDNCacheControlHeaderWithStaleDirectives()
		throws Exception {

		_testContributeCDNCacheControlHeader(_CDN_CACHE_CONTROL_HEADER_VALUE);

		Mockito.when(
			_cdnConfiguration.cacheControlStaleWhileRevalidate()
		).thenReturn(
			0
		);

		_testContributeCDNCacheControlHeader(
			StringBundler.concat(
				"max-age=", _CACHE_CONTROL_MAX_AGE, ", stale-if-error=",
				_CACHE_CONTROL_STALE_IF_ERROR));

		Mockito.when(
			_cdnConfiguration.cacheControlStaleIfError()
		).thenReturn(
			0
		);

		Mockito.when(
			_cdnConfiguration.cacheControlStaleWhileRevalidate()
		).thenReturn(
			_CACHE_CONTROL_STALE_WHILE_REVALIDATE
		);

		_testContributeCDNCacheControlHeader(
			StringBundler.concat(
				"max-age=", _CACHE_CONTROL_MAX_AGE, ", stale-while-revalidate=",
				_CACHE_CONTROL_STALE_WHILE_REVALIDATE));

		Mockito.when(
			_cdnConfiguration.cacheControlMaxAge()
		).thenReturn(
			0
		);

		_testContributeCDNCacheControlHeader(null);
	}

	@Test
	@TestInfo("LPD-118085")
	public void testContributeCDNCacheControlHeaderWithUnshareableLayout()
		throws Exception {

		_testContributeCDNCacheControlHeader(_CDN_CACHE_CONTROL_HEADER_VALUE);

		Mockito.when(
			_layoutCDNCacheTagsContributor.isShareable(
				Mockito.eq(_COMPANY_ID), Mockito.eq(new long[] {_PLID}))
		).thenReturn(
			false
		);

		_testContributeCDNCacheControlHeader(null);
	}

	@Test
	@TestInfo("LPD-115489")
	public void testContributeWithUncacheableLayout() throws Exception {
		Mockito.when(
			_layout.isPrivateLayout()
		).thenReturn(
			true
		);

		_testContribute(null);

		Mockito.when(
			_layout.isDraftLayout()
		).thenReturn(
			true
		);

		Mockito.when(
			_layout.isPrivateLayout()
		).thenReturn(
			false
		);

		_testContribute(null);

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

		_testContribute(null);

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

		_testContribute(null);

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

		_testContribute(null);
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

	private void _setCDNConfiguration() throws Exception {
		Mockito.when(
			_cdnConfiguration.cacheControlMaxAge()
		).thenReturn(
			_CACHE_CONTROL_MAX_AGE
		);

		Mockito.when(
			_cdnConfiguration.cacheControlStaleIfError()
		).thenReturn(
			_CACHE_CONTROL_STALE_IF_ERROR
		);

		Mockito.when(
			_cdnConfiguration.cacheControlStaleWhileRevalidate()
		).thenReturn(
			_CACHE_CONTROL_STALE_WHILE_REVALIDATE
		);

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
			_cdnProvider.getCDNCacheControlHeaderName()
		).thenReturn(
			_CDN_CACHE_CONTROL_HEADER_NAME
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

	private void _testContribute(String expected) throws Exception {
		_testContribute(expected, HttpMethods.GET, false);
	}

	private void _testContribute(
			String expected, String method, boolean signedIn)
		throws Exception {

		MockHttpServletRequest mockHttpServletRequest =
			new MockHttpServletRequest(method, RandomTestUtil.randomString());

		ThemeDisplay themeDisplay = new ThemeDisplay();

		themeDisplay.setLanguageId(LocaleUtil.toLanguageId(LocaleUtil.US));
		themeDisplay.setSignedIn(signedIn);
		themeDisplay.setSiteDefaultLocale(LocaleUtil.US);

		mockHttpServletRequest.setAttribute(
			WebKeys.THEME_DISPLAY, themeDisplay);

		MockHttpServletResponse mockHttpServletResponse =
			new MockHttpServletResponse();

		_cdnCacheTagLayoutResponseHeaderContributor.contribute(
			mockHttpServletRequest, mockHttpServletResponse, _layout);

		Assert.assertEquals(
			expected,
			mockHttpServletResponse.getHeader(_CACHE_TAG_HEADER_NAME));
	}

	private void _testContributeCDNCacheControlHeader(
			String expectedCDNCacheControlHeaderValue)
		throws Exception {

		_testContributeCDNCacheControlHeader(
			expectedCDNCacheControlHeaderValue, new MockHttpServletResponse());
	}

	private void _testContributeCDNCacheControlHeader(
			String expectedCDNCacheControlHeaderValue,
			HttpServletResponse httpServletResponse)
		throws Exception {

		_cdnCacheTagLayoutResponseHeaderContributor.contribute(
			_mockHttpServletRequest, httpServletResponse, _layout);

		Assert.assertEquals(
			expectedCDNCacheControlHeaderValue,
			httpServletResponse.getHeader(_CDN_CACHE_CONTROL_HEADER_NAME));
	}

	private void _testContributeCDNCacheControlHeader(
			String expectedCDNCacheControlHeaderValue, int status)
		throws Exception {

		MockHttpServletResponse mockHttpServletResponse =
			new MockHttpServletResponse();

		mockHttpServletResponse.setStatus(status);

		_testContributeCDNCacheControlHeader(
			expectedCDNCacheControlHeaderValue, mockHttpServletResponse);
	}

	private static final int _CACHE_CONTROL_MAX_AGE =
		RandomTestUtil.randomInt();

	private static final int _CACHE_CONTROL_STALE_IF_ERROR =
		RandomTestUtil.randomInt();

	private static final int _CACHE_CONTROL_STALE_WHILE_REVALIDATE =
		RandomTestUtil.randomInt();

	private static final String _CACHE_TAG_HEADER_NAME =
		RandomTestUtil.randomString();

	private static final String _CDN_CACHE_CONTROL_HEADER_NAME =
		RandomTestUtil.randomString();

	private static final String _CDN_CACHE_CONTROL_HEADER_VALUE =
		StringBundler.concat(
			"max-age=", _CACHE_CONTROL_MAX_AGE, ", stale-while-revalidate=",
			_CACHE_CONTROL_STALE_WHILE_REVALIDATE, ", stale-if-error=",
			_CACHE_CONTROL_STALE_IF_ERROR);

	private static final long _COMPANY_ID = RandomTestUtil.randomLong();

	private static final long _GROUP_ID = RandomTestUtil.randomLong();

	private static final String _NAMESPACE = RandomTestUtil.randomString();

	private static final long _PLID = RandomTestUtil.randomLong();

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
	private final LayoutCDNCacheTagsContributor _layoutCDNCacheTagsContributor =
		Mockito.mock(LayoutCDNCacheTagsContributor.class);
	private final MockHttpServletRequest _mockHttpServletRequest =
		new MockHttpServletRequest(
			HttpMethods.GET, RandomTestUtil.randomString());
	private final PrefsProps _prefsProps = Mockito.mock(PrefsProps.class);
	private final SegmentsExperienceLocalService
		_segmentsExperienceLocalService = Mockito.mock(
			SegmentsExperienceLocalService.class);
	private final ServiceTrackerList<LayoutCDNCacheTagsContributor>
		_serviceTrackerList = Mockito.mock(ServiceTrackerList.class);
	private final ThemeDisplay _themeDisplay = new ThemeDisplay();

}