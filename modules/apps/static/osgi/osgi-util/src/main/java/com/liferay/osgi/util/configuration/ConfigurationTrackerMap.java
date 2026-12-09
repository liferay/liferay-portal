/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.osgi.util.configuration;

import java.io.Closeable;

import java.util.Set;

/**
 * @author Shuyang Zhou
 */
public interface ConfigurationTrackerMap<K, V> extends Closeable {

	@Override
	public void close();

	public V getService(K key);

	public V getService(K key, K fallbackKey);

	public V getSystemService();

	public Set<K> keySet();

}