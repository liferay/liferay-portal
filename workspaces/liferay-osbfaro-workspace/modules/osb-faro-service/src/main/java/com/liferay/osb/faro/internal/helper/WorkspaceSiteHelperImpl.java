/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.osb.faro.internal.helper;

import com.liferay.layout.page.template.model.LayoutPageTemplateEntry;
import com.liferay.layout.page.template.service.LayoutPageTemplateEntryLocalService;
import com.liferay.osb.faro.constants.FaroUserConstants;
import com.liferay.osb.faro.helper.WorkspaceSiteHelper;
import com.liferay.osb.faro.internal.util.SiteInitializerUtil;
import com.liferay.osb.faro.model.FaroProject;
import com.liferay.osb.faro.model.FaroUser;
import com.liferay.osb.faro.service.FaroUserLocalService;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.model.LayoutConstants;
import com.liferay.portal.kernel.model.ResourceConstants;
import com.liferay.portal.kernel.model.Role;
import com.liferay.portal.kernel.model.role.RoleConstants;
import com.liferay.portal.kernel.security.permission.ActionKeys;
import com.liferay.portal.kernel.service.GroupLocalService;
import com.liferay.portal.kernel.service.LayoutLocalService;
import com.liferay.portal.kernel.service.ResourcePermissionLocalService;
import com.liferay.portal.kernel.service.RoleLocalService;
import com.liferay.portal.kernel.util.Validator;
import com.liferay.site.initializer.SiteInitializer;

import java.util.List;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Eudaldo Alonso
 */
@Component(service = WorkspaceSiteHelper.class)
public class WorkspaceSiteHelperImpl implements WorkspaceSiteHelper {

	@Override
	public synchronized void initialize(FaroProject faroProject)
		throws PortalException {

		Layout layout = _layoutLocalService.fetchFirstLayout(
			faroProject.getGroupId(), false,
			LayoutConstants.DEFAULT_PARENT_LAYOUT_ID, false);

		if (layout != null) {
			return;
		}

		SiteInitializerUtil.initialize(
			_groupLocalService.getGroup(faroProject.getGroupId()),
			_siteInitializer);

		updateLayoutPermissions(faroProject);

		updateMasterLayouts(faroProject);

		for (FaroUser faroUser :
				_faroUserLocalService.getFaroUsersByStatus(
					faroProject.getGroupId(),
					FaroUserConstants.STATUS_APPROVED)) {

			if (faroUser.getLiveUserId() > 0) {
				_groupLocalService.addUserGroup(
					faroUser.getLiveUserId(), faroUser.getGroupId());
			}

			_faroUserLocalService.updateUserGroupRoles(faroUser);
		}
	}

	@Override
	public void updateLayoutPermissions(FaroProject faroProject)
		throws PortalException {

		boolean dataPlatform = faroProject.isDataPlatform();
		Role role = _roleLocalService.getRole(
			faroProject.getCompanyId(), RoleConstants.SITE_MEMBER);

		List<Layout> layouts = _layoutLocalService.getLayouts(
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

	@Override
	public void updateMasterLayouts(FaroProject faroProject) {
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

	private void _updateLayoutPermission(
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

		_resourcePermissionLocalService.setResourcePermissions(
			layout.getCompanyId(), Layout.class.getName(),
			ResourceConstants.SCOPE_INDIVIDUAL,
			String.valueOf(layout.getPlid()), role.getRoleId(), actionIds);
	}

	private void _updateMasterLayout(
		String faviconFileEntryERC, long groupId,
		String layoutPageTemplateEntryKey) {

		LayoutPageTemplateEntry layoutPageTemplateEntry =
			_layoutPageTemplateEntryLocalService.fetchLayoutPageTemplateEntry(
				groupId, layoutPageTemplateEntryKey);

		if (layoutPageTemplateEntry == null) {
			return;
		}

		Layout layout = _layoutLocalService.fetchLayout(
			layoutPageTemplateEntry.getPlid());

		layout.setFaviconFileEntryERC(faviconFileEntryERC);

		_layoutLocalService.updateLayout(layout);
	}

	@Reference
	private FaroUserLocalService _faroUserLocalService;

	@Reference
	private GroupLocalService _groupLocalService;

	@Reference
	private LayoutLocalService _layoutLocalService;

	@Reference
	private LayoutPageTemplateEntryLocalService
		_layoutPageTemplateEntryLocalService;

	@Reference
	private ResourcePermissionLocalService _resourcePermissionLocalService;

	@Reference
	private RoleLocalService _roleLocalService;

	@Reference(
		target = "(site.initializer.key=com.liferay.osb.faro.workspace.site.initializer)"
	)
	private SiteInitializer _siteInitializer;

}