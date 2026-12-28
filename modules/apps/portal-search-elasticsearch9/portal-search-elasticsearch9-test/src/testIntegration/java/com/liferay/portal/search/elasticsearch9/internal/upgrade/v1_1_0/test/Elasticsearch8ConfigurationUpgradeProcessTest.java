/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.search.elasticsearch9.internal.upgrade.v1_1_0.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.upgrade.UpgradeStep;
import com.liferay.portal.kernel.util.ArrayUtil;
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

import java.util.ArrayList;
import java.util.Dictionary;
import java.util.List;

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
 * @author Joshua Cords
 */
@RunWith(Arquillian.class)
public class Elasticsearch8ConfigurationUpgradeProcessTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new LiferayIntegrationTestRule();

	@Before
	public void setUp() throws Exception {
		Configuration configuration = _getConfiguration(
			ElasticsearchConfiguration.class.getName());

		_originalProperties = configuration.getProperties();

		_updateConfiguration(
			_CLUSTER_NAME, _CLASS_NAME_ELASTICSEARCH_8_CONFIGURATION);
		_updateConnectionConfiguration(
			_CLASS_NAME_ELASTICSEARCH_8_CONNECTION_CONFIGURATION,
			_NETWORK_HOST_ADDRESS);
	}

	@After
	public void tearDown() throws Exception {
		Configuration configuration = _getConfiguration(
			ElasticsearchConfiguration.class.getName());

		if (_originalProperties == null) {
			configuration.delete();
		}
		else {
			configuration.update(_originalProperties);
		}

		Configuration[] configurations = _configurationAdmin.listConfigurations(
			StringBundler.concat(
				"(|(service.pid=", _CLASS_NAME_ELASTICSEARCH_7_CONFIGURATION,
				")(service.pid=",
				_CLASS_NAME_ELASTICSEARCH_7_CONNECTION_CONFIGURATION, "~",
				_CONNECTION_ID, ")(service.pid=",
				_CLASS_NAME_ELASTICSEARCH_8_CONFIGURATION, ")(service.pid=",
				_CLASS_NAME_ELASTICSEARCH_8_CONNECTION_CONFIGURATION, "~",
				_CONNECTION_ID, ")(service.pid=",
				ElasticsearchConnectionConfiguration.class.getName(), "~",
				_CONNECTION_ID, "))"));

		if (configurations == null) {
			return;
		}

		for (Configuration curConfiguration : configurations) {
			curConfiguration.delete();
		}
	}

	@Test
	public void testUpgrade() throws Exception {
		_upgrade(_CLASS_NAME_ELASTICSEARCH_8_UPGRADE_PROCESS);

		_assertConfigurations();
	}

	@Test
	public void testUpgradeWithElasticsearch7Configuration() throws Exception {
		_updateConfiguration(
			RandomTestUtil.randomString(),
			_CLASS_NAME_ELASTICSEARCH_7_CONFIGURATION);
		_updateConnectionConfiguration(
			_CLASS_NAME_ELASTICSEARCH_7_CONNECTION_CONFIGURATION,
			"http://localhost:9202");

		try (LogCapture logCapture = LoggerTestUtil.configureLog4JLogger(
				_CLASS_NAME_ELASTICSEARCH_7_UPGRADE_PROCESS,
				LoggerTestUtil.WARN)) {

			_upgrade(
				_CLASS_NAME_ELASTICSEARCH_7_UPGRADE_PROCESS,
				_CLASS_NAME_ELASTICSEARCH_8_UPGRADE_PROCESS);

			List<LogEntry> logEntries = logCapture.getLogEntries();

			LogEntry logEntry = logEntries.get(0);

			Assert.assertEquals(
				"Elasticsearch 7 configuration was detected. Attempting to " +
					"migrate properties to Elasticsearch 9. Manual updates " +
						"to the configuration may be required.",
				logEntry.getMessage());
			Assert.assertEquals(LoggerTestUtil.WARN, logEntry.getPriority());
			Assert.assertNull(logEntry.getThrowable());

			Assert.assertEquals(logEntries.toString(), 1, logEntries.size());
		}

		_assertConfigurations();
	}

	private void _assertConfigurations() throws Exception {
		Configuration configuration = _getConfiguration(
			ElasticsearchConfiguration.class.getName());

		Dictionary<String, Object> properties = configuration.getProperties();

		Assert.assertEquals(
			_CLUSTER_NAME, GetterUtil.getString(properties.get("clusterName")));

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
				StringBundler.concat(
					"(|(service.factoryPid=",
					_CLASS_NAME_ELASTICSEARCH_7_CONNECTION_CONFIGURATION,
					")(service.factoryPid=",
					_CLASS_NAME_ELASTICSEARCH_8_CONNECTION_CONFIGURATION,
					")(service.pid=", _CLASS_NAME_ELASTICSEARCH_7_CONFIGURATION,
					")(service.pid=", _CLASS_NAME_ELASTICSEARCH_8_CONFIGURATION,
					"))")));
	}

	private Configuration _getConfiguration(String pid) throws Exception {
		return _configurationAdmin.getConfiguration(pid, StringPool.QUESTION);
	}

	private Object _getOriginalProperty(String key) {
		if (_originalProperties == null) {
			return null;
		}

		return _originalProperties.get(key);
	}

	private void _updateConfiguration(String clusterName, String pid)
		throws Exception {

		Configuration configuration = _getConfiguration(pid);

		configuration.update(
			HashMapDictionaryBuilder.<String, Object>put(
				"clusterName", clusterName
			).put(
				"networkHostAddresses",
				() -> _getOriginalProperty("networkHostAddresses")
			).put(
				"productionModeEnabled",
				() -> _getOriginalProperty("productionModeEnabled")
			).build());
	}

	private void _updateConnectionConfiguration(
			String factoryPid, String networkHostAddress)
		throws Exception {

		Configuration configuration =
			_configurationAdmin.getFactoryConfiguration(
				factoryPid, _CONNECTION_ID, StringPool.QUESTION);

		configuration.update(
			HashMapDictionaryBuilder.<String, Object>put(
				"connectionId", _CONNECTION_ID
			).put(
				"networkHostAddresses", new String[] {networkHostAddress}
			).build());
	}

	private void _upgrade(String... classNames) throws Exception {
		List<UpgradeStep> filteredUpgradeSteps = new ArrayList<>();

		_upgradeStepRegistrator.register(
			(fromSchemaVersionString, toSchemaVersionString, upgradeSteps) -> {
				for (UpgradeStep upgradeStep : upgradeSteps) {
					Class<? extends UpgradeStep> clazz = upgradeStep.getClass();

					if (!ArrayUtil.contains(classNames, clazz.getName())) {
						continue;
					}

					filteredUpgradeSteps.add(upgradeStep);
				}
			});

		Assert.assertEquals(
			filteredUpgradeSteps.toString(), classNames.length,
			filteredUpgradeSteps.size());

		for (UpgradeStep upgradeStep : filteredUpgradeSteps) {
			upgradeStep.upgrade();
		}
	}

	private static final String _CLASS_NAME_ELASTICSEARCH_7_CONFIGURATION =
		"com.liferay.portal.search.elasticsearch7.configuration." +
			"ElasticsearchConfiguration";

	private static final String
		_CLASS_NAME_ELASTICSEARCH_7_CONNECTION_CONFIGURATION =
			"com.liferay.portal.search.elasticsearch7.configuration." +
				"ElasticsearchConnectionConfiguration";

	private static final String _CLASS_NAME_ELASTICSEARCH_7_UPGRADE_PROCESS =
		"com.liferay.portal.search.elasticsearch9.internal.upgrade.v1_0_0." +
			"Elasticsearch7ConfigurationUpgradeProcess";

	private static final String _CLASS_NAME_ELASTICSEARCH_8_CONFIGURATION =
		"com.liferay.portal.search.elasticsearch8.configuration." +
			"ElasticsearchConfiguration";

	private static final String
		_CLASS_NAME_ELASTICSEARCH_8_CONNECTION_CONFIGURATION =
			"com.liferay.portal.search.elasticsearch8.configuration." +
				"ElasticsearchConnectionConfiguration";

	private static final String _CLASS_NAME_ELASTICSEARCH_8_UPGRADE_PROCESS =
		"com.liferay.portal.search.elasticsearch9.internal.upgrade.v1_1_0." +
			"Elasticsearch8ConfigurationUpgradeProcess";

	private static final String _CLUSTER_NAME = RandomTestUtil.randomString();

	private static final String _CONNECTION_ID = RandomTestUtil.randomString();

	private static final String _NETWORK_HOST_ADDRESS = "http://localhost:9201";

	@Inject
	private ConfigurationAdmin _configurationAdmin;

	private Dictionary<String, Object> _originalProperties;

	@Inject(
		filter = "component.name=com.liferay.portal.search.elasticsearch9.internal.upgrade.registry.ElasticsearchUpgradeStepRegistrator"
	)
	private UpgradeStepRegistrator _upgradeStepRegistrator;

}