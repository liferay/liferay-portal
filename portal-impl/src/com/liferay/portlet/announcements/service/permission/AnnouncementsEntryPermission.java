/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portlet.announcements.service.permission;

import com.liferay.announcements.kernel.model.AnnouncementsEntry;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.model.impl.VirtualLayout;
import com.liferay.portal.kernel.module.service.Snapshot;
import com.liferay.portal.kernel.security.auth.PrincipalException;
import com.liferay.portal.kernel.security.permission.PermissionChecker;
import com.liferay.portal.kernel.security.permission.resource.ModelResourcePermission;
import com.liferay.portal.kernel.service.LayoutLocalServiceUtil;
import com.liferay.portal.kernel.service.permission.PortletPermissionUtil;

/**
 * @author Raymond Augé
 */
public class AnnouncementsEntryPermission {

	public static void check(
			PermissionChecker permissionChecker, AnnouncementsEntry entry,
			String actionId)
		throws PortalException {

		ModelResourcePermission<AnnouncementsEntry>
			announcementsEntryModelResourcePermission =
				_announcementsEntryModelResourcePermissionSnapshot.get();

		announcementsEntryModelResourcePermission.check(
			permissionChecker, entry, actionId);
	}

	public static void check(
			PermissionChecker permissionChecker, Layout layout, String name,
			String actionId)
		throws PortalException {

		if (!contains(permissionChecker, layout, name, actionId)) {
			throw new PrincipalException.MustHavePermission(
				permissionChecker, AnnouncementsEntry.class.getName(), name,
				actionId);
		}
	}

	public static void check(
			PermissionChecker permissionChecker, long entryId, String actionId)
		throws PortalException {

		ModelResourcePermission<AnnouncementsEntry>
			announcementsEntryModelResourcePermission =
				_announcementsEntryModelResourcePermissionSnapshot.get();

		announcementsEntryModelResourcePermission.check(
			permissionChecker, entryId, actionId);
	}

	public static void check(
			PermissionChecker permissionChecker, long plid, String portletId,
			String actionId)
		throws PortalException {

		if (!contains(permissionChecker, plid, portletId, actionId)) {
			throw new PrincipalException.MustHavePermission(
				permissionChecker, AnnouncementsEntry.class.getName(),
				portletId, actionId);
		}
	}

	public static boolean contains(
			PermissionChecker permissionChecker, AnnouncementsEntry entry,
			String actionId)
		throws PortalException {

		ModelResourcePermission<AnnouncementsEntry>
			announcementsEntryModelResourcePermission =
				_announcementsEntryModelResourcePermissionSnapshot.get();

		return announcementsEntryModelResourcePermission.contains(
			permissionChecker, entry, actionId);
	}

	public static boolean contains(
		PermissionChecker permissionChecker, Layout layout, String portletId,
		String actionId) {

		if (layout instanceof VirtualLayout) {
			VirtualLayout virtualLayout = (VirtualLayout)layout;

			layout = virtualLayout.getSourceLayout();
		}

		String primKey = PortletPermissionUtil.getPrimaryKey(
			layout.getPlid(), portletId);

		return permissionChecker.hasPermission(
			layout.getGroupId(), portletId, primKey, actionId);
	}

	public static boolean contains(
			PermissionChecker permissionChecker, long entryId, String actionId)
		throws PortalException {

		ModelResourcePermission<AnnouncementsEntry>
			announcementsEntryModelResourcePermission =
				_announcementsEntryModelResourcePermissionSnapshot.get();

		return announcementsEntryModelResourcePermission.contains(
			permissionChecker, entryId, actionId);
	}

	public static boolean contains(
		PermissionChecker permissionChecker, long plid, String name,
		String actionId) {

		return contains(
			permissionChecker, LayoutLocalServiceUtil.fetchLayout(plid), name,
			actionId);
	}

	private static final Snapshot<ModelResourcePermission<AnnouncementsEntry>>
		_announcementsEntryModelResourcePermissionSnapshot = new Snapshot<>(
			AnnouncementsEntryPermission.class,
			Snapshot.cast(ModelResourcePermission.class),
			"(model.class.name=" + AnnouncementsEntry.class.getName() + ")");

}