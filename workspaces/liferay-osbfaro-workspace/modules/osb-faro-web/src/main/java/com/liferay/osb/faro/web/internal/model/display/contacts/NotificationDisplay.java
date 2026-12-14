/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.osb.faro.web.internal.model.display.contacts;

import com.liferay.osb.faro.model.FaroNotification;

/**
 * @author Geyson Silva
 */
@SuppressWarnings({"FieldCanBeLocal", "UnusedDeclaration"})
public class NotificationDisplay {

	public NotificationDisplay() {
		this(0, 0, null, null);
	}

	public NotificationDisplay(FaroNotification faroNotification) {
		this(
			faroNotification.getFaroNotificationId(),
			faroNotification.getModifiedTime(), faroNotification.getSubtype(),
			faroNotification.getType());
	}

	private NotificationDisplay(
		long id, long modifiedTime, String subtype, String type) {

		_id = id;
		_modifiedTime = modifiedTime;
		_subtype = subtype;
		_type = type;
	}

	private final long _id;
	private final long _modifiedTime;
	private final String _subtype;
	private final String _type;

}