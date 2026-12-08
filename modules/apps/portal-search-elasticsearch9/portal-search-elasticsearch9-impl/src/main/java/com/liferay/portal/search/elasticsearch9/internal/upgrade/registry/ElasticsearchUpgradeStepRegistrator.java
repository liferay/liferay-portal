/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.search.elasticsearch9.internal.upgrade.registry;

import com.liferay.portal.configuration.persistence.upgrade.ConfigurationUpgradeStepFactory;
import com.liferay.portal.search.elasticsearch9.internal.upgrade.v1_0_0.Elasticsearch7ConfigurationUpgradeProcess;
import com.liferay.portal.search.elasticsearch9.internal.upgrade.v1_1_0.Elasticsearch8ConfigurationUpgradeProcess;
import com.liferay.portal.upgrade.registry.UpgradeStepRegistrator;

import org.osgi.service.cm.ConfigurationAdmin;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Bryan Engler
 */
@Component(service = UpgradeStepRegistrator.class)
public class ElasticsearchUpgradeStepRegistrator
	implements UpgradeStepRegistrator {

	@Override
	public void register(Registry registry) {
		registry.registerInitialization();

		registry.register(
			"0.0.1", "1.0.0",
			new Elasticsearch7ConfigurationUpgradeProcess(
				_configurationAdmin, _configurationUpgradeStepFactory));

		registry.register(
			"1.0.0", "1.1.0",
			new Elasticsearch8ConfigurationUpgradeProcess(
				_configurationUpgradeStepFactory));
	}

	@Reference
	private ConfigurationAdmin _configurationAdmin;

	@Reference
	private ConfigurationUpgradeStepFactory _configurationUpgradeStepFactory;

}