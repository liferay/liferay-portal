/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.ai.hub.cell.rest.internal.client;

import com.liferay.ai.hub.cell.authorization.AIHubCellAuthorizationTokenProvider;
import com.liferay.ai.hub.cell.client.AIHubClient;
import com.liferay.ai.hub.cell.configuration.AIHubCellConfiguration;
import com.liferay.ai.hub.cell.rest.internal.web.cache.AIHubCellAccessTokenWebCacheItem;
import com.liferay.ai.hub.cell.rest.internal.web.cache.AIHubCellUserTokenWebCacheItem;
import com.liferay.ai.hub.cell.util.AIHubAgentDefinitionServiceAccountUtil;
import com.liferay.oauth.client.LocalOAuthClient;
import com.liferay.oauth2.provider.model.OAuth2Application;
import com.liferay.oauth2.provider.service.OAuth2ApplicationLocalService;
import com.liferay.oauth2.provider.service.OAuth2AuthorizationLocalService;
import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.configuration.module.configuration.ConfigurationProvider;
import com.liferay.portal.kernel.exception.NoSuchModelException;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.json.JSONArray;
import com.liferay.portal.kernel.json.JSONFactory;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.json.JSONUtil;
import com.liferay.portal.kernel.log.Log;
import com.liferay.portal.kernel.log.LogFactoryUtil;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.service.UserLocalService;
import com.liferay.portal.kernel.servlet.HttpHeaders;
import com.liferay.portal.kernel.util.ContentTypes;
import com.liferay.portal.kernel.util.Http;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.URLCodec;
import com.liferay.portal.kernel.util.Validator;

import java.util.Collections;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Stefano Motta
 */
@Component(service = AIHubClient.class)
public class AIHubClientImpl implements AIHubClient {

	@Override
	public JSONObject getAIHubAgentDefinitionJSONObject(
			long companyId, String externalReferenceCode, String languageId)
		throws Exception {

		return _get(
			companyId, languageId,
			"/o/ai-hub/v1.0/agent-definitions/by-external-reference-code/" +
				URLCodec.encodeURL(externalReferenceCode));
	}

	@Override
	public JSONArray getAIHubAgentDefinitionsJSONArray(
			long companyId, String languageId)
		throws Exception {

		JSONObject jsonObject = _get(
			companyId, languageId,
			"/o/ai-hub/v1.0/agent-definitions?pageSize=1000");

		return jsonObject.getJSONArray("items");
	}

	@Override
	public boolean isAIHubCellConfigured(long companyId) {
		try {
			AIHubCellConfiguration aiHubCellConfiguration =
				_configurationProvider.getCompanyConfiguration(
					AIHubCellConfiguration.class, companyId);

			if (Validator.isNull(aiHubCellConfiguration.clientId()) ||
				Validator.isNull(aiHubCellConfiguration.clientSecret()) ||
				Validator.isNull(aiHubCellConfiguration.serviceURL())) {

				return false;
			}

			return true;
		}
		catch (Exception exception) {
			_log.error(exception);

			return false;
		}
	}

	@Override
	public JSONObject postAIHubAgentInstanceAsServiceAccount(
			String aiHubAgentDefinitionExternalReferenceCode,
			boolean asynchronous, long companyId, JSONObject contextJSONObject,
			int timeout)
		throws Exception {

		if (!isAIHubCellConfigured(companyId)) {
			throw new PortalException("The AI Hub Cell is not configured");
		}

		AIHubCellConfiguration aiHubCellConfiguration =
			_configurationProvider.getCompanyConfiguration(
				AIHubCellConfiguration.class, companyId);

		JSONObject accessTokenJSONObject = AIHubCellAccessTokenWebCacheItem.get(
			aiHubCellConfiguration, companyId);

		OAuth2Application oAuth2Application =
			_oAuth2ApplicationLocalService.
				getOAuth2ApplicationByExternalReferenceCode(
					"AI-HUB-CELL", companyId);
		User serviceAccountUser =
			AIHubAgentDefinitionServiceAccountUtil.getServiceAccountUser(
				aiHubAgentDefinitionExternalReferenceCode, companyId,
				_userLocalService);

		return _postAIHubAgentInstance(
			accessTokenJSONObject.getString("access_token"),
			aiHubAgentDefinitionExternalReferenceCode, asynchronous,
			contextJSONObject, aiHubCellConfiguration.serviceURL(), timeout,
			AIHubCellUserTokenWebCacheItem.get(
				Collections.singletonList(oAuth2Application.getHomePageURL()),
				_localOAuthClient, oAuth2Application,
				_oAuth2AuthorizationLocalService,
				serviceAccountUser.getUserId()));
	}

