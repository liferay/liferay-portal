/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.site.cms.site.initializer.internal.servlet.taglib;

import com.liferay.portal.kernel.portlet.LiferayWindowState;
import com.liferay.portal.kernel.servlet.taglib.BaseDynamicInclude;
import com.liferay.portal.kernel.servlet.taglib.DynamicInclude;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.site.cms.site.initializer.internal.util.CMSSidebarUtil;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.io.Writer;

import org.osgi.service.component.annotations.Component;

/**
 * @author Mario Leandro
 */
@Component(
	property = {
		"dynamic.include.key=/html/common/themes/body_top.jsp#post",
		"service.ranking:Integer=-1"
	},
	service = DynamicInclude.class
)
public class CMSSidebarBodyTopDynamicInclude extends BaseDynamicInclude {

	@Override
	public void include(
			HttpServletRequest httpServletRequest,
			HttpServletResponse httpServletResponse, String key)
		throws IOException {

		ThemeDisplay themeDisplay =
			(ThemeDisplay)httpServletRequest.getAttribute(
				WebKeys.THEME_DISPLAY);

		if (!themeDisplay.isShowControlMenu() ||
			LiferayWindowState.isPopUp(httpServletRequest) ||
			!CMSSidebarUtil.isViewMode(httpServletRequest) ||
			!CMSSidebarUtil.isUnifiedSidebarLayout(httpServletRequest)) {

			return;
		}

		Writer writer = httpServletResponse.getWriter();

		writer.write(
			"<div class=\"cadmin\" id=\"com_liferay_site_cms_site_" +
				"initializer_cms_sidebar_toggler_container\"></div>");
	}

}