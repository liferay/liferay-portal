/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.osb.faro.web.internal.model.display.contacts;

import com.liferay.osb.faro.model.FaroPreferences;
import com.liferay.osb.faro.web.internal.model.preferences.WorkspacePreferences;
import com.liferay.osb.faro.web.internal.util.JSONUtil;

/**
 * @author Matthew Kong
 */
@SuppressWarnings({"FieldCanBeLocal", "UnusedDeclaration"})
public class FaroPreferencesDisplay {

	public FaroPreferencesDisplay() {
		this(0, 0, null);
	}

	public FaroPreferencesDisplay(FaroPreferences faroPreferences)
		throws Exception {

		this(
			faroPreferences,
			JSONUtil.readValue(
				faroPreferences.getPreferences(), WorkspacePreferences.class));
	}

	public FaroPreferencesDisplay(
		FaroPreferences faroPreferences,
		WorkspacePreferences workspacePreferences) {

		this(
			faroPreferences.getGroupId(), faroPreferences.getOwnerId(),
			workspacePreferences);
	}

	public FaroPreferencesDisplay(long groupId, long ownerId) {
		this(groupId, ownerId, new WorkspacePreferences());
	}

	private FaroPreferencesDisplay(
		long groupId, long ownerId, WorkspacePreferences preferences) {

		_groupId = groupId;
		_ownerId = ownerId;
		_preferences = preferences;
	}

	private final long _groupId;
	private final long _ownerId;
	private final WorkspacePreferences _preferences;

}