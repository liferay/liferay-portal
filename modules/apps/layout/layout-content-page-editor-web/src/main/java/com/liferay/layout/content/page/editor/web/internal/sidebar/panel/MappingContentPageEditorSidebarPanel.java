/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.layout.content.page.editor.web.internal.sidebar.panel;

import com.liferay.layout.content.page.editor.sidebar.panel.ContentPageEditorSidebarPanel;
import com.liferay.layout.page.template.constants.LayoutPageTemplateEntryTypeConstants;
import com.liferay.portal.kernel.language.Language;
import com.liferay.portal.kernel.log.Log;
import com.liferay.portal.kernel.log.LogFactoryUtil;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.security.permission.PermissionChecker;
import com.liferay.portal.kernel.service.LayoutLocalService;
import com.liferay.portal.kernel.service.permission.LayoutPermission;

import java.util.Locale;

/**
 * @author Eudaldo Alonso
 */
public class MappingContentPageEditorSidebarPanel
	implements ContentPageEditorSidebarPanel {

	public MappingContentPageEditorSidebarPanel(
		Language language, LayoutLocalService layoutLocalService,
		LayoutPermission layoutPermission) {

		_language = language;
		_layoutLocalService = layoutLocalService;
		_layoutPermission = layoutPermission;
	}

	@Override
	public String getIcon() {
		return "bolt";
	}

	@Override
	public String getId() {
		return "mapping";
	}

	@Override
	public String getLabel(Locale locale) {
		return _language.get(locale, "mapping");
	}

	@Override
	public boolean isVisible(
		PermissionChecker permissionChecker, long plid, int layoutType) {

		Layout layout = _layoutLocalService.fetchLayout(plid);

		if ((layout == null) ||
			(layoutType != LayoutPageTemplateEntryTypeConstants.DISPLAY_PAGE)) {

			return false;
		}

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
		MappingContentPageEditorSidebarPanel.class);

	private final Language _language;
	private final LayoutLocalService _layoutLocalService;
	private final LayoutPermission _layoutPermission;

}