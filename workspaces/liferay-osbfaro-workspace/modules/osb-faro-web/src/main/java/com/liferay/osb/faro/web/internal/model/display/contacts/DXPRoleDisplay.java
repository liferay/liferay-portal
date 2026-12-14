/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.osb.faro.web.internal.model.display.contacts;

import com.liferay.osb.faro.engine.client.model.DXPRole;

/**
 * @author Matthew Kong
 */
@SuppressWarnings({"FieldCanBeLocal", "UnusedDeclaration"})
public class DXPRoleDisplay {

	public DXPRoleDisplay() {
		this(null, null, 0);
	}

	public DXPRoleDisplay(DXPRole dxpRole) {
		this(dxpRole.getId(), dxpRole.getName(), dxpRole.getRoleId());
	}

	private DXPRoleDisplay(String id, String name, long roleId) {
		_id = id;
		_name = name;
		_roleId = roleId;
	}

	private final String _id;
	private final String _name;
	private final long _roleId;

}