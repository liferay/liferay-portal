/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.product.navigation.applications.menu.web.internal.upgrade.registry;

import com.liferay.portal.kernel.service.ResourceActionLocalService;
import com.liferay.portal.upgrade.registry.UpgradeStepRegistrator;
import com.liferay.product.navigation.applications.menu.web.internal.upgrade.v1_0_0.HomeResourcePermissionUpgradeProcess;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Mario Leandro
 */
@Component(service = UpgradeStepRegistrator.class)
public class ProductNavigationApplicationsMenuWebUpgradeStepRegistrator
	implements UpgradeStepRegistrator {

	@Override
	public void register(Registry registry) {
		registry.registerInitialization();

		registry.registerReleaseCreationUpgradeSteps(
			new HomeResourcePermissionUpgradeProcess(
				_resourceActionLocalService));
	}

	@Reference
	private ResourceActionLocalService _resourceActionLocalService;

}