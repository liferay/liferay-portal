/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.announcements.web.internal.security.permission.resource;

import com.liferay.announcements.kernel.model.AnnouncementsEntry;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.security.permission.PermissionChecker;
import com.liferay.portal.kernel.security.permission.resource.ModelResourcePermission;
import com.liferay.portal.kernel.security.permission.resource.PortletResourcePermission;
import com.liferay.portlet.announcements.service.permission.AnnouncementsEntryPermission;

import org.osgi.service.component.annotations.Component;

/**
 * @author Tina Tian
 */
@Component(
	property = "model.class.name=com.liferay.announcements.kernel.model.AnnouncementsEntry",
	service = ModelResourcePermission.class
)
public class AnnouncementsEntryModelResourcePermission
	implements ModelResourcePermission<AnnouncementsEntry> {

	@Override
	public void check(
			PermissionChecker permissionChecker, AnnouncementsEntry entry,
			String actionId)
		throws PortalException {

		AnnouncementsEntryPermission.check(permissionChecker, entry, actionId);
	}

	@Override
	public void check(
			PermissionChecker permissionChecker, long entryId, String actionId)
		throws PortalException {

		AnnouncementsEntryPermission.check(
			permissionChecker, entryId, actionId);
	}

	@Override
	public boolean contains(
			PermissionChecker permissionChecker, AnnouncementsEntry entry,
			String actionId)
		throws PortalException {

		return AnnouncementsEntryPermission.contains(
			permissionChecker, entry, actionId);
	}

	@Override
	public boolean contains(
			PermissionChecker permissionChecker, long entryId, String actionId)
		throws PortalException {

		return AnnouncementsEntryPermission.contains(
			permissionChecker, entryId, actionId);
	}

	@Override
	public String getModelName() {
		return AnnouncementsEntry.class.getName();
	}

	@Override
	public PortletResourcePermission getPortletResourcePermission() {
		return null;
	}

}