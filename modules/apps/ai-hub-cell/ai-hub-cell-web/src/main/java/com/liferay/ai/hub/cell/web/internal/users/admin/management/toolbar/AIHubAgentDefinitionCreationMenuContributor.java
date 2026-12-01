/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.ai.hub.cell.web.internal.users.admin.management.toolbar;

import com.liferay.ai.hub.cell.client.AIHubCellClient;
import com.liferay.ai.hub.cell.web.internal.util.AIHubAgentDefinitionServiceAccountUtil;
import com.liferay.frontend.taglib.clay.servlet.taglib.util.DropdownItem;
import com.liferay.frontend.taglib.clay.servlet.taglib.util.DropdownItemListBuilder;
import com.liferay.portal.kernel.language.LanguageUtil;
import com.liferay.portal.kernel.portlet.LiferayPortletResponse;
import com.liferay.portal.kernel.portlet.LiferayWindowState;
import com.liferay.portal.kernel.portlet.url.builder.PortletURLBuilder;
import com.liferay.portal.kernel.security.permission.ActionKeys;
import com.liferay.portal.kernel.service.permission.PortalPermissionUtil;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.JavaConstants;
import com.liferay.portal.kernel.util.Portal;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.users.admin.management.toolbar.ServiceAccountCreationMenuContributor;

import jakarta.portlet.PortletResponse;

import jakarta.servlet.http.HttpServletRequest;

import java.util.Collections;
import java.util.List;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Stefano Motta
 */
@Component(service = ServiceAccountCreationMenuContributor.class)
public class AIHubAgentDefinitionCreationMenuContributor
	implements ServiceAccountCreationMenuContributor {

	@Override
	public List<DropdownItem> getDropdownItems(
		HttpServletRequest httpServletRequest) {

		ThemeDisplay themeDisplay =
			(ThemeDisplay)httpServletRequest.getAttribute(
				WebKeys.THEME_DISPLAY);

		if (!AIHubAgentDefinitionServiceAccountUtil.isEnabled(
				_aiHubCellClient, _portal.getCompanyId(httpServletRequest)) ||
			!PortalPermissionUtil.contains(
				themeDisplay.getPermissionChecker(), ActionKeys.ADD_USER)) {

			return Collections.emptyList();
		}

		LiferayPortletResponse liferayPortletResponse =
			_portal.getLiferayPortletResponse(
				(PortletResponse)httpServletRequest.getAttribute(
					JavaConstants.JAKARTA_PORTLET_RESPONSE));

		return DropdownItemListBuilder.add(
			dropdownItem -> {
				dropdownItem.setData(
					HashMapBuilder.<String, Object>put(
						"action", "openModal"
					).put(
						"submitButtonId",
						liferayPortletResponse.getNamespace() +
							"registerAIHubAgentDefinitionButton"
					).put(
						"submitLabel",
						LanguageUtil.get(httpServletRequest, "register")
					).put(
						"title",
						LanguageUtil.get(
							httpServletRequest, "register-agent-definition")
					).put(
						"url",
						PortletURLBuilder.createRenderURL(
							liferayPortletResponse
						).setMVCRenderCommandName(
							"/ai_hub_cell/register_ai_hub_agent_definition"
						).setRedirect(
							_portal.getCurrentURL(httpServletRequest)
						).setWindowState(
							LiferayWindowState.POP_UP
						).buildString()
					).build());
				dropdownItem.setLabel(
					LanguageUtil.get(
						httpServletRequest, "register-agent-definition"));
			}
		).build();
	}

	@Reference
	private AIHubCellClient _aiHubCellClient;

	@Reference
	private Portal _portal;

}