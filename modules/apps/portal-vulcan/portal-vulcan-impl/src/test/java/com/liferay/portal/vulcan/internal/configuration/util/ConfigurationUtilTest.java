/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.vulcan.internal.configuration.util;

import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.model.Company;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.util.HashMapDictionaryBuilder;
import com.liferay.portal.kernel.util.ProxyUtil;
import com.liferay.portal.test.rule.LiferayUnitTestRule;
import com.liferay.portal.vulcan.internal.configuration.VulcanCompanyConfiguration;
import com.liferay.portal.vulcan.internal.configuration.VulcanConfiguration;

import java.util.Collections;
import java.util.Dictionary;
import java.util.Set;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

import org.osgi.service.cm.Configuration;
import org.osgi.service.cm.ConfigurationAdmin;

/**
 * @author Shuyang Zhou
 */
public class ConfigurationUtilTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Test
	public void testGetExcludedOperationIds() {
		Configuration systemConfiguration = _createConfiguration(
			"getSystem", VulcanConfiguration.class);

		Assert.assertEquals(
			Collections.singleton("getCompany"),
			_getExcludedOperationIds(
				systemConfiguration,
				_createConfiguration(
					"getCompany", VulcanCompanyConfiguration.class)));
		Assert.assertEquals(
			Collections.singleton("getSystem"),
			_getExcludedOperationIds(systemConfiguration));

		Assert.assertEquals(
			Collections.emptySet(),
			_getExcludedOperationIds(
				_createConfiguration(
					StringPool.BLANK, VulcanConfiguration.class)));

		long companyId = RandomTestUtil.randomLong();
		String path = RandomTestUtil.randomString();

		Assert.assertEquals(
			Collections.emptySet(), _getExcludedOperationIds(companyId, path));
		Assert.assertEquals(
			Collections.emptySet(),
			_getExcludedOperationIds(companyId, path, systemConfiguration));

		ConfigurationUtil.clearCache(RandomTestUtil.randomString());

		Assert.assertEquals(
			Collections.emptySet(),
			_getExcludedOperationIds(companyId, path, systemConfiguration));

		ConfigurationUtil.clearCache(path);

		Assert.assertEquals(
			Collections.singleton("getSystem"),
			_getExcludedOperationIds(companyId, path, systemConfiguration));

		Configuration companyConfiguration = _createConfiguration(
			"getCompany", VulcanCompanyConfiguration.class);

		Assert.assertEquals(
			Collections.singleton("getSystem"),
			_getExcludedOperationIds(
				companyId, path, systemConfiguration, companyConfiguration));
		Assert.assertEquals(
			Collections.singleton("getCompany"),
			_getExcludedOperationIds(
				RandomTestUtil.randomLong(), path, systemConfiguration,
				companyConfiguration));

		ConfigurationUtil.clearCache(path);

		Assert.assertEquals(
			Collections.singleton("getCompany"),
			_getExcludedOperationIds(
				companyId, path, systemConfiguration, companyConfiguration));
		Assert.assertEquals(
			Collections.singleton("getCompany"),
			_getExcludedOperationIds(companyId, path, systemConfiguration));

		ConfigurationUtil.clearCache(path);

		Assert.assertEquals(
			Collections.singleton("getSystem"),
			_getExcludedOperationIds(companyId, path, systemConfiguration));
	}

	@Test
	public void testIsRESTEnabled() {
		Assert.assertTrue(_isRESTEnabled());

		Configuration systemConfiguration = _createConfiguration(
			VulcanConfiguration.class.getName(), false);

		Assert.assertFalse(_isRESTEnabled(systemConfiguration));
		Assert.assertTrue(
			_isRESTEnabled(
				systemConfiguration,
				_createConfiguration(
					VulcanCompanyConfiguration.class.getName(), true)));

		systemConfiguration = _createConfiguration(
			VulcanConfiguration.class.getName(), true);

		Assert.assertFalse(
			_isRESTEnabled(
				systemConfiguration,
				_createConfiguration(
					VulcanCompanyConfiguration.class.getName() + ".scoped",
					false)));
		Assert.assertFalse(
			_isRESTEnabled(
				systemConfiguration,
				_createConfiguration(
					VulcanCompanyConfiguration.class.getName(), false)));

		long companyId = RandomTestUtil.randomLong();
		String path = RandomTestUtil.randomString();

		Assert.assertTrue(_isRESTEnabled(companyId, path, systemConfiguration));

		systemConfiguration = _createConfiguration(
			VulcanConfiguration.class.getName(), false);

		Assert.assertTrue(_isRESTEnabled(companyId, path, systemConfiguration));

		ConfigurationUtil.clearCache(RandomTestUtil.randomString());

		Assert.assertTrue(_isRESTEnabled(companyId, path, systemConfiguration));

		ConfigurationUtil.clearCache(path);

		Assert.assertFalse(
			_isRESTEnabled(companyId, path, systemConfiguration));
	}

	private Configuration _createConfiguration(
		String factoryPid, boolean restEnabled) {

		return _createConfiguration(
			factoryPid,
			HashMapDictionaryBuilder.<String, Object>put(
				"restEnabled", restEnabled
			).build());
	}

	private Configuration _createConfiguration(
		String excludedOperationIds, Class<?> factoryClass) {

		return _createConfiguration(
			factoryClass.getName(),
			HashMapDictionaryBuilder.<String, Object>put(
				"excludedOperationIds", excludedOperationIds
			).build());
	}

	private Configuration _createConfiguration(
		String factoryPid, Dictionary<String, Object> properties) {

		return (Configuration)ProxyUtil.newProxyInstance(
			ConfigurationUtilTest.class.getClassLoader(),
			new Class<?>[] {Configuration.class},
			(proxy, method, args) -> {
				String methodName = method.getName();

				if (methodName.equals("getFactoryPid")) {
					return factoryPid;
				}

				if (methodName.equals("getProperties")) {
					return properties;
				}

				throw new UnsupportedOperationException(methodName);
			});
	}

	private ConfigurationAdmin _createConfigurationAdmin(
		Configuration... configurations) {

		return (ConfigurationAdmin)ProxyUtil.newProxyInstance(
			ConfigurationUtilTest.class.getClassLoader(),
			new Class<?>[] {ConfigurationAdmin.class},
			(proxy, method, args) -> {
				String methodName = method.getName();

				if (methodName.equals("listConfigurations")) {
					return configurations;
				}

				throw new UnsupportedOperationException(methodName);
			});
	}

	private Set<String> _getExcludedOperationIds(
		Configuration... configurations) {

		return _getExcludedOperationIds(
			RandomTestUtil.randomLong(), RandomTestUtil.randomString(),
			configurations);
	}

	private Set<String> _getExcludedOperationIds(
		long companyId, String path, Configuration... configurations) {

		return ConfigurationUtil.getExcludedOperationIds(
			companyId, _createConfigurationAdmin(configurations), path);
	}

	private boolean _isRESTEnabled(Configuration... configurations) {
		return _isRESTEnabled(
			RandomTestUtil.randomLong(), RandomTestUtil.randomString(),
			configurations);
	}

	private boolean _isRESTEnabled(
		long companyId, String path, Configuration... configurations) {

		return ConfigurationUtil.isRESTEnabled(
			(Company)ProxyUtil.newProxyInstance(
				ConfigurationUtilTest.class.getClassLoader(),
				new Class<?>[] {Company.class},
				(proxy, method, args) -> {
					String methodName = method.getName();

					if (methodName.equals("getCompanyId")) {
						return companyId;
					}

					if (methodName.equals("getWebId")) {
						return RandomTestUtil.randomString();
					}

					throw new UnsupportedOperationException(methodName);
				}),
			_createConfigurationAdmin(configurations), path);
	}

}