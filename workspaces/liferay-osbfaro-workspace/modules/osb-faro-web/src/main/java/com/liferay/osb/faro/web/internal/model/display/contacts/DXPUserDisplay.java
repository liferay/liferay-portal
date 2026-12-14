/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.osb.faro.web.internal.model.display.contacts;

import com.liferay.osb.faro.engine.client.model.DXPUser;

/**
 * @author Matthew Kong
 */
@SuppressWarnings({"FieldCanBeLocal", "UnusedDeclaration"})
public class DXPUserDisplay {

	public DXPUserDisplay() {
		this(null, null, 0);
	}

	public DXPUserDisplay(DXPUser dxpUser) {
		this(dxpUser.getId(), dxpUser.getName(), dxpUser.getUserId());
	}

	private DXPUserDisplay(String id, String name, long userId) {
		_id = id;
		_name = name;
		_userId = userId;
	}

	private final String _id;
	private final String _name;
	private final long _userId;

}