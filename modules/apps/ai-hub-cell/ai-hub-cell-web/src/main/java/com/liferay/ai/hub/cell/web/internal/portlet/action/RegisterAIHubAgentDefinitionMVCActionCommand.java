/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.ai.hub.cell.web.internal.portlet.action;

import com.liferay.ai.hub.cell.client.AIHubClient;
import com.liferay.ai.hub.cell.web.internal.util.AIHubAgentDefinitionServiceAccountUtil;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.exception.DuplicateUserExternalReferenceCodeException;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.json.JSONUtil;
import com.liferay.portal.kernel.language.Language;
import com.liferay.portal.kernel.log.Log;
import com.liferay.portal.kernel.log.LogFactoryUtil;
import com.liferay.portal.kernel.model.Company;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.model.UserConstants;
import com.liferay.portal.kernel.portlet.JSONPortletResponseUtil;
import com.liferay.portal.kernel.portlet.bridges.mvc.BaseMVCActionCommand;
import com.liferay.portal.kernel.portlet.bridges.mvc.MVCActionCommand;
import com.liferay.portal.kernel.security.permission.ActionKeys;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.service.UserLocalService;
import com.liferay.portal.kernel.service.permission.PortalPermissionUtil;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.FriendlyURLNormalizerUtil;
import com.liferay.portal.kernel.util.ParamUtil;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.users.admin.constants.UsersAdminPortletKeys;

import jakarta.portlet.ActionRequest;
import jakarta.portlet.ActionResponse;

import java.util.Calendar;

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
	service = MVCActionCommand.class
)
public class RegisterAIHubAgentDefinitionMVCActionCommand
	extends BaseMVCActionCommand {

	@Override
	protected void doProcessAction(
			ActionRequest actionRequest, ActionResponse actionResponse)
		throws Exception {

		try {
			User user = _addUser(
				actionRequest,
				ParamUtil.getString(
					actionRequest,
					"aiHubAgentDefinitionExternalReferenceCode"));

			JSONPortletResponseUtil.writeJSON(
				actionRequest, actionResponse,
				JSONUtil.put("userId", user.getUserId()));
		}
		catch (DuplicateUserExternalReferenceCodeException
					duplicateUserExternalReferenceCodeException) {

			if (_log.isDebugEnabled()) {
				_log.debug(duplicateUserExternalReferenceCodeException);
			}

			hideDefaultErrorMessage(actionRequest);

			ThemeDisplay themeDisplay =
				(ThemeDisplay)actionRequest.getAttribute(WebKeys.THEME_DISPLAY);

			JSONPortletResponseUtil.writeJSON(
				actionRequest, actionResponse,
				JSONUtil.put(
					"errorMessage",
					_language.get(
						themeDisplay.getLocale(),
						"this-agent-is-already-registered")));
		}
		catch (Exception exception) {
			_log.error(exception);

			hideDefaultErrorMessage(actionRequest);

			JSONPortletResponseUtil.writeJSON(
				actionRequest, actionResponse, JSONUtil.put("error", true));
		}
	}

	private User _addUser(
			ActionRequest actionRequest,
			String aiHubAgentDefinitionExternalReferenceCode)
		throws Exception {

		ThemeDisplay themeDisplay = (ThemeDisplay)actionRequest.getAttribute(
			WebKeys.THEME_DISPLAY);

		PortalPermissionUtil.check(
			themeDisplay.getPermissionChecker(), ActionKeys.ADD_USER);

		if (!AIHubAgentDefinitionServiceAccountUtil.isEnabled(
				_aiHubClient, themeDisplay.getCompanyId())) {

			throw new PortalException(
				"AI Hub agent definition registration is not available");
		}

		String externalReferenceCode =
			AIHubAgentDefinitionServiceAccountUtil.getExternalReferenceCode(
				aiHubAgentDefinitionExternalReferenceCode);

		User user = _userLocalService.fetchUserByExternalReferenceCode(
			externalReferenceCode, themeDisplay.getCompanyId());

		if (user != null) {
			throw new DuplicateUserExternalReferenceCodeException(
				"A user with external reference code " + externalReferenceCode +
					" already exists");
		}

		JSONObject aiHubAgentDefinitionJSONObject =
			_aiHubClient.getAIHubAgentDefinitionJSONObject(
				themeDisplay.getCompanyId(),
				aiHubAgentDefinitionExternalReferenceCode,
				themeDisplay.getLanguageId());

		Company company = themeDisplay.getCompany();

		String friendlyURL = FriendlyURLNormalizerUtil.normalize(
			aiHubAgentDefinitionExternalReferenceCode);

		String screenName = "ai-hub-agent-definition-" + friendlyURL;

		user = _userLocalService.addUser(
			themeDisplay.getUserId(), company.getCompanyId(), true, null, null,
			false, screenName, screenName + StringPool.AT + company.getMx(),
			company.getLocale(),
			aiHubAgentDefinitionJSONObject.getString("title"), StringPool.BLANK,
			"Service Account", 0, 0, true, Calendar.JANUARY, 1, 1970,
			StringPool.BLANK, UserConstants.TYPE_SERVICE_ACCOUNT, null, null,
			null, null, false, new ServiceContext());

		user.setExternalReferenceCode(externalReferenceCode);
		user.setEmailAddressVerified(true);

		return _userLocalService.updateUser(user);
	}

	private static final Log _log = LogFactoryUtil.getLog(
		RegisterAIHubAgentDefinitionMVCActionCommand.class);

	@Reference
	private AIHubClient _aiHubClient;

	@Reference
	private Language _language;

	@Reference
	private UserLocalService _userLocalService;

}