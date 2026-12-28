/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.search.elasticsearch9.internal.upgrade.v1_0_0.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.configuration.test.util.ConfigurationTestUtil;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.upgrade.UpgradeProcess;
import com.liferay.portal.kernel.upgrade.UpgradeStep;
import com.liferay.portal.kernel.util.GetterUtil;
import com.liferay.portal.kernel.util.HashMapDictionaryBuilder;
import com.liferay.portal.search.elasticsearch9.configuration.ElasticsearchConfiguration;
import com.liferay.portal.search.elasticsearch9.configuration.ElasticsearchConnectionConfiguration;
import com.liferay.portal.test.log.LogCapture;
import com.liferay.portal.test.log.LogEntry;
import com.liferay.portal.test.log.LoggerTestUtil;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.upgrade.registry.UpgradeStepRegistrator;

import java.util.Dictionary;
import java.util.List;
import java.util.Objects;

import org.apache.felix.cm.PersistenceManager;

import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

import org.osgi.service.cm.Configuration;
import org.osgi.service.cm.ConfigurationAdmin;

/**
 * @author Bryan Engler
 */
@RunWith(Arquillian.class)
public class Elasticsearch7ConfigurationUpgradeProcessTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new LiferayIntegrationTestRule();

	@Before
	public void setUp() throws Exception {
		Configuration configuration = _getConfiguration(
			_CLASS_NAME_ELASTICSEARCH_7_CONFIGURATION);

		ConfigurationTestUtil.saveConfiguration(
			configuration,
			HashMapDictionaryBuilder.putAll(
				configuration.getProperties()
			).put(
				"clusterName", "alpha"
			).put(
				"discoveryZenPingUnicastHostsPort", "9300-9400"
			).put(
				"embeddedHttpPort", 9202
			).put(
				"operationMode", "REMOTE"
			).put(
				"restClientLoggerLevel", "ERROR"
			).put(
				"trackTotalHits", Boolean.TRUE
			).build());

		configuration = _configurationAdmin.getFactoryConfiguration(
			_CLASS_NAME_ELASTICSEARCH_7_CONNECTION_CONFIGURATION,
			_CONNECTION_ID, StringPool.QUESTION);

		ConfigurationTestUtil.saveConfiguration(
			configuration,
			HashMapDictionaryBuilder.<String, Object>put(
				"connectionId", _CONNECTION_ID
			).put(
				"networkHostAddresses", new String[] {_NETWORK_HOST_ADDRESS}
			).build());

		configuration = _getConfiguration(
			ElasticsearchConfiguration.class.getName());

		_originalProperties = configuration.getProperties();

		configuration.update(
			HashMapDictionaryBuilder.putAll(
				configuration.getProperties()
			).put(
				"clusterName", "alpha"
			).put(
				"discoveryZenPingUnicastHostsPort", "9300-9400"
			).put(
				"embeddedHttpPort", 9202
			).put(
				"operationMode", "REMOTE"
			).put(
				"restClientLoggerLevel", "ERROR"
			).put(
				"trackTotalHits", Boolean.TRUE
			).build());
	}

	@After
	public void tearDown() throws Exception {
		Configuration[] configurations = _configurationAdmin.listConfigurations(
			StringBundler.concat(
				"(|(service.pid=",
				_CLASS_NAME_ELASTICSEARCH_7_CONNECTION_CONFIGURATION, "~",
				_CONNECTION_ID, ")(service.pid=",
				ElasticsearchConnectionConfiguration.class.getName(), "~",
				_CONNECTION_ID, "))"));

		if (configurations != null) {
			for (Configuration configuration : configurations) {
				configuration.delete();
			}
		}

		ConfigurationTestUtil.saveConfiguration(
			ElasticsearchConfiguration.class.getName(), _originalProperties);
	}

	@Test
	public void testUpgrade() throws Exception {
		UpgradeProcess upgradeProcess = _getUpgradeProcess();

		try (LogCapture logCapture = LoggerTestUtil.configureLog4JLogger(
				_CLASS_NAME_UPGRADE_PROCESS, LoggerTestUtil.WARN)) {

			upgradeProcess.upgrade();

			List<LogEntry> logEntries = logCapture.getLogEntries();

			LogEntry logEntry = logEntries.get(0);

			String logEntryMessage = logEntry.getMessage();

			Assert.assertTrue(
				logEntryMessage.contains(
					"Elasticsearch 7 configuration was detected. Attempting " +
						"to migrate properties to Elasticsearch 9."));
		}

		Configuration configuration = _getConfiguration(
			ElasticsearchConfiguration.class.getName());

		Dictionary<String, Object> properties = configuration.getProperties();

		Assert.assertEquals(
			"alpha", GetterUtil.getString(properties.get("clusterName")));
		Assert.assertNull(properties.get("discoveryZenPingUnicastHostsPort"));
		Assert.assertNull(properties.get("embeddedHttpPort"));
		Assert.assertNull(properties.get("operationMode"));
		Assert.assertEquals(
			Boolean.TRUE,
			GetterUtil.getBoolean(properties.get("productionModeEnabled")));
		Assert.assertNull(properties.get("restClientLoggerLevel"));
		Assert.assertEquals(
			9202, GetterUtil.getInteger(properties.get("sidecarHttpPort")));
		Assert.assertNull(properties.get("trackTotalHits"));

		configuration = _getConfiguration(
			ElasticsearchConnectionConfiguration.class.getName() + "~" +
				_CONNECTION_ID);

		properties = configuration.getProperties();

		Assert.assertEquals(
			_CONNECTION_ID,
			GetterUtil.getString(properties.get("connectionId")));
		Assert.assertArrayEquals(
			new String[] {_NETWORK_HOST_ADDRESS},
			GetterUtil.getStringValues(properties.get("networkHostAddresses")));

		Assert.assertNull(
			_configurationAdmin.listConfigurations(
				"(service.factoryPid=" +
					_CLASS_NAME_ELASTICSEARCH_7_CONNECTION_CONFIGURATION +
						")"));

		upgradeProcess.upgrade();

		Assert.assertFalse(
			_persistenceManager.exists(
				_CLASS_NAME_ELASTICSEARCH_7_CONFIGURATION));
	}

	private Configuration _getConfiguration(String className) throws Exception {
		return _configurationAdmin.getConfiguration(
			className, StringPool.QUESTION);
	}

	private UpgradeProcess _getUpgradeProcess() {
		UpgradeProcess[] upgradeProcesses = new UpgradeProcess[1];

		_upgradeStepRegistrator.register(
			(fromSchemaVersionString, toSchemaVersionString, upgradeSteps) -> {
				for (UpgradeStep upgradeStep : upgradeSteps) {
					Class<? extends UpgradeStep> clazz = upgradeStep.getClass();

					if (Objects.equals(
							clazz.getName(), _CLASS_NAME_UPGRADE_PROCESS)) {

						upgradeProcesses[0] = (UpgradeProcess)upgradeStep;

						break;
					}
				}
			});

		return upgradeProcesses[0];
	}

	private static final String _CLASS_NAME_ELASTICSEARCH_7_CONFIGURATION =
		"com.liferay.portal.search.elasticsearch7.configuration." +
			"ElasticsearchConfiguration";

	private static final String
		_CLASS_NAME_ELASTICSEARCH_7_CONNECTION_CONFIGURATION =
			"com.liferay.portal.search.elasticsearch7.configuration." +
				"ElasticsearchConnectionConfiguration";

	private static final String _CLASS_NAME_UPGRADE_PROCESS =
		"com.liferay.portal.search.elasticsearch9.internal.upgrade.v1_0_0." +
			"Elasticsearch7ConfigurationUpgradeProcess";

	private static final String _CONNECTION_ID = RandomTestUtil.randomString();

	private static final String _NETWORK_HOST_ADDRESS = "http://localhost:9201";

	@Inject
	private ConfigurationAdmin _configurationAdmin;

	private Dictionary<String, Object> _originalProperties;

	@Inject
	private PersistenceManager _persistenceManager;

	@Inject(
		filter = "component.name=com.liferay.portal.search.elasticsearch9.internal.upgrade.registry.ElasticsearchUpgradeStepRegistrator"
	)
	private UpgradeStepRegistrator _upgradeStepRegistrator;

}