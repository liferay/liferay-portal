/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.site.cms.site.initializer.internal.product.navigation.control.menu;

import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.feature.flag.FeatureFlagManagerUtil;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.PortalUtil;
import com.liferay.product.navigation.control.menu.ProductNavigationControlMenuEntry;
import com.liferay.product.navigation.control.menu.constants.ProductNavigationControlMenuCategoryKeys;
import com.liferay.site.cms.site.initializer.internal.util.InfoItemUtil;

import jakarta.servlet.http.HttpServletRequest;

import java.util.Collections;
import java.util.Map;

import org.osgi.service.component.annotations.Component;

/**
 * @author Mario Leandro
 */
@Component(
	property = {
		"product.navigation.control.menu.category.key=" + ProductNavigationControlMenuCategoryKeys.USER,
		"product.navigation.control.menu.entry.cms=true",
		"product.navigation.control.menu.entry.order:Integer=570"
	},
	service = ProductNavigationControlMenuEntry.class
)
public class AIAssistantComponentProductNavigationControlMenuEntry
	extends BaseComponentProductNavigationControlMenuEntry {

	@Override
	public boolean isShow(HttpServletRequest httpServletRequest)
		throws PortalException {

		if (!FeatureFlagManagerUtil.isEnabled(
				PortalUtil.getCompanyId(httpServletRequest), "LPD-62272")) {

			return false;
		}

		return super.isShow(httpServletRequest);
	}

	@Override
	protected String getComponentName() {
		return "AIAssistantTriggerButton";
	}

	@Override
	protected String getLabelKey() {
		return "ai-assistant";
	}

	@Override
	protected String getModuleName() {
		return "ai-hub-cell-js-components-web";
	}

	@Override
	protected Map<String, Object> getProps(
		HttpServletRequest httpServletRequest) {

		return HashMapBuilder.<String, Object>put(
			"context",
			Collections.singletonMap(
				"groupId", InfoItemUtil.getGroupId(httpServletRequest))
		).put(
			"hideLabel", true
		).put(
			"instructionDefinitionScope", "cms"
		).put(
			"presentation", "dropdown"
		).put(
			"round", true
		).put(
			"size", "sm"
		).build();
	}

}