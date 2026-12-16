/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.ai.hub.cell.web.internal.portlet.action;

import com.liferay.ai.hub.cell.client.AIHubCellClient;
import com.liferay.ai.hub.cell.web.internal.display.context.RegisterAIHubAgentDefinitionDisplayContext;
import com.liferay.ai.hub.cell.web.internal.util.AIHubAgentDefinitionServiceAccountUtil;
import com.liferay.portal.kernel.portlet.bridges.mvc.MVCRenderCommand;
import com.liferay.portal.kernel.portlet.bridges.mvc.constants.MVCRenderConstants;
import com.liferay.portal.kernel.security.auth.PrincipalException;
import com.liferay.portal.kernel.security.permission.ActionKeys;
import com.liferay.portal.kernel.service.UserLocalService;
import com.liferay.portal.kernel.service.permission.PortalPermissionUtil;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.Portal;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.users.admin.constants.UsersAdminPortletKeys;

import jakarta.portlet.PortletException;
import jakarta.portlet.RenderRequest;
import jakarta.portlet.RenderResponse;

import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.ServletContext;
import jakarta.servlet.http.HttpServletRequest;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Stefano Motta
 */
@Component(
	property = {
		"jakarta.portlet.name=" + UsersAdminPortletKeys.SERVICE_ACCOUNTS,
		"mvc.command.name=/ai_hub_cell/register_ai_hub_agent_definition"
	},
	service = MVCRenderCommand.class
)
public class RegisterAIHubAgentDefinitionMVCRenderCommand
	implements MVCRenderCommand {

	@Override
	public String render(
			RenderRequest renderRequest, RenderResponse renderResponse)
		throws PortletException {

		try {
			ThemeDisplay themeDisplay =
				(ThemeDisplay)renderRequest.getAttribute(WebKeys.THEME_DISPLAY);

			PortalPermissionUtil.check(
				themeDisplay.getPermissionChecker(), ActionKeys.ADD_USER);
		}
		catch (PrincipalException principalException) {
			throw new PortletException(principalException);
		}

		HttpServletRequest httpServletRequest = _portal.getHttpServletRequest(
			renderRequest);

		if (!AIHubAgentDefinitionServiceAccountUtil.isEnabled(
				_aiHubCellClient, _portal.getCompanyId(httpServletRequest))) {

			throw new PortletException(
				"AI Hub agent definition registration is not available");
		}

		httpServletRequest.setAttribute(
			WebKeys.PORTLET_DISPLAY_CONTEXT,
			new RegisterAIHubAgentDefinitionDisplayContext(
				_aiHubCellClient, httpServletRequest,
				_portal.getLiferayPortletResponse(renderResponse),
				_userLocalService));

		try {
			RequestDispatcher requestDispatcher =
				_servletContext.getRequestDispatcher(
					"/register_ai_hub_agent_definition.jsp");

			requestDispatcher.include(
				httpServletRequest,
				_portal.getHttpServletResponse(renderResponse));
		}
		catch (Exception exception) {
			throw new PortletException(exception);
		}

		return MVCRenderConstants.MVC_PATH_VALUE_SKIP_DISPATCH;
	}

	@Reference
	private AIHubCellClient _aiHubCellClient;

	@Reference
	private Portal _portal;

	@Reference(target = "(osgi.web.symbolicname=com.liferay.ai.hub.cell.web)")
	private ServletContext _servletContext;

	@Reference
	private UserLocalService _userLocalService;

}