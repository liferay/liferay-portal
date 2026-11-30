/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.workflow.kaleo.forms.internal.security.permission.resource;

import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.security.auth.PrincipalException;
import com.liferay.portal.kernel.security.permission.PermissionChecker;
import com.liferay.portal.kernel.security.permission.resource.ModelResourcePermission;
import com.liferay.portal.kernel.security.permission.resource.PortletResourcePermission;
import com.liferay.portal.workflow.kaleo.forms.constants.KaleoFormsConstants;
import com.liferay.portal.workflow.kaleo.forms.model.KaleoProcess;
import com.liferay.portal.workflow.kaleo.forms.service.KaleoProcessLocalService;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Tina Tian
 */
@Component(
	property = "model.class.name=com.liferay.portal.workflow.kaleo.forms.model.KaleoProcess",
	service = ModelResourcePermission.class
)
public class KaleoProcessModelResourcePermission
	implements ModelResourcePermission<KaleoProcess> {

	@Override
	public void check(
			PermissionChecker permissionChecker, KaleoProcess kaleoProcess,
			String actionId)
		throws PortalException {

		if (!contains(permissionChecker, kaleoProcess, actionId)) {
			throw new PrincipalException();
		}
	}

	@Override
	public void check(
			PermissionChecker permissionChecker, long primaryKey,
			String actionId)
		throws PortalException {

		if (!contains(permissionChecker, primaryKey, actionId)) {
			throw new PrincipalException();
		}
	}

	@Override
	public boolean contains(
			PermissionChecker permissionChecker, KaleoProcess kaleoProcess,
			String actionId)
		throws PortalException {

		if (permissionChecker.hasOwnerPermission(
				kaleoProcess.getCompanyId(), KaleoProcess.class.getName(),
				kaleoProcess.getKaleoProcessId(), kaleoProcess.getUserId(),
				actionId)) {

			return true;
		}

		return permissionChecker.hasPermission(
			kaleoProcess.getGroupId(), KaleoProcess.class.getName(),
			kaleoProcess.getKaleoProcessId(), actionId);
	}

	@Override
	public boolean contains(
			PermissionChecker permissionChecker, long primaryKey,
			String actionId)
		throws PortalException {

		return contains(
			permissionChecker,
			_kaleoProcessLocalService.getKaleoProcess(primaryKey), actionId);
	}

	@Override
	public String getModelName() {
		return KaleoProcess.class.getName();
	}

	@Override
	public PortletResourcePermission getPortletResourcePermission() {
		return _portletResourcePermission;
	}

	@Reference
	private KaleoProcessLocalService _kaleoProcessLocalService;

	@Reference(
		target = "(resource.name=" + KaleoFormsConstants.RESOURCE_NAME + ")"
	)
	private PortletResourcePermission _portletResourcePermission;

}