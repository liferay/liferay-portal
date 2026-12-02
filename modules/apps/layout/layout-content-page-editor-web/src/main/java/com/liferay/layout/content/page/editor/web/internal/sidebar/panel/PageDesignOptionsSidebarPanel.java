/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.layout.content.page.editor.web.internal.sidebar.panel;

import com.liferay.layout.content.page.editor.sidebar.panel.ContentPageEditorSidebarPanel;
import com.liferay.portal.kernel.language.Language;
import com.liferay.portal.kernel.log.Log;
import com.liferay.portal.kernel.log.LogFactoryUtil;
import com.liferay.portal.kernel.security.permission.PermissionChecker;
import com.liferay.portal.kernel.service.permission.LayoutPermission;

import java.util.Locale;

/**
 * @author Víctor Galán
 */
public class PageDesignOptionsSidebarPanel
	implements ContentPageEditorSidebarPanel {

	public PageDesignOptionsSidebarPanel(
		Language language, LayoutPermission layoutPermission) {

		_language = language;
		_layoutPermission = layoutPermission;
	}

	@Override
	public String getIcon() {
		return "format";
	}

	@Override
	public String getId() {
		return "page_design_options";
	}

	@Override
	public String getLabel(Locale locale) {
		return _language.get(locale, "page-design-options");
	}

	@Override
	public boolean isVisible(
		PermissionChecker permissionChecker, long plid, int layoutType) {

		try {
			return _layoutPermission.containsLayoutRestrictedUpdatePermission(
				permissionChecker, plid);
		}
		catch (Exception exception) {
			if (_log.isDebugEnabled()) {
				_log.debug(exception);
			}
		}

		return false;
	}

	private static final Log _log = LogFactoryUtil.getLog(
		PageDesignOptionsSidebarPanel.class);

	private final Language _language;
	private final LayoutPermission _layoutPermission;

}