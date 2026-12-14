/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.osb.faro.web.internal.model.display.contacts;

import com.liferay.osb.faro.engine.client.model.DXPTeam;

/**
 * @author Matthew Kong
 */
@SuppressWarnings({"FieldCanBeLocal", "UnusedDeclaration"})
public class DXPTeamDisplay {

	public DXPTeamDisplay() {
		this(null, null, 0);
	}

	public DXPTeamDisplay(DXPTeam dxpTeam) {
		this(dxpTeam.getId(), dxpTeam.getName(), dxpTeam.getGroupId());
	}

	private DXPTeamDisplay(String id, String name, long teamId) {
		_id = id;
		_name = name;
		_teamId = teamId;
	}

	private final String _id;
	private final String _name;
	private final long _teamId;

}