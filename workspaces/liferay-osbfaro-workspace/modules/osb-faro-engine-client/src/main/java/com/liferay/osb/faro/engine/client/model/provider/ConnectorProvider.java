/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.osb.faro.engine.client.model.provider;

import com.liferay.osb.faro.engine.client.model.Provider;

/**
 * @author Rachael Koestartyo
 */
public class ConnectorProvider implements Provider {

	public ConnectorProvider() {
	}

	public ConnectorProvider(String type) {
		_type = type;
	}

	@Override
	public String getType() {
		return _type;
	}

	public void setType(String type) {
		_type = type;
	}

	private String _type;

}