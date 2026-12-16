/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.product.navigation.personal.menu.display.context.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.layout.test.util.ContentLayoutTestUtil;
import com.liferay.layout.test.util.LayoutTestUtil;
import com.liferay.petra.lang.SafeCloseable;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.model.UserConstants;
import com.liferay.portal.kernel.service.CompanyLocalService;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.rule.DeleteAfterTestRun;
import com.liferay.portal.kernel.test.util.FeatureFlagTestUtil;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.portal.test.rule.FeatureFlag;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;
import com.liferay.product.navigation.personal.menu.display.context.PersonalMenuSidebarDisplayContext;

import java.util.Map;

import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

import org.springframework.mock.web.MockHttpServletRequest;

/**
 * @author Gabriel Lima
 */
@RunWith(Arquillian.class)
public class PersonalMenuSidebarDisplayContextTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@Before
	public void setUp() throws Exception {
		_group = GroupTestUtil.addGroup();
		_user = UserTestUtil.addUser();

		_mockHttpServletRequest =
			ContentLayoutTestUtil.getMockHttpServletRequest(
				_companyLocalService.getCompany(_group.getCompanyId()), _group,
				LayoutTestUtil.addTypeContentLayout(_group));

		_mockHttpServletRequest.setAttribute(WebKeys.USER, _user);

		_themeDisplay = (ThemeDisplay)_mockHttpServletRequest.getAttribute(
			WebKeys.THEME_DISPLAY);

		_themeDisplay.setPpid(RandomTestUtil.randomString());
		_themeDisplay.setURLCurrent(RandomTestUtil.randomString());
		_themeDisplay.setUser(_user);
	}

	@FeatureFlag("LPD-88120")
	@Test
	public void testGetProps() {
		PersonalMenuSidebarDisplayContext personalMenuSidebarDisplayContext =
			new PersonalMenuSidebarDisplayContext(_mockHttpServletRequest);

		_testGetProps(personalMenuSidebarDisplayContext);
		_testGetPropsWithDarkMode(false, personalMenuSidebarDisplayContext);
		_testGetPropsWithDarkMode(true, personalMenuSidebarDisplayContext);
		_testGetPropsWithHiddenPersonalMenu(personalMenuSidebarDisplayContext);
	}

	private void _testGetProps(
		PersonalMenuSidebarDisplayContext personalMenuSidebarDisplayContext) {

		Map<String, Object> props =
			personalMenuSidebarDisplayContext.getProps();

		String itemsURL = (String)props.get("itemsURL");

		Assert.assertTrue(
			itemsURL.contains("_portletId=" + _themeDisplay.getPpid()));

		Assert.assertEquals(0, props.get("notificationsCount"));
		Assert.assertEquals(_user.getFullName(), props.get("userName"));
	}

	private void _testGetPropsWithDarkMode(
		boolean enabled,
		PersonalMenuSidebarDisplayContext personalMenuSidebarDisplayContext) {

		try (SafeCloseable safeCloseable =
				FeatureFlagTestUtil.setFeatureFlagsWithSafeCloseable(
					enabled, "LPD-57922")) {

			Map<String, Object> props =
				personalMenuSidebarDisplayContext.getProps();

			Assert.assertEquals(enabled, props.get("showColorSchemeButton"));
		}
	}

	private void _testGetPropsWithHiddenPersonalMenu(
		PersonalMenuSidebarDisplayContext personalMenuSidebarDisplayContext) {

		try (SafeCloseable safeCloseable =
				FeatureFlagTestUtil.setFeatureFlagsWithSafeCloseable(
					false, "LPD-88120")) {

			Assert.assertNull(personalMenuSidebarDisplayContext.getProps());
		}

		_user.setType(UserConstants.TYPE_ON_DEMAND_USER);

		Assert.assertNull(personalMenuSidebarDisplayContext.getProps());
	}

	@Inject
	private CompanyLocalService _companyLocalService;

	@DeleteAfterTestRun
	private Group _group;

	private MockHttpServletRequest _mockHttpServletRequest;
	private ThemeDisplay _themeDisplay;

	@DeleteAfterTestRun
	private User _user;

}