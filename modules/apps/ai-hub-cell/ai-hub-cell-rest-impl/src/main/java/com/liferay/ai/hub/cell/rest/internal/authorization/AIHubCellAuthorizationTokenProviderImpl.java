/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.ai.hub.cell.rest.internal.authorization;

import com.liferay.ai.hub.cell.authorization.AIHubCellAuthorizationTokenProvider;
import com.liferay.ai.hub.cell.configuration.AIHubCellConfiguration;
import com.liferay.ai.hub.cell.rest.internal.web.cache.AIHubCellAccessTokenWebCacheItem;
import com.liferay.ai.hub.cell.rest.internal.web.cache.AIHubCellUserTokenWebCacheItem;
import com.liferay.oauth.client.LocalOAuthClient;
import com.liferay.oauth2.provider.model.OAuth2Application;
import com.liferay.oauth2.provider.service.OAuth2ApplicationLocalService;
import com.liferay.oauth2.provider.service.OAuth2ApplicationScopeAliasesLocalService;
import com.liferay.oauth2.provider.service.OAuth2AuthorizationLocalService;
import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.configuration.module.configuration.ConfigurationProvider;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.feature.flag.FeatureFlagManagerUtil;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.json.JSONUtil;
import com.liferay.portal.kernel.log.Log;
import com.liferay.portal.kernel.log.LogFactoryUtil;
import com.liferay.portal.kernel.model.Company;
import com.liferay.portal.kernel.model.VirtualHost;
import com.liferay.portal.kernel.service.CompanyLocalService;
import com.liferay.portal.kernel.service.VirtualHostLocalService;
import com.liferay.portal.kernel.util.Http;
import com.liferay.portal.kernel.util.HttpComponentsUtil;
import com.liferay.portal.kernel.util.ListUtil;
import com.liferay.portal.kernel.util.Portal;
import com.liferay.portal.kernel.util.PropsKeys;
import com.liferay.portal.kernel.util.PropsUtil;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.kernel.util.Validator;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Rafael Uen
 */
