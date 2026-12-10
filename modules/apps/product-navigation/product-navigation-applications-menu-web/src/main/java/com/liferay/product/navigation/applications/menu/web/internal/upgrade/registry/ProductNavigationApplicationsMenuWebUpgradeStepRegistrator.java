/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.product.navigation.applications.menu.web.internal.upgrade.registry;

import com.liferay.application.list.constants.ApplicationsMenuPortletKeys;
import com.liferay.petra.string.StringBundler;
import com.liferay.portal.kernel.upgrade.DummyUpgradeStep;
import com.liferay.portal.kernel.upgrade.UpgradeProcessFactory;
import com.liferay.portal.upgrade.registry.UpgradeStepRegistrator;

import org.osgi.service.component.annotations.Component;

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
			UpgradeProcessFactory.runSQL(
				StringBundler.concat(
					"delete from ResourcePermission where name in ('",
					ApplicationsMenuPortletKeys.APPLICATIONS_HOME, "', '",
					ApplicationsMenuPortletKeys.COMMERCE_HOME, "', '",
					ApplicationsMenuPortletKeys.CONTROL_PANEL_HOME, "')")));

		registry.register("0.0.1", "1.0.0", new DummyUpgradeStep());
	}

}