/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.osb.faro.util;

import com.liferay.layout.page.template.model.LayoutPageTemplateEntry;
import com.liferay.layout.page.template.service.LayoutPageTemplateEntryLocalServiceUtil;
import com.liferay.osb.faro.constants.FaroUserConstants;
import com.liferay.osb.faro.model.FaroProject;
import com.liferay.osb.faro.model.FaroUser;
import com.liferay.osb.faro.service.FaroUserLocalServiceUtil;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.model.LayoutConstants;
import com.liferay.portal.kernel.model.ResourceConstants;
import com.liferay.portal.kernel.model.Role;
import com.liferay.portal.kernel.model.role.RoleConstants;
import com.liferay.portal.kernel.security.permission.ActionKeys;
import com.liferay.portal.kernel.service.GroupLocalServiceUtil;
import com.liferay.portal.kernel.service.LayoutLocalServiceUtil;
import com.liferay.portal.kernel.service.ResourcePermissionLocalServiceUtil;
import com.liferay.portal.kernel.service.RoleLocalServiceUtil;
import com.liferay.portal.kernel.util.Validator;
import com.liferay.site.initializer.SiteInitializer;

import java.util.List;

/**
 * @author Eudaldo Alonso
 */
public class WorkspaceSiteUtil {

	public static synchronized void initialize(
			FaroProject faroProject, SiteInitializer siteInitializer)
		throws PortalException {

		Layout layout = LayoutLocalServiceUtil.fetchFirstLayout(
			faroProject.getGroupId(), false,
			LayoutConstants.DEFAULT_PARENT_LAYOUT_ID, false);

		if (layout != null) {
			return;
		}

		SiteInitializerUtil.initialize(
			GroupLocalServiceUtil.getGroup(faroProject.getGroupId()),
			siteInitializer);

		updateLayoutPermissions(faroProject);

		updateMasterLayouts(faroProject);

		for (FaroUser faroUser :
				FaroUserLocalServiceUtil.getFaroUsersByStatus(
					faroProject.getGroupId(),
					FaroUserConstants.STATUS_APPROVED)) {

			if (faroUser.getLiveUserId() > 0) {
				GroupLocalServiceUtil.addUserGroup(
					faroUser.getLiveUserId(), faroUser.getGroupId());
			}

			FaroUserLocalServiceUtil.updateUserGroupRoles(faroUser);
		}
	}

	public static void updateLayoutPermissions(FaroProject faroProject)
		throws PortalException {

		boolean dataPlatform = faroProject.isDataPlatform();
		Role role = RoleLocalServiceUtil.getRole(
			faroProject.getCompanyId(), RoleConstants.SITE_MEMBER);

		List<Layout> layouts = LayoutLocalServiceUtil.getLayouts(
			faroProject.getGroupId(), false);

		for (Layout layout : layouts) {
			if (layout.isDraftLayout()) {
				continue;
			}

			String faroRequirement = layout.getTypeSettingsProperty(
				"faroRequirement");

			if (Validator.isNull(faroRequirement)) {
				continue;
			}

			_updateLayoutPermission(
				dataPlatform, faroProject, faroRequirement, layout, role);
		}
	}

	public static void updateMasterLayouts(FaroProject faroProject) {
		String faviconFileEntryERC = "AC_FAVICON";

		if (faroProject.isDataPlatform()) {
			faviconFileEntryERC = "LDP_FAVICON";
		}

		_updateMasterLayout(
			faviconFileEntryERC, faroProject.getGroupId(),
			"liferay-data-platform-editor-master");
		_updateMasterLayout(
			faviconFileEntryERC, faroProject.getGroupId(),
			"liferay-data-platform-master");
		_updateMasterLayout(
			faviconFileEntryERC, faroProject.getGroupId(),
			"liferay-data-platform-settings-master");
	}

	private static void _updateLayoutPermission(
			boolean dataPlatform, FaroProject faroProject,
			String faroRequirement, Layout layout, Role role)
		throws PortalException {

		String[] actionIds = {};

		if ((faroRequirement.equals("ac") && !dataPlatform) ||
			(faroRequirement.equals("ldp") && dataPlatform) ||
			(faroRequirement.equals("recommendations") &&
			 faroProject.isRecommendationsEnabled())) {

			actionIds = new String[] {ActionKeys.VIEW};
		}

		ResourcePermissionLocalServiceUtil.setResourcePermissions(
			layout.getCompanyId(), Layout.class.getName(),
			ResourceConstants.SCOPE_INDIVIDUAL,
			String.valueOf(layout.getPlid()), role.getRoleId(), actionIds);
	}

	private static void _updateMasterLayout(
		String faviconFileEntryERC, long groupId,
		String layoutPageTemplateEntryKey) {

		LayoutPageTemplateEntry layoutPageTemplateEntry =
			LayoutPageTemplateEntryLocalServiceUtil.
				fetchLayoutPageTemplateEntry(
					groupId, layoutPageTemplateEntryKey);

		if (layoutPageTemplateEntry == null) {
			return;
		}

		Layout layout = LayoutLocalServiceUtil.fetchLayout(
			layoutPageTemplateEntry.getPlid());

		layout.setFaviconFileEntryERC(faviconFileEntryERC);

		LayoutLocalServiceUtil.updateLayout(layout);
	}

}