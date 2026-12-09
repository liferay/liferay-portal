/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.user.associated.data.web.internal.portlet.action.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.blogs.service.BlogsEntryLocalService;
import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.dao.search.SearchContainer;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.portlet.bridges.mvc.MVCRenderCommand;
import com.liferay.portal.kernel.security.permission.PermissionThreadLocal;
import com.liferay.portal.kernel.service.CompanyLocalService;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.portlet.MockLiferayPortletRenderRequest;
import com.liferay.portal.kernel.test.portlet.MockLiferayPortletRenderResponse;
import com.liferay.portal.kernel.test.portlet.MockLiferayPortletURL;
import com.liferay.portal.kernel.test.portlet.MockPortletSession;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.LocaleThreadLocal;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;
import com.liferay.user.associated.data.constants.UserAssociatedDataPortletKeys;

import java.util.Date;
import java.util.Locale;

import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

import org.springframework.mock.web.MockHttpServletRequest;

/**
 * @author Stefano Motta
 */
@RunWith(Arquillian.class)
public class ReviewUADDataMVCRenderCommandTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@Before
	public void setUp() {
		_locale = LocaleThreadLocal.getThemeDisplayLocale();

		LocaleThreadLocal.setThemeDisplayLocale(LocaleUtil.getDefault());
	}

	@After
	public void tearDown() {
		LocaleThreadLocal.setThemeDisplayLocale(_locale);
	}

	@Test
	public void testRender() throws Exception {
		Group group = GroupTestUtil.addGroup();

		User user = UserTestUtil.addUser(group.getGroupId());

		_blogsEntryLocalService.addEntry(
			user.getUserId(), RandomTestUtil.randomString(),
			RandomTestUtil.randomString(), new Date(),
			ServiceContextTestUtil.getServiceContext(
				group.getGroupId(), user.getUserId()));

		_assertRender(
			"", "all-applications", "uadEntities_all-applications", user);
		_assertRender(
			"\"><img src=\"x\">", "all-applications",
			"uadEntities_all-applications", user);
		_assertRender(
			"com.liferay.blogs.uad", "com.liferay.blogs.uad",
			"uadEntities_com_liferay_blogs_uad", user);
		_assertRender(
			"com.liferay.journal.uad", "all-applications",
			"uadEntities_all-applications", user);
	}

	private void _assertRender(
			String applicationKey, String expectedApplicationKey,
			String expectedSearchContainerId, User user)
		throws Exception {

		MockHttpServletRequest mockHttpServletRequest =
			new MockHttpServletRequest();

		ThemeDisplay themeDisplay = new ThemeDisplay();

		themeDisplay.setCompany(
			_companyLocalService.getCompany(user.getCompanyId()));
		themeDisplay.setLocale(LocaleUtil.getDefault());
		themeDisplay.setPermissionChecker(
			PermissionThreadLocal.getPermissionChecker());
		themeDisplay.setUser(TestPropsValues.getUser());

		mockHttpServletRequest.setAttribute(
			WebKeys.THEME_DISPLAY, themeDisplay);

		mockHttpServletRequest.setParameter("applicationKey", applicationKey);
		mockHttpServletRequest.setParameter(
			"p_u_i_d", String.valueOf(user.getUserId()));
		mockHttpServletRequest.setParameter("scope", "regular-sites");
		mockHttpServletRequest.setParameter(
			"uadRegistryKey", "com.liferay.blogs.model.BlogsEntry");

		MockLiferayPortletRenderRequest mockLiferayPortletRenderRequest =
			new MockLiferayPortletRenderRequest(mockHttpServletRequest) {

				@Override
				public String getPortletName() {
					return UserAssociatedDataPortletKeys.USER_ASSOCIATED_DATA;
				}

			};

		mockLiferayPortletRenderRequest.setAttribute(
			StringBundler.concat(
				UserAssociatedDataPortletKeys.USER_ASSOCIATED_DATA,
				StringPool.DASH, WebKeys.CURRENT_PORTLET_URL),
			new MockLiferayPortletURL());
		mockLiferayPortletRenderRequest.setPortletSession(
			new MockPortletSession());

		Assert.assertEquals(
			"/review_uad_data.jsp",
			_mvcRenderCommand.render(
				mockLiferayPortletRenderRequest,
				new MockLiferayPortletRenderResponse()));

		Object viewUADEntitiesDisplay =
			mockLiferayPortletRenderRequest.getAttribute(
				"VIEW_UAD_ENTITIES_DISPLAY");

		Assert.assertEquals(
			expectedApplicationKey,
			ReflectionTestUtil.invoke(
				viewUADEntitiesDisplay, "getApplicationKey", new Class<?>[0]));

		SearchContainer<?> searchContainer = ReflectionTestUtil.invoke(
			viewUADEntitiesDisplay, "getSearchContainer", new Class<?>[0]);

		Assert.assertEquals(
			expectedSearchContainerId,
			searchContainer.getId(
				new MockHttpServletRequest(), RandomTestUtil.randomString()));
	}

	@Inject
	private BlogsEntryLocalService _blogsEntryLocalService;

	@Inject
	private CompanyLocalService _companyLocalService;

	private Locale _locale;

	@Inject(
		filter = "mvc.command.name=/user_associated_data/review_uad_data",
		type = MVCRenderCommand.class
	)
	private MVCRenderCommand _mvcRenderCommand;

}