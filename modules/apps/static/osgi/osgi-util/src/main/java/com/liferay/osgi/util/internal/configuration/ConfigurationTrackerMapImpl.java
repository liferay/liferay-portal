/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.osgi.util.internal.configuration;

import com.liferay.osgi.util.configuration.ConfigurationMapper;
import com.liferay.osgi.util.configuration.ConfigurationTrackerMap;
import com.liferay.portal.kernel.module.service.Snapshot;
import com.liferay.portal.kernel.module.util.SystemBundleUtil;
import com.liferay.portal.kernel.util.MapUtil;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Dictionary;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;

import org.osgi.framework.BundleContext;
import org.osgi.framework.Constants;
import org.osgi.framework.ServiceRegistration;
import org.osgi.service.cm.Configuration;
import org.osgi.service.cm.ConfigurationAdmin;
import org.osgi.service.cm.ManagedServiceFactory;

/**
 * @author Shuyang Zhou
 */
public class ConfigurationTrackerMapImpl<K, V>
	implements ConfigurationTrackerMap<K, V> {

	public ConfigurationTrackerMapImpl(
		BundleContext bundleContext, ConfigurationMapper<K> configurationMapper,
		String factoryPid, Function<Dictionary<String, ?>, V> valueFunction) {

		_bundleContext = bundleContext;
		_configurationMapper = configurationMapper;
		_factoryPid = factoryPid;
		_valueFunction = valueFunction;
	}

	@Override
	public synchronized void close() {
		if (_opened && !_closed) {
			_release();
		}

		_closed = true;
	}

	@Override
	public V getService(K key) {
		_open();

		Map.Entry<String, V> entry = _entries.get(key);

		if (entry == null) {
			return null;
		}

		return entry.getValue();
	}

	@Override
	public Set<K> keySet() {
		_open();

		return Collections.unmodifiableSet(_entries.keySet());
	}

	private void _load() throws Exception {
		ConfigurationAdmin configurationAdmin =
			_configurationAdminSnapshot.get();

		Configuration[] configurations = configurationAdmin.listConfigurations(
			"(service.factoryPid=" +
				SystemBundleUtil.escapeFilterValue(_factoryPid) + ")");

		if (configurations == null) {
			return;
		}

		for (Configuration configuration : configurations) {
			Dictionary<String, Object> dictionary =
				configuration.getProcessedProperties(
					_serviceRegistration.getReference());

			if (dictionary == null) {
				continue;
			}

			_keysMap.compute(
				configuration.getPid(),
				(pid, keys) -> {
					if (_deliveredPids.contains(pid)) {
						return keys;
					}

					return _update(dictionary, keys, pid);
				});
		}
	}

	private void _markDelivered(String pid) {
		Set<String> deliveredPids = _deliveredPids;

		if (deliveredPids != null) {
			deliveredPids.add(pid);
		}
	}

	private void _open() {
		boolean opened = _opened;

		if (opened) {
			return;
		}

		synchronized (this) {
			if (_opened || _closed) {
				return;
			}

			_deliveredPids = ConcurrentHashMap.newKeySet();

			_serviceRegistration = _bundleContext.registerService(
				ManagedServiceFactory.class,
				new ConfigurationTrackerManagedServiceFactory(),
				MapUtil.singletonDictionary(
					Constants.SERVICE_PID, _factoryPid));

			try {
				_load();
			}
			catch (Exception exception) {
				_release();

				throw new IllegalStateException(exception);
			}

			_deliveredPids = null;

			_opened = true;
		}
	}

	private void _release() {
		_serviceRegistration.unregister();

		_entries.clear();
		_keysMap.clear();
	}

	private void _remove(K key, String pid) {
		_entries.computeIfPresent(
			key,
			(curKey, entry) -> {
				if (pid.equals(entry.getKey())) {
					return null;
				}

				return entry;
			});
	}

	private List<K> _update(
		Dictionary<String, ?> dictionary, List<K> oldKeys, String pid) {

		List<K> keys = new ArrayList<>();

		_configurationMapper.map(dictionary, keys::add);

		if (!keys.isEmpty()) {
			Map.Entry<String, V> entry = Map.entry(
				pid, _valueFunction.apply(dictionary));

			for (K key : keys) {
				_entries.put(key, entry);
			}
		}

		if (oldKeys != null) {
			for (K oldKey : oldKeys) {
				if (keys.contains(oldKey)) {
					continue;
				}

				_remove(oldKey, pid);
			}
		}

		if (keys.isEmpty()) {
			return null;
		}

		return keys;
	}

	private static final Snapshot<ConfigurationAdmin>
		_configurationAdminSnapshot = new Snapshot<>(
			ConfigurationTrackerMapImpl.class, ConfigurationAdmin.class);

	private final BundleContext _bundleContext;
	private boolean _closed;
	private final ConfigurationMapper<K> _configurationMapper;
	private volatile Set<String> _deliveredPids;
	private final Map<K, Map.Entry<String, V>> _entries =
		new ConcurrentHashMap<>();
	private final String _factoryPid;
	private final Map<String, List<K>> _keysMap = new ConcurrentHashMap<>();
	private volatile boolean _opened;
	private ServiceRegistration<ManagedServiceFactory> _serviceRegistration;
	private final Function<Dictionary<String, ?>, V> _valueFunction;

	private class ConfigurationTrackerManagedServiceFactory
		implements ManagedServiceFactory {

		@Override
		public void deleted(String pid) {
			_keysMap.compute(
				pid,
				(curPid, keys) -> {
					_markDelivered(pid);

					if (keys != null) {
						for (K key : keys) {
							_remove(key, pid);
						}
					}

					return null;
				});
		}

		@Override
		public String getName() {
			return _factoryPid;
		}

		@Override
		public void updated(String pid, Dictionary<String, ?> dictionary) {
			_keysMap.compute(
				pid,
				(curPid, keys) -> {
					_markDelivered(pid);

					return _update(dictionary, keys, pid);
				});
		}

	}

}