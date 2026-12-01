/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.ai.hub.cell.web.internal.users.admin.management.toolbar.test;

import com.liferay.ai.hub.cell.client.AIHubCellClient;
import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.frontend.taglib.clay.servlet.taglib.util.DropdownItem;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.security.permission.PermissionCheckerFactoryUtil;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.portlet.MockLiferayPortletRenderResponse;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.JavaConstants;
import com.liferay.portal.kernel.util.ProxyUtil;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.portal.test.rule.FeatureFlag;
import com.liferay.portal.test.rule.FeatureFlags;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;
import com.liferay.users.admin.management.toolbar.ServiceAccountCreationMenuContributor;

import java.util.List;
import java.util.Map;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

import org.springframework.mock.web.MockHttpServletRequest;

/**
 * @author Stefano Motta
 */
@FeatureFlags(
	featureFlags = {@FeatureFlag("LPD-62272"), @FeatureFlag("LPD-108682")}
)
@RunWith(Arquillian.class)
public class AIHubAgentDefinitionCreationMenuContributorTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@Test
	public void testGetDropdownItems() throws Exception {
		try (AutoCloseable autoCloseable =
				ReflectionTestUtil.setFieldValueWithAutoCloseable(
					_serviceAccountCreationMenuContributor, "_aiHubCellClient",
					ProxyUtil.newProxyInstance(
						AIHubCellClient.class.getClassLoader(),
						new Class<?>[] {AIHubCellClient.class},
						(proxy, method, args) -> true))) {

			List<DropdownItem> dropdownItems =
				_serviceAccountCreationMenuContributor.getDropdownItems(
					_getMockHttpServletRequest(UserTestUtil.addUser()));

			Assert.assertTrue(dropdownItems.isEmpty());

			dropdownItems =
				_serviceAccountCreationMenuContributor.getDropdownItems(
					_getMockHttpServletRequest(TestPropsValues.getUser()));

			DropdownItem dropdownItem = dropdownItems.get(0);

			Map<String, Object> data = (Map<String, Object>)dropdownItem.get(
				"data");

			Assert.assertEquals("openModal", data.get("action"));

			Assert.assertEquals(
				dropdownItems.toString(), 1, dropdownItems.size());
		}
	}

	private MockHttpServletRequest _getMockHttpServletRequest(User user)
		throws Exception {

		MockHttpServletRequest mockHttpServletRequest =
			new MockHttpServletRequest();

		mockHttpServletRequest.setAttribute(
			JavaConstants.JAKARTA_PORTLET_RESPONSE,
			new MockLiferayPortletRenderResponse());
		mockHttpServletRequest.setAttribute(
			WebKeys.COMPANY_ID, TestPropsValues.getCompanyId());
		mockHttpServletRequest.setAttribute(
			WebKeys.CURRENT_URL, RandomTestUtil.randomString());

		ThemeDisplay themeDisplay = new ThemeDisplay();

		themeDisplay.setPermissionChecker(
			PermissionCheckerFactoryUtil.create(user));
		themeDisplay.setUser(user);

		mockHttpServletRequest.setAttribute(
			WebKeys.THEME_DISPLAY, themeDisplay);

		return mockHttpServletRequest;
	}

	@Inject(
		filter = "component.name=com.liferay.ai.hub.cell.web.internal.users.admin.management.toolbar.AIHubAgentDefinitionCreationMenuContributor"
	)
	private ServiceAccountCreationMenuContributor
		_serviceAccountCreationMenuContributor;

}