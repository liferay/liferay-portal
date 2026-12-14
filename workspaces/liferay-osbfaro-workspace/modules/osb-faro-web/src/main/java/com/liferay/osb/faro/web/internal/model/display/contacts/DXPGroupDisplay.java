/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.osb.faro.web.internal.model.display.contacts;

import com.liferay.osb.faro.engine.client.model.DXPGroup;
import com.liferay.portal.kernel.util.GetterUtil;

/**
 * @author Matthew Kong
 */
@SuppressWarnings({"FieldCanBeLocal", "UnusedDeclaration"})
public class DXPGroupDisplay {

	public DXPGroupDisplay() {
		this(null, 0, null, null);
	}

	public DXPGroupDisplay(DXPGroup dxpGroup) {
		this(
			dxpGroup.getFriendlyURL(), dxpGroup.getGroupId(),
			GetterUtil.getString(
				dxpGroup.getId(), String.valueOf(dxpGroup.getGroupId())),
			GetterUtil.getString(
				dxpGroup.getDescriptiveName(), dxpGroup.getName()));
	}

	private DXPGroupDisplay(
		String friendlyURL, long groupId, String id, String name) {

		_friendlyURL = friendlyURL;
		_groupId = groupId;
		_id = id;
		_name = name;
	}

	private final String _friendlyURL;
	private final long _groupId;
	private final String _id;
	private final String _name;

}