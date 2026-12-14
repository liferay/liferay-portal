/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.product.navigation.applications.menu.web.internal.upgrade.registry.test;

import com.liferay.application.list.constants.ApplicationsMenuPortletKeys;
import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.portal.kernel.cache.MultiVMPool;
import com.liferay.portal.kernel.model.ResourceConstants;
import com.liferay.portal.kernel.model.Role;
import com.liferay.portal.kernel.model.role.RoleConstants;
import com.liferay.portal.kernel.security.permission.ActionKeys;
import com.liferay.portal.kernel.service.ResourcePermissionLocalService;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.RoleTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.upgrade.UpgradeStep;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.upgrade.registry.UpgradeStepRegistrator;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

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
public class ProductNavigationApplicationsMenuUpgradeStepRegistratorTest {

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
		_addResourcePermissions(ApplicationsMenuPortletKeys.APPLICATIONS_HOME);
		_addResourcePermissions(ApplicationsMenuPortletKeys.COMMERCE_HOME);
		_addResourcePermissions(
			ApplicationsMenuPortletKeys.CONTROL_PANEL_HOME);

		List<UpgradeStep> upgradeSteps = new ArrayList<>();

		_upgradeStepRegistrator.register(
			new UpgradeStepRegistrator.Registry() {

				@Override
				public void register(
					String fromSchemaVersionString,
					String toSchemaVersionString,
					UpgradeStep... schemaUpgradeSteps) {
				}

				@Override
				public void registerReleaseCreationUpgradeSteps(
					UpgradeStep... releaseCreationUpgradeSteps) {

					Collections.addAll(
						upgradeSteps, releaseCreationUpgradeSteps);
				}

			});

		UpgradeStep upgradeStep = upgradeSteps.get(0);

		upgradeStep.upgrade();

		Assert.assertEquals(upgradeSteps.toString(), 1, upgradeSteps.size());

		_multiVMPool.clear();

		_assertResourcePermissionsRemoved(
			ApplicationsMenuPortletKeys.APPLICATIONS_HOME);
		_assertResourcePermissionsRemoved(
			ApplicationsMenuPortletKeys.COMMERCE_HOME);
		_assertResourcePermissionsRemoved(
			ApplicationsMenuPortletKeys.CONTROL_PANEL_HOME);
	}

	private void _addResourcePermission(String name, String actionId)
		throws Exception {

		RoleTestUtil.addResourcePermission(
			_role, name, ResourceConstants.SCOPE_COMPANY,
			String.valueOf(TestPropsValues.getCompanyId()), actionId);
	}

	private void _addResourcePermissions(String name) throws Exception {
		_addResourcePermission(name, ActionKeys.ACCESS_IN_CONTROL_PANEL);
		_addResourcePermission(name, ActionKeys.VIEW);
	}

	private void _assertResourcePermissionsRemoved(String name)
		throws Exception {

		Assert.assertFalse(
			_hasResourcePermission(name, ActionKeys.ACCESS_IN_CONTROL_PANEL));
		Assert.assertFalse(_hasResourcePermission(name, ActionKeys.VIEW));
	}

	private boolean _hasResourcePermission(String name, String actionId)
		throws Exception {

		return _resourcePermissionLocalService.hasResourcePermission(
			TestPropsValues.getCompanyId(), name,
			ResourceConstants.SCOPE_COMPANY,
			String.valueOf(TestPropsValues.getCompanyId()), _role.getRoleId(),
			actionId);
	}

	@Inject
	private MultiVMPool _multiVMPool;

	@Inject
	private ResourcePermissionLocalService _resourcePermissionLocalService;

	private Role _role;

	@Inject(
		filter = "component.name=com.liferay.product.navigation.applications.menu.web.internal.upgrade.registry.ProductNavigationApplicationsMenuUpgradeStepRegistrator"
	)
	private UpgradeStepRegistrator _upgradeStepRegistrator;

}