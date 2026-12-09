/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.product.navigation.applications.menu.web.internal.portlet.test;

import com.liferay.announcements.constants.AnnouncementsPortletKeys;
import com.liferay.application.list.PanelApp;
import com.liferay.application.list.PanelAppRegistry;
import com.liferay.application.list.PanelAppShowFilter;
import com.liferay.application.list.constants.ApplicationsMenuPortletKeys;
import com.liferay.application.list.constants.PanelCategoryKeys;
import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.commerce.product.constants.CPPortletKeys;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.GroupConstants;
import com.liferay.portal.kernel.model.ResourceConstants;
import com.liferay.portal.kernel.model.Role;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.model.role.RoleConstants;
import com.liferay.portal.kernel.security.permission.ActionKeys;
import com.liferay.portal.kernel.security.permission.PermissionCheckerFactoryUtil;
import com.liferay.portal.kernel.service.GroupLocalService;
import com.liferay.portal.kernel.service.UserLocalService;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.rule.DeleteAfterTestRun;
import com.liferay.portal.kernel.test.util.BundleContextTestUtil;
import com.liferay.portal.kernel.test.util.RoleTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.util.PortletKeys;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;

import java.util.Objects;

import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

import org.osgi.framework.BundleContext;
import org.osgi.framework.ServiceRegistration;

/**
 * @author Mario Leandro
 */
@RunWith(Arquillian.class)
public class HomeControlPanelEntryTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new LiferayIntegrationTestRule();

	@Before
	public void setUp() throws Exception {
		_group = _groupLocalService.getGroup(
			TestPropsValues.getCompanyId(), GroupConstants.CONTROL_PANEL);

		_role = RoleTestUtil.addRole(RoleConstants.TYPE_REGULAR);
		_user = UserTestUtil.addUser();

		_userLocalService.addRoleUser(_role.getRoleId(), _user);
	}

	@Test
	public void testHasPermissionImplicitlyGranted() throws Exception {
		_testHasPermissionImplicitlyGranted(
			ApplicationsMenuPortletKeys.APPLICATIONS_HOME,
			PanelCategoryKeys.APPLICATIONS_MENU_APPLICATIONS,
			AnnouncementsPortletKeys.ANNOUNCEMENTS_ADMIN);
		_testHasPermissionImplicitlyGranted(
			ApplicationsMenuPortletKeys.COMMERCE_HOME,
			PanelCategoryKeys.COMMERCE, CPPortletKeys.CP_DEFINITIONS);
		_testHasPermissionImplicitlyGranted(
			ApplicationsMenuPortletKeys.CONTROL_PANEL_HOME,
			PanelCategoryKeys.CONTROL_PANEL, PortletKeys.USER_GROUPS_ADMIN);
	}

	@Test
	public void testHasPermissionImplicitlyGrantedWithPanelAppShowFilter()
		throws Exception {

		_addResourcePermission(
			AnnouncementsPortletKeys.ANNOUNCEMENTS_ADMIN,
			ActionKeys.ACCESS_IN_CONTROL_PANEL);
		_addResourcePermission(
			PortletKeys.PORTAL, ActionKeys.VIEW_CONTROL_PANEL);

		Assert.assertTrue(
			_isShow(
				PanelCategoryKeys.APPLICATIONS_MENU_APPLICATIONS,
				ApplicationsMenuPortletKeys.APPLICATIONS_HOME));

		BundleContext bundleContext = BundleContextTestUtil.getBundleContext(
			HomeControlPanelEntryTest.class);

		ServiceRegistration<PanelAppShowFilter> serviceRegistration =
			bundleContext.registerService(
				PanelAppShowFilter.class,
				(panelApp, permissionChecker, group) -> !Objects.equals(
					panelApp.getPortletId(),
					AnnouncementsPortletKeys.ANNOUNCEMENTS_ADMIN),
				null);

		try {
			Assert.assertFalse(
				_isShow(
					PanelCategoryKeys.APPLICATIONS_MENU_APPLICATIONS,
					ApplicationsMenuPortletKeys.APPLICATIONS_HOME));
		}
		finally {
			serviceRegistration.unregister();
		}
	}

	private void _addResourcePermission(String resourceName, String actionId)
		throws Exception {

		RoleTestUtil.addResourcePermission(
			_role, resourceName, ResourceConstants.SCOPE_COMPANY,
			String.valueOf(TestPropsValues.getCompanyId()), actionId);
	}

	private boolean _isShow(String panelCategoryKey, String portletId)
		throws Exception {

		for (PanelApp panelApp :
				_panelAppRegistry.getPanelApps(panelCategoryKey)) {

			if (Objects.equals(panelApp.getPortletId(), portletId)) {
				return panelApp.isShow(
					PermissionCheckerFactoryUtil.create(_user), _group);
			}
		}

		throw new AssertionError(
			"No panel app was found for portlet " + portletId);
	}

	private void _removeResourcePermission(String resourceName, String actionId)
		throws Exception {

		RoleTestUtil.removeResourcePermission(
			_role.getName(), resourceName, ResourceConstants.SCOPE_COMPANY,
			String.valueOf(TestPropsValues.getCompanyId()), actionId);
	}

	private void _testHasPermissionImplicitlyGranted(
			String homePortletId, String panelCategoryKey, String portletId)
		throws Exception {

		Assert.assertFalse(_isShow(panelCategoryKey, homePortletId));

		_addResourcePermission(portletId, ActionKeys.ACCESS_IN_CONTROL_PANEL);

		Assert.assertFalse(_isShow(panelCategoryKey, homePortletId));

		_removeResourcePermission(
			portletId, ActionKeys.ACCESS_IN_CONTROL_PANEL);

		_addResourcePermission(
			PortletKeys.PORTAL, ActionKeys.VIEW_CONTROL_PANEL);

		Assert.assertFalse(_isShow(panelCategoryKey, homePortletId));

		_addResourcePermission(
			homePortletId, ActionKeys.ACCESS_IN_CONTROL_PANEL);

		Assert.assertFalse(_isShow(panelCategoryKey, homePortletId));

		_removeResourcePermission(
			homePortletId, ActionKeys.ACCESS_IN_CONTROL_PANEL);

		_addResourcePermission(portletId, ActionKeys.ACCESS_IN_CONTROL_PANEL);

		Assert.assertTrue(_isShow(panelCategoryKey, homePortletId));

		_removeResourcePermission(
			PortletKeys.PORTAL, ActionKeys.VIEW_CONTROL_PANEL);
		_removeResourcePermission(
			portletId, ActionKeys.ACCESS_IN_CONTROL_PANEL);
	}

	private Group _group;

	@Inject
	private GroupLocalService _groupLocalService;

	@Inject
	private PanelAppRegistry _panelAppRegistry;

	@DeleteAfterTestRun
	private Role _role;

	@DeleteAfterTestRun
	private User _user;

	@Inject
	private UserLocalService _userLocalService;

}