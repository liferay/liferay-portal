/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.product.navigation.personal.menu.display.context.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.layout.test.util.ContentLayoutTestUtil;
import com.liferay.layout.test.util.LayoutTestUtil;
import com.liferay.portal.configuration.test.util.ConfigurationTestUtil;
import com.liferay.portal.kernel.json.JSONUtil;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.model.UserNotificationDeliveryConstants;
import com.liferay.portal.kernel.model.UserNotificationEvent;
import com.liferay.portal.kernel.portlet.PortletProvider;
import com.liferay.portal.kernel.portlet.PortletProviderUtil;
import com.liferay.portal.kernel.service.CompanyLocalService;
import com.liferay.portal.kernel.service.UserNotificationEventLocalService;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.rule.DeleteAfterTestRun;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.HashMapDictionaryBuilder;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;
import com.liferay.product.navigation.personal.menu.configuration.PersonalMenuConfiguration;
import com.liferay.product.navigation.personal.menu.display.context.PersonalMenuDisplayContext;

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
public class PersonalMenuDisplayContextTest {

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

	@Test
	public void testGetItemsURL() {
		PersonalMenuDisplayContext personalMenuDisplayContext =
			new PersonalMenuDisplayContext(_mockHttpServletRequest);

		String itemsURL = personalMenuDisplayContext.getItemsURL();

		Assert.assertTrue(
			itemsURL.contains("_currentURL=" + _themeDisplay.getURLCurrent()));
		Assert.assertTrue(
			itemsURL.contains("_portletId=" + _themeDisplay.getPpid()));
	}

	@Test
	public void testGetNotificationsCount() throws Exception {
		_assertNotificationsCount(0);

		_sendUserNotificationEvents();

		_assertNotificationsCount(1);

		String pid = ConfigurationTestUtil.createFactoryConfiguration(
			PersonalMenuConfiguration.class.getName() + ".scoped",
			HashMapDictionaryBuilder.<String, Object>put(
				"companyId", _group.getCompanyId()
			).put(
				"showNotificationBadgeInPersonalMenu", false
			).build());

		try {
			_assertNotificationsCount(0);
		}
		finally {
			ConfigurationTestUtil.deleteConfiguration(pid);
		}
	}

	@Test
	public void testGetNotificationsURL() throws Exception {
		PersonalMenuDisplayContext personalMenuDisplayContext =
			new PersonalMenuDisplayContext(_mockHttpServletRequest);

		Assert.assertNull(personalMenuDisplayContext.getNotificationsURL());

		_sendUserNotificationEvents();

		personalMenuDisplayContext = new PersonalMenuDisplayContext(
			_mockHttpServletRequest);

		String notificationsURL =
			personalMenuDisplayContext.getNotificationsURL();

		Assert.assertTrue(
			notificationsURL.contains(
				PortletProviderUtil.getPortletId(
					UserNotificationEvent.class.getName(),
					PortletProvider.Action.VIEW)));
	}

	@Test
	public void testGetUserProps() throws Exception {
		PersonalMenuDisplayContext personalMenuDisplayContext =
			new PersonalMenuDisplayContext(_mockHttpServletRequest);

		Map<String, Object> userProps = personalMenuDisplayContext.getUserProps(
			_user);

		Assert.assertEquals(_user.getUserId() % 10, userProps.get("color"));
		Assert.assertEquals(Boolean.TRUE, userProps.get("isImpersonated"));
		Assert.assertEquals(_user.getFullName(), userProps.get("userName"));
		Assert.assertNull(userProps.get("userPortraitURL"));

		_themeDisplay.setRealUser(_user);

		_user.setPortraitId(RandomTestUtil.randomLong());

		userProps = personalMenuDisplayContext.getUserProps(_user);

		Assert.assertEquals(Boolean.FALSE, userProps.get("isImpersonated"));
		Assert.assertEquals(
			_user.getPortraitURL(_themeDisplay),
			userProps.get("userPortraitURL"));
	}

	private void _assertNotificationsCount(int expectedNotificationsCount) {
		PersonalMenuDisplayContext personalMenuDisplayContext =
			new PersonalMenuDisplayContext(_mockHttpServletRequest);

		Assert.assertEquals(
			expectedNotificationsCount,
			personalMenuDisplayContext.getNotificationsCount());
	}

	private void _sendUserNotificationEvents() throws Exception {
		_userNotificationEventLocalService.sendUserNotificationEvents(
			_user.getUserId(), RandomTestUtil.randomString(),
			UserNotificationDeliveryConstants.TYPE_WEBSITE, false,
			JSONUtil.put(
				RandomTestUtil.randomString(), RandomTestUtil.randomString()));
	}

	@Inject
	private CompanyLocalService _companyLocalService;

	@DeleteAfterTestRun
	private Group _group;

	private MockHttpServletRequest _mockHttpServletRequest;
	private ThemeDisplay _themeDisplay;

	@DeleteAfterTestRun
	private User _user;

	@Inject
	private UserNotificationEventLocalService
		_userNotificationEventLocalService;

}