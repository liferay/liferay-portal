/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.security.key.secret;

import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.module.service.Snapshot;
import com.liferay.portal.kernel.service.GroupLocalService;
import com.liferay.portal.kernel.settings.GroupServiceSettingsLocator;
import com.liferay.portal.kernel.settings.SettingsLocator;

/**
 * @author Pedro Victor Silvestre
 */
public class SettingsSecretContext extends SecretContext {

	public Group getGroup() throws PortalException {
		if (!(_settingsLocator instanceof
				GroupServiceSettingsLocator groupServiceSettingsLocator)) {

			return null;
		}

		GroupLocalService groupLocalService = _groupLocalServiceSnapshot.get();

		return groupLocalService.getGroup(
			groupServiceSettingsLocator.getGroupId());
	}

	public SettingsLocator getSettingsLocator() {
		return _settingsLocator;
	}

	protected SettingsSecretContext(
		String key, SettingsLocator settingsLocator) {

		super(key);

		_settingsLocator = settingsLocator;
	}

	private static final Snapshot<GroupLocalService>
		_groupLocalServiceSnapshot = new Snapshot<>(
			SettingsSecretContext.class, GroupLocalService.class);

	private final SettingsLocator _settingsLocator;

}