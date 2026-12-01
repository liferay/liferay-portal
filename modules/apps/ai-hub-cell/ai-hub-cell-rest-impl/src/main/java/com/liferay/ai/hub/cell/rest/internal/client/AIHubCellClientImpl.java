/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.ai.hub.cell.rest.internal.client;

import com.liferay.ai.hub.cell.client.AIHubCellClient;
import com.liferay.ai.hub.cell.configuration.AIHubCellConfiguration;
import com.liferay.ai.hub.cell.rest.internal.web.cache.AIHubCellAccessTokenWebCacheItem;
import com.liferay.petra.string.StringBundler;
import com.liferay.portal.configuration.module.configuration.ConfigurationProvider;
import com.liferay.portal.kernel.exception.NoSuchModelException;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.json.JSONArray;
import com.liferay.portal.kernel.json.JSONFactory;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.log.Log;
import com.liferay.portal.kernel.log.LogFactoryUtil;
import com.liferay.portal.kernel.servlet.HttpHeaders;
import com.liferay.portal.kernel.util.ContentTypes;
import com.liferay.portal.kernel.util.Http;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.URLCodec;
import com.liferay.portal.kernel.util.Validator;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Stefano Motta
 */
@Component(service = AIHubCellClient.class)
public class AIHubCellClientImpl implements AIHubCellClient {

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

		options.addHeader(HttpHeaders.ACCEPT, ContentTypes.APPLICATION_JSON);
		options.addHeader(
			"Accept-Language", LocaleUtil.toBCP47LanguageId(languageId));
		options.addHeader(
			HttpHeaders.AUTHORIZATION,
			"Bearer " + accessTokenJSONObject.getString("access_token"));
		options.setLocation(aiHubCellConfiguration.serviceURL() + path);

		String json = _http.URLtoString(options);

		Http.Response response = options.getResponse();

		int responseCode = response.getResponseCode();

		if (responseCode == 404) {
			throw new NoSuchModelException(
				"No AI Hub resource was found at " + path);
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

	private static final Log _log = LogFactoryUtil.getLog(
		AIHubCellClientImpl.class);

	@Reference
	private ConfigurationProvider _configurationProvider;

	@Reference
	private Http _http;

	@Reference
	private JSONFactory _jsonFactory;

}