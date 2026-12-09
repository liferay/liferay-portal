/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.configuration.module.configuration.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.osgi.util.configuration.ConfigurationMapper;
import com.liferay.osgi.util.configuration.ConfigurationTrackerMap;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.configuration.module.configuration.ScopedConfigurationTrackerMapFactory;
import com.liferay.portal.configuration.module.configuration.test.configuration.StrictScopeTestConfiguration;
import com.liferay.portal.configuration.module.configuration.test.configuration.TestConfiguration;
import com.liferay.portal.configuration.test.util.ConfigurationTestUtil;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.util.GetterUtil;
import com.liferay.portal.kernel.util.HashMapDictionaryBuilder;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;

import java.util.Collection;
import java.util.Dictionary;

import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

import org.osgi.framework.Bundle;
import org.osgi.framework.BundleContext;
import org.osgi.framework.FrameworkUtil;
import org.osgi.framework.ServiceReference;
import org.osgi.service.cm.ManagedService;

/**
 * @author Shuyang Zhou
 */
@RunWith(Arquillian.class)
public class ScopedConfigurationTrackerMapFactoryTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new LiferayIntegrationTestRule();

	@Before
	public void setUp() {
		Bundle bundle = FrameworkUtil.getBundle(
			ScopedConfigurationTrackerMapFactoryTest.class);

		_bundleContext = bundle.getBundleContext();
	}

	@Test
	public void testOpenScopedSingleValueMap() throws Exception {
		ConfigurationTrackerMap<Long, String> configurationTrackerMap =
			ScopedConfigurationTrackerMapFactory.openScopedSingleValueMap(
				_bundleContext, TestConfiguration.class, this::_map,
				this::_getValue);

		String pid = null;

		try {
			ConfigurationTestUtil.saveConfiguration(
				_PID,
				HashMapDictionaryBuilder.<String, Object>put(
					"value", "alpha"
				).build());

			pid = ConfigurationTestUtil.createFactoryConfiguration(
				_PID + ".scoped",
				HashMapDictionaryBuilder.<String, Object>put(
					"key", 1L
				).put(
					"value", "beta"
				).build());

			Assert.assertEquals("beta", configurationTrackerMap.getService(1L));
			Assert.assertEquals(
				"alpha", configurationTrackerMap.getService(2L));
			Assert.assertEquals(
				"alpha", configurationTrackerMap.getSystemService());
		}
		finally {
			if (pid != null) {
				ConfigurationTestUtil.deleteFactoryConfiguration(
					pid, _PID + ".scoped");
			}

			ConfigurationTestUtil.deleteConfiguration(_PID);

			configurationTrackerMap.close();
		}
	}

	@Test
	public void testOpenScopedSingleValueMapWithStrictScope() throws Exception {
		ConfigurationTrackerMap<Long, String> configurationTrackerMap =
			ScopedConfigurationTrackerMapFactory.openScopedSingleValueMap(
				_bundleContext, StrictScopeTestConfiguration.class, this::_map,
				this::_getValue);

		try {
			ConfigurationTestUtil.saveConfiguration(
				_STRICT_SCOPE_PID,
				HashMapDictionaryBuilder.<String, Object>put(
					"value", "alpha"
				).build());

			Assert.assertEquals(
				StringPool.BLANK, configurationTrackerMap.getService(1L));
			Assert.assertEquals(
				StringPool.BLANK, configurationTrackerMap.getSystemService());

			Assert.assertEquals(
				0,
				_getServiceReferencesCount(
					ManagedService.class, _STRICT_SCOPE_PID));
		}
		finally {
			ConfigurationTestUtil.deleteConfiguration(_STRICT_SCOPE_PID);

			configurationTrackerMap.close();
		}
	}

	private <S> int _getServiceReferencesCount(Class<S> clazz, String pid)
		throws Exception {

		Collection<ServiceReference<S>> serviceReferences =
			_bundleContext.getServiceReferences(
				clazz, "(service.pid=" + pid + ")");

		return serviceReferences.size();
	}

	private String _getValue(Dictionary<String, ?> dictionary) {
		return GetterUtil.getString(dictionary.get("value"));
	}

	private void _map(
		Dictionary<String, ?> dictionary,
		ConfigurationMapper.Emitter<Long> emitter) {

		long key = GetterUtil.getLong(dictionary.get("key"));

		if (key > 0) {
			emitter.emit(key);
		}
	}

	private static final String _PID = TestConfiguration.class.getName();

	private static final String _STRICT_SCOPE_PID =
		StrictScopeTestConfiguration.class.getName();

	private BundleContext _bundleContext;

}