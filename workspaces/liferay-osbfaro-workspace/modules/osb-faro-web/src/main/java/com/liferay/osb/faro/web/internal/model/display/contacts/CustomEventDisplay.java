/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.osb.faro.web.internal.model.display.contacts;

import com.liferay.osb.faro.engine.client.model.CustomEvent;
import com.liferay.osb.faro.web.internal.model.display.main.EntityDisplay;

/**
 * @author Marcos Martins
 */
@SuppressWarnings({"FieldCanBeLocal", "UnusedDeclaration"})
public class CustomEventDisplay extends EntityDisplay {

	public CustomEventDisplay() {
		this(false, null, false, null);
	}

	public CustomEventDisplay(CustomEvent customEvent) {
		this(
			customEvent.isBlocked(), customEvent.getDisplayName(),
			customEvent.isHidden(), customEvent.getName());

		setId(customEvent.getName());
	}

	private CustomEventDisplay(
		boolean blocked, String displayName, boolean hidden, String name) {

		_blocked = blocked;
		_displayName = displayName;
		_hidden = hidden;
		_name = name;
	}

	private final boolean _blocked;
	private final String _displayName;
	private final boolean _hidden;
	private final String _name;

}