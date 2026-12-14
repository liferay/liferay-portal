/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.osb.faro.web.internal.model.display.contacts;

import com.liferay.osb.faro.engine.client.model.DXPUserGroup;
import com.liferay.portal.kernel.util.GetterUtil;

/**
 * @author Matthew Kong
 */
@SuppressWarnings({"FieldCanBeLocal", "UnusedDeclaration"})
public class DXPUserGroupDisplay {

	public DXPUserGroupDisplay() {
		this(null, null, 0, 0);
	}

	public DXPUserGroupDisplay(DXPUserGroup dxpUserGroup) {
		this(
			GetterUtil.getString(
				dxpUserGroup.getId(),
				String.valueOf(dxpUserGroup.getUserGroupId())),
			dxpUserGroup.getName(), dxpUserGroup.getUserGroupId(),
			dxpUserGroup.getUsersCount());
	}

	private DXPUserGroupDisplay(
		String id, String name, long userGroupId, long usersCount) {

		_id = id;
		_name = name;
		_userGroupId = userGroupId;
		_usersCount = usersCount;
	}

	private final String _id;
	private final String _name;
	private final long _userGroupId;
	private final long _usersCount;

}