	@Override
	public JSONObject postAIHubAgentInstanceAsUser(
			String aiHubAgentDefinitionExternalReferenceCode,
			boolean asynchronous, long companyId, JSONObject contextJSONObject,
			String portalURL, int timeout, long userId)
		throws Exception {

		JSONObject authorizationTokenJSONObject =
			_aiHubCellAuthorizationTokenProvider.
				getMCPAuthorizationTokenJSONObject(
					companyId, portalURL, userId);

		return _postAIHubAgentInstance(
			authorizationTokenJSONObject.getString("accessToken"),
			aiHubAgentDefinitionExternalReferenceCode, asynchronous,
			contextJSONObject,
			authorizationTokenJSONObject.getString("serviceURL"), timeout,
			authorizationTokenJSONObject.getString("userToken"));
	}

	private JSONObject _get(long companyId, String languageId, String path)
		throws Exception {

		if (!isAIHubCellConfigured(companyId)) {
			throw new PortalException("The AI Hub Cell is not configured");
		}

		AIHubCellConfiguration aiHubCellConfiguration =
			_configurationProvider.getCompanyConfiguration(
				AIHubCellConfiguration.class, companyId);

		JSONObject accessTokenJSONObject = AIHubCellAccessTokenWebCacheItem.get(
			aiHubCellConfiguration, companyId);

		Http.Options options = new Http.Options();

		options.addHeader(
			"Accept-Language", LocaleUtil.toBCP47LanguageId(languageId));
		options.addHeader(HttpHeaders.ACCEPT, ContentTypes.APPLICATION_JSON);
		options.addHeader(
			HttpHeaders.AUTHORIZATION,
			"Bearer " + accessTokenJSONObject.getString("access_token"));
		options.setLocation(aiHubCellConfiguration.serviceURL() + path);

		return _getResponseJSONObject(options);
	}

	private JSONObject _getResponseJSONObject(Http.Options options)
		throws Exception {

		String json = _http.URLtoString(options);

		Http.Response response = options.getResponse();

		int responseCode = response.getResponseCode();

		if (responseCode == 404) {
			throw new NoSuchModelException(
				"No AI Hub resource was found at " + options.getLocation());
		}

		if ((responseCode < 200) || (responseCode >= 300)) {
			throw new PortalException(
				StringBundler.concat(
					"Request to ", options.getLocation(),
					" returned response code ", responseCode, " with body ",
					json));
		}

		return _jsonFactory.createJSONObject(json);
	}

	private JSONObject _postAIHubAgentInstance(
			String accessToken,
			String aiHubAgentDefinitionExternalReferenceCode,
			boolean asynchronous, JSONObject contextJSONObject,
			String serviceURL, int timeout, String userToken)
		throws Exception {

		Http.Options options = new Http.Options();

		options.addHeader("Liferay-AI-Hub-Cell-On-Behalf-Of", userToken);
		options.addHeader(HttpHeaders.ACCEPT, ContentTypes.APPLICATION_JSON);
		options.addHeader(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken);
		options.addHeader(
			HttpHeaders.CONTENT_TYPE, ContentTypes.APPLICATION_JSON);
		options.setBody(
			JSONUtil.put(
				"agentDefinitionExternalReferenceCode",
				aiHubAgentDefinitionExternalReferenceCode
			).put(
				"asynchronous", asynchronous
			).put(
				"context", contextJSONObject
			).toString(),
			ContentTypes.APPLICATION_JSON, StringPool.UTF8);
		options.setLocation(serviceURL + "/o/ai-hub/v1.0/agent-instances");
		options.setMethod(Http.Method.POST);
		options.setTimeout(timeout);

		return _getResponseJSONObject(options);
	}

	private static final Log _log = LogFactoryUtil.getLog(
		AIHubClientImpl.class);

	@Reference
	private AIHubCellAuthorizationTokenProvider
		_aiHubCellAuthorizationTokenProvider;

	@Reference
	private ConfigurationProvider _configurationProvider;

	@Reference
	private Http _http;

	@Reference
	private JSONFactory _jsonFactory;

	@Reference
	private LocalOAuthClient _localOAuthClient;

	@Reference
	private OAuth2ApplicationLocalService _oAuth2ApplicationLocalService;

	@Reference
	private OAuth2AuthorizationLocalService _oAuth2AuthorizationLocalService;

	@Reference
	private UserLocalService _userLocalService;

}