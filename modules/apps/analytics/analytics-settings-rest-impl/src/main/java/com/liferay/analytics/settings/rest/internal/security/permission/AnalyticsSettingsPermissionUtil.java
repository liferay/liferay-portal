/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.analytics.settings.rest.internal.security.permission;

import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.log.Log;
import com.liferay.portal.kernel.log.LogFactoryUtil;
import com.liferay.portal.kernel.model.role.RoleConstants;
import com.liferay.portal.kernel.security.permission.PermissionChecker;
import com.liferay.portal.kernel.service.RoleLocalService;

/**
 * @author Nilton Vieira
 */
public class AnalyticsSettingsPermissionUtil {

	public static boolean hasPermission(
		PermissionChecker permissionChecker,
		RoleLocalService roleLocalService) {

		if (permissionChecker == null) {
			return false;
		}

		if (permissionChecker.isCompanyAdmin()) {
			return true;
		}

		try {
			return roleLocalService.hasUserRole(
				permissionChecker.getUserId(), permissionChecker.getCompanyId(),
				RoleConstants.ANALYTICS_ADMINISTRATOR, true);
		}
		catch (PortalException portalException) {
			_log.error(portalException);

			return false;
		}
	}

	private static final Log _log = LogFactoryUtil.getLog(
		AnalyticsSettingsPermissionUtil.class);

}