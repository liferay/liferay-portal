/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.object.internal.action.executor;

import com.liferay.ai.hub.cell.client.AIHubClient;
import com.liferay.ai.hub.cell.util.AIHubAgentDefinitionServiceAccountUtil;
import com.liferay.dynamic.data.mapping.expression.DDMExpressionFactory;
import com.liferay.object.action.executor.BaseObjectActionExecutor;
import com.liferay.object.action.executor.ObjectActionExecutor;
import com.liferay.object.constants.ObjectActionConstants;
import com.liferay.object.constants.ObjectActionExecutorConstants;
import com.liferay.object.internal.action.util.ObjectActionStatusUtil;
import com.liferay.object.internal.action.util.ObjectEntryVariablesUtil;
import com.liferay.object.service.ObjectActionLocalService;
import com.liferay.object.service.ObjectDefinitionLocalService;
import com.liferay.object.system.SystemObjectDefinitionManagerRegistry;
import com.liferay.petra.concurrent.NoticeableExecutorService;
import com.liferay.petra.executor.PortalExecutorManager;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.feature.flag.FeatureFlagManagerUtil;
import com.liferay.portal.kernel.json.JSONFactory;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.log.Log;
import com.liferay.portal.kernel.log.LogFactoryUtil;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.security.auth.PrincipalInheritableThreadLocalCallable;
import com.liferay.portal.kernel.service.UserLocalService;
import com.liferay.portal.kernel.util.UnicodeProperties;
import com.liferay.portal.vulcan.dto.converter.DTOConverterRegistry;

import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Deactivate;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Nícolas Moura
 */
@Component(service = ObjectActionExecutor.class)
public class AIHubAgentObjectActionExecutorImpl
	extends BaseObjectActionExecutor {

	@Override
	public String getKey() {
		return ObjectActionExecutorConstants.KEY_AI_HUB_AGENT;
	}

	@Override
	public boolean isEnabled(long companyId) {
		if (FeatureFlagManagerUtil.isEnabled(companyId, "LPD-65215") &&
			AIHubAgentDefinitionServiceAccountUtil.isEnabled(
				_aiHubClient, companyId)) {

			return true;
		}

		return false;
	}

	@Activate
	protected void activate() {
		_noticeableExecutorService = _portalExecutorManager.getPortalExecutor(
			AIHubAgentObjectActionExecutorImpl.class.getName());
	}

	@Deactivate
	protected void deactivate() {
		_noticeableExecutorService.shutdown();
	}

	@Override
	protected void doExecute(
			long companyId, long objectActionId,
			UnicodeProperties parametersUnicodeProperties,
			JSONObject payloadJSONObject, long userId)
		throws Exception {

		_noticeableExecutorService.submit(
			new PrincipalInheritableThreadLocalCallable<>(
				() -> {
					try {
						_postAIHubAgentInstance(
							companyId, parametersUnicodeProperties,
							payloadJSONObject, userId);
					}
					catch (Exception exception) {
						_log.error(
							"Unable to run the AI Hub agent of object action " +
								objectActionId,
							exception);

						ObjectActionStatusUtil.updateStatusAfterCommit(
							_objectActionLocalService, objectActionId,
							ObjectActionConstants.STATUS_FAILED);
					}

					return null;
				}));
	}

	private void _postAIHubAgentInstance(
			long companyId, UnicodeProperties parametersUnicodeProperties,
			JSONObject payloadJSONObject, long userId)
		throws Exception {

		String agentDefinitionExternalReferenceCode =
			parametersUnicodeProperties.get(
				"agentDefinitionExternalReferenceCode");

		User serviceAccountUser =
			AIHubAgentDefinitionServiceAccountUtil.getServiceAccountUser(
				agentDefinitionExternalReferenceCode, companyId,
				_userLocalService);

		if (serviceAccountUser.getUserId() == userId) {
			return;
		}

		JSONObject aiHubAgentDefinitionJSONObject =
			_aiHubClient.getAIHubAgentDefinitionJSONObject(
				companyId, agentDefinitionExternalReferenceCode,
				serviceAccountUser.getLanguageId());

		if (!aiHubAgentDefinitionJSONObject.getBoolean("active")) {
			throw new PortalException(
				"The AI Hub agent " + agentDefinitionExternalReferenceCode +
					" is not active");
		}

		_aiHubClient.postAIHubAgentInstanceAsServiceAccount(
			agentDefinitionExternalReferenceCode, true, companyId,
			_jsonFactory.createJSONObject(
				ObjectEntryVariablesUtil.getValues(
					_ddmExpressionFactory, null, parametersUnicodeProperties,
					ObjectEntryVariablesUtil.getVariables(
						_dtoConverterRegistry,
						_objectDefinitionLocalService.getObjectDefinition(
							payloadJSONObject.getLong("objectDefinitionId")),
						payloadJSONObject,
						_systemObjectDefinitionManagerRegistry))),
			null, 10000);
	}

	private static final Log _log = LogFactoryUtil.getLog(
		AIHubAgentObjectActionExecutorImpl.class);

	@Reference
	private AIHubClient _aiHubClient;

	@Reference
	private DDMExpressionFactory _ddmExpressionFactory;

	@Reference
	private DTOConverterRegistry _dtoConverterRegistry;

	@Reference
	private JSONFactory _jsonFactory;

	private NoticeableExecutorService _noticeableExecutorService;

	@Reference
	private ObjectActionLocalService _objectActionLocalService;

	@Reference
	private ObjectDefinitionLocalService _objectDefinitionLocalService;

	@Reference
	private PortalExecutorManager _portalExecutorManager;

	@Reference
	private SystemObjectDefinitionManagerRegistry
		_systemObjectDefinitionManagerRegistry;

	@Reference
	private UserLocalService _userLocalService;

}