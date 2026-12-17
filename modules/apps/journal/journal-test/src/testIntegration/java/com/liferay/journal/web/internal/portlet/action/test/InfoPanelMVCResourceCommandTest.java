/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.journal.web.internal.portlet.action.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.journal.constants.JournalFolderConstants;
import com.liferay.journal.constants.JournalPortletKeys;
import com.liferay.journal.model.JournalFolder;
import com.liferay.journal.service.JournalFolderLocalService;
import com.liferay.layout.test.util.ContentLayoutTestUtil;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.language.Language;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.model.ResourceConstants;
import com.liferay.portal.kernel.model.Role;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.model.role.RoleConstants;
import com.liferay.portal.kernel.portlet.PortletContainerUtil;
import com.liferay.portal.kernel.security.permission.ActionKeys;
import com.liferay.portal.kernel.service.CompanyLocalService;
import com.liferay.portal.kernel.service.GroupLocalService;
import com.liferay.portal.kernel.service.LayoutLocalService;
import com.liferay.portal.kernel.service.PortletLocalService;
import com.liferay.portal.kernel.service.RoleLocalService;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.service.UserLocalService;
import com.liferay.portal.kernel.servlet.HttpMethods;
import com.liferay.portal.kernel.servlet.ServletContextPool;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.RoleTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.Portal;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;

import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.ServletContext;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

/**
 * @author Jürgen Kappler
 */
@RunWith(Arquillian.class)
public class InfoPanelMVCResourceCommandTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@Test
	public void testServeResource() throws Exception {
		Group group1 = GroupTestUtil.addGroup();
		Group group2 = GroupTestUtil.addGroup();

		Role role = RoleTestUtil.addRole(RoleConstants.TYPE_REGULAR);

		RoleTestUtil.addResourcePermission(
			role, JournalPortletKeys.JOURNAL, ResourceConstants.SCOPE_COMPANY,
			String.valueOf(role.getCompanyId()),
			ActionKeys.ACCESS_IN_CONTROL_PANEL);

		User user = UserTestUtil.addGroupUser(
			group2, RoleConstants.SITE_ADMINISTRATOR);

		_userLocalService.addRoleUser(role.getRoleId(), user);

		JournalFolder journalFolder1 = _addJournalFolder(group1);
		JournalFolder journalFolder2 = _addJournalFolder(group2);

		UserTestUtil.setUser(user);

		String title = _language.get(
			_portal.getSiteDefaultLocale(group2), "home");

		_assertInfoPanel(title, RandomTestUtil.randomLong(), group2, user);
		_assertInfoPanel(title, journalFolder1.getFolderId(), group2, user);

		_assertInfoPanel(
			journalFolder2.getName(), journalFolder2.getFolderId(), group2,
			user);

		_groupLocalService.deleteGroup(group1);
		_groupLocalService.deleteGroup(group2);

		_userLocalService.deleteUser(user);

		_roleLocalService.deleteRole(role);
	}

	private JournalFolder _addJournalFolder(Group group) throws Exception {
		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext(group.getGroupId());

		serviceContext.setAddGroupPermissions(false);
		serviceContext.setAddGuestPermissions(false);

		return _journalFolderLocalService.addFolder(
			null, TestPropsValues.getUserId(), group.getGroupId(),
			JournalFolderConstants.DEFAULT_PARENT_FOLDER_ID,
			RandomTestUtil.randomString(), RandomTestUtil.randomString(),
			serviceContext);
	}

	private void _assertInfoPanel(
			String expectedTitle, long folderId, Group group, User user)
		throws Exception {

		MockHttpServletResponse mockHttpServletResponse =
			new MockHttpServletResponse();

		PortletContainerUtil.render(
			_getMockHttpServletRequest(folderId, group, user),
			mockHttpServletResponse,
			_portletLocalService.getPortletById(
				group.getCompanyId(), JournalPortletKeys.JOURNAL));

		String content = mockHttpServletResponse.getContentAsString();

		String html =
			"<h1 class=\"component-title\">" + expectedTitle + "</h1>";

		Assert.assertTrue(content.contains(html));

		mockHttpServletResponse = new MockHttpServletResponse();

		PortletContainerUtil.serveResource(
			_getMockHttpServletRequest(folderId, group, user),
			mockHttpServletResponse,
			_portletLocalService.getPortletById(
				group.getCompanyId(), JournalPortletKeys.JOURNAL));

		content = mockHttpServletResponse.getContentAsString();

		Assert.assertTrue(content.contains(html));
	}

	private MockHttpServletRequest _getMockHttpServletRequest(
			long folderId, Group group, User user)
		throws Exception {

		ServletContext servletContext = ServletContextPool.get(
			StringPool.BLANK);

		MockHttpServletRequest mockHttpServletRequest =
			new MockHttpServletRequest(
				servletContext, HttpMethods.GET, StringPool.BLANK) {

				@Override
				public RequestDispatcher getRequestDispatcher(String path) {
					return servletContext.getRequestDispatcher(path);
				}

			};

		mockHttpServletRequest.setAttribute(WebKeys.CTX, servletContext);
		mockHttpServletRequest.setAttribute(
			WebKeys.CURRENT_URL, StringPool.SLASH);

		Layout layout = _layoutLocalService.getLayout(
			_portal.getControlPanelPlid(group.getCompanyId()));

		mockHttpServletRequest.setAttribute(WebKeys.LAYOUT, layout);

		ThemeDisplay themeDisplay = ContentLayoutTestUtil.getThemeDisplay(
			_companyLocalService.getCompany(group.getCompanyId()), group,
			layout);

		themeDisplay.setLifecycleRender(true);
		themeDisplay.setRequest(mockHttpServletRequest);
		themeDisplay.setTimeZone(user.getTimeZone());
		themeDisplay.setUser(user);

		mockHttpServletRequest.setAttribute(
			WebKeys.THEME_DISPLAY, themeDisplay);

		mockHttpServletRequest.setParameter(
			_portal.getPortletNamespace(JournalPortletKeys.JOURNAL) +
				"folderId",
			String.valueOf(folderId));
		mockHttpServletRequest.setParameter(
			"doAsGroupId", String.valueOf(group.getGroupId()));
		mockHttpServletRequest.setParameter(
			"p_p_id", JournalPortletKeys.JOURNAL);
		mockHttpServletRequest.setParameter(
			"p_p_resource_id", "/journal/info_panel");

		return mockHttpServletRequest;
	}

	@Inject
	private CompanyLocalService _companyLocalService;

	@Inject
	private GroupLocalService _groupLocalService;

	@Inject
	private JournalFolderLocalService _journalFolderLocalService;

	@Inject
	private Language _language;

	@Inject
	private LayoutLocalService _layoutLocalService;

	@Inject
	private Portal _portal;

	@Inject
	private PortletLocalService _portletLocalService;

	@Inject
	private RoleLocalService _roleLocalService;

	@Inject
	private UserLocalService _userLocalService;

}