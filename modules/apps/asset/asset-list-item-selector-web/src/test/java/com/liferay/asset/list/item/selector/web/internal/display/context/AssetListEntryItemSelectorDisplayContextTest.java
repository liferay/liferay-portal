/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.asset.list.item.selector.web.internal.display.context;

import com.liferay.asset.list.model.AssetListEntry;
import com.liferay.asset.list.service.AssetListEntryAudienceEntryRelLocalServiceUtil;
import com.liferay.asset.list.service.AssetListEntrySegmentsEntryRelLocalServiceUtil;
import com.liferay.asset.list.service.AssetListEntryUsageLocalServiceUtil;
import com.liferay.info.item.InfoItemServiceRegistry;
import com.liferay.info.item.provider.InfoItemFormProvider;
import com.liferay.info.search.InfoSearchClassMapperRegistry;
import com.liferay.portal.kernel.feature.flag.FeatureFlagManagerUtil;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.ArrayUtil;
import com.liferay.portal.kernel.util.PortalUtil;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.portal.test.rule.LiferayUnitTestRule;

import jakarta.servlet.http.HttpServletRequest;

import java.util.Arrays;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

import org.mockito.MockedStatic;
import org.mockito.Mockito;

/**
 * @author Jürgen Kappler
 */
public class AssetListEntryItemSelectorDisplayContextTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Test
	@TestInfo("LPD-116888")
	public void testGetAssetListEntryUsageCount() {
		AssetListEntry assetListEntry = Mockito.mock(AssetListEntry.class);

		Mockito.when(
			assetListEntry.getAssetListEntryId()
		).thenReturn(
			_ASSET_LIST_ENTRY_ID
		);

		Mockito.when(
			_httpServletRequest.getAttribute(WebKeys.THEME_DISPLAY)
		).thenReturn(
			_themeDisplay
		);

		Mockito.when(
			_themeDisplay.getCompanyId()
		).thenReturn(
			_COMPANY_ID
		);

		Mockito.when(
			_themeDisplay.getScopeGroup()
		).thenReturn(
			_group
		);

		Mockito.when(
			_themeDisplay.getScopeGroupId()
		).thenReturn(
			_GROUP_ID
		);

		try (MockedStatic<AssetListEntryUsageLocalServiceUtil>
				assetListEntryUsageLocalServiceUtilMockedStatic =
					Mockito.mockStatic(
						AssetListEntryUsageLocalServiceUtil.class);
			MockedStatic<PortalUtil> portalUtilMockedStatic =
				Mockito.mockStatic(PortalUtil.class)) {

			portalUtilMockedStatic.when(
				() -> PortalUtil.getClassNameId(AssetListEntry.class)
			).thenReturn(
				_CLASS_NAME_ID
			);

			assetListEntryUsageLocalServiceUtilMockedStatic.when(
				() ->
					AssetListEntryUsageLocalServiceUtil.
						getAssetListEntryUsagesCount(
							_GROUP_ID, _CLASS_NAME_ID,
							String.valueOf(_ASSET_LIST_ENTRY_ID))
			).thenReturn(
				1
			);

			assetListEntryUsageLocalServiceUtilMockedStatic.when(
				() ->
					AssetListEntryUsageLocalServiceUtil.
						getCompanyAssetListEntryUsagesCount(
							_COMPANY_ID, _CLASS_NAME_ID,
							String.valueOf(_ASSET_LIST_ENTRY_ID))
			).thenReturn(
				3
			);

			AssetListEntryItemSelectorDisplayContext
				assetListEntryItemSelectorDisplayContext =
					new AssetListEntryItemSelectorDisplayContext(
						_httpServletRequest, null, null, null, null, null);

			Assert.assertEquals(
				1,
				assetListEntryItemSelectorDisplayContext.
					getAssetListEntryUsageCount(assetListEntry));

			Mockito.when(
				_group.isCompany()
			).thenReturn(
				true
			);

			Assert.assertEquals(
				3,
				assetListEntryItemSelectorDisplayContext.
					getAssetListEntryUsageCount(assetListEntry));

			Mockito.when(
				_group.isCompany()
			).thenReturn(
				false
			);

			Mockito.when(
				_group.isDepot()
			).thenReturn(
				true
			);

			Assert.assertEquals(
				3,
				assetListEntryItemSelectorDisplayContext.
					getAssetListEntryUsageCount(assetListEntry));
		}
	}

	@Test
	public void testGetAssetListEntryVariationsCount() {
		AssetListEntry assetListEntry = Mockito.mock(AssetListEntry.class);

		Mockito.when(
			assetListEntry.getAssetListEntryId()
		).thenReturn(
			_ASSET_LIST_ENTRY_ID
		);

		Mockito.when(
			assetListEntry.getCompanyId()
		).thenReturn(
			_COMPANY_ID
		);

		AssetListEntryItemSelectorDisplayContext
			assetListEntryItemSelectorDisplayContext =
				new AssetListEntryItemSelectorDisplayContext(
					Mockito.mock(HttpServletRequest.class), null, null, null,
					null, null);

		try (MockedStatic<AssetListEntryAudienceEntryRelLocalServiceUtil>
				assetListEntryAudienceEntryRelLocalServiceUtilMockedStatic =
					Mockito.mockStatic(
						AssetListEntryAudienceEntryRelLocalServiceUtil.class);
			MockedStatic<AssetListEntrySegmentsEntryRelLocalServiceUtil>
				assetListEntrySegmentsEntryRelLocalServiceUtilMockedStatic =
					Mockito.mockStatic(
						AssetListEntrySegmentsEntryRelLocalServiceUtil.class);
			MockedStatic<FeatureFlagManagerUtil>
				featureFlagManagerUtilMockedStatic = Mockito.mockStatic(
					FeatureFlagManagerUtil.class)) {

			featureFlagManagerUtilMockedStatic.when(
				() -> FeatureFlagManagerUtil.isEnabled(
					_COMPANY_ID, "LPD-109242")
			).thenReturn(
				false
			);

			assetListEntrySegmentsEntryRelLocalServiceUtilMockedStatic.when(
				() ->
					AssetListEntrySegmentsEntryRelLocalServiceUtil.
						getAssetListEntrySegmentsEntryRelsCount(
							_ASSET_LIST_ENTRY_ID)
			).thenReturn(
				1
			);

			Assert.assertEquals(
				0,
				assetListEntryItemSelectorDisplayContext.
					getAssetListEntryVariationsCount(assetListEntry));

			assetListEntrySegmentsEntryRelLocalServiceUtilMockedStatic.when(
				() ->
					AssetListEntrySegmentsEntryRelLocalServiceUtil.
						getAssetListEntrySegmentsEntryRelsCount(
							_ASSET_LIST_ENTRY_ID)
			).thenReturn(
				3
			);

			Assert.assertEquals(
				3,
				assetListEntryItemSelectorDisplayContext.
					getAssetListEntryVariationsCount(assetListEntry));

			featureFlagManagerUtilMockedStatic.when(
				() -> FeatureFlagManagerUtil.isEnabled(
					_COMPANY_ID, "LPD-109242")
			).thenReturn(
				true
			);

			assetListEntryAudienceEntryRelLocalServiceUtilMockedStatic.when(
				() ->
					AssetListEntryAudienceEntryRelLocalServiceUtil.
						getAssetListEntryAudienceEntryRelsCount(
							_ASSET_LIST_ENTRY_ID)
			).thenReturn(
				0
			);

			Assert.assertEquals(
				0,
				assetListEntryItemSelectorDisplayContext.
					getAssetListEntryVariationsCount(assetListEntry));

			assetListEntryAudienceEntryRelLocalServiceUtilMockedStatic.when(
				() ->
					AssetListEntryAudienceEntryRelLocalServiceUtil.
						getAssetListEntryAudienceEntryRelsCount(
							_ASSET_LIST_ENTRY_ID)
			).thenReturn(
				2
			);

			Assert.assertEquals(
				3,
				assetListEntryItemSelectorDisplayContext.
					getAssetListEntryVariationsCount(assetListEntry));
		}
	}

	@Test
	public void testGetInfoItemClassNames() {
		HttpServletRequest httpServletRequest = Mockito.mock(
			HttpServletRequest.class);

		ThemeDisplay themeDisplay = new ThemeDisplay();

		Mockito.when(
			(ThemeDisplay)httpServletRequest.getAttribute(WebKeys.THEME_DISPLAY)
		).thenReturn(
			themeDisplay
		);

		InfoItemServiceRegistry infoItemServiceRegistry = Mockito.mock(
			InfoItemServiceRegistry.class);

		Mockito.when(
			infoItemServiceRegistry.getInfoItemClassNames(
				InfoItemFormProvider.class)
		).thenReturn(
			Arrays.asList("className1", "className2")
		);

		InfoSearchClassMapperRegistry infoSearchClassMapperRegistry =
			Mockito.mock(InfoSearchClassMapperRegistry.class);

		Mockito.when(
			infoSearchClassMapperRegistry.getSearchClassName("className1")
		).thenReturn(
			"searchClassName1"
		);

		Mockito.when(
			infoSearchClassMapperRegistry.getSearchClassName("className2")
		).thenReturn(
			"className2"
		);

		AssetListEntryItemSelectorDisplayContext
			assetListEntryItemSelectorDisplayContext =
				new AssetListEntryItemSelectorDisplayContext(
					httpServletRequest, infoItemServiceRegistry,
					infoSearchClassMapperRegistry, null, null, null);

		String[] infoItemClassNames = ReflectionTestUtil.invoke(
			assetListEntryItemSelectorDisplayContext, "_getInfoItemClassNames",
			new Class<?>[0]);

		Assert.assertEquals(
			Arrays.toString(infoItemClassNames), 3, infoItemClassNames.length);

		Assert.assertTrue(ArrayUtil.contains(infoItemClassNames, "className1"));
		Assert.assertTrue(ArrayUtil.contains(infoItemClassNames, "className2"));
		Assert.assertTrue(
			ArrayUtil.contains(infoItemClassNames, "searchClassName1"));
	}

	private static final long _ASSET_LIST_ENTRY_ID =
		RandomTestUtil.randomLong();

	private static final long _CLASS_NAME_ID = RandomTestUtil.randomLong();

	private static final long _COMPANY_ID = RandomTestUtil.randomLong();

	private static final long _GROUP_ID = RandomTestUtil.randomLong();

	private final Group _group = Mockito.mock(Group.class);
	private final HttpServletRequest _httpServletRequest = Mockito.mock(
		HttpServletRequest.class);
	private final ThemeDisplay _themeDisplay = Mockito.mock(ThemeDisplay.class);

}