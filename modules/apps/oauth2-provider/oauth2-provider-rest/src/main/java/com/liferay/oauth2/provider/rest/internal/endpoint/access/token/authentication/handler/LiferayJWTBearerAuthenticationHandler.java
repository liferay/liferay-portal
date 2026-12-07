/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.oauth2.provider.rest.internal.endpoint.access.token.authentication.handler;

import com.liferay.oauth2.provider.rest.internal.endpoint.constants.OAuth2ProviderRESTEndpointConstants;
import com.liferay.oauth2.provider.rest.internal.endpoint.util.OAuth2HttpRequestUtil;
import com.liferay.oauth2.provider.util.OAuth2JWKValidatorUtil;
import com.liferay.portal.kernel.log.Log;
import com.liferay.portal.kernel.log.LogFactoryUtil;
import com.liferay.portal.kernel.security.fips.FIPSAuditEventFactory;
import com.liferay.portal.kernel.security.fips.FIPSAuditUtil;
import com.liferay.portal.kernel.security.fips.FIPSModeValidator;
import com.liferay.portal.kernel.util.GetterUtil;
import com.liferay.portal.kernel.util.ParamUtil;
import com.liferay.portal.kernel.util.PropsValues;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.kernel.util.Validator;

import jakarta.servlet.http.HttpServletRequest;

import jakarta.ws.rs.NotAuthorizedException;
import jakarta.ws.rs.WebApplicationException;
import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.core.UriInfo;
import jakarta.ws.rs.ext.Provider;

import java.nio.charset.StandardCharsets;

import java.util.Base64;
import java.util.Map;

import org.apache.cxf.jaxrs.utils.HttpUtils;
import org.apache.cxf.jaxrs.utils.JAXRSUtils;
import org.apache.cxf.message.Message;
import org.apache.cxf.rs.security.jose.common.JoseConstants;
import org.apache.cxf.rs.security.jose.common.JoseUtils;
import org.apache.cxf.rs.security.jose.jwa.SignatureAlgorithm;
import org.apache.cxf.rs.security.jose.jwk.JsonWebKey;
import org.apache.cxf.rs.security.jose.jwk.JsonWebKeys;
import org.apache.cxf.rs.security.jose.jwk.JwkUtils;
import org.apache.cxf.rs.security.jose.jws.HmacJwsSignatureVerifier;
import org.apache.cxf.rs.security.jose.jws.JwsSignatureVerifier;
import org.apache.cxf.rs.security.jose.jws.JwsUtils;
import org.apache.cxf.rs.security.jose.jwt.JwtConstants;
import org.apache.cxf.rs.security.jose.jwt.JwtToken;
import org.apache.cxf.rs.security.oauth2.common.Client;
import org.apache.cxf.rs.security.oauth2.grants.jwt.Constants;
import org.apache.cxf.rs.security.oauth2.grants.jwt.JwtBearerAuthHandler;
import org.apache.cxf.rs.security.oauth2.provider.ClientRegistrationProvider;
import org.apache.cxf.rs.security.oauth2.utils.OAuthConstants;
import org.apache.cxf.security.SecurityContext;

/**
 * @author Arthur Chan
 */
