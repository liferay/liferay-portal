/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.kernel.util;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Enumeration;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.MissingResourceException;
import java.util.ResourceBundle;
import java.util.Set;

/**
 * @author Carlos Sierra Andrés
 */
public class AggregateResourceBundle extends ResourceBundle {

	public AggregateResourceBundle(ResourceBundle... resourceBundles) {
		_resourceBundles = _flatten(resourceBundles);
	}

	@Override
	public boolean containsKey(String key) {
		if (key == null) {
			throw new NullPointerException();
		}

		for (ResourceBundle resourceBundle : _resourceBundles) {
			if (resourceBundle.containsKey(key)) {
				return true;
			}
		}

		return false;
	}

	@Override
	public Enumeration<String> getKeys() {
		return Collections.enumeration(handleKeySet());
	}

	@Override
	public Locale getLocale() {
		for (ResourceBundle resourceBundle : _resourceBundles) {
			Locale locale = resourceBundle.getLocale();

			if (locale != null) {
				return locale;
			}
		}

		return super.getLocale();
	}

	@Override
	protected Object handleGetObject(String key) {
		if (key == null) {
			throw new NullPointerException();
		}

		for (ResourceBundle resourceBundle : _resourceBundles) {
			if (!resourceBundle.containsKey(key)) {
				continue;
			}

			try {
				return resourceBundle.getObject(key);
			}
			catch (MissingResourceException missingResourceException) {
			}
		}

		return null;
	}

	@Override
	protected Set<String> handleKeySet() {
		if (_keys == null) {
			Set<String> keys = new HashSet<>();

			for (ResourceBundle resourceBundle : _resourceBundles) {
				keys.addAll(resourceBundle.keySet());
			}

			_keys = keys;
		}

		return _keys;
	}

	private ResourceBundle[] _flatten(ResourceBundle[] resourceBundles) {
		List<ResourceBundle> flatResourceBundles = null;

		for (int i = 0; i < resourceBundles.length; i++) {
			ResourceBundle resourceBundle = resourceBundles[i];

			if (resourceBundle instanceof
					AggregateResourceBundle aggregateResourceBundle) {

				if (flatResourceBundles == null) {
					flatResourceBundles = new ArrayList<>();

					for (int j = 0; j < i; j++) {
						flatResourceBundles.add(resourceBundles[j]);
					}
				}

				Collections.addAll(
					flatResourceBundles,
					aggregateResourceBundle._resourceBundles);
			}
			else if (flatResourceBundles != null) {
				flatResourceBundles.add(resourceBundle);
			}
		}

		if (flatResourceBundles == null) {
			return resourceBundles;
		}

		return flatResourceBundles.toArray(new ResourceBundle[0]);
	}

	private volatile Set<String> _keys;
	private final ResourceBundle[] _resourceBundles;

}