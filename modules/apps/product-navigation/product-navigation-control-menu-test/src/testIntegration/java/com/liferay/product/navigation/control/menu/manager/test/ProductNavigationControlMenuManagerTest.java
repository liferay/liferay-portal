/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.product.navigation.control.menu.manager.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.layout.admin.constants.LayoutAdminPortletKeys;
import com.liferay.layout.page.template.model.LayoutPageTemplateEntry;
import com.liferay.layout.page.template.service.LayoutPageTemplateEntryLocalService;
import com.liferay.layout.test.util.LayoutTestUtil;
import com.liferay.petra.lang.SafeCloseable;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.GroupConstants;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.model.Role;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.model.UserGroup;
import com.liferay.portal.kernel.model.role.RoleConstants;
import com.liferay.portal.kernel.security.permission.PermissionCheckerFactoryUtil;
import com.liferay.portal.kernel.service.CompanyLocalService;
import com.liferay.portal.kernel.service.GroupLocalService;
import com.liferay.portal.kernel.service.ResourcePermissionServiceUtil;
import com.liferay.portal.kernel.service.RoleLocalService;
import com.liferay.portal.kernel.service.UserLocalService;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.rule.DeleteAfterTestRun;
import com.liferay.portal.kernel.test.util.FeatureFlagTestUtil;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RoleTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.UserGroupTestUtil;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.Constants;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.Portal;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;
import com.liferay.product.navigation.control.menu.manager.ProductNavigationControlMenuManager;
import com.liferay.site.configuration.manager.MenuAccessConfigurationManager;

import jakarta.servlet.http.HttpServletRequest;

import java.util.Collections;
import java.util.Map;

import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

import org.springframework.mock.web.MockHttpServletRequest;

/**
 * @author Mikel Lorza
 */
