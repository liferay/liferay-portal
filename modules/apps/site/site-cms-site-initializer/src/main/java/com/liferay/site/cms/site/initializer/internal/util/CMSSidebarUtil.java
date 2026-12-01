/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.site.cms.site.initializer.internal.util;

import com.liferay.layout.page.template.model.LayoutPageTemplateEntry;
import com.liferay.layout.page.template.service.LayoutPageTemplateEntryLocalService;
import com.liferay.portal.kernel.feature.flag.FeatureFlagManagerUtil;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.module.service.Snapshot;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.Constants;
import com.liferay.portal.kernel.util.ParamUtil;
import com.liferay.portal.kernel.util.PortalUtil;
import com.liferay.portal.kernel.util.SessionClicks;
import com.liferay.portal.kernel.util.SetUtil;
import com.liferay.portal.kernel.util.WebKeys;

import jakarta.servlet.http.HttpServletRequest;

import java.util.Objects;
import java.util.Set;

/**
 * @author Mario Leandro
 */
public class CMSSidebarUtil {

	public static final String SESSION_KEY_SIDEBAR_STATE =
		"com.liferay.application.list_sidebarState";

	public static boolean isSidebarOpen(HttpServletRequest httpServletRequest) {
		String sidebarState = SessionClicks.get(
			httpServletRequest, SESSION_KEY_SIDEBAR_STATE, "closed");

		return Objects.equals(sidebarState, "open");
	}

	public static boolean isUnifiedSidebarLayout(
		HttpServletRequest httpServletRequest) {

		ThemeDisplay themeDisplay =
			(ThemeDisplay)httpServletRequest.getAttribute(
				WebKeys.THEME_DISPLAY);

		if ((themeDisplay == null) || !themeDisplay.isSignedIn() ||
			!FeatureFlagManagerUtil.isEnabled(
				themeDisplay.getCompanyId(), "LPD-88120")) {

			return false;
		}

		Group group = themeDisplay.getScopeGroup();

		if (!group.isCMS()) {
			return false;
		}

		Layout layout = themeDisplay.getLayout();

		if (layout == null) {
			return false;
		}

		LayoutPageTemplateEntryLocalService
			layoutPageTemplateEntryLocalService =
				_layoutPageTemplateEntryLocalServiceSnapshot.get();

		LayoutPageTemplateEntry layoutPageTemplateEntry =
			layoutPageTemplateEntryLocalService.
				fetchLayoutPageTemplateEntryByPlid(
					layout.getMasterLayoutPlid());

		if (layoutPageTemplateEntry == null) {

			// The page editor opens a draft of the master page itself.

			layoutPageTemplateEntry =
				layoutPageTemplateEntryLocalService.
					fetchLayoutPageTemplateEntryByPlid(
						layout.isDraftLayout() ? layout.getClassPK() :
							layout.getPlid());
		}

		if (layoutPageTemplateEntry == null) {
			return false;
		}

		return _sidebarMasterLayoutPageTemplateEntryKeys.contains(
			layoutPageTemplateEntry.getLayoutPageTemplateEntryKey());
	}

	public static boolean isViewMode(HttpServletRequest httpServletRequest) {
		String layoutMode = ParamUtil.getString(
			PortalUtil.getOriginalServletRequest(httpServletRequest),
			"p_l_mode", Constants.VIEW);

		return Objects.equals(layoutMode, Constants.VIEW);
	}

	private static final Snapshot<LayoutPageTemplateEntryLocalService>
		_layoutPageTemplateEntryLocalServiceSnapshot = new Snapshot<>(
			CMSSidebarUtil.class, LayoutPageTemplateEntryLocalService.class);
	private static final Set<String> _sidebarMasterLayoutPageTemplateEntryKeys =
		SetUtil.fromArray("cms-master", "cms-space-master");

}