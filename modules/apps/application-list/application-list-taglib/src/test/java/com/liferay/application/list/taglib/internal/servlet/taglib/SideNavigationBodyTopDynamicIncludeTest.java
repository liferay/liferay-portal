/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.application.list.taglib.internal.servlet.taglib;

import com.liferay.application.list.display.context.logic.PanelCategoryHelper;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.portal.test.rule.LiferayUnitTestRule;
import com.liferay.product.navigation.control.menu.constants.ProductNavigationControlMenuWebKeys;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

import org.mockito.MockedConstruction;
import org.mockito.Mockito;

import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

/**
 * @author Gabriel Lima
 */
public class SideNavigationBodyTopDynamicIncludeTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Test
	public void testInclude() throws Exception {
		MockHttpServletRequest mockHttpServletRequest =
			new MockHttpServletRequest();

		ThemeDisplay themeDisplay = new ThemeDisplay();

		themeDisplay.setShowControlMenu(true);

		mockHttpServletRequest.setAttribute(
			WebKeys.THEME_DISPLAY, themeDisplay);

		_testInclude(_CONTAINER_HTML, mockHttpServletRequest);

		mockHttpServletRequest.setAttribute(
			ProductNavigationControlMenuWebKeys.HIDE_APPLICATIONS_MENU,
			Boolean.TRUE);

		_testInclude(_CONTAINER_HTML, mockHttpServletRequest);

		mockHttpServletRequest.setAttribute(
			ProductNavigationControlMenuWebKeys.HIDE_NAVIGATION_SIDEBAR,
			Boolean.TRUE);

		_testInclude("", mockHttpServletRequest);
	}

	private void _testInclude(
			String expectedContent,
			MockHttpServletRequest mockHttpServletRequest)
		throws Exception {

		try (MockedConstruction<PanelCategoryHelper>
				panelCategoryHelperMockedConstruction =
					Mockito.mockConstructionWithAnswer(
						PanelCategoryHelper.class, invocation -> true)) {

			MockHttpServletResponse mockHttpServletResponse =
				new MockHttpServletResponse();

			SideNavigationBodyTopDynamicInclude
				sideNavigationBodyTopDynamicInclude =
					new SideNavigationBodyTopDynamicInclude();

			sideNavigationBodyTopDynamicInclude.include(
				mockHttpServletRequest, mockHttpServletResponse, null);

			Assert.assertEquals(
				expectedContent, mockHttpServletResponse.getContentAsString());
		}
	}

	private static final String _CONTAINER_HTML =
		"<div class=\"cadmin\" id=\"com_liferay_application_list_taglib_side_" +
			"navigation_toggler_container\"></div>";

}