@RunWith(Arquillian.class)
public class ProductNavigationControlMenuManagerTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@Before
	public void setUp() throws Exception {
		_group = GroupTestUtil.addGroup();

		_layout = LayoutTestUtil.addTypeContentLayout(_group);
	}

	@Test
	public void testIsShowControlMenuWithAdministratorInContentLayout()
		throws Exception {

		_menuAccessConfigurationManager.updateMenuAccessConfiguration(
			_group.getGroupId(), null, true);

		Assert.assertTrue(
			_productNavigationControlMenuManager.isShowControlMenu(
				_getHttpServletRequest(
					Collections.emptyMap(), TestPropsValues.getUser())));

		_testIsShowControlMenuWithAdministratorInCMSContentLayout();
	}

	@Test
	public void testIsShowControlMenuWithAdministratorInContentLayoutLockedLayoutMVCRenderCommand()
		throws Exception {

		_menuAccessConfigurationManager.updateMenuAccessConfiguration(
			_group.getGroupId(), new String[0], true);

		String mvcRenderCommandName =
			_portal.getPortletNamespace(LayoutAdminPortletKeys.GROUP_PAGES) +
				"mvcRenderCommandName";

		Assert.assertFalse(
			_productNavigationControlMenuManager.isShowControlMenu(
				_getHttpServletRequest(
					HashMapBuilder.put(
						mvcRenderCommandName, "/layout_admin/locked_layout"
					).build(),
					TestPropsValues.getUser())));
	}

	@Test
	public void testIsShowControlMenuWithAdministratorInContentLayoutPreviewMode()
		throws Exception {

		_menuAccessConfigurationManager.updateMenuAccessConfiguration(
			_group.getGroupId(), new String[0], true);

		Assert.assertFalse(
			_productNavigationControlMenuManager.isShowControlMenu(
				_getHttpServletRequest(
					HashMapBuilder.put(
						"p_l_mode", Constants.PREVIEW
					).build(),
					TestPropsValues.getUser())));
	}

	@Test
	public void testIsShowControlMenuWithNormalUserWithRoleAccessInContentLayout()
		throws Exception {

		Role role = RoleTestUtil.addRole(RoleConstants.TYPE_REGULAR);

		ResourcePermissionServiceUtil.addResourcePermission(
			_group.getGroupId(), TestPropsValues.getCompanyId(),
			"com.liferay.portal.kernel.model.Group", 1,
			String.valueOf(TestPropsValues.getCompanyId()), role.getRoleId(),
			"VIEW_SITE_ADMINISTRATION");
		ResourcePermissionServiceUtil.addResourcePermission(
			_group.getGroupId(), TestPropsValues.getCompanyId(),
			"com_liferay_style_book_web_internal_portlet_StyleBookPortlet", 1,
			String.valueOf(TestPropsValues.getCompanyId()), role.getRoleId(),
			"ACCESS_IN_CONTROL_PANEL");

		_menuAccessConfigurationManager.updateMenuAccessConfiguration(
			_group.getGroupId(), new String[] {role.getExternalReferenceCode()},
			true);

		User user = UserTestUtil.addUser();

		Assert.assertFalse(
			_productNavigationControlMenuManager.isShowControlMenu(
				_getHttpServletRequest(Collections.emptyMap(), user)));

		_roleLocalService.addUserRole(user.getUserId(), role);

		Assert.assertTrue(
			_productNavigationControlMenuManager.isShowControlMenu(
				_getHttpServletRequest(Collections.emptyMap(), user)));
	}

	@Test
	public void testIsShowControlMenuWithNormalUserWithoutRoleAccessInContentLayout()
		throws Exception {

		_menuAccessConfigurationManager.updateMenuAccessConfiguration(
			_group.getGroupId(), new String[0], true);

		User user = UserTestUtil.addUser();

		Assert.assertFalse(
			_productNavigationControlMenuManager.isShowControlMenu(
				_getHttpServletRequest(Collections.emptyMap(), user)));
	}

	@Test
	public void testIsShowControlMenuWithUserWithUserGroupWithRoleAccessInContentLayout()
		throws Exception {

		Role role = RoleTestUtil.addRole(RoleConstants.TYPE_REGULAR);

		ResourcePermissionServiceUtil.addResourcePermission(
			_group.getGroupId(), TestPropsValues.getCompanyId(),
			"com.liferay.portal.kernel.model.Group", 1,
			String.valueOf(TestPropsValues.getCompanyId()), role.getRoleId(),
			"VIEW_SITE_ADMINISTRATION");
		ResourcePermissionServiceUtil.addResourcePermission(
			_group.getGroupId(), TestPropsValues.getCompanyId(),
			"com_liferay_style_book_web_internal_portlet_StyleBookPortlet", 1,
			String.valueOf(TestPropsValues.getCompanyId()), role.getRoleId(),
			"ACCESS_IN_CONTROL_PANEL");

		UserGroup userGroup = UserGroupTestUtil.addUserGroup();

		_roleLocalService.addGroupRole(userGroup.getGroupId(), role);

		_menuAccessConfigurationManager.updateMenuAccessConfiguration(
			_group.getGroupId(), new String[] {role.getExternalReferenceCode()},
			true);

		User user = UserTestUtil.addUser();

		_userLocalService.addUserGroupUser(userGroup.getUserGroupId(), user);

		Assert.assertTrue(
			_productNavigationControlMenuManager.isShowControlMenu(
				_getHttpServletRequest(Collections.emptyMap(), user)));
	}

	private HttpServletRequest _getHttpServletRequest(
			Map<String, ?> params, User user)
		throws Exception {

		MockHttpServletRequest mockHttpServletRequest =
			new MockHttpServletRequest();

		mockHttpServletRequest.setAttribute(WebKeys.LAYOUT, _layout);

		ThemeDisplay themeDisplay = new ThemeDisplay();

		themeDisplay.setCompany(
			_companyLocalService.fetchCompany(TestPropsValues.getCompanyId()));
		themeDisplay.setLayout(_layout);
		themeDisplay.setPermissionChecker(
			PermissionCheckerFactoryUtil.create(user));
		themeDisplay.setRealUser(TestPropsValues.getUser());
		themeDisplay.setRequest(mockHttpServletRequest);
		themeDisplay.setScopeGroupId(_layout.getGroupId());
		themeDisplay.setSignedIn(true);
		themeDisplay.setUser(user);

		mockHttpServletRequest.setAttribute(
			WebKeys.THEME_DISPLAY, themeDisplay);

		mockHttpServletRequest.setParameters(params);

		return mockHttpServletRequest;
	}

	private void _testIsShowControlMenuWithAdministratorInCMSContentLayout()
		throws Exception {

		try (SafeCloseable safeCloseable1 =
				FeatureFlagTestUtil.setFeatureFlagsWithSafeCloseable(
					true, "LPD-88120")) {

			_layout = LayoutTestUtil.addTypeContentLayout(
				_groupLocalService.getGroup(
					TestPropsValues.getCompanyId(), GroupConstants.CMS));

			Assert.assertFalse(
				_productNavigationControlMenuManager.isShowControlMenu(
					_getHttpServletRequest(
						Collections.emptyMap(), TestPropsValues.getUser())));

			LayoutPageTemplateEntry layoutPageTemplateEntry =
				_layoutPageTemplateEntryLocalService.
					fetchLayoutPageTemplateEntry(
						_layout.getGroupId(), "cms-master");

			_layout = LayoutTestUtil.updateMasterLayoutPageTemplateEntryERC(
				_layout, layoutPageTemplateEntry.getExternalReferenceCode(),
				null);

			Assert.assertTrue(
				_productNavigationControlMenuManager.isShowControlMenu(
					_getHttpServletRequest(
						Collections.emptyMap(), TestPropsValues.getUser())));

			try (SafeCloseable safeCloseable2 =
					FeatureFlagTestUtil.setFeatureFlagsWithSafeCloseable(
						false, "LPD-88120")) {

				Assert.assertFalse(
					_productNavigationControlMenuManager.isShowControlMenu(
						_getHttpServletRequest(
							Collections.emptyMap(),
							TestPropsValues.getUser())));
			}
		}
	}

	@Inject
	private CompanyLocalService _companyLocalService;

	@DeleteAfterTestRun
	private Group _group;

	@Inject
	private GroupLocalService _groupLocalService;

	@DeleteAfterTestRun
	private Layout _layout;

	@Inject
	private LayoutPageTemplateEntryLocalService
		_layoutPageTemplateEntryLocalService;

	@Inject
	private MenuAccessConfigurationManager _menuAccessConfigurationManager;

	@Inject
	private Portal _portal;

	@Inject
	private ProductNavigationControlMenuManager
		_productNavigationControlMenuManager;

	@Inject
	private RoleLocalService _roleLocalService;

	@Inject
	private UserLocalService _userLocalService;

}