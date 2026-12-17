/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.vulcan.internal.configuration.persistence.listener.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.configuration.metatype.annotations.ExtendedObjectClassDefinition;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.util.HashMapDictionaryBuilder;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;

import java.util.ArrayList;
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
 * @author Carlos Correa
 */
@RunWith(Arquillian.class)
public class VulcanCompanyConfigurationModelListenerTest {

	@ClassRule
	@Rule
	public static final LiferayIntegrationTestRule liferayIntegrationTestRule =
		new LiferayIntegrationTestRule();

	@Before
	public void setUp() {
		_path = StringPool.SLASH + RandomTestUtil.randomString();
	}

	@After
	public void tearDown() throws Exception {
		Configuration[] configurations = _configurationAdmin.listConfigurations(
			"(path=" + _path + "*)");

		if (configurations == null) {
			return;
		}

		for (Configuration configuration : configurations) {
			configuration.delete();
		}
	}

	@Test
	public void testOnBeforeSave() throws Exception {
		_addConfiguration(
			_FACTORY_PID_COMPANY, TestPropsValues.getCompanyId(), _path);

		Configuration systemConfiguration = _addConfiguration(
			_FACTORY_PID_SYSTEM, null, _path);

		Configuration companyConfiguration = _addConfiguration(
			_FACTORY_PID_COMPANY, TestPropsValues.getCompanyId(), _path);

		_assertConfigurations(_FACTORY_PID_COMPANY, companyConfiguration);

		_assertConfigurations(_FACTORY_PID_SYSTEM, systemConfiguration);
	}

	@Test
	public void testOnBeforeSaveWithPathContainingWildcard() throws Exception {
		Configuration configuration1 = _addConfiguration(
			_FACTORY_PID_COMPANY, TestPropsValues.getCompanyId(), _path);
		Configuration configuration2 = _addConfiguration(
			_FACTORY_PID_COMPANY, TestPropsValues.getCompanyId(),
			_path + StringPool.STAR);

		_assertConfigurations(
			_FACTORY_PID_COMPANY, configuration1, configuration2);
	}

	@Test
	public void testOnBeforeSaveWithoutCompanyId() throws Exception {
		_addConfiguration(_FACTORY_PID_SYSTEM, null, _path);

		Configuration systemConfiguration = _addConfiguration(
			_FACTORY_PID_SYSTEM, null, _path);

		_assertConfigurations(_FACTORY_PID_SYSTEM, systemConfiguration);

		Configuration companyConfiguration = _addConfiguration(
			_FACTORY_PID_COMPANY, null, _path);

		_assertConfigurations(_FACTORY_PID_COMPANY, companyConfiguration);

		_assertConfigurations(_FACTORY_PID_SYSTEM, systemConfiguration);
	}

	private Configuration _addConfiguration(
			String factoryPid, Long companyId, String path)
		throws Exception {

		Configuration configuration =
			_configurationAdmin.createFactoryConfiguration(
				factoryPid, StringPool.QUESTION);

		configuration.update(
			HashMapDictionaryBuilder.<String, Object>put(
				ExtendedObjectClassDefinition.Scope.COMPANY.getPropertyKey(),
				() -> companyId
			).put(
				"path", path
			).build());

		return configuration;
	}

	private void _assertConfigurations(
			String factoryPid, Configuration... expectedConfigurations)
		throws Exception {

		List<String> expectedPids = new ArrayList<>();

		for (Configuration expectedConfiguration : expectedConfigurations) {
			expectedPids.add(expectedConfiguration.getPid());
		}

		expectedPids.sort(null);

		List<String> actualPids = new ArrayList<>();

		Configuration[] configurations = _configurationAdmin.listConfigurations(
			StringBundler.concat(
				"(&(path=", _path, "*)(service.factoryPid=", factoryPid, "))"));

		if (configurations != null) {
			for (Configuration configuration : configurations) {
				actualPids.add(configuration.getPid());
			}
		}

		actualPids.sort(null);

		Assert.assertEquals(expectedPids, actualPids);
	}

	private static final String _FACTORY_PID_COMPANY =
		"com.liferay.portal.vulcan.internal.configuration." +
			"VulcanCompanyConfiguration";

	private static final String _FACTORY_PID_SYSTEM =
		"com.liferay.portal.vulcan.internal.configuration.VulcanConfiguration";

	@Inject
	private ConfigurationAdmin _configurationAdmin;

	private String _path;

}