@Component(service = AIHubCellAuthorizationTokenProvider.class)
public class AIHubCellAuthorizationTokenProviderImpl
	implements AIHubCellAuthorizationTokenProvider {

	@Override
	public JSONObject getAuthorizationTokenJSONObject(
			long companyId, long userId)
		throws PortalException {

		return _getAuthorizationTokenJSONObject(companyId, false, null, userId);
	}

	@Override
	public JSONObject getMCPAuthorizationTokenJSONObject(
			long companyId, String portalURL, long userId)
		throws PortalException {

		return _getAuthorizationTokenJSONObject(
			companyId, true, portalURL, userId);
	}

	private List<String> _getAudiencesList(
		Company company, boolean mcpServer, OAuth2Application oAuth2Application,
		String portalURL) {

		if (!mcpServer ||
			!FeatureFlagManagerUtil.isEnabled(
				company.getCompanyId(), "LPD-63311")) {

			return Collections.singletonList(
				oAuth2Application.getHomePageURL());
		}

		List<String> audiencesList = new ArrayList<>();

		audiencesList.add(oAuth2Application.getHomePageURL());
		audiencesList.add(
			_getMCPServerURL(
				_portal.getPortalURL(
					company.getVirtualHostname(),
					_portal.getPortalServerPort(true), true)));

		if (!StringUtil.equalsIgnoreCase(
				Http.HTTPS, PropsUtil.get(PropsKeys.WEB_SERVER_PROTOCOL))) {

			audiencesList.add(
				_getMCPServerURL(
					_portal.getPortalURL(
						company.getVirtualHostname(),
						_portal.getPortalServerPort(false), false)));
		}

		if (Validator.isNull(portalURL)) {
			return ListUtil.unique(audiencesList);
		}

		String domain = StringUtil.toLowerCase(
			HttpComponentsUtil.getDomain(portalURL));

		VirtualHost virtualHost = _virtualHostLocalService.fetchVirtualHost(
			domain);

		if ((virtualHost == null) ||
			(virtualHost.getCompanyId() != company.getCompanyId())) {

			return ListUtil.unique(audiencesList);
		}

		boolean secure = HttpComponentsUtil.isSecure(portalURL);

		String domainPortalURL = _portal.getPortalURL(domain, -1, secure);

		if (!StringUtil.equalsIgnoreCase(domainPortalURL, portalURL)) {
			domainPortalURL = _portal.getPortalURL(
				domain, _portal.getPortalServerPort(secure), secure);
		}

		if (!StringUtil.equalsIgnoreCase(domainPortalURL, portalURL)) {
			if (_log.isDebugEnabled()) {
				_log.debug(
					StringBundler.concat(
						"Unable to add portal URL \"", portalURL,
						"\" to the audiences because it is not an address of ",
						"the portal. Check the property \"",
						secure ? PropsKeys.WEB_SERVER_HTTPS_PORT :
							PropsKeys.WEB_SERVER_HTTP_PORT,
						"\"."));
			}

			return ListUtil.unique(audiencesList);
		}

		audiencesList.add(_getMCPServerURL(domainPortalURL));

		return ListUtil.unique(audiencesList);
	}

	private JSONObject _getAuthorizationTokenJSONObject(
			long companyId, boolean mcpServer, String portalURL, long userId)
		throws PortalException {

		AIHubCellConfiguration aiHubCellConfiguration =
			_configurationProvider.getCompanyConfiguration(
				AIHubCellConfiguration.class, companyId);

		Company company = _companyLocalService.getCompany(companyId);

		if (StringUtil.equalsIgnoreCase(
				company.getVirtualHostname(),
				HttpComponentsUtil.getDomain(
					aiHubCellConfiguration.serviceURL()))) {

			OAuth2Application oAuth2Application =
				_oAuth2ApplicationLocalService.
					getOAuth2ApplicationByExternalReferenceCode(
						"AI-HUB-CELL", companyId);

			String userToken = AIHubCellUserTokenWebCacheItem.get(
				_getAudiencesList(
					company, mcpServer, oAuth2Application, portalURL),
				_localOAuthClient, oAuth2Application,
				_oAuth2AuthorizationLocalService, userId);

			if (userToken == null) {
				throw new PortalException("Unable to get an access token");
			}

			return JSONUtil.put(
				"accessToken", userToken
			).put(
				"scope",
				StringUtil.merge(
					_oAuth2ApplicationScopeAliasesLocalService.
						getScopeAliasesList(
							oAuth2Application.
								getOAuth2ApplicationScopeAliasesId()),
					StringPool.SPACE)
			).put(
				"serviceURL", aiHubCellConfiguration.serviceURL()
			).put(
				"userToken", userToken
			);
		}

		JSONObject jsonObject = AIHubCellAccessTokenWebCacheItem.get(
			aiHubCellConfiguration, companyId);

		if (jsonObject == null) {
			throw new PortalException("Unable to get an access token");
		}

		return JSONUtil.put(
			"accessToken", jsonObject.getString("access_token")
		).put(
			"scope", jsonObject.getString("scope")
		).put(
			"serviceURL", aiHubCellConfiguration.serviceURL()
		).put(
			"userToken",
			() -> {
				OAuth2Application oAuth2Application =
					_oAuth2ApplicationLocalService.
						getOAuth2ApplicationByExternalReferenceCode(
							"AI-HUB-CELL", companyId);

				return AIHubCellUserTokenWebCacheItem.get(
					_getAudiencesList(
						company, mcpServer, oAuth2Application, portalURL),
					_localOAuthClient, oAuth2Application,
					_oAuth2AuthorizationLocalService, userId);
			}
		);
	}

	private String _getMCPServerURL(String portalURL) {
		return StringBundler.concat(
			portalURL, _portal.getPathContext(), Portal.PATH_MODULE, "/mcp");
	}

	private static final Log _log = LogFactoryUtil.getLog(
		AIHubCellAuthorizationTokenProviderImpl.class);

	@Reference
	private CompanyLocalService _companyLocalService;

	@Reference
	private ConfigurationProvider _configurationProvider;

	@Reference
	private LocalOAuthClient _localOAuthClient;

	@Reference
	private OAuth2ApplicationLocalService _oAuth2ApplicationLocalService;

	@Reference
	private OAuth2ApplicationScopeAliasesLocalService
		_oAuth2ApplicationScopeAliasesLocalService;

	@Reference
	private OAuth2AuthorizationLocalService _oAuth2AuthorizationLocalService;

	@Reference
	private Portal _portal;

	@Reference
	private VirtualHostLocalService _virtualHostLocalService;

}