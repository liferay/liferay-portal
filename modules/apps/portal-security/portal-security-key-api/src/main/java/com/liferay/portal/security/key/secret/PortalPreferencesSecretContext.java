/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.security.key.secret;

/**
 * @author Caio Farias
 */
public class PortalPreferencesSecretContext extends SecretContext {

	public long getCompanyId() {
		return _companyId;
	}

	protected PortalPreferencesSecretContext(long companyId, String key) {
		super(key);

		_companyId = companyId;
	}

	private final long _companyId;

}