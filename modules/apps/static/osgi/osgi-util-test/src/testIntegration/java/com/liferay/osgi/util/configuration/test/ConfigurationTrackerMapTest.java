/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.osgi.util.configuration.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.osgi.util.configuration.ConfigurationMapper;
import com.liferay.osgi.util.configuration.ConfigurationTrackerMap;
import com.liferay.osgi.util.configuration.ConfigurationTrackerMapFactory;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.configuration.test.util.ConfigurationTestUtil;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.util.GetterUtil;
import com.liferay.portal.kernel.util.HashMapDictionaryBuilder;
import com.liferay.portal.kernel.util.SetUtil;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;

import java.util.Collection;
import java.util.Collections;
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
import org.osgi.service.cm.ManagedServiceFactory;

/**
 * @author Shuyang Zhou
 */
@RunWith(Arquillian.class)
public class ConfigurationTrackerMapTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new LiferayIntegrationTestRule();

	@Before
	public void setUp() {
		Bundle bundle = FrameworkUtil.getBundle(
			ConfigurationTrackerMapTest.class);

		_bundleContext = bundle.getBundleContext();
	}

	@Test
	public void testClose() throws Exception {
		ConfigurationTrackerMap<Long, String> configurationTrackerMap =
			_openConfigurationTrackerMap();

		String pid1 = null;
		String pid2 = null;

		try {
			pid1 = _createFactoryConfiguration(1, "alpha");

			Assert.assertEquals(
				"alpha", configurationTrackerMap.getService(1L));

			configurationTrackerMap.close();

			Assert.assertNull(configurationTrackerMap.getService(1L));
			Assert.assertEquals(
				Collections.emptySet(), configurationTrackerMap.keySet());

			pid2 = _createFactoryConfiguration(2, "beta");

			Assert.assertNull(configurationTrackerMap.getService(2L));
		}
		finally {
			_deleteFactoryConfiguration(pid1);
			_deleteFactoryConfiguration(pid2);
		}
	}

	@Test
	public void testCloseBeforeFirstLookup() throws Exception {
		ConfigurationTrackerMap<Long, String> configurationTrackerMap =
			_openConfigurationTrackerMap();

		configurationTrackerMap.close();

		Assert.assertNull(configurationTrackerMap.getService(1L));

		Assert.assertEquals(
			0, _getManagedServiceFactoryServiceReferencesCount());
	}

	@Test
	public void testGetService() throws Exception {
		ConfigurationTrackerMap<Long, String> configurationTrackerMap =
			_openConfigurationTrackerMap();

		String pid = null;

		try {
			Assert.assertEquals(
				0, _getManagedServiceFactoryServiceReferencesCount());

			Assert.assertEquals(
				StringPool.BLANK, configurationTrackerMap.getService(1L));

			Assert.assertEquals(
				1, _getManagedServiceFactoryServiceReferencesCount());

			pid = _createFactoryConfiguration(1, "alpha");

			Assert.assertEquals(
				"alpha", configurationTrackerMap.getService(1L));

			ConfigurationTestUtil.saveConfiguration(
				pid,
				HashMapDictionaryBuilder.<String, Object>put(
					"key", 1L
				).put(
					"value", "beta"
				).build());

			Assert.assertEquals("beta", configurationTrackerMap.getService(1L));

			ConfigurationTestUtil.saveConfiguration(
				pid,
				HashMapDictionaryBuilder.<String, Object>put(
					"key", 2L
				).put(
					"value", "gamma"
				).build());

			Assert.assertEquals(
				StringPool.BLANK, configurationTrackerMap.getService(1L));
			Assert.assertEquals(
				"gamma", configurationTrackerMap.getService(2L));

			ConfigurationTestUtil.saveConfiguration(
				pid,
				HashMapDictionaryBuilder.<String, Object>put(
					"value", "delta"
				).build());

			Assert.assertEquals(
				StringPool.BLANK, configurationTrackerMap.getService(2L));

			ConfigurationTestUtil.saveConfiguration(
				pid,
				HashMapDictionaryBuilder.<String, Object>put(
					"key", 3L
				).put(
					"value", "epsilon"
				).build());

			Assert.assertEquals(
				"epsilon", configurationTrackerMap.getService(3L));

			_deleteFactoryConfiguration(pid);

			Assert.assertEquals(
				StringPool.BLANK, configurationTrackerMap.getService(3L));
		}
		finally {
			_deleteFactoryConfiguration(pid);

			configurationTrackerMap.close();
		}
	}

	@Test
	public void testGetServiceWithExistingConfigurations() throws Exception {
		ConfigurationTrackerMap<Long, String> configurationTrackerMap = null;
		String pid1 = null;
		String pid2 = null;

		try {
			pid1 = _createFactoryConfiguration(1, "alpha");
			pid2 = _createFactoryConfiguration(2, "beta");

			configurationTrackerMap = _openConfigurationTrackerMap();

			Assert.assertEquals(
				"alpha", configurationTrackerMap.getService(1L));
			Assert.assertEquals("beta", configurationTrackerMap.getService(2L));

			ConfigurationTestUtil.saveConfiguration(
				pid1,
				HashMapDictionaryBuilder.<String, Object>put(
					"key", 1L
				).put(
					"value", "gamma"
				).build());

			Assert.assertEquals(
				"gamma", configurationTrackerMap.getService(1L));

			_deleteFactoryConfiguration(pid2);

			Assert.assertEquals(
				StringPool.BLANK, configurationTrackerMap.getService(2L));
		}
		finally {
			_deleteFactoryConfiguration(pid1);
			_deleteFactoryConfiguration(pid2);

			if (configurationTrackerMap != null) {
				configurationTrackerMap.close();
			}
		}
	}

	@Test
	public void testGetServiceWithFallbackKey() throws Exception {
		ConfigurationTrackerMap<Long, String> configurationTrackerMap =
			_openConfigurationTrackerMap();

		String pid1 = null;
		String pid2 = null;

		try {
			Assert.assertEquals(
				StringPool.BLANK, configurationTrackerMap.getService(1L, 2L));

			ConfigurationTestUtil.saveConfiguration(
				_PID,
				HashMapDictionaryBuilder.<String, Object>put(
					"value", "alpha"
				).build());

			Assert.assertEquals(
				"alpha", configurationTrackerMap.getService(1L, 2L));

			pid2 = _createFactoryConfiguration(2, "beta");

			Assert.assertEquals(
				"beta", configurationTrackerMap.getService(1L, 2L));

			pid1 = _createFactoryConfiguration(1, "gamma");

			Assert.assertEquals(
				"gamma", configurationTrackerMap.getService(1L, 2L));
			Assert.assertEquals(
				"beta", configurationTrackerMap.getService(3L, 2L));
			Assert.assertEquals(
				"alpha", configurationTrackerMap.getService(3L, 4L));

			_deleteFactoryConfiguration(pid1);

			Assert.assertEquals(
				"beta", configurationTrackerMap.getService(1L, 2L));

			_deleteFactoryConfiguration(pid2);

			Assert.assertEquals(
				"alpha", configurationTrackerMap.getService(1L, 2L));
		}
		finally {
			_deleteFactoryConfiguration(pid1);
			_deleteFactoryConfiguration(pid2);

			ConfigurationTestUtil.deleteConfiguration(_PID);

			configurationTrackerMap.close();
		}
	}

	@Test
	public void testGetServiceWithSystemConfiguration() throws Exception {
		ConfigurationTrackerMap<Long, String> configurationTrackerMap =
			_openConfigurationTrackerMap();

		String pid = null;

		try {
			Assert.assertEquals(
				StringPool.BLANK, configurationTrackerMap.getService(1L));

			ConfigurationTestUtil.saveConfiguration(
				_PID,
				HashMapDictionaryBuilder.<String, Object>put(
					"value", "alpha"
				).build());

			Assert.assertEquals(
				"alpha", configurationTrackerMap.getService(1L));

			pid = _createFactoryConfiguration(1, "beta");

			Assert.assertEquals("beta", configurationTrackerMap.getService(1L));
			Assert.assertEquals(
				"alpha", configurationTrackerMap.getService(2L));

			_deleteFactoryConfiguration(pid);

			Assert.assertEquals(
				"alpha", configurationTrackerMap.getService(1L));
		}
		finally {
			_deleteFactoryConfiguration(pid);

			ConfigurationTestUtil.deleteConfiguration(_PID);

			configurationTrackerMap.close();
		}
	}

	@Test
	public void testGetServiceWithTwoPIDs() throws Exception {
		ConfigurationTrackerMap<Long, String> configurationTrackerMap =
			_openConfigurationTrackerMap();

		String pid1 = null;
		String pid2 = null;

		try {
			Assert.assertEquals(
				StringPool.BLANK, configurationTrackerMap.getService(1L));

			pid1 = _createFactoryConfiguration(1, "alpha");
			pid2 = _createFactoryConfiguration(1, "beta");

			Assert.assertEquals("beta", configurationTrackerMap.getService(1L));

			_deleteFactoryConfiguration(pid1);

			Assert.assertEquals("beta", configurationTrackerMap.getService(1L));

			pid1 = _createFactoryConfiguration(1, "gamma");

			Assert.assertEquals(
				"gamma", configurationTrackerMap.getService(1L));

			_deleteFactoryConfiguration(pid1);

			Assert.assertEquals(
				StringPool.BLANK, configurationTrackerMap.getService(1L));
		}
		finally {
			_deleteFactoryConfiguration(pid1);
			_deleteFactoryConfiguration(pid2);

			configurationTrackerMap.close();
		}
	}

	@Test
	public void testGetSystemService() throws Exception {
		ConfigurationTrackerMap<Long, String> configurationTrackerMap =
			_openConfigurationTrackerMap();

		try {
			Assert.assertEquals(
				0, _getServiceReferencesCount(ManagedService.class, _PID));

			Assert.assertEquals(
				StringPool.BLANK, configurationTrackerMap.getSystemService());

			Assert.assertEquals(
				1, _getServiceReferencesCount(ManagedService.class, _PID));

			ConfigurationTestUtil.saveConfiguration(
				_PID,
				HashMapDictionaryBuilder.<String, Object>put(
					"value", "alpha"
				).build());

			Assert.assertEquals(
				"alpha", configurationTrackerMap.getSystemService());

			ConfigurationTestUtil.saveConfiguration(
				_PID,
				HashMapDictionaryBuilder.<String, Object>put(
					"value", "beta"
				).build());

			Assert.assertEquals(
				"beta", configurationTrackerMap.getSystemService());

			ConfigurationTestUtil.deleteConfiguration(_PID);

			Assert.assertEquals(
				StringPool.BLANK, configurationTrackerMap.getSystemService());

			configurationTrackerMap.close();

			Assert.assertNull(configurationTrackerMap.getSystemService());
			Assert.assertEquals(
				0, _getServiceReferencesCount(ManagedService.class, _PID));
		}
		finally {
			ConfigurationTestUtil.deleteConfiguration(_PID);

			configurationTrackerMap.close();
		}
	}

	@Test
	public void testGetSystemServiceWithExistingConfiguration()
		throws Exception {

		ConfigurationTrackerMap<Long, String> configurationTrackerMap = null;

		try {
			ConfigurationTestUtil.saveConfiguration(
				_PID,
				HashMapDictionaryBuilder.<String, Object>put(
					"value", "alpha"
				).build());

			configurationTrackerMap = _openConfigurationTrackerMap();

			Assert.assertEquals(
				"alpha", configurationTrackerMap.getSystemService());
			Assert.assertEquals(
				"alpha", configurationTrackerMap.getService(1L));
		}
		finally {
			ConfigurationTestUtil.deleteConfiguration(_PID);

			if (configurationTrackerMap != null) {
				configurationTrackerMap.close();
			}
		}
	}

	@Test
	public void testGetSystemServiceWithNullPID() throws Exception {
		ConfigurationTrackerMap<Long, String> configurationTrackerMap =
			ConfigurationTrackerMapFactory.openSingleValueMap(
				_bundleContext, this::_map, _FACTORY_PID, null,
				this::_getValue);

		try {
			ConfigurationTestUtil.saveConfiguration(
				_PID,
				HashMapDictionaryBuilder.<String, Object>put(
					"value", "alpha"
				).build());

			Assert.assertEquals(
				StringPool.BLANK, configurationTrackerMap.getService(1L));
			Assert.assertEquals(
				StringPool.BLANK, configurationTrackerMap.getSystemService());

			Assert.assertEquals(
				0, _getServiceReferencesCount(ManagedService.class, _PID));
		}
		finally {
			ConfigurationTestUtil.deleteConfiguration(_PID);

			configurationTrackerMap.close();
		}
	}

	@Test
	public void testKeySet() throws Exception {
		ConfigurationTrackerMap<Long, String> configurationTrackerMap =
			_openConfigurationTrackerMap();

		String pid1 = null;
		String pid2 = null;

		try {
			Assert.assertEquals(
				Collections.emptySet(), configurationTrackerMap.keySet());

			pid1 = _createFactoryConfiguration(1, "alpha");
			pid2 = _createFactoryConfiguration(2, "beta");

			Assert.assertEquals(
				SetUtil.fromArray(1L, 2L), configurationTrackerMap.keySet());

			_deleteFactoryConfiguration(pid1);

			Assert.assertEquals(
				Collections.singleton(2L), configurationTrackerMap.keySet());
		}
		finally {
			_deleteFactoryConfiguration(pid1);
			_deleteFactoryConfiguration(pid2);

			configurationTrackerMap.close();
		}
	}

	private String _createFactoryConfiguration(long key, String value)
		throws Exception {

		return ConfigurationTestUtil.createFactoryConfiguration(
			_FACTORY_PID,
			HashMapDictionaryBuilder.<String, Object>put(
				"key", key
			).put(
				"value", value
			).build());
	}

	private void _deleteFactoryConfiguration(String pid) throws Exception {
		if (pid != null) {
			ConfigurationTestUtil.deleteFactoryConfiguration(pid, _FACTORY_PID);
		}
	}

	private int _getManagedServiceFactoryServiceReferencesCount()
		throws Exception {

		return _getServiceReferencesCount(
			ManagedServiceFactory.class, _FACTORY_PID);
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

	private ConfigurationTrackerMap<Long, String>
		_openConfigurationTrackerMap() {

		return ConfigurationTrackerMapFactory.openSingleValueMap(
			_bundleContext, this::_map, _FACTORY_PID, _PID, this::_getValue);
	}

	private static final String _FACTORY_PID =
		ConfigurationTrackerMapTest.class.getName() + ".factory";

	private static final String _PID =
		ConfigurationTrackerMapTest.class.getName();

	private BundleContext _bundleContext;

}