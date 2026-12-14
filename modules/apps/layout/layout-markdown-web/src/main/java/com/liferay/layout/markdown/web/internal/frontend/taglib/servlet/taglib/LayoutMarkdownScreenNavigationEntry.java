/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.layout.markdown.web.internal.frontend.taglib.servlet.taglib;

import com.liferay.frontend.taglib.servlet.taglib.ScreenNavigationEntry;
import com.liferay.frontend.taglib.servlet.taglib.util.JSPRenderer;
import com.liferay.layout.admin.constants.LayoutScreenNavigationEntryConstants;
import com.liferay.layout.markdown.web.internal.constants.LayoutMarkdownWebKeys;
import com.liferay.layout.markdown.web.internal.display.context.LayoutMarkdownDisplayContext;
import com.liferay.portal.kernel.feature.flag.FeatureFlagManagerUtil;
import com.liferay.portal.kernel.language.Language;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.model.LayoutConstants;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.portlet.LiferayPortletRequest;
import com.liferay.portal.kernel.security.permission.PermissionCheckerFactory;
import com.liferay.portal.kernel.service.LayoutLocalService;
import com.liferay.portal.kernel.service.UserLocalService;
import com.liferay.portal.kernel.service.permission.LayoutPermission;
import com.liferay.portal.kernel.util.JavaConstants;
import com.liferay.portal.kernel.util.ParamUtil;
import com.liferay.portal.kernel.util.Portal;
import com.liferay.portal.kernel.util.PrefsProps;
import com.liferay.staging.StagingGroupHelper;

import jakarta.portlet.PortletRequest;
import jakarta.portlet.PortletResponse;

import jakarta.servlet.ServletContext;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

import java.util.Locale;
import java.util.Objects;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Balázs Sáfrány-Kovalik
 */
@Component(
	property = "screen.navigation.entry.order:Integer=4",
	service = ScreenNavigationEntry.class
)
public class LayoutMarkdownScreenNavigationEntry
	implements ScreenNavigationEntry<Layout> {

	@Override
	public String getCategoryKey() {
		return LayoutScreenNavigationEntryConstants.CATEGORY_KEY_GENERAL;
	}

	@Override
	public String getEntryKey() {
		return _ENTRY_KEY_MARKDOWN;
	}

	@Override
	public String getLabel(Locale locale) {
		return _language.get(locale, _ENTRY_KEY_MARKDOWN);
	}

	@Override
	public String getScreenNavigationKey() {
		return LayoutScreenNavigationEntryConstants.
			SCREEN_NAVIGATION_KEY_LAYOUT;
	}

	@Override
	public String getStatusLabel(Locale locale, Layout layout) {
		return _language.get(locale, "new");
	}

	@Override
	public String getStatusStyle(Layout layout) {
		return "info";
	}

	@Override
	public boolean isVisible(User user, Layout layout) {
		if (!FeatureFlagManagerUtil.isEnabled(
				layout.getCompanyId(), "LPD-100037") ||
			layout.isDraftLayout() ||
			!Objects.equals(layout.getType(), LayoutConstants.TYPE_CONTENT)) {

			return false;
		}

		Group group = layout.getGroup();

		if (group.isLayoutPrototype() || group.isLayoutSetPrototype() ||
			layout.isPrivateLayout() ||
			_stagingGroupHelper.isLiveGroup(group)) {

			return false;
		}

		return true;
	}

	@Override
	public void render(
			HttpServletRequest httpServletRequest,
			HttpServletResponse httpServletResponse)
		throws IOException {

		LiferayPortletRequest liferayPortletRequest =
			_portal.getLiferayPortletRequest(
				(PortletRequest)httpServletRequest.getAttribute(
					JavaConstants.JAKARTA_PORTLET_REQUEST));

		httpServletRequest.setAttribute(
			LayoutMarkdownWebKeys.LAYOUT_MARKDOWN_DISPLAY_CONTEXT,
			new LayoutMarkdownDisplayContext(
				_language,
				_layoutLocalService.fetchLayout(
					ParamUtil.getLong(liferayPortletRequest, "selPlid")),
				_layoutLocalService, _layoutPermission, liferayPortletRequest,
				_portal.getLiferayPortletResponse(
					(PortletResponse)httpServletRequest.getAttribute(
						JavaConstants.JAKARTA_PORTLET_RESPONSE)),
				_permissionCheckerFactory, _portal, _prefsProps,
				_stagingGroupHelper, _userLocalService));

		_jspRenderer.renderJSP(
			_servletContext, httpServletRequest, httpServletResponse,
			"/layout/screen/navigation/entries/markdown.jsp");
	}

	private static final String _ENTRY_KEY_MARKDOWN = "markdown";

	@Reference
	private JSPRenderer _jspRenderer;

	@Reference
	private Language _language;

	@Reference
	private LayoutLocalService _layoutLocalService;

	@Reference
	private LayoutPermission _layoutPermission;

	@Reference
	private PermissionCheckerFactory _permissionCheckerFactory;

	@Reference
	private Portal _portal;

	@Reference
	private PrefsProps _prefsProps;

	@Reference(
		target = "(osgi.web.symbolicname=com.liferay.layout.markdown.web)"
	)
	private ServletContext _servletContext;

	@Reference
	private StagingGroupHelper _stagingGroupHelper;

	@Reference
	private UserLocalService _userLocalService;

}