/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.layout.content.page.editor.web.internal.util;

import com.liferay.info.exception.InfoItemPermissionException;
import com.liferay.info.item.InfoItemReference;
import com.liferay.info.item.InfoItemServiceRegistry;
import com.liferay.info.item.provider.InfoItemPermissionProvider;
import com.liferay.portal.kernel.log.Log;
import com.liferay.portal.kernel.log.LogFactoryUtil;
import com.liferay.portal.kernel.security.permission.ActionKeys;
import com.liferay.portal.kernel.security.permission.PermissionChecker;

/**
 * @author Lourdes Fernández Besada
 */
public class InfoItemPermissionUtil {

	public static boolean hasViewPermission(
		InfoItemReference infoItemReference,
		InfoItemServiceRegistry infoItemServiceRegistry,
		PermissionChecker permissionChecker) {

		InfoItemPermissionProvider<?> infoItemPermissionProvider =
			infoItemServiceRegistry.getFirstInfoItemService(
				InfoItemPermissionProvider.class,
				infoItemReference.getClassName());

		if (infoItemPermissionProvider == null) {
			return true;
		}

		try {
			return infoItemPermissionProvider.hasPermission(
				permissionChecker, infoItemReference, ActionKeys.VIEW);
		}
		catch (InfoItemPermissionException infoItemPermissionException) {
			_log.error(infoItemPermissionException);

			return false;
		}
	}

	private static final Log _log = LogFactoryUtil.getLog(
		InfoItemPermissionUtil.class);

}