/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.knowledge.base.web.internal.display.context;

import com.liferay.asset.kernel.model.AssetCategory;
import com.liferay.asset.kernel.service.AssetCategoryLocalServiceUtil;
import com.liferay.portal.kernel.security.permission.ActionKeys;
import com.liferay.portal.kernel.security.permission.PermissionChecker;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.portal.test.rule.LiferayUnitTestRule;
import com.liferay.portlet.asset.service.permission.AssetCategoryPermission;

import jakarta.portlet.PortletURL;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

import org.mockito.MockedStatic;
import org.mockito.Mockito;

import org.springframework.mock.web.MockHttpServletRequest;

/**
 * @author Jorge Díaz
 */
public class ViewPrpKBArticlesDisplayContextTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Test
	public void testGetAssetCategory() throws Exception {
		MockHttpServletRequest mockHttpServletRequest =
			new MockHttpServletRequest();

		ThemeDisplay themeDisplay = new ThemeDisplay();

		PermissionChecker permissionChecker = Mockito.mock(
			PermissionChecker.class);

		themeDisplay.setPermissionChecker(permissionChecker);

		mockHttpServletRequest.setAttribute(
			WebKeys.THEME_DISPLAY, themeDisplay);

		long assetCategoryId = RandomTestUtil.randomLong();

		mockHttpServletRequest.setParameter(
			"categoryId", String.valueOf(assetCategoryId));

		ViewPrpKBArticlesDisplayContext viewPrpKBArticlesDisplayContext =
			new ViewPrpKBArticlesDisplayContext(
				mockHttpServletRequest, Mockito.mock(PortletURL.class));

		try (MockedStatic<AssetCategoryLocalServiceUtil>
				assetCategoryLocalServiceUtilMockedStatic = Mockito.mockStatic(
					AssetCategoryLocalServiceUtil.class);
			MockedStatic<AssetCategoryPermission>
				assetCategoryPermissionMockedStatic = Mockito.mockStatic(
					AssetCategoryPermission.class)) {

			Assert.assertNull(
				viewPrpKBArticlesDisplayContext.getAssetCategory());

			AssetCategory assetCategory = Mockito.mock(AssetCategory.class);

			assetCategoryLocalServiceUtilMockedStatic.when(
				() -> AssetCategoryLocalServiceUtil.fetchAssetCategory(
					assetCategoryId)
			).thenReturn(
				assetCategory
			);

			Assert.assertNull(
				viewPrpKBArticlesDisplayContext.getAssetCategory());

			assetCategoryPermissionMockedStatic.when(
				() -> AssetCategoryPermission.contains(
					permissionChecker, assetCategory, ActionKeys.VIEW)
			).thenReturn(
				true
			);

			Assert.assertSame(
				assetCategory,
				viewPrpKBArticlesDisplayContext.getAssetCategory());
		}
	}

}