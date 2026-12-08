/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.search.elasticsearch9.internal.upgrade.v1_1_0;

import com.liferay.portal.configuration.persistence.upgrade.ConfigurationUpgradeStepFactory;
import com.liferay.portal.kernel.upgrade.UpgradeProcess;
import com.liferay.portal.kernel.upgrade.UpgradeStep;
import com.liferay.portal.search.elasticsearch9.configuration.ElasticsearchConfiguration;
import com.liferay.portal.search.elasticsearch9.configuration.ElasticsearchConnectionConfiguration;

/**
 * @author Joshua Cords
 */
public class Elasticsearch8ConfigurationUpgradeProcess extends UpgradeProcess {

	public Elasticsearch8ConfigurationUpgradeProcess(
		ConfigurationUpgradeStepFactory configurationUpgradeStepFactory) {

		_configurationUpgradeStepFactory = configurationUpgradeStepFactory;
	}

	@Override
	protected void doUpgrade() throws Exception {
		UpgradeStep upgradeStep =
			_configurationUpgradeStepFactory.createUpgradeStep(
				_CLASS_NAME_ELASTICSEARCH_CONFIGURATION,
				ElasticsearchConfiguration.class.getName());

		upgradeStep.upgrade();

		upgradeStep = _configurationUpgradeStepFactory.createUpgradeStep(
			_CLASS_NAME_ELASTICSEARCH_CONNECTION_CONFIGURATION,
			ElasticsearchConnectionConfiguration.class.getName());

		upgradeStep.upgrade();
	}

	private static final String _CLASS_NAME_ELASTICSEARCH_CONFIGURATION =
		"com.liferay.portal.search.elasticsearch8.configuration." +
			"ElasticsearchConfiguration";

	private static final String
		_CLASS_NAME_ELASTICSEARCH_CONNECTION_CONFIGURATION =
			"com.liferay.portal.search.elasticsearch8.configuration." +
				"ElasticsearchConnectionConfiguration";

	private final ConfigurationUpgradeStepFactory
		_configurationUpgradeStepFactory;

}