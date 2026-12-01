/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.ai.hub.cell.web.internal.display.context;

import com.liferay.ai.hub.cell.client.AIHubCellClient;
import com.liferay.ai.hub.cell.web.internal.util.AIHubAgentDefinitionServiceAccountUtil;
import com.liferay.portal.kernel.json.JSONUtil;
import com.liferay.portal.kernel.log.Log;
import com.liferay.portal.kernel.log.LogFactoryUtil;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.portlet.LiferayPortletResponse;
import com.liferay.portal.kernel.portlet.url.builder.ActionURLBuilder;
import com.liferay.portal.kernel.service.UserLocalService;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.ParamUtil;
import com.liferay.portal.kernel.util.WebKeys;

import jakarta.servlet.http.HttpServletRequest;

import java.util.List;
import java.util.Map;

/**
 * @author Stefano Motta
 */
public class RegisterAIHubAgentDefinitionDisplayContext {

	public RegisterAIHubAgentDefinitionDisplayContext(
		AIHubCellClient aiHubCellClient, HttpServletRequest httpServletRequest,
		LiferayPortletResponse liferayPortletResponse,
		UserLocalService userLocalService) {

		_aiHubCellClient = aiHubCellClient;
		_httpServletRequest = httpServletRequest;
		_liferayPortletResponse = liferayPortletResponse;
		_userLocalService = userLocalService;

		_themeDisplay = (ThemeDisplay)httpServletRequest.getAttribute(
			WebKeys.THEME_DISPLAY);
	}

	public Map<String, Object> getProps() {
		return HashMapBuilder.<String, Object>put(
			"agentDefinitions", _getAIHubAgentDefinitions()
		).put(
			"portletNamespace", _liferayPortletResponse.getNamespace()
		).put(
			"redirect", ParamUtil.getString(_httpServletRequest, "redirect")
		).put(
			"registerAIHubAgentDefinitionURL",
			ActionURLBuilder.createActionURL(
				_liferayPortletResponse
			).setActionName(
				"/ai_hub_cell/register_ai_hub_agent_definition"
			).buildString()
		).put(
			"submitButtonId",
			_liferayPortletResponse.getNamespace() +
				"registerAIHubAgentDefinitionButton"
		).build();
	}

	private List<Map<String, String>> _getAIHubAgentDefinitions() {
		try {
			return JSONUtil.toList(
				_aiHubCellClient.getAIHubAgentDefinitionsJSONArray(
					_themeDisplay.getCompanyId(),
					_themeDisplay.getLanguageId()),
				jsonObject -> {
					String externalReferenceCode = jsonObject.getString(
						"externalReferenceCode");

					User user =
						_userLocalService.fetchUserByExternalReferenceCode(
							AIHubAgentDefinitionServiceAccountUtil.
								getExternalReferenceCode(externalReferenceCode),
							_themeDisplay.getCompanyId());

					if (user != null) {
						return null;
					}

					return HashMapBuilder.put(
						"externalReferenceCode", externalReferenceCode
					).put(
						"title", jsonObject.getString("title")
					).build();
				});
		}
		catch (Exception exception) {
			_log.error(exception);

			return null;
		}
	}

	private static final Log _log = LogFactoryUtil.getLog(
		RegisterAIHubAgentDefinitionDisplayContext.class);

	private final AIHubCellClient _aiHubCellClient;
	private final HttpServletRequest _httpServletRequest;
	private final LiferayPortletResponse _liferayPortletResponse;
	private final ThemeDisplay _themeDisplay;
	private final UserLocalService _userLocalService;

}