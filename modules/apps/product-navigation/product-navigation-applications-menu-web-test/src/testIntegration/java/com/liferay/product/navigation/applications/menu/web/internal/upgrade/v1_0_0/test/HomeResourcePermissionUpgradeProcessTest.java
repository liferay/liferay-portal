/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.product.navigation.applications.menu.web.internal.upgrade.v1_0_0.test;

import com.liferay.application.list.constants.ApplicationsMenuPortletKeys;
import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.portal.kernel.cache.MultiVMPool;
import com.liferay.portal.kernel.model.ResourceConstants;
import com.liferay.portal.kernel.model.Role;
import com.liferay.portal.kernel.model.role.RoleConstants;
import com.liferay.portal.kernel.security.permission.ActionKeys;
import com.liferay.portal.kernel.service.ResourcePermissionLocalService;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.rule.DeleteAfterTestRun;
import com.liferay.portal.kernel.test.util.RoleTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.upgrade.UpgradeProcess;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.upgrade.registry.UpgradeStepRegistrator;
import com.liferay.portal.upgrade.test.util.UpgradeTestUtil;

import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Mario Leandro
 */
@RunWith(Arquillian.class)
public class HomeResourcePermissionUpgradeProcessTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new LiferayIntegrationTestRule();

	@Before
	public void setUp() throws Exception {
		_role = RoleTestUtil.addRole(RoleConstants.TYPE_REGULAR);
	}

	@Test
	public void testUpgrade() throws Exception {
		for (String name : _HOME_PORTLET_IDS) {
			_addResourcePermission(name, ActionKeys.ACCESS_IN_CONTROL_PANEL);
			_addResourcePermission(name, ActionKeys.VIEW);
		}

		UpgradeProcess upgradeProcess = UpgradeTestUtil.getUpgradeStep(
			_upgradeStepRegistrator,
			"com.liferay.product.navigation.applications.menu.web.internal." +
				"upgrade.v1_0_0.HomeResourcePermissionUpgradeProcess");

		upgradeProcess.upgrade();

		_multiVMPool.clear();

		for (String name : _HOME_PORTLET_IDS) {
			Assert.assertFalse(
				_hasResourcePermission(
					name, ActionKeys.ACCESS_IN_CONTROL_PANEL));
			Assert.assertTrue(_hasResourcePermission(name, ActionKeys.VIEW));
		}
	}

	private void _addResourcePermission(String name, String actionId)
		throws Exception {

		RoleTestUtil.addResourcePermission(
			_role, name, ResourceConstants.SCOPE_COMPANY,
			String.valueOf(TestPropsValues.getCompanyId()), actionId);
	}

	private boolean _hasResourcePermission(String name, String actionId)
		throws Exception {

		return _resourcePermissionLocalService.hasResourcePermission(
			TestPropsValues.getCompanyId(), name,
			ResourceConstants.SCOPE_COMPANY,
			String.valueOf(TestPropsValues.getCompanyId()), _role.getRoleId(),
			actionId);
	}

	private static final String[] _HOME_PORTLET_IDS = {
		ApplicationsMenuPortletKeys.APPLICATIONS_HOME,
		ApplicationsMenuPortletKeys.COMMERCE_HOME,
		ApplicationsMenuPortletKeys.CONTROL_PANEL_HOME
	};

	@Inject
	private MultiVMPool _multiVMPool;

	@Inject
	private ResourcePermissionLocalService _resourcePermissionLocalService;

	@DeleteAfterTestRun
	private Role _role;

	@Inject(
		filter = "component.name=com.liferay.product.navigation.applications.menu.web.internal.upgrade.registry.ProductNavigationApplicationsMenuWebUpgradeStepRegistrator"
	)
	private UpgradeStepRegistrator _upgradeStepRegistrator;

}