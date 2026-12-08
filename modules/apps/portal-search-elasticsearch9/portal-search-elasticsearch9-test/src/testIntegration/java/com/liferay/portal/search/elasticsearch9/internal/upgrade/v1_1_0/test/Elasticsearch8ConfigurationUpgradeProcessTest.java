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

		configuration = _getConfiguration(
			_PID_ELASTICSEARCH_CONNECTION_CONFIGURATION);

		configuration.delete();
	}

	@Test
	public void testUpgrade() throws Exception {
		_updateConfiguration(
			RandomTestUtil.randomString(),
			_CLASS_NAME_ELASTICSEARCH7_CONFIGURATION);
		_updateConfiguration("beta", _CLASS_NAME_ELASTICSEARCH_CONFIGURATION);

		Configuration configuration =
			_configurationAdmin.getFactoryConfiguration(
				_CLASS_NAME_ELASTICSEARCH_CONNECTION_CONFIGURATION, "remote",
				StringPool.QUESTION);

		configuration.update(
			HashMapDictionaryBuilder.<String, Object>put(
				"connectionId", "remote"
			).put(
				"networkHostAddresses", new String[] {"http://localhost:9201"}
			).build());

		_upgrade(
			_CLASS_NAME_ELASTICSEARCH7_UPGRADE_PROCESS,
			_CLASS_NAME_ELASTICSEARCH8_UPGRADE_PROCESS);

		configuration = _getConfiguration(
			ElasticsearchConfiguration.class.getName());

		Dictionary<String, Object> properties = configuration.getProperties();

		Assert.assertEquals(
			"beta", GetterUtil.getString(properties.get("clusterName")));

		Assert.assertNull(
			_configurationAdmin.listConfigurations(
				StringBundler.concat(
					"(|(service.pid=", _CLASS_NAME_ELASTICSEARCH_CONFIGURATION,
					")(service.factoryPid=",
					_CLASS_NAME_ELASTICSEARCH_CONNECTION_CONFIGURATION, "))")));

		configuration = _getConfiguration(
			_PID_ELASTICSEARCH_CONNECTION_CONFIGURATION);

		properties = configuration.getProperties();

		Assert.assertEquals(
			"remote", GetterUtil.getString(properties.get("connectionId")));
		Assert.assertArrayEquals(
			new String[] {"http://localhost:9201"},
			GetterUtil.getStringValues(properties.get("networkHostAddresses")));
	}

	private Configuration _getConfiguration(String pid) throws Exception {
		return _configurationAdmin.getConfiguration(pid, StringPool.QUESTION);
	}

	private void _updateConfiguration(String clusterName, String pid)
		throws Exception {

		Configuration configuration = _getConfiguration(pid);

		configuration.update(
			HashMapDictionaryBuilder.<String, Object>put(
				"clusterName", clusterName
			).put(
				"productionModeEnabled", Boolean.TRUE
			).build());
	}

	private void _upgrade(String... classNames) throws Exception {
		List<UpgradeStep> upgradeSteps = new ArrayList<>();

		_upgradeStepRegistrator.register(
			(fromSchemaVersionString, toSchemaVersionString,
			 registeredUpgradeSteps) -> {

				for (UpgradeStep upgradeStep : registeredUpgradeSteps) {
					Class<? extends UpgradeStep> clazz = upgradeStep.getClass();

					if (!ArrayUtil.contains(classNames, clazz.getName())) {
						continue;
					}

					upgradeSteps.add(upgradeStep);
				}
			});

		Assert.assertEquals(
			upgradeSteps.toString(), classNames.length, upgradeSteps.size());

		for (UpgradeStep upgradeStep : upgradeSteps) {
			upgradeStep.upgrade();
		}
	}

	private static final String _CLASS_NAME_ELASTICSEARCH_CONFIGURATION =
		"com.liferay.portal.search.elasticsearch8.configuration." +
			"ElasticsearchConfiguration";

	private static final String
		_CLASS_NAME_ELASTICSEARCH_CONNECTION_CONFIGURATION =
			"com.liferay.portal.search.elasticsearch8.configuration." +
				"ElasticsearchConnectionConfiguration";

	private static final String _CLASS_NAME_ELASTICSEARCH7_CONFIGURATION =
		"com.liferay.portal.search.elasticsearch7.configuration." +
			"ElasticsearchConfiguration";

	private static final String _CLASS_NAME_ELASTICSEARCH7_UPGRADE_PROCESS =
		"com.liferay.portal.search.elasticsearch9.internal.upgrade.v1_0_0." +
			"Elasticsearch7ConfigurationUpgradeProcess";

	private static final String _CLASS_NAME_ELASTICSEARCH8_UPGRADE_PROCESS =
		"com.liferay.portal.search.elasticsearch9.internal.upgrade.v1_1_0." +
			"Elasticsearch8ConfigurationUpgradeProcess";

	private static final String _PID_ELASTICSEARCH_CONNECTION_CONFIGURATION =
		ElasticsearchConnectionConfiguration.class.getName() + "~remote";

	@Inject
	private ConfigurationAdmin _configurationAdmin;

	private Dictionary<String, Object> _originalProperties;

	@Inject(
		filter = "component.name=com.liferay.portal.search.elasticsearch9.internal.upgrade.registry.ElasticsearchUpgradeStepRegistrator"
	)
	private UpgradeStepRegistrator _upgradeStepRegistrator;

}