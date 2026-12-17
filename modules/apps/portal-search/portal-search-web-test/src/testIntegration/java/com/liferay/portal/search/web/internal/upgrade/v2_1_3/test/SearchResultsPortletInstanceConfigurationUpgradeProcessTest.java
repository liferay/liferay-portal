/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.search.web.internal.upgrade.v2_1_3.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.configuration.test.util.ConfigurationTestUtil;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.upgrade.UpgradeProcess;
import com.liferay.portal.kernel.util.HashMapDictionaryBuilder;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.upgrade.registry.UpgradeStepRegistrator;
import com.liferay.portal.upgrade.test.util.UpgradeTestUtil;

import java.util.Dictionary;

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
 * @author Olivia Yu
 */
@RunWith(Arquillian.class)
public class SearchResultsPortletInstanceConfigurationUpgradeProcessTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new LiferayIntegrationTestRule();

	@Before
	public void setUp() throws Exception {
		Configuration configuration = _configurationAdmin.getConfiguration(
			_PID, StringPool.QUESTION);

		_systemProperties = configuration.getProperties();

		_upgradeProcess = UpgradeTestUtil.getUpgradeStep(
			_upgradeStepRegistrator,
			"com.liferay.portal.search.web.internal.upgrade.v2_1_3." +
				"SearchResultsPortletInstanceConfigurationUpgradeProcess");
	}

	@After
	public void tearDown() throws Exception {
		ConfigurationTestUtil.deleteConfiguration(_companyPID);

		if (_systemProperties == null) {
			ConfigurationTestUtil.deleteConfiguration(_PID);
		}
		else {
			ConfigurationTestUtil.saveConfiguration(_PID, _systemProperties);
		}
	}

	@Test
	public void testUpgrade() throws Exception {
		String companyDisplayStyle = RandomTestUtil.randomString();

		_companyPID = ConfigurationTestUtil.createFactoryConfiguration(
			_PID + ".scoped", StringPool.QUESTION,
			HashMapDictionaryBuilder.<String, Object>put(
				"companyId", TestPropsValues.getCompanyId()
			).put(
				"displayStyle", companyDisplayStyle
			).put(
				"limitResultCountAccuracy", true
			).build());

		String systemDisplayStyle = RandomTestUtil.randomString();

		ConfigurationTestUtil.saveConfiguration(
			_PID,
			HashMapDictionaryBuilder.<String, Object>put(
				"displayStyle", systemDisplayStyle
			).put(
				"limitResultCountAccuracy", false
			).build());

		_upgradeProcess.upgrade();

		Dictionary<String, Object> companyProperties = _getProperties(
			_companyPID);

		Assert.assertEquals(
			companyDisplayStyle, companyProperties.get("displayStyle"));
		Assert.assertNull(companyProperties.get("limitResultCountAccuracy"));

		Dictionary<String, Object> systemProperties = _getProperties(_PID);

		Assert.assertEquals(
			systemDisplayStyle, systemProperties.get("displayStyle"));
		Assert.assertNull(systemProperties.get("limitResultCountAccuracy"));
	}

	private Dictionary<String, Object> _getProperties(String pid)
		throws Exception {

		Configuration configuration = _configurationAdmin.getConfiguration(
			pid, StringPool.QUESTION);

		return configuration.getProperties();
	}

	private static final String _PID =
		"com.liferay.portal.search.web.internal.search.results.configuration." +
			"SearchResultsPortletInstanceConfiguration";

	private String _companyPID;

	@Inject
	private ConfigurationAdmin _configurationAdmin;

	private Dictionary<String, Object> _systemProperties;
	private UpgradeProcess _upgradeProcess;

	@Inject(
		filter = "component.name=com.liferay.portal.search.web.internal.upgrade.registry.SearchWebUpgradeStepRegistrator"
	)
	private UpgradeStepRegistrator _upgradeStepRegistrator;

}