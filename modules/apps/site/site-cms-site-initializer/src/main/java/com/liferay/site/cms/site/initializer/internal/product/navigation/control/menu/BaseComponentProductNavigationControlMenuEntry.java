/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.site.cms.site.initializer.internal.product.navigation.control.menu;

import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.language.Language;
import com.liferay.product.navigation.control.menu.BaseProductNavigationControlMenuEntry;
import com.liferay.site.cms.site.initializer.internal.fragment.renderer.ComponentTagUtil;
import com.liferay.site.cms.site.initializer.internal.util.CMSSidebarUtil;

import jakarta.servlet.ServletContext;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.io.PrintWriter;

import java.util.Locale;
import java.util.Map;

import org.osgi.service.component.annotations.Reference;

/**
 * @author Mario Leandro
 */
public abstract class BaseComponentProductNavigationControlMenuEntry
	extends BaseProductNavigationControlMenuEntry {

	@Override
	public String getLabel(Locale locale) {
		return language.get(locale, getLabelKey());
	}

	@Override
	public String getURL(HttpServletRequest httpServletRequest) {
		return null;
	}

	@Override
	public boolean includeIcon(
			HttpServletRequest httpServletRequest,
			HttpServletResponse httpServletResponse)
		throws IOException {

		PrintWriter printWriter = httpServletResponse.getWriter();

		printWriter.write("<li class=\"control-menu-nav-item\">");

		ComponentTagUtil.renderComponent(
			getComponentName(), httpServletRequest, httpServletResponse,
			getModuleName(), getProps(httpServletRequest), servletContext);

		printWriter.write("</li>");

		return true;
	}

	@Override
	public boolean isShow(HttpServletRequest httpServletRequest)
		throws PortalException {

		if (!CMSSidebarUtil.isViewMode(httpServletRequest) ||
			!CMSSidebarUtil.isUnifiedSidebarLayout(httpServletRequest)) {

			return false;
		}

		return super.isShow(httpServletRequest);
	}

	protected abstract String getComponentName();

	protected abstract String getLabelKey();

	protected String getModuleName() {
		return "site-cms-site-initializer";
	}

	protected abstract Map<String, Object> getProps(
		HttpServletRequest httpServletRequest);

	@Reference
	protected Language language;

	@Reference(
		target = "(osgi.web.symbolicname=com.liferay.site.cms.site.initializer)"
	)
	protected ServletContext servletContext;

}