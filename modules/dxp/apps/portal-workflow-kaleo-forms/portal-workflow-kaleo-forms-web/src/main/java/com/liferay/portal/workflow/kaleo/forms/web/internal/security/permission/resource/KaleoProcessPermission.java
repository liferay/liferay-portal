/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.workflow.kaleo.forms.web.internal.security.permission.resource;

import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.module.service.Snapshot;
import com.liferay.portal.kernel.security.permission.PermissionChecker;
import com.liferay.portal.kernel.security.permission.resource.ModelResourcePermission;
import com.liferay.portal.workflow.kaleo.forms.model.KaleoProcess;

/**
 * @author Tina Tian
 */
public class KaleoProcessPermission {

	public static boolean contains(
			PermissionChecker permissionChecker, KaleoProcess kaleoProcess,
			String actionId)
		throws PortalException {

		ModelResourcePermission<KaleoProcess> modelResourcePermission =
			_kaleoProcessModelResourcePermissionSnapshot.get();

		return modelResourcePermission.contains(
			permissionChecker, kaleoProcess, actionId);
	}

	public static boolean contains(
			PermissionChecker permissionChecker, long kaleoProcessId,
			String actionId)
		throws PortalException {

		ModelResourcePermission<KaleoProcess> modelResourcePermission =
			_kaleoProcessModelResourcePermissionSnapshot.get();

		return modelResourcePermission.contains(
			permissionChecker, kaleoProcessId, actionId);
	}

	private static final Snapshot<ModelResourcePermission<KaleoProcess>>
		_kaleoProcessModelResourcePermissionSnapshot = new Snapshot<>(
			KaleoProcessPermission.class,
			Snapshot.cast(ModelResourcePermission.class),
			"(model.class.name=" + KaleoProcess.class.getName() + ")");

}