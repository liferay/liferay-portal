/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.security.auto.login.internal.model.listener;

import com.liferay.portal.kernel.model.BaseModelListener;
import com.liferay.portal.kernel.model.ModelListener;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.service.RememberMeTokenLocalService;

import java.util.Objects;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Tina Tian
 */
@Component(service = ModelListener.class)
public class UserModelListener extends BaseModelListener<User> {

	@Override
	public void onAfterUpdate(User originalUser, User user) {
		if (Objects.equals(originalUser.getPassword(), user.getPassword()) &&
			(originalUser.isPasswordEncrypted() ==
				user.isPasswordEncrypted())) {

			return;
		}

		_rememberMeTokenLocalService.deleteUserRememberMeTokens(
			user.getUserId());
	}

	@Override
	public void onBeforeRemove(User user) {
		_rememberMeTokenLocalService.deleteUserRememberMeTokens(
			user.getUserId());
	}

	@Reference
	private RememberMeTokenLocalService _rememberMeTokenLocalService;

}