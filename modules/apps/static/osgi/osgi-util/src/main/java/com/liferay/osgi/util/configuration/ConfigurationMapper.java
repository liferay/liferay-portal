/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.osgi.util.configuration;

import java.util.Dictionary;

/**
 * @author Shuyang Zhou
 */
public interface ConfigurationMapper<K> {

	public void map(Dictionary<String, ?> dictionary, Emitter<K> emitter);

	public interface Emitter<K> {

		public void emit(K key);

	}

}