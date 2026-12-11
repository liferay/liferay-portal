/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.cdn.internal.layout.response.header.contributor;

import com.liferay.cdn.configuration.CDNConfiguration;
import com.liferay.cdn.info.item.provider.InfoItemCDNCacheTagProvider;
import com.liferay.cdn.provider.CDNProvider;
import com.liferay.cdn.provider.CDNProviderRegistry;
import com.liferay.info.item.InfoItemServiceRegistry;
import com.liferay.info.search.InfoSearchClassMapperRegistry;
import com.liferay.layout.constants.LayoutTypeSettingsConstants;
import com.liferay.layout.service.LayoutClassedModelUsageLocalService;
import com.liferay.petra.string.StringBundler;
import com.liferay.portal.configuration.module.configuration.ConfigurationProvider;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.servlet.HttpMethods;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.portal.test.rule.FeatureFlag;
import com.liferay.portal.test.rule.LiferayUnitTestRule;
import com.liferay.segments.service.SegmentsExperienceLocalService;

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
			"_configurationProvider", _configurationProvider);
		ReflectionTestUtil.setFieldValue(
			_cdnCacheTagLayoutResponseHeaderContributor,
			"_infoItemServiceRegistry", _mockInfoItemServiceRegistry());
		ReflectionTestUtil.setFieldValue(
			_cdnCacheTagLayoutResponseHeaderContributor,
			"_infoSearchClassMapperRegistry",
			_mockInfoSearchClassMapperRegistry());
		ReflectionTestUtil.setFieldValue(
			_cdnCacheTagLayoutResponseHeaderContributor,
			"_layoutClassedModelUsageLocalService",
			_layoutClassedModelUsageLocalService);
		ReflectionTestUtil.setFieldValue(
			_cdnCacheTagLayoutResponseHeaderContributor,
			"_segmentsExperienceLocalService", _segmentsExperienceLocalService);

		Mockito.when(
			_layoutClassedModelUsageLocalService.
				getLayoutClassedModelUsagesByPlid(_PLID)
		).thenReturn(
			Collections.emptyList()
		);

		Mockito.when(
			_segmentsExperienceLocalService.getSegmentsExperiencesCount(
				_GROUP_ID, _PLID)
		).thenReturn(
			1
		);
	}

	@Test
	@TestInfo("LPD-115489")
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

		Assert.assertEquals(
			StringBundler.concat(
				cacheTags, " ", _NAMESPACE, "layout", masterLayoutPlid),
			_contribute(HttpMethods.GET, false));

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

	private InfoItemServiceRegistry _mockInfoItemServiceRegistry() {
		InfoItemServiceRegistry infoItemServiceRegistry = Mockito.mock(
			InfoItemServiceRegistry.class);

		Mockito.when(
			infoItemServiceRegistry.getFirstInfoItemService(
				InfoItemCDNCacheTagProvider.class, Layout.class.getName())
		).thenAnswer(
			invocation -> (InfoItemCDNCacheTagProvider<?>)() -> "layout"
		);

		return infoItemServiceRegistry;
	}

	private InfoSearchClassMapperRegistry _mockInfoSearchClassMapperRegistry() {
		InfoSearchClassMapperRegistry infoSearchClassMapperRegistry =
			Mockito.mock(InfoSearchClassMapperRegistry.class);

		Mockito.when(
			infoSearchClassMapperRegistry.getClassName(Mockito.anyString())
		).thenAnswer(
			invocation -> invocation.getArgument(0)
		);

		return infoSearchClassMapperRegistry;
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
	private final LayoutClassedModelUsageLocalService
		_layoutClassedModelUsageLocalService = Mockito.mock(
			LayoutClassedModelUsageLocalService.class);
	private final SegmentsExperienceLocalService
		_segmentsExperienceLocalService = Mockito.mock(
			SegmentsExperienceLocalService.class);

}