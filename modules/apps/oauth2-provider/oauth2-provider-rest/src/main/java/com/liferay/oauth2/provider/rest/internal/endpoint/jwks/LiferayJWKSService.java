/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.oauth2.provider.rest.internal.endpoint.jwks;

import com.liferay.oauth2.provider.rest.internal.configuration.OAuth2AuthorizationServerConfiguration;
import com.liferay.portal.configuration.metatype.bnd.util.ConfigurableUtil;
import com.liferay.portal.kernel.model.CompanyConstants;
import com.liferay.portal.kernel.settings.SystemSettingsLocator;
import com.liferay.portal.security.key.secret.SecretContext;
import com.liferay.portal.security.key.secret.SecretContextFactory;
import com.liferay.portal.security.key.secret.SecretResolver;

import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

import org.apache.cxf.rs.security.jose.jwk.JsonWebKey;
import org.apache.cxf.rs.security.jose.jwk.JsonWebKeys;
import org.apache.cxf.rs.security.jose.jwk.JwkUtils;
import org.apache.cxf.rs.security.oauth2.services.JwksService;

import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.ConfigurationPolicy;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Raymond Augé
 * @author Arthur Chan
 */
@Component(
	configurationPid = "com.liferay.oauth2.provider.rest.internal.configuration.OAuth2AuthorizationServerConfiguration",
	configurationPolicy = ConfigurationPolicy.REQUIRE,
	property = {
		"osgi.jaxrs.application.select=(osgi.jaxrs.name=Liferay.OAuth2.Application)",
		"osgi.jaxrs.name=Liferay.Authorization.JWKS", "osgi.jaxrs.resource=true"
	},
	service = LiferayJWKSService.class
)
@Path("/jwks")
public class LiferayJWKSService extends JwksService {

	@GET
	@Produces(MediaType.APPLICATION_JSON)
	public Response jwks() {

		// TODO Replace with JwksService#getPublicVerificationKeys

		return Response.ok(
			JwkUtils.jwkSetToJson(_jsonWebKeys)
		).build();
	}

	@Activate
	protected void activate(Map<String, Object> properties) throws Exception {
		Map<String, Object> jsonWebKeyProperties = new HashMap<>();

		OAuth2AuthorizationServerConfiguration
			oAuth2AuthorizationServerConfiguration =
				ConfigurableUtil.createConfigurable(
					OAuth2AuthorizationServerConfiguration.class, properties);

		SecretContext secretContext = SecretContextFactory.fromSettings(
			"oauth2.authorization.server.jwt.access.token.signing.json.web.key",
			new SystemSettingsLocator(
				OAuth2AuthorizationServerConfiguration.class.getName()));

		JsonWebKey jsonWebKey = JwkUtils.readJwkKey(
			_secretResolver.resolve(
				CompanyConstants.SYSTEM, secretContext,
				oAuth2AuthorizationServerConfiguration.
					jwtAccessTokenSigningJSONWebKey()));

		for (String publicPropertyName : _PUBLIC_PROPERTY_NAMES) {
			Object value = jsonWebKey.getKeyProperty(publicPropertyName);

			if (value == null) {
				continue;
			}

			jsonWebKeyProperties.put(publicPropertyName, value);
		}

		_jsonWebKeys = new JsonWebKeys(
			Collections.singletonList(new JsonWebKey(jsonWebKeyProperties)));
	}

	private static final String[] _PUBLIC_PROPERTY_NAMES = {
		JsonWebKey.EC_CURVE, JsonWebKey.EC_X_COORDINATE,
		JsonWebKey.EC_Y_COORDINATE, JsonWebKey.KEY_ALGO, JsonWebKey.KEY_ID,
		JsonWebKey.KEY_OPERATIONS, JsonWebKey.KEY_TYPE,
		JsonWebKey.PUBLIC_KEY_USE, JsonWebKey.RSA_MODULUS,
		JsonWebKey.RSA_PUBLIC_EXP, JsonWebKey.X509_CHAIN,
		JsonWebKey.X509_THUMBPRINT, JsonWebKey.X509_THUMBPRINT_SHA256,
		JsonWebKey.X509_URL
	};

	private JsonWebKeys _jsonWebKeys;

	@Reference
	private SecretResolver _secretResolver;

}