/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.osgi.util.internal.configuration;

import com.liferay.osgi.util.configuration.ConfigurationMapper;
import com.liferay.osgi.util.configuration.ConfigurationTrackerMap;
import com.liferay.petra.string.StringBundler;
import com.liferay.portal.kernel.module.service.Snapshot;
import com.liferay.portal.kernel.module.util.SystemBundleUtil;
import com.liferay.portal.kernel.util.HashMapDictionary;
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
import org.osgi.service.cm.ManagedService;
import org.osgi.service.cm.ManagedServiceFactory;

/**
 * @author Shuyang Zhou
 */
public class ConfigurationTrackerMapImpl<K, V>
	implements ConfigurationTrackerMap<K, V> {

	public ConfigurationTrackerMapImpl(
		BundleContext bundleContext, ConfigurationMapper<K> configurationMapper,
		String factoryPid, String pid,
		Function<Dictionary<String, ?>, V> valueFunction) {

		_bundleContext = bundleContext;
		_configurationMapper = configurationMapper;
		_factoryPid = factoryPid;
		_pid = pid;
		_valueFunction = valueFunction;

		StringBundler sb = new StringBundler(5);

		if (pid == null) {
			sb.append("(service.factoryPid=");
		}
		else {
			sb.append("(|(service.factoryPid=");
		}

		sb.append(SystemBundleUtil.escapeFilterValue(factoryPid));

		if (pid == null) {
			sb.append(")");
		}
		else {
			sb.append(")(service.pid=");
			sb.append(SystemBundleUtil.escapeFilterValue(pid));
			sb.append("))");
		}

		_filter = sb.toString();
	}

	@Override
	public synchronized void close() {
		if (_closed) {
			return;
		}

		_closed = true;

		if (_opened) {
			_release();
		}
	}

	@Override
	public V getService(K key) {
		_open();

		Map.Entry<String, V> entry = _entries.get(key);

		if (entry == null) {
			return _systemService;
		}

		return entry.getValue();
	}

	@Override
	public V getService(K key, K fallbackKey) {
		_open();

		Map.Entry<String, V> entry = _entries.get(key);

		if (entry == null) {
			return getService(fallbackKey);
		}

		return entry.getValue();
	}

	@Override
	public V getSystemService() {
		_open();

		return _systemService;
	}

	@Override
	public Set<K> keySet() {
		_open();

		return Collections.unmodifiableSet(_entries.keySet());
	}

	private V _apply(Dictionary<String, ?> dictionary) {
		if (dictionary == null) {
			return _valueFunction.apply(new HashMapDictionary<>());
		}

		return _valueFunction.apply(dictionary);
	}

	private void _load() throws Exception {
		ConfigurationAdmin configurationAdmin =
			_configurationAdminSnapshot.get();

		Configuration[] configurations = configurationAdmin.listConfigurations(
			_filter);

		if (configurations == null) {
			return;
		}

		for (Configuration configuration : configurations) {
			String pid = configuration.getPid();
			ServiceRegistration<?> serviceRegistration = _serviceRegistration;

			if (pid.equals(_pid)) {
				serviceRegistration = _managedServiceServiceRegistration;
			}

			Dictionary<String, Object> dictionary =
				configuration.getProcessedProperties(
					serviceRegistration.getReference());

			if (dictionary == null) {
				continue;
			}

			_keysMap.compute(
				pid,
				(curPid, keys) -> {
					if (_deliveredPids.contains(pid)) {
						return keys;
					}

					if (pid.equals(_pid)) {
						_systemService = _valueFunction.apply(dictionary);

						return null;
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

			_systemService = _apply(null);

			_serviceRegistration = _bundleContext.registerService(
				ManagedServiceFactory.class,
				new ConfigurationTrackerManagedServiceFactory(),
				MapUtil.singletonDictionary(
					Constants.SERVICE_PID, _factoryPid));

			if (_pid != null) {
				_managedServiceServiceRegistration =
					_bundleContext.registerService(
						ManagedService.class,
						new ConfigurationTrackerManagedService(),
						MapUtil.singletonDictionary(
							Constants.SERVICE_PID, _pid));
			}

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

		if (_pid != null) {
			_managedServiceServiceRegistration.unregister();
		}

		_keysMap.clear();

		_entries.clear();
		_systemService = null;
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
	private volatile boolean _closed;
	private final ConfigurationMapper<K> _configurationMapper;
	private volatile Set<String> _deliveredPids;
	private final Map<K, Map.Entry<String, V>> _entries =
		new ConcurrentHashMap<>();
	private final String _factoryPid;
	private final String _filter;
	private final Map<String, List<K>> _keysMap = new ConcurrentHashMap<>();
	private ServiceRegistration<ManagedService>
		_managedServiceServiceRegistration;
	private volatile boolean _opened;
	private final String _pid;
	private ServiceRegistration<ManagedServiceFactory> _serviceRegistration;
	private volatile V _systemService;
	private final Function<Dictionary<String, ?>, V> _valueFunction;

	private class ConfigurationTrackerManagedService implements ManagedService {

		@Override
		public void updated(Dictionary<String, ?> dictionary) {
			_keysMap.compute(
				_pid,
				(pid, keys) -> {
					if (_closed) {
						return null;
					}

					_markDelivered(pid);

					_systemService = _apply(dictionary);

					return null;
				});
		}

	}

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
					if (_closed) {
						return null;
					}

					_markDelivered(pid);

					return _update(dictionary, keys, pid);
				});
		}

	}

}