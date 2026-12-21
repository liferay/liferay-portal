/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.search.elasticsearch9.internal.upgrade.v1_0_0;

import com.liferay.petra.string.StringPool;
import com.liferay.portal.configuration.persistence.upgrade.ConfigurationUpgradeStepFactory;
import com.liferay.portal.file.install.constants.FileInstallConstants;
import com.liferay.portal.kernel.log.Log;
import com.liferay.portal.kernel.log.LogFactoryUtil;
import com.liferay.portal.kernel.upgrade.UpgradeProcess;
import com.liferay.portal.kernel.upgrade.UpgradeStep;
import com.liferay.portal.kernel.util.GetterUtil;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.search.elasticsearch9.configuration.ElasticsearchConfiguration;
import com.liferay.portal.search.elasticsearch9.configuration.ElasticsearchConnectionConfiguration;

import java.util.Dictionary;
import java.util.Enumeration;

import org.osgi.service.cm.Configuration;
import org.osgi.service.cm.ConfigurationAdmin;

/**
 * @author Bryan Engler
 */
public class Elasticsearch7ConfigurationUpgradeProcess extends UpgradeProcess {

	public Elasticsearch7ConfigurationUpgradeProcess(
		ConfigurationAdmin configurationAdmin,
		ConfigurationUpgradeStepFactory configurationUpgradeStepFactory) {

		_configurationAdmin = configurationAdmin;
		_configurationUpgradeStepFactory = configurationUpgradeStepFactory;
	}

	protected static void updateProperties(
		Dictionary<String, Object> properties) {

		properties.remove("discoveryZenPingUnicastHostsPort");

		Object embeddedHttpPort = properties.remove("embeddedHttpPort");
		String sidecarHttpPort = GetterUtil.getString(
			properties.get("sidecarHttpPort"));

		if ((embeddedHttpPort != null) &&
			sidecarHttpPort.equals(StringPool.BLANK)) {

			properties.put("sidecarHttpPort", String.valueOf(embeddedHttpPort));
		}

		String operationMode = GetterUtil.getString(
			properties.remove("operationMode"));

		if (StringUtil.equals(operationMode, "REMOTE")) {
			if (_log.isWarnEnabled()) {
				_log.warn("The operationMode property is no longer supported");
			}

			Object productionModeEnabled = properties.get(
				"productionModeEnabled");

			if (productionModeEnabled == null) {
				properties.put("productionModeEnabled", Boolean.TRUE);
			}
			else if (!GetterUtil.getBoolean(productionModeEnabled) &&
					 _log.isWarnEnabled()) {

				_log.warn(
					"Preserving existing value of property " +
						"\"productionModeEnabled\" over property " +
							"\"operationMode\" with value \"REMOTE\"");
			}
		}

		Object trackTotalHits = properties.remove("trackTotalHits");

		if ((trackTotalHits != null) &&
			!GetterUtil.getBoolean(trackTotalHits)) {

			int indexMaxResultWindow = GetterUtil.getInteger(
				properties.get("indexMaxResultWindow"));

			if (indexMaxResultWindow > 0) {
				properties.put("trackTotalHitsLimit", indexMaxResultWindow);
			}
		}

		properties.remove("restClientLoggerLevel");
	}

	@Override
	protected void doUpgrade() throws Exception {
		_upgradeElasticsearchConfiguration();
		_upgradeElasticsearchConnectionConfigurations();
	}

	private void _upgradeElasticsearchConfiguration() throws Exception {
		Configuration[] elasticsearch7configurations =
			_configurationAdmin.listConfigurations(
				"(service.pid=" + _CLASS_NAME_ELASTICSEARCH_CONFIGURATION +
					")");

		if (elasticsearch7configurations == null) {
			return;
		}

		if (_log.isWarnEnabled()) {
			_log.warn(
				"Elasticsearch 7 configuration was detected. Attempting to " +
					"migrate properties to Elasticsearch 9. Manual updates " +
						"to the configuration may be required.");
		}

		Configuration elasticsearch7configuration =
			elasticsearch7configurations[0];

		Dictionary<String, Object> elasticsearch7properties =
			elasticsearch7configuration.getProperties();

		updateProperties(elasticsearch7properties);

		UpgradeStep upgradeStep =
			_configurationUpgradeStepFactory.createUpgradeStep(
				_CLASS_NAME_ELASTICSEARCH_CONFIGURATION,
				ElasticsearchConfiguration.class.getName());

		upgradeStep.upgrade();

		Configuration elasticsearch9configuration =
			_configurationAdmin.getConfiguration(
				ElasticsearchConfiguration.class.getName(),
				StringPool.QUESTION);

		Dictionary<String, Object> elasticsearch9properties =
			elasticsearch9configuration.getProperties();

		updateProperties(elasticsearch9properties);

		Enumeration<String> enumeration = elasticsearch7properties.keys();

		while (enumeration.hasMoreElements()) {
			String key = enumeration.nextElement();

			if (key.equals(FileInstallConstants.FELIX_FILE_INSTALL_FILENAME) ||
				key.startsWith("service.")) {

				continue;
			}

			elasticsearch9properties.put(
				key, elasticsearch7properties.get(key));
		}

		elasticsearch9configuration.update(elasticsearch9properties);
	}

	private void _upgradeElasticsearchConnectionConfigurations()
		throws Exception {

		UpgradeStep upgradeStep =
			_configurationUpgradeStepFactory.createUpgradeStep(
				_CLASS_NAME_ELASTICSEARCH_CONNECTION_CONFIGURATION,
				ElasticsearchConnectionConfiguration.class.getName());

		upgradeStep.upgrade();
	}

	private static final String _CLASS_NAME_ELASTICSEARCH_CONFIGURATION =
		"com.liferay.portal.search.elasticsearch7.configuration." +
			"ElasticsearchConfiguration";

	private static final String
		_CLASS_NAME_ELASTICSEARCH_CONNECTION_CONFIGURATION =
			"com.liferay.portal.search.elasticsearch7.configuration." +
				"ElasticsearchConnectionConfiguration";

	private static final Log _log = LogFactoryUtil.getLog(
		Elasticsearch7ConfigurationUpgradeProcess.class);

	private final ConfigurationAdmin _configurationAdmin;
	private final ConfigurationUpgradeStepFactory
		_configurationUpgradeStepFactory;

}