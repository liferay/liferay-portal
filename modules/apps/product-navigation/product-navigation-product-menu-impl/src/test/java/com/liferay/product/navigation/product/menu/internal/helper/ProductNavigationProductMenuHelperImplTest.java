/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.product.navigation.product.menu.internal.helper;

import com.liferay.application.list.PanelCategory;
import com.liferay.application.list.util.PanelCategoryRegistryUtil;
import com.liferay.portal.kernel.feature.flag.FeatureFlagManagerUtil;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.Layout;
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
			_testIsShowProductMenuWithCMSGroup();
		}
	}

	private MockHttpServletRequest _getMockHttpServletRequest(
		ThemeDisplay themeDisplay) {

		MockHttpServletRequest mockHttpServletRequest =
			new MockHttpServletRequest();

		mockHttpServletRequest.setAttribute(
			WebKeys.THEME_DISPLAY, themeDisplay);

		return mockHttpServletRequest;
	}

	private void _testIsShowProductMenu(
		String attributeName, boolean expectedShowProductMenu) {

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

		ProductNavigationProductMenuHelperImpl
			productNavigationProductMenuHelperImpl =
				new ProductNavigationProductMenuHelperImpl();

		MockHttpServletRequest mockHttpServletRequest =
			_getMockHttpServletRequest(themeDisplay);

		Assert.assertTrue(
			productNavigationProductMenuHelperImpl.isShowProductMenu(
				mockHttpServletRequest));

		mockHttpServletRequest.setAttribute(attributeName, Boolean.TRUE);

		Assert.assertEquals(
			expectedShowProductMenu,
			productNavigationProductMenuHelperImpl.isShowProductMenu(
				mockHttpServletRequest));
	}

	private void _testIsShowProductMenuWithCMSGroup() {
		ThemeDisplay themeDisplay = Mockito.mock(ThemeDisplay.class);

		Layout layout = Mockito.mock(Layout.class);

		Mockito.when(
			themeDisplay.getLayout()
		).thenReturn(
			layout
		);

		Group group = Mockito.mock(Group.class);

		Mockito.when(
			group.isCMS()
		).thenReturn(
			true
		);

		Mockito.when(
			themeDisplay.getScopeGroup()
		).thenReturn(
			group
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

		try (MockedStatic<FeatureFlagManagerUtil>
				featureFlagManagerUtilMockedStatic = Mockito.mockStatic(
					FeatureFlagManagerUtil.class)) {

			ProductNavigationProductMenuHelperImpl
				productNavigationProductMenuHelperImpl =
					new ProductNavigationProductMenuHelperImpl();

			Assert.assertTrue(
				productNavigationProductMenuHelperImpl.isShowProductMenu(
					_getMockHttpServletRequest(themeDisplay)));

			featureFlagManagerUtilMockedStatic.when(
				() -> FeatureFlagManagerUtil.isEnabled(
					Mockito.anyLong(), Mockito.eq("LPD-88120"))
			).thenReturn(
				true
			);

			Assert.assertFalse(
				productNavigationProductMenuHelperImpl.isShowProductMenu(
					_getMockHttpServletRequest(themeDisplay)));

			Mockito.when(
				layout.isTypeControlPanel()
			).thenReturn(
				true
			);

			Assert.assertTrue(
				productNavigationProductMenuHelperImpl.isShowProductMenu(
					_getMockHttpServletRequest(themeDisplay)));
		}
	}

}