/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.configuration.settings.internal;

import com.liferay.portal.kernel.settings.SettingsDescriptor;

import java.lang.reflect.Method;

import java.util.HashSet;
import java.util.Set;

/**
 * @author Iván Zaera
 */
public class ConfigurationBeanClassSettingsDescriptor
	implements SettingsDescriptor {

	public ConfigurationBeanClassSettingsDescriptor(
		Class<?> configurationBeanClass) {

		_configurationBeanClass = configurationBeanClass;
	}

	@Override
	public Set<String> getAllKeys() {
		Set<String> allKeys = new HashSet<>();

		for (Method method : _configurationBeanClass.getMethods()) {
			allKeys.add(method.getName());
		}

		return allKeys;
	}

	@Override
	public Set<String> getMultiValuedKeys() {
		Set<String> multiValuedKeys = new HashSet<>();

		for (Method method : _configurationBeanClass.getMethods()) {
			if (method.getReturnType() != String[].class) {
				continue;
			}

			multiValuedKeys.add(method.getName());
		}

		return multiValuedKeys;
	}

	private final Class<?> _configurationBeanClass;

}