@Provider
public class LiferayJWTBearerAuthenticationHandler
	extends JwtBearerAuthHandler {

	@Override
	public void filter(ContainerRequestContext containerRequestContext) {
		UriInfo uriInfo = containerRequestContext.getUriInfo();

		if (!StringUtil.startsWith(uriInfo.getPath(), "token")) {
			return;
		}

		Message message = JAXRSUtils.getCurrentMessage();

		HttpServletRequest httpServletRequest =
			OAuth2HttpRequestUtil.getHttpServletRequest(message);

		if (!_isUsingJWTAssertionForClientAuthentication(httpServletRequest)) {
			return;
		}

		String assertion = ParamUtil.getString(
			httpServletRequest, Constants.CLIENT_AUTH_ASSERTION_PARAM);

		if (assertion == null) {
			throw new NotAuthorizedException("Missing JWT assertion");
		}

		JwtToken jwtToken = null;

		try {
			jwtToken = super.getJwtToken(assertion);
		}
		catch (WebApplicationException webApplicationException) {
			throw webApplicationException;
		}
		catch (RuntimeException runtimeException) {
			if (_log.isWarnEnabled()) {
				_log.warn(runtimeException);
			}

			throw new NotAuthorizedException(OAuthConstants.INVALID_CLIENT);
		}

		String claimSubject = (String)jwtToken.getClaim(
			JwtConstants.CLAIM_SUBJECT);

		String clientId = ParamUtil.getString(
			httpServletRequest, OAuthConstants.CLIENT_ID);

		if (Validator.isNotNull(clientId) && !clientId.equals(claimSubject)) {
			throw new NotAuthorizedException(
				"Client ID parameter does not match JWT subject");
		}

		message.put(OAuthConstants.CLIENT_ID, claimSubject);

		SecurityContext securityContext = configureSecurityContext(jwtToken);

		if (securityContext != null) {
			JAXRSUtils.getCurrentMessage(
			).put(
				SecurityContext.class, securityContext
			);
		}
	}

	public void setClientRegistrationProvider(
		ClientRegistrationProvider clientRegistrationProvider) {

		_clientRegistrationProvider = clientRegistrationProvider;
	}

	@Override
	protected JwsSignatureVerifier getInitializedSignatureVerifier(
		JwtToken jwtToken) {

		try {
			Client client = _clientRegistrationProvider.getClient(
				(String)jwtToken.getClaim(JwtConstants.CLAIM_SUBJECT));

			if (client == null) {
				throw new IllegalArgumentException(
					"No client was found for the JWT subject");
			}

			byte[] key = null;

			String tokenEndpointAuthMethod =
				client.getTokenEndpointAuthMethod();

			if (tokenEndpointAuthMethod.equals("client_secret_jwt")) {
				String clientSecret = client.getClientSecret();

				byte[] bytes = clientSecret.getBytes(StandardCharsets.UTF_8);

				try {
					Base64.Decoder decoder = Base64.getDecoder();

					decoder.decode(bytes);
				}
				catch (IllegalArgumentException illegalArgumentException) {
					if (_log.isDebugEnabled()) {
						_log.debug(
							"Client secret is not Base64 encoded",
							illegalArgumentException);
					}

					Base64.Encoder encoder = Base64.getEncoder();

					clientSecret = new String(
						encoder.encode(bytes), StandardCharsets.UTF_8);
				}

				key = JoseUtils.decode(clientSecret);
			}

			String algorithm = GetterUtil.getString(
				jwtToken.getJwsHeader(JoseConstants.HEADER_ALGORITHM), null);

			try {
				if (key == null) {
					FIPSModeValidator.validateJWSAlgorithm(algorithm);
				}
				else {
					FIPSModeValidator.validateJWSAlgorithm(algorithm, key);
				}
			}
			catch (SecurityException securityException) {
				FIPSAuditUtil.write(
					FIPSAuditEventFactory.createFederationTokenRejected(
						OAuth2HttpRequestUtil.getRequestURI(), algorithm,
						GetterUtil.getString(
							jwtToken.getClaim(JwtConstants.CLAIM_ISSUER), null),
						"JWT"));

				throw securityException;
			}

			if (key != null) {
				SignatureAlgorithm signatureAlgorithm =
					SignatureAlgorithm.HS256;

				if (PropsValues.FIPS_ENABLED) {
					signatureAlgorithm = SignatureAlgorithm.getAlgorithm(
						algorithm);
				}

				return new HmacJwsSignatureVerifier(key, signatureAlgorithm);
			}

			if (tokenEndpointAuthMethod.equals("private_key_jwt")) {
				Map<String, String> clientProperties = client.getProperties();

				JsonWebKeys jsonWebKeys = JwkUtils.readJwkSet(
					clientProperties.get(
						OAuth2ProviderRESTEndpointConstants.
							PROPERTY_KEY_CLIENT_JWKS));

				JsonWebKey jsonWebKey = jsonWebKeys.getKey(
					(String)jwtToken.getJwsHeader(JoseConstants.HEADER_KEY_ID));

				if (jsonWebKey == null) {
					throw new IllegalArgumentException(
						"No JWK found for the key ID");
				}

				OAuth2JWKValidatorUtil.validateJWK(
					JwkUtils.jwkKeyToJson(jsonWebKey));

				return JwsUtils.getSignatureVerifier(jsonWebKey);
			}

			throw new IllegalArgumentException(
				"Client is configured to not use JWT as a client " +
					"authentication method");
		}
		catch (Exception exception) {
			if (_log.isWarnEnabled()) {
				_log.warn(exception);
			}

			throw new NotAuthorizedException(OAuthConstants.INVALID_CLIENT);
		}
	}

	@Override
	protected void validateToken(JwtToken jwtToken) {
		Message message = JAXRSUtils.getCurrentMessage();

		try {
			OAuth2HttpRequestUtil.putExpectedJWTAudience(
				jwtToken.getClaims(), message);

			super.validateToken(jwtToken);
		}
		finally {
			message.remove(JwtConstants.EXPECTED_CLAIM_AUDIENCE);
		}
	}

	private boolean _isUsingJWTAssertionForClientAuthentication(
		HttpServletRequest httpServletRequest) {

		String assertionType = ParamUtil.getString(
			httpServletRequest, Constants.CLIENT_AUTH_ASSERTION_TYPE);

		if (Validator.isNull(assertionType)) {
			return false;
		}

		return Constants.CLIENT_AUTH_JWT_BEARER.equals(
			HttpUtils.urlDecode(assertionType));
	}

	private static final Log _log = LogFactoryUtil.getLog(
		LiferayJWTBearerAuthenticationHandler.class);

	private ClientRegistrationProvider _clientRegistrationProvider;

}