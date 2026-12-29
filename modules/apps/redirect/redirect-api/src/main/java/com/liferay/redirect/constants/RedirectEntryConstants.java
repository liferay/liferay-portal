/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.redirect.constants;

/**
 * @author Jonathan McCann
 */
public class RedirectEntryConstants {

	public static final int TYPE_ALIAS = 0;

	public static final int TYPE_PATTERN = 1;

	public static final int USER_AGENT_ALL = 0;

	public static final int USER_AGENT_BOT = 1;

	public static final int USER_AGENT_HUMAN = 2;

	public static String getUserAgentLabel(int userAgent) {
		if (userAgent == USER_AGENT_ALL) {
			return "all";
		}
		else if (userAgent == USER_AGENT_BOT) {
			return "bot";
		}
		else if (userAgent == USER_AGENT_HUMAN) {
			return "human";
		}

		return null;
	}

}