/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.oauth2.provider.internal.configuration;

import com.liferay.oauth2.provider.configuration.OAuth2ProviderApplicationHeadlessServerConfiguration;
import com.liferay.oauth2.provider.constants.ClientProfile;
import com.liferay.oauth2.provider.constants.GrantType;
import com.liferay.oauth2.provider.exception.DuplicateOAuth2ApplicationExternalReferenceCodeException;
import com.liferay.oauth2.provider.model.OAuth2Application;
import com.liferay.oauth2.provider.util.OAuth2SecureRandomGenerator;
import com.liferay.petra.function.transform.TransformUtil;
import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.petra.string.StringUtil;
import com.liferay.portal.configuration.metatype.bnd.util.ConfigurableUtil;
import com.liferay.portal.kernel.log.Log;
import com.liferay.portal.kernel.log.LogFactoryUtil;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.model.UserConstants;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.util.ArrayUtil;
import com.liferay.portal.kernel.util.ListUtil;
import com.liferay.portal.kernel.util.Validator;

import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.ConfigurationPolicy;

/**
 * @author Raymond Augé
 */
@Component(
	configurationPid = "com.liferay.oauth2.provider.configuration.OAuth2ProviderApplicationHeadlessServerConfiguration",
	configurationPolicy = ConfigurationPolicy.REQUIRE,
	property = "_portalK8sConfigMapModifier.cardinality.minimum=1", service = {}
)
public class OAuth2ProviderApplicationHeadlessServerConfigurationFactory
	extends BaseConfigurationFactory {

	@Override
	protected void doActivate(
			Map<String, Object> properties, long companyId,
			String externalReferenceCode)
		throws Exception {

		OAuth2Application currentOAuth2Application =
			oAuth2ApplicationLocalService.
				fetchOAuth2ApplicationByExternalReferenceCode(
					externalReferenceCode, companyId);

		List<String> currentScopeAliasesList = Collections.emptyList();

		if (currentOAuth2Application != null) {
			if (currentOAuth2Application.getClientProfile() !=
					ClientProfile.HEADLESS_SERVER.id()) {

				throw new DuplicateOAuth2ApplicationExternalReferenceCodeException(
					StringBundler.concat(
						"OAuth 2 application ",
						currentOAuth2Application.getOAuth2ApplicationId(),
						" with external reference code ", externalReferenceCode,
						" is not a headless server application"));
			}

			currentScopeAliasesList =
				oAuth2ApplicationScopeAliasesLocalService.getScopeAliasesList(
					currentOAuth2Application.
						getOAuth2ApplicationScopeAliasesId());
		}

		OAuth2ProviderApplicationHeadlessServerConfiguration
			oAuth2ProviderApplicationHeadlessServerConfiguration =
				ConfigurableUtil.createConfigurable(
					OAuth2ProviderApplicationHeadlessServerConfiguration.class,
					properties);

		String[] scopes =
			oAuth2ProviderApplicationHeadlessServerConfiguration.scopes();

		List<String> scopeAliasesList = _getScopeAliasesList(
			companyId, currentOAuth2Application, currentScopeAliasesList,
			scopes);

		oAuth2Application = _addOrUpdateOAuth2Application(
			companyId, currentScopeAliasesList, externalReferenceCode,
			currentOAuth2Application,
			oAuth2ProviderApplicationHeadlessServerConfiguration,
			scopeAliasesList);

		if (_log.isDebugEnabled()) {
			_log.debug("OAuth 2 application " + oAuth2Application);
		}

		String clientSecret = null;

		if (!Objects.equals(
				oAuth2Application.getClientAuthenticationMethod(),
				"private_key_jwt")) {

			clientSecret =
				oAuth2ApplicationLocalService.getPlaintextClientSecret(
					oAuth2Application);
		}

		modifyConfigMap(
			companyLocalService.getCompanyById(companyId),
			getExtensionProperties(
				externalReferenceCode, oAuth2Application
			).put(
				externalReferenceCode + ".oauth2.headless.server.audience",
				oAuth2Application.getHomePageURL()
			).put(
				externalReferenceCode + ".oauth2.headless.server.client.id",
				oAuth2Application.getClientId()
			).put(
				externalReferenceCode + ".oauth2.headless.server.client.secret",
				clientSecret
			).put(
				externalReferenceCode + ".oauth2.headless.server.scopes",
				StringUtil.merge(scopeAliasesList, StringPool.NEW_LINE)
			).build(),
			properties);
	}

	@Override
	protected Log getLog() {
		return _log;
	}

	private OAuth2Application _addOrUpdateOAuth2Application(
			long companyId, List<String> currentScopeAliasesList,
			String externalReferenceCode, OAuth2Application oAuth2Application,
			OAuth2ProviderApplicationHeadlessServerConfiguration
				oAuth2ProviderApplicationHeadlessServerConfiguration,
			List<String> scopeAliasesList)
		throws Exception {

		User user = userLocalService.getGuestUser(companyId);

		String jwks = null;

		String clientAuthenticationMethod =
			oAuth2ProviderApplicationHeadlessServerConfiguration.
				clientAuthenticationMethod();

		if (Objects.equals(clientAuthenticationMethod, "private_key_jwt")) {
			jwks = oAuth2ProviderApplicationHeadlessServerConfiguration.jwks();
		}

		String clientId =
			oAuth2ProviderApplicationHeadlessServerConfiguration.clientId();
		String clientSecret = null;
		User serviceUser = null;

		if (oAuth2Application != null) {
			serviceUser = userLocalService.getUserById(
				companyId, oAuth2Application.getClientCredentialUserId());

			if (Validator.isNull(clientId)) {
				clientId = oAuth2Application.getClientId();
			}

			if (jwks == null) {
				clientSecret =
					oAuth2ApplicationLocalService.getPlaintextClientSecret(
						oAuth2Application);
			}
		}
		else {
			serviceUser = _getServiceUser(
				companyId,
				oAuth2ProviderApplicationHeadlessServerConfiguration);
		}

		if (Validator.isNull(clientId)) {
			clientId = OAuth2SecureRandomGenerator.generateClientId();
		}

		if ((jwks == null) && Validator.isNull(clientSecret)) {
			clientSecret = OAuth2SecureRandomGenerator.generateClientSecret();
		}

		String homePageURL = getHomePageURL(
			oAuth2ProviderApplicationHeadlessServerConfiguration.homePageURL(),
			oAuth2ProviderApplicationHeadlessServerConfiguration.baseURL());

		List<String> featuresList = ListUtil.fromArray("token.introspection");

		if (oAuth2ProviderApplicationHeadlessServerConfiguration.
				forwardUpstreamToken()) {

			featuresList.add("upstream.token.forwarding");
		}

		oAuth2Application =
			oAuth2ApplicationLocalService.addOrUpdateOAuth2Application(
				externalReferenceCode, user.getUserId(), user.getScreenName(),
				ListUtil.fromArray(
					GrantType.CLIENT_CREDENTIALS, GrantType.JWT_BEARER),
				clientAuthenticationMethod, serviceUser.getUserId(), clientId,
				ClientProfile.HEADLESS_SERVER.id(), clientSecret,
				oAuth2ProviderApplicationHeadlessServerConfiguration.
					description(),
				featuresList, homePageURL, 0, jwks,
				getName(
					oAuth2ProviderApplicationHeadlessServerConfiguration.name(),
					externalReferenceCode),
				oAuth2ProviderApplicationHeadlessServerConfiguration.
					privacyPolicyURL(),
				Collections.emptyList(), false, true, null,
				new ServiceContext());

		updateScopes(
			currentScopeAliasesList, oAuth2Application, scopeAliasesList);

		logOAuth2Application(oAuth2Application);

		return oAuth2Application;
	}

	private String _getScopeAlias(
		String scopeAlias, Collection<String> scopeAliases) {

		if (scopeAliases.contains(scopeAlias)) {
			return scopeAlias;
		}

		for (String curScopeAlias : scopeAliases) {
			if (StringUtil.equalsIgnoreCase(curScopeAlias, scopeAlias)) {
				return curScopeAlias;
			}
		}

		return null;
	}

	private List<String> _getScopeAliasesList(
		long companyId, OAuth2Application currentOAuth2Application,
		List<String> currentScopeAliasesList, String[] scopes) {

		List<String> scopeAliasesList = TransformUtil.transformToList(
			scopes,
			scopeAlias -> _getScopeAlias(scopeAlias, currentScopeAliasesList));

		if ((currentOAuth2Application != null) &&
			(scopeAliasesList.size() == ArrayUtil.getLength(scopes)) &&
			scopeAliasesList.containsAll(currentScopeAliasesList)) {

			return scopeAliasesList;
		}

		Collection<String> scopeAliases = scopeLocator.getScopeAliases(
			companyId);

		return TransformUtil.transformToList(
			scopes,
			scopeAlias -> {
				String curScopeAlias = _getScopeAlias(scopeAlias, scopeAliases);

				if (curScopeAlias == null) {
					return scopeAlias;
				}

				return curScopeAlias;
			});
	}

	private User _getServiceUser(
			long companyId,
			OAuth2ProviderApplicationHeadlessServerConfiguration
				oAuth2ProviderApplicationHeadlessServerConfiguration)
		throws Exception {

		String userAccountEmailAddress =
			oAuth2ProviderApplicationHeadlessServerConfiguration.
				userAccountEmailAddress();
		String userAccountScreenName =
			oAuth2ProviderApplicationHeadlessServerConfiguration.
				userAccountScreenName();

		if (!Objects.equals(
				_COMPANY_DEFAULT_USER_TOKEN, userAccountEmailAddress) &&
			Objects.equals(
				_COMPANY_DEFAULT_USER_TOKEN, userAccountScreenName)) {

			if (!Validator.isEmailAddress(userAccountEmailAddress)) {
				throw new IllegalArgumentException(
					"User account email address is not an email address");
			}

			return userLocalService.getUserByEmailAddress(
				companyId, userAccountEmailAddress);
		}

		if (Validator.isNull(userAccountScreenName)) {
			throw new IllegalArgumentException(
				"User account screen name is null");
		}

		if (Objects.equals(
				_COMPANY_DEFAULT_USER_TOKEN, userAccountScreenName)) {

			return userLocalService.getUserByScreenName(
				companyId, UserConstants.SCREEN_NAME_DEFAULT_SERVICE_ACCOUNT);
		}

		return userLocalService.getUserByScreenName(
			companyId, userAccountScreenName);
	}

	private static final String _COMPANY_DEFAULT_USER_TOKEN =
		"<company.default.user>";

	private static final Log _log = LogFactoryUtil.getLog(
		OAuth2ProviderApplicationHeadlessServerConfigurationFactory.class);

}