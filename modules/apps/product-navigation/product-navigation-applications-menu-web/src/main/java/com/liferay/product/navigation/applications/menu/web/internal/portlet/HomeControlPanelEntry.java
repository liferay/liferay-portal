/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.product.navigation.applications.menu.web.internal.portlet;

import com.liferay.application.list.PanelApp;
import com.liferay.application.list.PanelAppRegistry;
import com.liferay.application.list.PanelCategory;
import com.liferay.application.list.constants.PanelCategoryKeys;
import com.liferay.application.list.util.PanelCategoryRegistryUtil;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.Portlet;
import com.liferay.portal.kernel.portlet.BaseControlPanelEntry;
import com.liferay.portal.kernel.portlet.ControlPanelEntry;
import com.liferay.portal.kernel.security.permission.PermissionChecker;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.product.navigation.applications.menu.web.internal.constants.ProductNavigationApplicationsMenuPortletKeys;

import java.util.Map;
import java.util.Objects;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Mario Leandro
 */
@Component(
	property = {
		"jakarta.portlet.name=" + ProductNavigationApplicationsMenuPortletKeys.APPLICATIONS_HOME,
		"jakarta.portlet.name=" + ProductNavigationApplicationsMenuPortletKeys.COMMERCE_HOME,
		"jakarta.portlet.name=" + ProductNavigationApplicationsMenuPortletKeys.CONTROL_PANEL_HOME
	},
	service = ControlPanelEntry.class
)
public class HomeControlPanelEntry extends BaseControlPanelEntry {

	@Override
	protected boolean hasPermissionImplicitlyGranted(
			PermissionChecker permissionChecker, Group group, Portlet portlet)
		throws Exception {

		String panelCategoryKey = _panelCategoryKeys.get(
			portlet.getPortletId());

		if (!_isShowPanelCategory(panelCategoryKey, permissionChecker, group)) {
			return super.hasPermissionImplicitlyGranted(
				permissionChecker, group, portlet);
		}

		PanelApp panelApp = _panelAppRegistry.getFirstAvailablePanelApp(
			portlet.getPortletId(), panelCategoryKey, permissionChecker, group);

		if (panelApp != null) {
			return true;
		}

		return super.hasPermissionImplicitlyGranted(
			permissionChecker, group, portlet);
	}

	private boolean _isShowPanelCategory(
		String panelCategoryKey, PermissionChecker permissionChecker,
		Group group) {

		for (PanelCategory panelCategory :
				PanelCategoryRegistryUtil.getChildPanelCategories(
					PanelCategoryKeys.APPLICATIONS_MENU, permissionChecker,
					group)) {

			if (Objects.equals(panelCategory.getKey(), panelCategoryKey)) {
				return true;
			}
		}

		return false;
	}

	private static final Map<String, String> _panelCategoryKeys =
		HashMapBuilder.put(
			ProductNavigationApplicationsMenuPortletKeys.APPLICATIONS_HOME,
			PanelCategoryKeys.APPLICATIONS_MENU_APPLICATIONS
		).put(
			ProductNavigationApplicationsMenuPortletKeys.COMMERCE_HOME,
			PanelCategoryKeys.COMMERCE
		).put(
			ProductNavigationApplicationsMenuPortletKeys.CONTROL_PANEL_HOME,
			PanelCategoryKeys.CONTROL_PANEL
		).build();

	@Reference
	private PanelAppRegistry _panelAppRegistry;

}