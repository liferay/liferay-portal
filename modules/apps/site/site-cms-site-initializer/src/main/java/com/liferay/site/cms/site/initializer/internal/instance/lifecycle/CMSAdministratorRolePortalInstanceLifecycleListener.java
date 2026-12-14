/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.site.cms.site.initializer.internal.instance.lifecycle;

import com.liferay.portal.instance.lifecycle.BasePortalInstanceLifecycleListener;
import com.liferay.portal.instance.lifecycle.PortalInstanceLifecycleListener;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.model.Company;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.GroupConstants;
import com.liferay.portal.kernel.model.ResourceConstants;
import com.liferay.portal.kernel.model.Role;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.model.role.RoleConstants;
import com.liferay.portal.kernel.security.permission.ActionKeys;
import com.liferay.portal.kernel.service.GroupLocalService;
import com.liferay.portal.kernel.service.ResourcePermissionLocalService;
import com.liferay.portal.kernel.service.RoleLocalService;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Jürgen Kappler
 */
@Component(service = PortalInstanceLifecycleListener.class)
public class CMSAdministratorRolePortalInstanceLifecycleListener
	extends BasePortalInstanceLifecycleListener {

	@Override
	public void portalInstanceRegistered(Company company)
		throws PortalException {

		Role role = _roleLocalService.fetchRole(
			company.getCompanyId(), RoleConstants.CMS_ADMINISTRATOR);

		if (role == null) {
			return;
		}

		_resourcePermissionLocalService.removeResourcePermission(
			company.getCompanyId(), User.class.getName(),
			ResourceConstants.SCOPE_COMPANY,
			String.valueOf(company.getCompanyId()), role.getRoleId(),
			ActionKeys.UPDATE);

		Group group = _groupLocalService.fetchGroup(
			company.getCompanyId(), GroupConstants.CMS);

		if (group == null) {
			return;
		}

		_updateGroupResourcePermission(
			company, group, role, ActionKeys.EXPORT_IMPORT_LAYOUTS);
		_updateGroupResourcePermission(
			company, group, role, ActionKeys.EXPORT_IMPORT_PORTLET_INFO);
		_updateGroupResourcePermission(
			company, group, role, ActionKeys.MANAGE_STAGING);
	}

	private void _updateGroupResourcePermission(
			Company company, Group group, Role role, String actionId)
		throws PortalException {

		if (!_resourcePermissionLocalService.hasResourcePermission(
				company.getCompanyId(), Group.class.getName(),
				ResourceConstants.SCOPE_COMPANY,
				String.valueOf(company.getCompanyId()), role.getRoleId(),
				actionId)) {

			return;
		}

		_resourcePermissionLocalService.removeResourcePermission(
			company.getCompanyId(), Group.class.getName(),
			ResourceConstants.SCOPE_COMPANY,
			String.valueOf(company.getCompanyId()), role.getRoleId(), actionId);

		_resourcePermissionLocalService.addResourcePermission(
			company.getCompanyId(), Group.class.getName(),
			ResourceConstants.SCOPE_GROUP, String.valueOf(group.getGroupId()),
			role.getRoleId(), actionId);
	}

	@Reference
	private GroupLocalService _groupLocalService;

	@Reference
	private ResourcePermissionLocalService _resourcePermissionLocalService;

	@Reference
	private RoleLocalService _roleLocalService;

}