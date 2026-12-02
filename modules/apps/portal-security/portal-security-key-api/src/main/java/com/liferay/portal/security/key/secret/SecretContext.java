/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.security.key.secret;

import com.liferay.portal.kernel.util.Validator;

/**
 * @author Caio Farias
 */
public abstract class SecretContext {

	public String getKey() {
		return _key;
	}

	protected SecretContext(String key) {
		if (Validator.isNull(key)) {
			throw new IllegalArgumentException("Key is null");
		}

		_key = key;
	}

	private final String _key;

}