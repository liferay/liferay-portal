/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.configuration.module.configuration;

import com.liferay.osgi.util.configuration.ConfigurationMapper;
import com.liferay.osgi.util.configuration.ConfigurationTrackerMap;
import com.liferay.osgi.util.configuration.ConfigurationTrackerMapFactory;
import com.liferay.portal.configuration.metatype.annotations.ExtendedObjectClassDefinition;

import java.util.Dictionary;
import java.util.function.Function;

import org.osgi.framework.BundleContext;

/**
 * @author Shuyang Zhou
 */
public class ScopedConfigurationTrackerMapFactory {

	public static <K, V> ConfigurationTrackerMap<K, V> openScopedSingleValueMap(
		BundleContext bundleContext, Class<?> configurationClass,
		ConfigurationMapper<K> configurationMapper,
		Function<Dictionary<String, ?>, V> valueFunction) {

		ExtendedObjectClassDefinition extendedObjectClassDefinition =
			configurationClass.getAnnotation(
				ExtendedObjectClassDefinition.class);

		String pid = configurationClass.getName();

		if ((extendedObjectClassDefinition != null) &&
			extendedObjectClassDefinition.strictScope()) {

			return ConfigurationTrackerMapFactory.openSingleValueMap(
				bundleContext, configurationMapper, pid + ".scoped", null,
				valueFunction);
		}

		return ConfigurationTrackerMapFactory.openSingleValueMap(
			bundleContext, configurationMapper, pid + ".scoped", pid,
			valueFunction);
	}

}