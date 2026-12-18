/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.site.cms.site.initializer.internal.template;

import com.liferay.portal.kernel.template.TemplateContextContributor;
import com.liferay.portal.kernel.util.GetterUtil;
import com.liferay.site.cms.site.initializer.internal.util.CMSSidebarUtil;

import jakarta.servlet.http.HttpServletRequest;

import java.util.Map;

import org.osgi.service.component.annotations.Component;

/**
 * @author Mario Leandro
 */
@Component(
	property = "type=" + TemplateContextContributor.TYPE_THEME,
	service = TemplateContextContributor.class
)
public class CMSSidebarTemplateContextContributor
	implements TemplateContextContributor {

	@Override
	public void prepare(
		Map<String, Object> contextObjects,
		HttpServletRequest httpServletRequest) {

		if (!CMSSidebarUtil.isUnifiedSidebarLayout(httpServletRequest)) {
			return;
		}

		String cssClass = GetterUtil.getString(
			contextObjects.get("bodyCssClass"));

		if (!CMSSidebarUtil.isViewMode(httpServletRequest)) {
			contextObjects.put(
				"bodyCssClass", cssClass + " cms-unified-sidebar-edit");

			return;
		}

		cssClass += " cms-unified-sidebar";

		if (CMSSidebarUtil.isSidebarOpen(httpServletRequest)) {
			cssClass += " c-slideout-push c-slideout-shown";
		}

		contextObjects.put("bodyCssClass", cssClass);
	}

}