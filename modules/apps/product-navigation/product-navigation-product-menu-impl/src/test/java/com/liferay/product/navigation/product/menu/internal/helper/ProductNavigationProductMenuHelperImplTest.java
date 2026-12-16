/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.product.navigation.product.menu.internal.helper;

import com.liferay.application.list.PanelCategory;
import com.liferay.application.list.util.PanelCategoryRegistryUtil;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.module.util.SystemBundleUtil;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.portal.test.rule.LiferayUnitTestRule;
import com.liferay.product.navigation.control.menu.constants.ProductNavigationControlMenuWebKeys;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

import org.mockito.MockedStatic;
import org.mockito.Mockito;

import org.osgi.framework.BundleContext;
import org.osgi.framework.FrameworkUtil;

import org.springframework.mock.web.MockHttpServletRequest;

/**
 * @author Gabriel Lima
 */
public class ProductNavigationProductMenuHelperImplTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Test
	public void testIsShowProductMenu() {
		BundleContext bundleContext = SystemBundleUtil.getBundleContext();

		try (MockedStatic<FrameworkUtil> frameworkUtilMockedStatic =
				Mockito.mockStatic(
					FrameworkUtil.class,
					invocation -> bundleContext.getBundle());
			MockedStatic<PanelCategoryRegistryUtil>
				panelCategoryRegistryUtilMockedStatic = Mockito.mockStatic(
					PanelCategoryRegistryUtil.class,
					invocation -> Mockito.mock(PanelCategory.class))) {

			_testIsShowProductMenu(
				ProductNavigationControlMenuWebKeys.HIDE_APPLICATIONS_MENU,
				true);
			_testIsShowProductMenu(
				ProductNavigationControlMenuWebKeys.HIDE_NAVIGATION_SIDEBAR,
				false);
		}
	}

	private void _testIsShowProductMenu(
		String attributeName, boolean expectedShowProductMenu) {

		MockHttpServletRequest mockHttpServletRequest =
			new MockHttpServletRequest();

		ThemeDisplay themeDisplay = Mockito.mock(ThemeDisplay.class);

		Mockito.when(
			themeDisplay.getScopeGroup()
		).thenReturn(
			Mockito.mock(Group.class)
		);

		Mockito.when(
			themeDisplay.isImpersonated()
		).thenReturn(
			true
		);

		Mockito.when(
			themeDisplay.isSignedIn()
		).thenReturn(
			true
		);

		mockHttpServletRequest.setAttribute(
			WebKeys.THEME_DISPLAY, themeDisplay);

		ProductNavigationProductMenuHelperImpl
			productNavigationProductMenuHelperImpl =
				new ProductNavigationProductMenuHelperImpl();

		Assert.assertTrue(
			productNavigationProductMenuHelperImpl.isShowProductMenu(
				mockHttpServletRequest));

		mockHttpServletRequest.setAttribute(attributeName, Boolean.TRUE);

		Assert.assertEquals(
			expectedShowProductMenu,
			productNavigationProductMenuHelperImpl.isShowProductMenu(
				mockHttpServletRequest));
	}

}