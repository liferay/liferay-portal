/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.security.sso.openid.connect.internal.util;

import com.liferay.oauth.client.persistence.model.OAuthClientEntry;
import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.model.CompanyConstants;
import com.liferay.portal.kernel.service.UserLocalService;
import com.liferay.portal.kernel.util.GetterUtil;
import com.liferay.portal.kernel.util.Validator;
import com.liferay.portal.security.key.KeyReference;
import com.liferay.portal.security.key.KeyReferenceUtil;
import com.liferay.portal.security.key.secret.SecretResolver;
import com.liferay.portal.security.sso.openid.connect.internal.configuration.OpenIdConnectProviderConfiguration;

import com.nimbusds.oauth2.sdk.util.JSONObjectUtils;
import com.nimbusds.openid.connect.sdk.rp.OIDCClientInformation;

import java.util.Dictionary;
import java.util.Objects;

import net.minidev.json.JSONObject;

import org.osgi.service.cm.Configuration;
import org.osgi.service.cm.ConfigurationAdmin;

/**
 * @author Caio Farias
 */
public class OpenIdConnectClientInformationUtil {

	public static OIDCClientInformation getOIDCClientInformation(
			ConfigurationAdmin configurationAdmin,
			OAuthClientEntry oAuthClientEntry, SecretResolver secretResolver,
			UserLocalService userLocalService)
		throws Exception {

		JSONObject jsonObject = JSONObjectUtils.parse(
			oAuthClientEntry.getInfoJSON());

		String clientSecret = GetterUtil.getString(
			jsonObject.get("client_secret"));

		if (Validator.isNull(clientSecret) &&
			(oAuthClientEntry.getUserId() == userLocalService.getGuestUserId(
				oAuthClientEntry.getCompanyId()))) {

			clientSecret = _getOpenIdConnectProviderClientSecret(
				configurationAdmin, oAuthClientEntry);

			if (clientSecret != null) {
				jsonObject.put("client_secret", clientSecret);
			}
		}

		if (_isResolvable(
				clientSecret, configurationAdmin, oAuthClientEntry,
				userLocalService)) {

			jsonObject.put(
				"client_secret",
				secretResolver.resolve(
					oAuthClientEntry.getCompanyId(), clientSecret));
		}

		return OIDCClientInformation.parse(jsonObject);
	}

	private static String _getAuthServerWellKnownURI(
			Dictionary<String, Object> properties)
		throws Exception {

		String discoveryEndpoint = GetterUtil.getString(
			properties.get("discoveryEndpoint"));

		if (Validator.isNotNull(discoveryEndpoint)) {
			return discoveryEndpoint;
		}

		return OpenIdConnectProviderUtil.generateLocalWellKnownURI(
			GetterUtil.getString(properties.get("issuerURL")),
			GetterUtil.getString(properties.get("tokenEndpoint")));
	}

	private static String _getOpenIdConnectProviderClientSecret(
			ConfigurationAdmin configurationAdmin,
			OAuthClientEntry oAuthClientEntry)
		throws Exception {

		Configuration[] configurations = configurationAdmin.listConfigurations(
			StringBundler.concat(
				"(service.factoryPid=",
				OpenIdConnectProviderConfiguration.class.getName(), ")"));

		if (configurations == null) {
			return null;
		}

		for (Configuration configuration : configurations) {
			Dictionary<String, Object> properties =
				configuration.getProperties();

			if ((GetterUtil.getLong(properties.get("companyId")) ==
					CompanyConstants.SYSTEM) &&
				Objects.equals(
					oAuthClientEntry.getClientId(),
					properties.get("openIdConnectClientId")) &&
				Objects.equals(
					oAuthClientEntry.getAuthServerWellKnownURI(),
					_getAuthServerWellKnownURI(properties))) {

				return GetterUtil.getString(
					properties.get("openIdConnectClientSecret"), null);
			}
		}

		return null;
	}

	private static boolean _isOpenIdConnectProviderClientSecret(
			long companyId, ConfigurationAdmin configurationAdmin,
			String keyReferenceString)
		throws Exception {

		Configuration[] configurations = configurationAdmin.listConfigurations(
			StringBundler.concat(
				"(|(service.factoryPid=",
				OpenIdConnectProviderConfiguration.class.getName(),
				")(service.factoryPid=",
				OpenIdConnectProviderConfiguration.class.getName(),
				".scoped))"));

		if (configurations == null) {
			return false;
		}

		for (Configuration configuration : configurations) {
			Dictionary<String, Object> properties =
				configuration.getProperties();

			long configurationCompanyId = GetterUtil.getLong(
				properties.get("companyId"));

			if (((configurationCompanyId == CompanyConstants.SYSTEM) ||
				 (configurationCompanyId == companyId)) &&
				Objects.equals(
					keyReferenceString,
					properties.get("openIdConnectClientSecret"))) {

				return true;
			}
		}

		return false;
	}

	private static boolean _isResolvable(
			String clientSecret, ConfigurationAdmin configurationAdmin,
			OAuthClientEntry oAuthClientEntry,
			UserLocalService userLocalService)
		throws Exception {

		KeyReference keyReference = KeyReferenceUtil.parseKeyReference(
			clientSecret);

		if (keyReference == null) {
			return false;
		}

		if (oAuthClientEntry.getUserId() == userLocalService.getGuestUserId(
				oAuthClientEntry.getCompanyId())) {

			return _isOpenIdConnectProviderClientSecret(
				oAuthClientEntry.getCompanyId(), configurationAdmin,
				clientSecret);
		}

		return Objects.equals(
			keyReference.getIdentifier(),
			StringBundler.concat(
				OAuthClientEntry.class.getSimpleName(), StringPool.SLASH,
				oAuthClientEntry.getCompanyId(), StringPool.SLASH,
				oAuthClientEntry.getOAuthClientEntryId()));
	}

}