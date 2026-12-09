/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.osgi.util.configuration;

import com.liferay.osgi.util.internal.configuration.ConfigurationTrackerMapImpl;

import java.util.Dictionary;
import java.util.function.Function;

import org.osgi.framework.BundleContext;

/**
 * @author Shuyang Zhou
 */
public class ConfigurationTrackerMapFactory {

	public static <K, V> ConfigurationTrackerMap<K, V> openSingleValueMap(
		BundleContext bundleContext, ConfigurationMapper<K> configurationMapper,
		String factoryPid, String pid,
		Function<Dictionary<String, ?>, V> valueFunction) {

		return new ConfigurationTrackerMapImpl<>(
			bundleContext, configurationMapper, factoryPid, pid, valueFunction);
	}

}