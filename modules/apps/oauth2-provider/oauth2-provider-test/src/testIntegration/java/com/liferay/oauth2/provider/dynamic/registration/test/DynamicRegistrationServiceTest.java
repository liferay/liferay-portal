/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.oauth2.provider.dynamic.registration.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.oauth2.provider.client.test.BaseClientTestCase;
import com.liferay.oauth2.provider.client.test.BaseTestPreparatorBundleActivator;
import com.liferay.oauth2.provider.constants.GrantType;
import com.liferay.oauth2.provider.constants.OAuth2AuthorizationConstants;
import com.liferay.oauth2.provider.model.OAuth2Application;
import com.liferay.oauth2.provider.service.OAuth2ApplicationLocalService;
import com.liferay.oauth2.provider.service.persistence.OAuth2AuthorizationUtil;
import com.liferay.petra.string.CharPool;
import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.configuration.test.util.CompanyConfigurationTemporarySwapper;
import com.liferay.portal.kernel.audit.AuditMessage;
import com.liferay.portal.kernel.json.JSONArray;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.json.JSONUtil;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.model.UserConstants;
import com.liferay.portal.kernel.service.UserLocalService;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.TransactionTestUtil;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.util.ArrayUtil;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.HashMapDictionaryBuilder;
import com.liferay.portal.kernel.util.Http;
import com.liferay.portal.kernel.util.PropsValues;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.security.audit.AuditMessageProcessor;
import com.liferay.portal.test.rule.FeatureFlag;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;

import jakarta.ws.rs.client.Entity;
import jakarta.ws.rs.client.Invocation;
import jakarta.ws.rs.client.WebTarget;
import jakarta.ws.rs.core.MultivaluedHashMap;
import jakarta.ws.rs.core.Response;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Dictionary;
import java.util.Hashtable;
import java.util.List;
import java.util.Objects;

import org.apache.cxf.rs.security.jose.jwa.SignatureAlgorithm;
import org.apache.cxf.rs.security.jose.jws.JwsHeaders;
import org.apache.cxf.rs.security.jose.jws.JwsJwtCompactProducer;
import org.apache.cxf.rs.security.jose.jws.NoneJwsSignatureProvider;
import org.apache.cxf.rs.security.jose.jwt.JwtClaims;
import org.apache.cxf.rs.security.oauth2.grants.jwt.Constants;
import org.apache.cxf.rs.security.oauth2.utils.OAuthConstants;

import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

import org.osgi.framework.Bundle;
import org.osgi.framework.BundleActivator;
import org.osgi.framework.BundleContext;
import org.osgi.framework.FrameworkUtil;
import org.osgi.framework.ServiceRegistration;

/**
 * @author Jorge García Jiménez
 */
@FeatureFlag("LPD-63416")
@RunWith(Arquillian.class)
public class DynamicRegistrationServiceTest extends BaseClientTestCase {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new LiferayIntegrationTestRule();

	@Before
	@Override
	public void setUp() throws Exception {
		super.setUp();

		_auditMessages = new ArrayList<>();

		Bundle bundle = FrameworkUtil.getBundle(
			DynamicRegistrationServiceTest.class);

		BundleContext bundleContext = bundle.getBundleContext();

		Dictionary<String, Object> properties = new Hashtable<>();

		properties.put("eventTypes", "*");

		_serviceRegistration = bundleContext.registerService(
			AuditMessageProcessor.class,
			auditMessage -> _auditMessages.add(auditMessage), properties);
	}

	@After
	@Override
	public void tearDown() throws Exception {
		if (_serviceRegistration != null) {
			_serviceRegistration.unregister();
		}

		super.tearDown();
	}

	@Test
	public void testDeleteClientRegistration() throws Exception {
		long companyId = TestPropsValues.getCompanyId();

		OAuth2Application oAuth2Application =
			_oAuth2ApplicationLocalService.fetchOAuth2Application(
				companyId, "oauthDeleteMeApplication");

		WebTarget registerWebTarget = getRegisterWebTarget(
			oAuth2Application.getClientId());

		Invocation.Builder invocationBuilder = authorize(
			registerWebTarget.request(),
			getToken(
				_oAuth2ApplicationLocalService.fetchOAuth2Application(
					companyId, "oauthDynamicRegisterTestApplication")));

		Response response = invocationBuilder.delete();

		Assert.assertEquals(401, response.getStatus());

		invocationBuilder = authorize(
			registerWebTarget.request(),
			getToken(getDynamicRegistratorOAuth2Application()));

		response = invocationBuilder.delete();

		Assert.assertEquals(401, response.getStatus());

		Assert.assertNotNull(
			_oAuth2ApplicationLocalService.fetchOAuth2Application(
				oAuth2Application.getOAuth2ApplicationId()));

		oAuth2Application =
			_oAuth2ApplicationLocalService.fetchOAuth2Application(
				companyId, _CLIENT_ID_OTHER);

		registerWebTarget = getRegisterWebTarget(
			oAuth2Application.getClientId());

		invocationBuilder = authorize(
			registerWebTarget.request(), getToken(oAuth2Application));

		response = invocationBuilder.delete();

		Assert.assertEquals(401, response.getStatus());

		Assert.assertNotNull(
			_oAuth2ApplicationLocalService.fetchOAuth2Application(
				oAuth2Application.getOAuth2ApplicationId()));

		JSONObject jsonObject = _register();

		registerWebTarget = getRegisterWebTarget(
			jsonObject.getString(OAuthConstants.CLIENT_ID));

		invocationBuilder = authorize(
			registerWebTarget.request(),
			jsonObject.getString("registration_access_token"));

		response = invocationBuilder.delete();

		Assert.assertEquals(204, response.getStatus());

		response = invocationBuilder.delete();

		Assert.assertEquals(401, response.getStatus());
	}

	@Test
	public void testRegister() throws Exception {
		WebTarget registerWebTarget = getRegisterWebTarget();

		Invocation.Builder invocationBuilder = authorize(
			registerWebTarget.request(),
			getToken(
				_oAuth2ApplicationLocalService.fetchOAuth2Application(
					TestPropsValues.getCompanyId(),
					"oauthDynamicRegisterTestApplication")));

		Response response = invocationBuilder.method(
			"post",
			Entity.json(
				JSONUtil.put(
					"client_name", RandomTestUtil.randomString()
				).toString()));

		Assert.assertEquals(401, response.getStatus());

		String clientName = RandomTestUtil.randomString();

		String scope =
			RandomTestUtil.randomString() + StringPool.SPACE +
				RandomTestUtil.randomString();

		JSONObject jsonObject = _createAuthenticatedRegistrationJSONObject(
			clientName, scope);

		response = invocationBuilder.method(
			"post", Entity.json(jsonObject.toString()));

		Assert.assertEquals(401, response.getStatus());

		OAuth2Application oAuth2Application =
			getDynamicRegistratorOAuth2Application();

		invocationBuilder = authorize(
			registerWebTarget.request(), getToken(oAuth2Application));

		response = invocationBuilder.method(
			"post", Entity.json(jsonObject.toString()));

		Assert.assertEquals(201, response.getStatus());

		JSONObject responseJSONObject = parseJSONObject(response);

		Assert.assertEquals(
			clientName, responseJSONObject.getString("client_name"));

		String[] expectedScopes = StringUtil.split(scope, CharPool.SPACE);

		Arrays.sort(expectedScopes);

		String[] actualScopes = StringUtil.split(
			responseJSONObject.getString("scope"), CharPool.SPACE);

		Arrays.sort(actualScopes);

		Assert.assertArrayEquals(expectedScopes, actualScopes);

		String clientId = responseJSONObject.getString(
			OAuthConstants.CLIENT_ID);

		jsonObject.put(
			"response_types",
			Collections.singletonList(OAuthConstants.TOKEN_RESPONSE_TYPE));

		response = invocationBuilder.method(
			"post", Entity.json(jsonObject.toString()));

		Assert.assertEquals(400, response.getStatus());
		Assert.assertEquals("invalid_client_metadata", parseError(response));

		registerWebTarget = getRegisterWebTarget(clientId);

		invocationBuilder = authorize(
			registerWebTarget.request(), getToken(oAuth2Application));

		response = invocationBuilder.get();

		Assert.assertEquals(401, response.getStatus());

		invocationBuilder = authorize(
			registerWebTarget.request(),
			responseJSONObject.getString("registration_access_token"));

		invocationBuilder.header("Origin", RandomTestUtil.randomString());

		response = invocationBuilder.get();

		Assert.assertEquals(200, response.getStatus());

		responseJSONObject = parseJSONObject(response);

		Assert.assertEquals(
			clientName, responseJSONObject.getString("client_name"));
		Assert.assertFalse(
			responseJSONObject.has(OAuthConstants.CLIENT_SECRET));

		Assert.assertNull(
			response.getHeaderString("Access-Control-Allow-Origin"));

		AuditMessage addAuditMessage = _fetchAuditMessage(
			"DYNAMIC_REGISTRATION_ADD");

		Assert.assertEquals(
			OAuth2Application.class.getName(), addAuditMessage.getClassName());
		Assert.assertEquals(clientId, addAuditMessage.getClassPK());

		JSONObject addAdditionalInfoJSONObject =
			addAuditMessage.getAdditionalInfo();

		Assert.assertEquals(
			clientName, addAdditionalInfoJSONObject.getString("clientName"));

		JSONArray grantTypesJSONArray =
			addAdditionalInfoJSONObject.getJSONArray("grantTypes");

		Assert.assertEquals(
			OAuthConstants.AUTHORIZATION_CODE_GRANT,
			grantTypesJSONArray.getString(0));

		Assert.assertEquals(1, grantTypesJSONArray.length());

		Assert.assertEquals(
			"authenticated", addAdditionalInfoJSONObject.getString("mode"));

		String[] auditScopes = StringUtil.split(
			addAdditionalInfoJSONObject.getString("scope"), CharPool.SPACE);

		Arrays.sort(auditScopes);

		Assert.assertArrayEquals(expectedScopes, auditScopes);

		AuditMessage rejectAuditMessage = _fetchAuditMessage(
			"DYNAMIC_REGISTRATION_REJECT");

		Assert.assertEquals(
			OAuth2Application.class.getName(),
			rejectAuditMessage.getClassName());

		JSONObject rejectAdditionalInfoJSONObject =
			rejectAuditMessage.getAdditionalInfo();

		Assert.assertEquals(
			"invalid_client_metadata",
			rejectAdditionalInfoJSONObject.getString("error"));

		registerWebTarget = getRegisterWebTarget();

		invocationBuilder = authorize(
			registerWebTarget.request(), getToken(oAuth2Application));

		_testRegisterWithClientCredentialsGrant(
			OAuthConstants.CLIENT_CREDENTIALS_GRANT, invocationBuilder);
		_testRegisterWithClientCredentialsGrant(
			StringUtil.toUpperCase(OAuthConstants.CLIENT_CREDENTIALS_GRANT),
			invocationBuilder);

		try (CompanyConfigurationTemporarySwapper
				companyConfigurationTemporarySwapper =
					_createCompanyConfigurationTemporarySwapper(
						TestPropsValues.getCompanyId())) {

			_testRegisterWithClientCredentialsGrant(
				OAuthConstants.CLIENT_CREDENTIALS_GRANT,
				registerWebTarget.request());
		}
	}

	@Test
	public void testRegisterInOpenMode() throws Exception {
		long companyId = TestPropsValues.getCompanyId();

		WebTarget registerWebTarget = getRegisterWebTarget();

		JSONObject jsonObject = _createOpenRegistrationJSONObject(
			true, _getRandomRedirectURI());

		String clientName = jsonObject.getString("client_name");

		try (CompanyConfigurationTemporarySwapper
				companyConfigurationTemporarySwapper =
					_createCompanyConfigurationTemporarySwapper(companyId)) {

			Invocation.Builder invocationBuilder = registerWebTarget.request();

			Response response = invocationBuilder.method(
				"post", Entity.json(jsonObject.toString()));

			Assert.assertEquals(201, response.getStatus());

			JSONObject responseJSONObject = parseJSONObject(response);

			Assert.assertEquals(
				clientName, responseJSONObject.getString("client_name"));

			String clientId = responseJSONObject.getString(
				OAuthConstants.CLIENT_ID);

			OAuth2Application oAuth2Application =
				_oAuth2ApplicationLocalService.fetchOAuth2Application(
					companyId, clientId);

			User user = _userLocalService.getUserByScreenName(
				companyId, UserConstants.SCREEN_NAME_DEFAULT_SERVICE_ACCOUNT);

			Assert.assertEquals(
				user.getUserId(), oAuth2Application.getUserId());

			Assert.assertFalse(oAuth2Application.isTrustedApplication());

			AuditMessage auditMessage = _fetchAuditMessage(
				"DYNAMIC_REGISTRATION_ADD");

			Assert.assertEquals(
				OAuth2Application.class.getName(), auditMessage.getClassName());
			Assert.assertEquals(clientId, auditMessage.getClassPK());

			JSONObject additionalInfoJSONObject =
				auditMessage.getAdditionalInfo();

			Assert.assertEquals(
				clientName, additionalInfoJSONObject.getString("clientName"));
			Assert.assertEquals(
				"open", additionalInfoJSONObject.getString("mode"));
		}
	}

	@Test
	public void testRegisterInOpenModeDefaultsMissingScope() throws Exception {
		WebTarget registerWebTarget = getRegisterWebTarget();

		JSONObject jsonObject = _createOpenRegistrationJSONObject(
			false, _getRandomRedirectURI());

		String[] expectedScopes = {
			RandomTestUtil.randomString(), RandomTestUtil.randomString()
		};

		try (CompanyConfigurationTemporarySwapper
				companyConfigurationTemporarySwapper =
					_createCompanyConfigurationTemporarySwapper(
						TestPropsValues.getCompanyId(),
						"oauth2.dynamic.registration.allowed.scopes",
						ArrayUtil.append(
							expectedScopes,
							new String[] {StringPool.STAR, StringPool.STAR}))) {

			Invocation.Builder invocationBuilder = registerWebTarget.request();

			Response response = invocationBuilder.method(
				"post", Entity.json(jsonObject.toString()));

			Assert.assertEquals(201, response.getStatus());

			JSONObject responseJSONObject = parseJSONObject(response);

			String[] actualScopes = StringUtil.split(
				responseJSONObject.getString("scope"), CharPool.SPACE);

			Arrays.sort(actualScopes);

			Arrays.sort(expectedScopes);

			Assert.assertArrayEquals(expectedScopes, actualScopes);
		}
	}

	@Test
	public void testRegisterInOpenModeEnforcesAllowedHosts() throws Exception {

		// Allow when the bracketed IPv6 host is compared with or without a port

		String allowedHost = RandomTestUtil.randomString();

		int port = RandomTestUtil.randomInt(1025, 65535);

		String bracketedHostAndPort = StringBundler.concat(
			"[", allowedHost, "]:", port);

		_testRegisterInOpenModeEnforcesAllowedHosts(
			allowedHost, 201, bracketedHostAndPort);
		_testRegisterInOpenModeEnforcesAllowedHosts(
			bracketedHostAndPort, 201, allowedHost);

		// Allow when the port is present on the request host

		_testRegisterInOpenModeEnforcesAllowedHosts(
			allowedHost, 201, allowedHost + ":" + port);

		// Allow when the request host matches exactly

		_testRegisterInOpenModeEnforcesAllowedHosts(
			allowedHost, 201, allowedHost);

		// Allow when the rightmost forwarded host matches

		_testRegisterInOpenModeEnforcesAllowedHosts(
			allowedHost, 201,
			RandomTestUtil.randomString() + ", " + allowedHost);

		// Deny when only the leftmost forwarded host matches

		_testRegisterInOpenModeEnforcesAllowedHosts(
			allowedHost, 403,
			allowedHost + ", " + RandomTestUtil.randomString());

		// Deny when the request host does not match

		_testRegisterInOpenModeEnforcesAllowedHosts(
			allowedHost, 403, RandomTestUtil.randomString());
	}

	@Test
	public void testRegisterInOpenModeEnforcesRateLimit() throws Exception {

		// Enforce the limit for a bracketed IPv6 host with or without a port

		String clientHost = RandomTestUtil.randomString();

		_testRegisterInOpenModeEnforcesRateLimit(
			new String[] {
				StringBundler.concat(
					"[", clientHost, "]:",
					RandomTestUtil.randomInt(1025, 65535)),
				"[" + clientHost + "]:9090", clientHost
			},
			"[" + clientHost + "]");

		// Enforce the limit for a plain request host

		clientHost = RandomTestUtil.randomString();

		_testRegisterInOpenModeEnforcesRateLimit(
			new String[] {clientHost, clientHost, clientHost}, clientHost);
	}

	@Test
	public void testRegisterInOpenModeIgnoresUntrustedProxyHeaders()
		throws Exception {

		String allowedHost = RandomTestUtil.randomString();

		WebTarget registerWebTarget = getRegisterWebTarget();

		try (CompanyConfigurationTemporarySwapper
				companyConfigurationTemporarySwapper =
					_createCompanyConfigurationTemporarySwapper(
						TestPropsValues.getCompanyId(),
						"oauth2.dynamic.registration.allowed.hosts",
						new String[] {allowedHost})) {

			Invocation.Builder invocationBuilder = registerWebTarget.request();

			invocationBuilder.header("X-Forwarded-For", allowedHost);

			Response response = invocationBuilder.method(
				"post",
				Entity.json(
					_createOpenRegistrationJSONObject(
						true, _getRandomRedirectURI()
					).toString()));

			Assert.assertEquals(403, response.getStatus());
			Assert.assertEquals(
				OAuthConstants.ACCESS_DENIED, parseError(response));
		}
	}

	@Test
	public void testRegisterInOpenModeIsCreateOnly() throws Exception {
		WebTarget registerWebTarget = getRegisterWebTarget();

		try (CompanyConfigurationTemporarySwapper
				companyConfigurationTemporarySwapper =
					_createCompanyConfigurationTemporarySwapper(
						TestPropsValues.getCompanyId())) {

			Invocation.Builder invocationBuilder = registerWebTarget.request();

			Response response = invocationBuilder.method(
				"post",
				Entity.json(
					_createOpenRegistrationJSONObject(
						true, _getRandomRedirectURI()
					).toString()));

			Assert.assertEquals(201, response.getStatus());

			JSONObject responseJSONObject = parseJSONObject(response);

			Assert.assertFalse(
				responseJSONObject.has("registration_access_token"));
			Assert.assertFalse(
				responseJSONObject.has("registration_client_uri"));

			String clientId = responseJSONObject.getString(
				OAuthConstants.CLIENT_ID);

			OAuth2Application oAuth2Application =
				_oAuth2ApplicationLocalService.fetchOAuth2Application(
					TestPropsValues.getCompanyId(), clientId);

			Assert.assertEquals(
				Integer.valueOf(0),
				TransactionTestUtil.invoke(
					OAuth2AuthorizationUtil.getPersistence(),
					oAuth2AuthorizationPersistence ->
						oAuth2AuthorizationPersistence.
							countByOAuth2ApplicationId(
								oAuth2Application.getOAuth2ApplicationId())));

			registerWebTarget = getRegisterWebTarget(clientId);

			invocationBuilder = registerWebTarget.request();

			invocationBuilder.header(
				"Authorization", "Bearer " + RandomTestUtil.randomString());

			response = invocationBuilder.get();

			Assert.assertEquals(401, response.getStatus());

			response = invocationBuilder.delete();

			Assert.assertEquals(401, response.getStatus());
		}
	}

	@Test
	public void testRegisterInOpenModeWithInvalidRequest() throws Exception {

		// Deny when the application type is neither web nor native

		_testRegisterInOpenModeWithInvalidRequest(
			_createOpenRegistrationJSONObject(
				true, _getRandomRedirectURI()
			).put(
				"application_type", RandomTestUtil.randomString()
			).toString(),
			"invalid_client_metadata", 400,
			"oauth2.dynamic.registration.maximum.number.of.registrations.per." +
				"hour",
			0);

		// Deny when the grant type is not allowed

		_testRegisterInOpenModeWithInvalidRequest(
			_createOpenRegistrationJSONObject(
				true, _getRandomRedirectURI()
			).toString(),
			"invalid_client_metadata", 400,
			"oauth2.dynamic.registration.allowed.grant.types",
			new String[] {OAuthConstants.CLIENT_CREDENTIALS_GRANT});

		// Deny when the initial access token is missing

		_testRegisterInOpenModeWithInvalidRequest(
			JSONUtil.put(
				"client_name", RandomTestUtil.randomString()
			).toString(),
			null, 401,
			"oauth2.dynamic.registration.require.initial.access.token", true);

		// Deny when the redirect URI does not match the allowed patterns

		_testRegisterInOpenModeWithInvalidRequest(
			_createOpenRegistrationJSONObject(
				true, _getRandomRedirectURI()
			).toString(),
			"invalid_redirect_uri", 400,
			"oauth2.dynamic.registration.allowed.redirect.uri.patterns",
			new String[] {"https://*.example.org/*"});

		// Deny when the redirect URI is blank

		_testRegisterInOpenModeWithInvalidRequest(
			_createOpenRegistrationJSONObject(
				true, StringPool.BLANK
			).toString(),
			"invalid_redirect_uri", 400,
			"oauth2.dynamic.registration.allowed.redirect.uri.patterns",
			new String[] {"https://*.example.org/*"});

		// Deny when the scope is missing and only the wildcard scope is
		// allowed, since there is no concrete scope to default to

		_testRegisterInOpenModeWithInvalidRequest(
			_createOpenRegistrationJSONObject(
				false, _getRandomRedirectURI()
			).toString(),
			"invalid_client_metadata", 400,
			"oauth2.dynamic.registration.allowed.scopes",
			new String[] {StringPool.STAR});

		// Deny when the scope is not allowed

		_testRegisterInOpenModeWithInvalidRequest(
			_createOpenRegistrationJSONObject(
				false, _getRandomRedirectURI()
			).put(
				"scope", "Liferay.Headless.Admin.Site.everything"
			).toString(),
			"invalid_scope", 400, "oauth2.dynamic.registration.allowed.scopes",
			new String[] {"Liferay.Headless.Delivery.everything"});
	}

	@Test
	public void testRegisterInOpenModeWithRateLimitDisabled() throws Exception {
		String clientHost = RandomTestUtil.randomString();

		WebTarget registerWebTarget = getRegisterWebTarget();

		String body = _createOpenRegistrationJSONObject(
			true, _getRandomRedirectURI()
		).toString();

		try (CompanyConfigurationTemporarySwapper
				companyConfigurationTemporarySwapper =
					_createCompanyConfigurationTemporarySwapper(
						TestPropsValues.getCompanyId(),
						"oauth2.dynamic.registration.maximum.number.of." +
							"registrations.per.hour",
						0, "oauth2.dynamic.registration.trust.proxy.headers",
						true)) {

			for (int i = 0; i < 15; i++) {
				Invocation.Builder invocationBuilder =
					registerWebTarget.request();

				invocationBuilder.header("X-Forwarded-For", clientHost);

				Response response = invocationBuilder.method(
					"post", Entity.json(body));

				Assert.assertEquals(201, response.getStatus());
			}
		}
	}

	@Test
	public void testRegisterInOpenModeWithoutRedirectURIs() throws Exception {
		WebTarget registerWebTarget = getRegisterWebTarget();

		String bodyJSON = JSONUtil.put(
			"client_name", RandomTestUtil.randomString()
		).put(
			"grant_types", new String[] {Constants.JWT_BEARER_GRANT}
		).put(
			"scope", RandomTestUtil.randomString()
		).toString();

		try (CompanyConfigurationTemporarySwapper
				companyConfigurationTemporarySwapper =
					_createCompanyConfigurationTemporarySwapper(
						TestPropsValues.getCompanyId(),
						"oauth2.dynamic.registration.allowed.grant.types",
						new String[] {Constants.JWT_BEARER_GRANT},
						"oauth2.dynamic.registration.allowed.redirect.uri." +
							"patterns",
						new String[0])) {

			Invocation.Builder invocationBuilder = registerWebTarget.request();

			Response response = invocationBuilder.method(
				"post", Entity.json(bodyJSON));

			Assert.assertEquals(201, response.getStatus());

			AuditMessage auditMessage = _fetchAuditMessage(
				"DYNAMIC_REGISTRATION_ADD");

			JSONObject additionalInfoJSONObject =
				auditMessage.getAdditionalInfo();

			Assert.assertEquals(
				"open", additionalInfoJSONObject.getString("mode"));
		}
	}

	@Test
	public void testRegisterPromotesPublicAuthorizationCode() throws Exception {
		long companyId = TestPropsValues.getCompanyId();

		WebTarget registerWebTarget = getRegisterWebTarget();

		String bodyJSON = _createOpenRegistrationJSONObject(
			true, _getRandomRedirectURI()
		).put(
			"token_endpoint_auth_method",
			OAuthConstants.TOKEN_ENDPOINT_AUTH_NONE
		).toString();

		try (CompanyConfigurationTemporarySwapper
				companyConfigurationTemporarySwapper =
					_createCompanyConfigurationTemporarySwapper(companyId)) {

			Invocation.Builder invocationBuilder = registerWebTarget.request();

			Response response = invocationBuilder.method(
				"post", Entity.json(bodyJSON));

			Assert.assertEquals(201, response.getStatus());

			JSONObject responseJSONObject = parseJSONObject(response);

			Assert.assertEquals(
				Collections.singletonList(
					OAuthConstants.AUTHORIZATION_CODE_GRANT),
				JSONUtil.toStringList(
					responseJSONObject.getJSONArray("grant_types")));

			OAuth2Application oAuth2Application =
				_oAuth2ApplicationLocalService.fetchOAuth2Application(
					companyId,
					responseJSONObject.getString(OAuthConstants.CLIENT_ID));

			Assert.assertEquals(
				Collections.singletonList(GrantType.AUTHORIZATION_CODE_PKCE),
				oAuth2Application.getAllowedGrantTypesList());
		}
	}

	@FeatureFlag("LPD-96921")
	@Test
	public void testRegisterSetsResourceAction() throws Exception {
		WebTarget registerWebTarget = getRegisterWebTarget();

		Invocation.Builder invocationBuilder = authorize(
			registerWebTarget.request(),
			getToken(getDynamicRegistratorOAuth2Application()));

		JSONObject jsonObject = _createAuthenticatedRegistrationJSONObject(
			RandomTestUtil.randomString(), RandomTestUtil.randomString());

		Response response = invocationBuilder.method(
			"post", Entity.json(jsonObject.toString()));

		Assert.assertEquals(201, response.getStatus());

		jsonObject.put(
			"response_types",
			Collections.singletonList(OAuthConstants.TOKEN_RESPONSE_TYPE));

		response = invocationBuilder.method(
			"post", Entity.json(jsonObject.toString()));

		Assert.assertEquals(400, response.getStatus());

		AuditMessage addAuditMessage = _fetchAuditMessage(
			"DYNAMIC_REGISTRATION_ADD");

		Assert.assertEquals(
			"instance.oauth2application.register",
			addAuditMessage.getResourceAction());
		Assert.assertEquals(
			"oauth2application", addAuditMessage.getResourceType());

		AuditMessage rejectAuditMessage = _fetchAuditMessage(
			"DYNAMIC_REGISTRATION_REJECT");

		Assert.assertEquals(
			"instance.oauth2application.register_reject",
			rejectAuditMessage.getResourceAction());
		Assert.assertEquals(
			"oauth2application", rejectAuditMessage.getResourceType());

		_testRegisterWithInvalidBearerToken(RandomTestUtil.randomString());

		rejectAuditMessage = _fetchAuditMessage("DYNAMIC_REGISTRATION_REJECT");

		Assert.assertEquals(
			"instance.oauth2application.register_reject",
			rejectAuditMessage.getResourceAction());
		Assert.assertEquals(
			"oauth2application", rejectAuditMessage.getResourceType());
	}

	@Test
	public void testRegisterWithAuthenticationInOpenMode() throws Exception {
		WebTarget registerWebTarget = getRegisterWebTarget();

		String bodyJSON = _createAuthenticatedRegistrationJSONObject(
			RandomTestUtil.randomString(), RandomTestUtil.randomString()
		).toString();

		try (CompanyConfigurationTemporarySwapper
				companyConfigurationTemporarySwapper =
					_createCompanyConfigurationTemporarySwapper(
						TestPropsValues.getCompanyId())) {

			Invocation.Builder invocationBuilder = authorize(
				registerWebTarget.request(),
				getToken(getDynamicRegistratorOAuth2Application()));

			Response response = invocationBuilder.method(
				"post", Entity.json(bodyJSON));

			Assert.assertEquals(201, response.getStatus());

			AuditMessage auditMessage = _fetchAuditMessage(
				"DYNAMIC_REGISTRATION_ADD");

			JSONObject additionalInfoJSONObject =
				auditMessage.getAdditionalInfo();

			Assert.assertEquals(
				"authenticated", additionalInfoJSONObject.getString("mode"));
		}
	}

	@Test
	public void testRegisterWithClientSecretJWT() throws Exception {
		long companyId = TestPropsValues.getCompanyId();

		WebTarget registerWebTarget = getRegisterWebTarget();

		String bodyJSON = _createOpenRegistrationJSONObject(
			true, _getRandomRedirectURI()
		).put(
			"token_endpoint_auth_method", "client_secret_jwt"
		).toString();

		try (CompanyConfigurationTemporarySwapper
				companyConfigurationTemporarySwapper =
					_createCompanyConfigurationTemporarySwapper(companyId)) {

			Invocation.Builder invocationBuilder = registerWebTarget.request();

			Response response = invocationBuilder.method(
				"post", Entity.json(bodyJSON));

			Assert.assertEquals(201, response.getStatus());

			JSONObject responseJSONObject = parseJSONObject(response);

			OAuth2Application oAuth2Application =
				_oAuth2ApplicationLocalService.fetchOAuth2Application(
					companyId,
					responseJSONObject.getString(OAuthConstants.CLIENT_ID));

			Assert.assertEquals(
				"client_secret_jwt",
				oAuth2Application.getClientAuthenticationMethod());
			Assert.assertEquals(
				_oAuth2ApplicationLocalService.getPlaintextClientSecret(
					oAuth2Application),
				responseJSONObject.getString(OAuthConstants.CLIENT_SECRET));
		}
	}

	@Test
	public void testRegisterWithInvalidBearerToken() throws Exception {
		_testRegisterWithInvalidBearerToken(RandomTestUtil.randomString());

		JwtClaims jwtClaims = new JwtClaims();

		OAuth2Application dynamicRegistratorOAuth2Application =
			getDynamicRegistratorOAuth2Application();

		jwtClaims.setClaim(
			"client_id", dynamicRegistratorOAuth2Application.getClientId());

		User user = UserTestUtil.getAdminUser(TestPropsValues.getCompanyId());

		jwtClaims.setSubject(String.valueOf(user.getUserId()));

		JwsJwtCompactProducer jwsJwtCompactProducer = new JwsJwtCompactProducer(
			new JwsHeaders(SignatureAlgorithm.NONE), jwtClaims);

		_testRegisterWithInvalidBearerToken(
			jwsJwtCompactProducer.signWith(new NoneJwsSignatureProvider()));
	}

	@Test
	public void testRegisterWithInvalidJWKSURI() throws Exception {
		_testRegisterWithInvalidJWKSURI(
			"https://127.0.0." + RandomTestUtil.randomInt(0, 255));

		try (CompanyConfigurationTemporarySwapper
				companyConfigurationTemporarySwapper =
					new CompanyConfigurationTemporarySwapper(
						TestPropsValues.getCompanyId(),
						"com.liferay.portal.security.configuration." +
							"URLFetchSecurityCompanyConfiguration",
						HashMapDictionaryBuilder.<String, Object>put(
							"urlHostsAllowed",
							new String[] {
								RandomTestUtil.randomString() + ".com"
							}
						).build())) {

			_testRegisterWithInvalidJWKSURI(
				"https://" + RandomTestUtil.randomString() + ".com");
		}
	}

	@Test
	public void testRegisterWithInvalidRedirectURI() throws Exception {
		_testRegisterWithInvalidRedirectURI(StringPool.BLANK);
		_testRegisterWithInvalidRedirectURI(
			"com.example.app:/" + RandomTestUtil.randomString());
		_testRegisterWithInvalidRedirectURI(
			"ht tp://" + RandomTestUtil.randomString() + ".com/callback");
		_testRegisterWithInvalidRedirectURI(
			"myapp://" + RandomTestUtil.randomString() + ".com/callback");
	}

	@Test
	public void testUpdateClientRegistration() throws Exception {
		_testUpdateClientRegistration();
		_testUpdateClientRegistrationWithClientCredentialsGrant();
		_testUpdateClientRegistrationWithRevokedTokenContent();

		OAuth2Application dynamicRegistratorOAuth2Application =
			getDynamicRegistratorOAuth2Application();

		String dynamicRegistratorTokenString = getToken(
			dynamicRegistratorOAuth2Application);

		_testUpdateClientRegistrationWithUnauthorizedToken(
			dynamicRegistratorOAuth2Application, dynamicRegistratorTokenString);

		OAuth2Application oAuth2Application =
			_oAuth2ApplicationLocalService.fetchOAuth2Application(
				TestPropsValues.getCompanyId(), "oauthDeleteMeApplication");

		_testUpdateClientRegistrationWithUnauthorizedToken(
			oAuth2Application, dynamicRegistratorTokenString);
		_testUpdateClientRegistrationWithUnauthorizedToken(
			oAuth2Application,
			getToken(
				_oAuth2ApplicationLocalService.fetchOAuth2Application(
					TestPropsValues.getCompanyId(),
					"oauthDynamicRegisterTestApplication")));

		oAuth2Application =
			_oAuth2ApplicationLocalService.fetchOAuth2Application(
				TestPropsValues.getCompanyId(), _CLIENT_ID_OTHER);

		_testUpdateClientRegistrationWithUnauthorizedToken(
			oAuth2Application, getToken(oAuth2Application));

		JSONObject jsonObject = _register();

		_testUpdateClientRegistrationWithUnauthorizedToken(
			oAuth2Application,
			jsonObject.getString("registration_access_token"));
	}

	protected static WebTarget getRegisterWebTarget() {
		WebTarget webTarget = getOAuth2WebTarget();

		return webTarget.path("register");
	}

	protected static WebTarget getRegisterWebTarget(String target) {
		WebTarget webTarget = getRegisterWebTarget();

		return webTarget.path(target);
	}

	@Override
	protected BundleActivator getBundleActivator() {
		return new DynamicRegistrationServiceTestPreparatorBundleActivator();
	}

	private JSONObject _createAuthenticatedRegistrationJSONObject(
		String clientName, String scope) {

		return JSONUtil.put(
			"client_name", clientName
		).put(
			"grant_types",
			new String[] {OAuthConstants.AUTHORIZATION_CODE_GRANT}
		).put(
			"logo_uri", RandomTestUtil.randomString()
		).put(
			"redirect_uris",
			new String[] {
				StringBundler.concat(
					Http.HTTPS_WITH_SLASH, RandomTestUtil.randomString(),
					StringPool.SLASH, RandomTestUtil.randomString()),
				StringBundler.concat(
					Http.HTTPS_WITH_SLASH, RandomTestUtil.randomString(),
					StringPool.SLASH, RandomTestUtil.randomString())
			}
		).put(
			"response_types", new String[] {OAuthConstants.CODE_RESPONSE_TYPE}
		).put(
			"scope", scope
		);
	}

	private CompanyConfigurationTemporarySwapper
			_createCompanyConfigurationTemporarySwapper(
				long companyId, Object... keysAndValues)
		throws Exception {

		Dictionary<String, Object> properties =
			HashMapDictionaryBuilder.<String, Object>put(
				"oauth2.dynamic.registration.allowed.grant.types",
				new String[] {StringPool.STAR}
			).put(
				"oauth2.dynamic.registration.allowed.hosts",
				new String[] {StringPool.STAR}
			).put(
				"oauth2.dynamic.registration.allowed.redirect.uri.patterns",
				new String[] {StringPool.STAR}
			).put(
				"oauth2.dynamic.registration.allowed.scopes",
				new String[] {StringPool.STAR}
			).put(
				"oauth2.dynamic.registration.maximum.number.of.registrations." +
					"per.hour",
				0
			).put(
				"oauth2.dynamic.registration.require.initial.access.token",
				false
			).build();

		for (int i = 0; i < keysAndValues.length; i += 2) {
			properties.put((String)keysAndValues[i], keysAndValues[i + 1]);
		}

		return new CompanyConfigurationTemporarySwapper(
			companyId,
			"com.liferay.oauth2.provider.rest.internal.configuration." +
				"OAuth2DynamicRegistrationConfiguration",
			properties);
	}

	private JSONObject _createOpenRegistrationJSONObject(
		boolean includeScope, String redirectURI) {

		JSONObject jsonObject = JSONUtil.put(
			"client_name", RandomTestUtil.randomString()
		).put(
			"grant_types",
			new String[] {OAuthConstants.AUTHORIZATION_CODE_GRANT}
		).put(
			"redirect_uris", new String[] {redirectURI}
		).put(
			"response_types", new String[] {OAuthConstants.CODE_RESPONSE_TYPE}
		);

		if (includeScope) {
			jsonObject.put("scope", RandomTestUtil.randomString());
		}

		return jsonObject;
	}

	private AuditMessage _fetchAuditMessage(String eventType) {
		for (AuditMessage auditMessage : _auditMessages) {
			if (Objects.equals(auditMessage.getEventType(), eventType)) {
				return auditMessage;
			}
		}

		return null;
	}

	private String _getRandomRedirectURI() {
		return StringBundler.concat(
			Http.HTTPS_WITH_SLASH, RandomTestUtil.randomString(),
			".com/callback");
	}

	private JSONObject _register() throws Exception {
		WebTarget registerWebTarget = getRegisterWebTarget();

		Invocation.Builder invocationBuilder = authorize(
			registerWebTarget.request(),
			getToken(getDynamicRegistratorOAuth2Application()));

		Response response = invocationBuilder.method(
			"post",
			Entity.json(
				_createAuthenticatedRegistrationJSONObject(
					RandomTestUtil.randomString(), RandomTestUtil.randomString()
				).toString()));

		Assert.assertEquals(201, response.getStatus());

		return parseJSONObject(response);
	}

	private void _testRegisterInOpenModeEnforcesAllowedHosts(
			String allowedHost, int expectedStatus, String requestHost)
		throws Exception {

		WebTarget registerWebTarget = getRegisterWebTarget();

		try (CompanyConfigurationTemporarySwapper
				companyConfigurationTemporarySwapper =
					_createCompanyConfigurationTemporarySwapper(
						TestPropsValues.getCompanyId(),
						"oauth2.dynamic.registration.allowed.hosts",
						new String[] {allowedHost},
						"oauth2.dynamic.registration.trust.proxy.headers",
						true)) {

			Invocation.Builder invocationBuilder = registerWebTarget.request();

			invocationBuilder.header("X-Forwarded-For", requestHost);

			Response response = invocationBuilder.method(
				"post",
				Entity.json(
					_createOpenRegistrationJSONObject(
						true, _getRandomRedirectURI()
					).toString()));

			Assert.assertEquals(expectedStatus, response.getStatus());

			if (expectedStatus == 403) {
				Assert.assertEquals(
					OAuthConstants.ACCESS_DENIED, parseError(response));

				AuditMessage auditMessage = _fetchAuditMessage(
					"DYNAMIC_REGISTRATION_REJECT");

				JSONObject additionalInfoJSONObject =
					auditMessage.getAdditionalInfo();

				Assert.assertEquals(
					OAuthConstants.ACCESS_DENIED,
					additionalInfoJSONObject.getString("error"));
				Assert.assertEquals(
					"open", additionalInfoJSONObject.getString("mode"));
			}
		}
	}

	private void _testRegisterInOpenModeEnforcesRateLimit(
			String[] acceptedHosts, String hostExceedingLimit)
		throws Exception {

		WebTarget registerWebTarget = getRegisterWebTarget();

		String body = _createOpenRegistrationJSONObject(
			true, _getRandomRedirectURI()
		).toString();

		try (CompanyConfigurationTemporarySwapper
				companyConfigurationTemporarySwapper =
					_createCompanyConfigurationTemporarySwapper(
						TestPropsValues.getCompanyId(),
						"oauth2.dynamic.registration.maximum.number.of." +
							"registrations.per.hour",
						acceptedHosts.length,
						"oauth2.dynamic.registration.trust.proxy.headers",
						true)) {

			for (String acceptedHost : acceptedHosts) {
				Invocation.Builder invocationBuilder =
					registerWebTarget.request();

				invocationBuilder.header("X-Forwarded-For", acceptedHost);

				Response response = invocationBuilder.method(
					"post", Entity.json(body));

				Assert.assertEquals(201, response.getStatus());
			}

			Invocation.Builder invocationBuilder = registerWebTarget.request();

			invocationBuilder.header("X-Forwarded-For", hostExceedingLimit);

			Response response = invocationBuilder.method(
				"post", Entity.json(body));

			Assert.assertEquals(429, response.getStatus());
			Assert.assertEquals("rate_limited", parseError(response));
			Assert.assertNotNull(response.getHeaderString("Retry-After"));
		}
	}

	private void _testRegisterInOpenModeWithInvalidRequest(
			String bodyJSON, String expectedError, int expectedStatus,
			Object... keysAndValues)
		throws Exception {

		WebTarget registerWebTarget = getRegisterWebTarget();

		try (CompanyConfigurationTemporarySwapper
				companyConfigurationTemporarySwapper =
					_createCompanyConfigurationTemporarySwapper(
						TestPropsValues.getCompanyId(), keysAndValues)) {

			Invocation.Builder invocationBuilder = registerWebTarget.request();

			Response response = invocationBuilder.method(
				"post", Entity.json(bodyJSON));

			Assert.assertEquals(expectedStatus, response.getStatus());

			if (expectedError != null) {
				Assert.assertEquals(expectedError, parseError(response));
			}
		}
	}

	private void _testRegisterWithClientCredentialsGrant(
			String grantType, Invocation.Builder invocationBuilder)
		throws Exception {

		_auditMessages.clear();

		Response response = invocationBuilder.method(
			"post",
			Entity.json(
				JSONUtil.put(
					"client_name", RandomTestUtil.randomString()
				).put(
					"grant_types", new String[] {grantType}
				).put(
					"scope", RandomTestUtil.randomString()
				).toString()));

		Assert.assertEquals(400, response.getStatus());
		Assert.assertEquals("invalid_client_metadata", parseError(response));

		AuditMessage auditMessage = _fetchAuditMessage(
			"DYNAMIC_REGISTRATION_REJECT");

		JSONObject additionalInfoJSONObject = auditMessage.getAdditionalInfo();

		Assert.assertEquals(
			"invalid_client_metadata",
			additionalInfoJSONObject.getString("error"));
	}

	private void _testRegisterWithInvalidBearerToken(String bearerToken) {
		_auditMessages.clear();

		WebTarget registerWebTarget = getRegisterWebTarget();

		Invocation.Builder invocationBuilder = registerWebTarget.request();

		invocationBuilder.header("Authorization", "Bearer " + bearerToken);

		Response response = invocationBuilder.method(
			"post",
			Entity.json(
				JSONUtil.put(
					"client_name", RandomTestUtil.randomString()
				).toString()));

		Assert.assertEquals(401, response.getStatus());

		AuditMessage auditMessage = _fetchAuditMessage(
			"DYNAMIC_REGISTRATION_REJECT");

		JSONObject additionalInfoJSONObject = auditMessage.getAdditionalInfo();

		Assert.assertEquals(
			"invalid_token", additionalInfoJSONObject.getString("error"));
		Assert.assertEquals(
			"authenticated", additionalInfoJSONObject.getString("mode"));
	}

	private void _testRegisterWithInvalidJWKSURI(String jwksURI)
		throws Exception {

		WebTarget registerWebTarget = getRegisterWebTarget();

		Invocation.Builder invocationBuilder = authorize(
			registerWebTarget.request(),
			getToken(getDynamicRegistratorOAuth2Application()));

		JSONObject jsonObject = _createAuthenticatedRegistrationJSONObject(
			RandomTestUtil.randomString(), RandomTestUtil.randomString());

		jsonObject.put("jwks_uri", jwksURI);

		Response response = invocationBuilder.method(
			"post", Entity.json(jsonObject.toString()));

		Assert.assertEquals(400, response.getStatus());
		Assert.assertEquals("invalid_request", parseError(response));
	}

	private void _testRegisterWithInvalidRedirectURI(String redirectURI)
		throws Exception {

		WebTarget registerWebTarget = getRegisterWebTarget();

		Invocation.Builder invocationBuilder = authorize(
			registerWebTarget.request(),
			getToken(getDynamicRegistratorOAuth2Application()));

		Response response = invocationBuilder.method(
			"post",
			Entity.json(
				JSONUtil.put(
					"client_name", RandomTestUtil.randomString()
				).put(
					"grant_types",
					new String[] {OAuthConstants.AUTHORIZATION_CODE_GRANT}
				).put(
					"redirect_uris", new String[] {redirectURI}
				).put(
					"response_types",
					new String[] {OAuthConstants.CODE_RESPONSE_TYPE}
				).toString()));

		Assert.assertEquals(400, response.getStatus());
		Assert.assertEquals("invalid_redirect_uri", parseError(response));
	}

	private void _testUpdateClientRegistration() throws Exception {
		JSONObject jsonObject = _register();

		WebTarget registerWebTarget = getRegisterWebTarget(
			jsonObject.getString(OAuthConstants.CLIENT_ID));

		Invocation.Builder invocationBuilder = authorize(
			registerWebTarget.request(),
			jsonObject.getString("registration_access_token"));

		String clientName = RandomTestUtil.randomString();

		Response response = invocationBuilder.method(
			"put",
			Entity.json(
				_createAuthenticatedRegistrationJSONObject(
					clientName, RandomTestUtil.randomString()
				).toString()));

		Assert.assertEquals(200, response.getStatus());

		jsonObject = parseJSONObject(response);

		Assert.assertEquals(clientName, jsonObject.getString("client_name"));
		Assert.assertFalse(jsonObject.has(OAuthConstants.CLIENT_SECRET));
	}

	private void _testUpdateClientRegistrationWithClientCredentialsGrant()
		throws Exception {

		JSONObject jsonObject = _register();

		OAuth2Application oAuth2Application =
			_oAuth2ApplicationLocalService.fetchOAuth2Application(
				TestPropsValues.getCompanyId(),
				jsonObject.getString(OAuthConstants.CLIENT_ID));

		List<GrantType> allowedGrantTypesList =
			oAuth2Application.getAllowedGrantTypesList();

		allowedGrantTypesList.add(GrantType.CLIENT_CREDENTIALS);

		oAuth2Application.setAllowedGrantTypesList(allowedGrantTypesList);

		oAuth2Application =
			_oAuth2ApplicationLocalService.updateOAuth2Application(
				oAuth2Application);

		WebTarget registerWebTarget = getRegisterWebTarget(
			oAuth2Application.getClientId());

		Invocation.Builder invocationBuilder = authorize(
			registerWebTarget.request(),
			jsonObject.getString("registration_access_token"));

		Response response = invocationBuilder.method(
			"put",
			Entity.json(
				JSONUtil.put(
					"client_name", RandomTestUtil.randomString()
				).put(
					"scope", RandomTestUtil.randomString()
				).toString()));

		Assert.assertEquals(400, response.getStatus());
		Assert.assertEquals("invalid_client_metadata", parseError(response));

		OAuth2Application currentOAuth2Application =
			_oAuth2ApplicationLocalService.getOAuth2Application(
				oAuth2Application.getOAuth2ApplicationId());

		Assert.assertEquals(
			oAuth2Application.getClientCredentialUserId(),
			currentOAuth2Application.getClientCredentialUserId());
		Assert.assertEquals(
			oAuth2Application.getOAuth2ApplicationScopeAliasesId(),
			currentOAuth2Application.getOAuth2ApplicationScopeAliasesId());
	}

	private void _testUpdateClientRegistrationWithRevokedTokenContent()
		throws Exception {

		WebTarget tokenWebTarget = getTokenWebTarget();

		Invocation.Builder tokenInvocationBuilder = tokenWebTarget.request();

		tokenInvocationBuilder.post(
			Entity.form(
				new MultivaluedHashMap<>(
					HashMapBuilder.put(
						OAuthConstants.CLIENT_ID, _CLIENT_ID_OTHER
					).put(
						OAuthConstants.CLIENT_SECRET, CLIENT_SECRET
					).put(
						OAuthConstants.GRANT_TYPE,
						OAuthConstants.REFRESH_TOKEN_GRANT
					).put(
						OAuthConstants.REFRESH_TOKEN,
						() -> {
							User user = UserTestUtil.getAdminUser(
								TestPropsValues.getCompanyId());

							return getToken(
								_CLIENT_ID_REFRESH, null,
								getResourceOwnerPasswordBiFunction(
									user.getEmailAddress(),
									PropsValues.DEFAULT_ADMIN_PASSWORD),
								response -> parseJsonField(
									response, "refresh_token"));
						}
					).build())));

		Assert.assertNotNull(
			fetchOAuth2AuthorizationByAccessTokenContent(
				OAuth2AuthorizationConstants.
					ACCESS_TOKEN_CONTENT_EXPIRED_TOKEN));

		OAuth2Application oAuth2Application =
			_oAuth2ApplicationLocalService.fetchOAuth2Application(
				TestPropsValues.getCompanyId(), _CLIENT_ID_REFRESH);

		WebTarget registerWebTarget = getRegisterWebTarget(
			oAuth2Application.getClientId());

		Invocation.Builder invocationBuilder = authorize(
			registerWebTarget.request(),
			OAuth2AuthorizationConstants.ACCESS_TOKEN_CONTENT_EXPIRED_TOKEN);

		Response response = invocationBuilder.method(
			"put",
			Entity.json(
				_createAuthenticatedRegistrationJSONObject(
					RandomTestUtil.randomString(), RandomTestUtil.randomString()
				).toString()));

		Assert.assertEquals(401, response.getStatus());

		OAuth2Application currentOAuth2Application =
			_oAuth2ApplicationLocalService.getOAuth2Application(
				oAuth2Application.getOAuth2ApplicationId());

		Assert.assertEquals(
			oAuth2Application.getName(), currentOAuth2Application.getName());
	}

	private void _testUpdateClientRegistrationWithUnauthorizedToken(
			OAuth2Application oAuth2Application, String tokenString)
		throws Exception {

		WebTarget registerWebTarget = getRegisterWebTarget(
			oAuth2Application.getClientId());

		Invocation.Builder invocationBuilder = authorize(
			registerWebTarget.request(), tokenString);

		Response response = invocationBuilder.get();

		Assert.assertEquals(401, response.getStatus());

		response = invocationBuilder.method(
			"put",
			Entity.json(
				_createAuthenticatedRegistrationJSONObject(
					RandomTestUtil.randomString(), RandomTestUtil.randomString()
				).toString()));

		Assert.assertEquals(401, response.getStatus());

		invocationBuilder = authorize(
			getRegisterWebTarget(
			).queryParam(
				OAuthConstants.CLIENT_ID, oAuth2Application.getClientId()
			).request(),
			tokenString);

		response = invocationBuilder.get();

		Assert.assertEquals(401, response.getStatus());

		OAuth2Application currentOAuth2Application =
			_oAuth2ApplicationLocalService.getOAuth2Application(
				oAuth2Application.getOAuth2ApplicationId());

		Assert.assertEquals(
			oAuth2Application.getName(), currentOAuth2Application.getName());
	}

	private static final String _CLIENT_ID_OTHER =
		RandomTestUtil.randomString();

	private static final String _CLIENT_ID_REFRESH =
		RandomTestUtil.randomString();

	private List<AuditMessage> _auditMessages;

	@Inject
	private OAuth2ApplicationLocalService _oAuth2ApplicationLocalService;

	private ServiceRegistration<AuditMessageProcessor> _serviceRegistration;

	@Inject
	private UserLocalService _userLocalService;

	private class DynamicRegistrationServiceTestPreparatorBundleActivator
		extends BaseTestPreparatorBundleActivator {

		@Override
		protected void prepareTest() throws Exception {
			long companyId = TestPropsValues.getCompanyId();

			User user = UserTestUtil.getAdminUser(companyId);

			createOAuth2Application(
				companyId, user, "oauthDynamicRegisterTestApplication");
			createOAuth2Application(
				companyId, user, "oauthDeleteMeApplication",
				Collections.singletonList(GrantType.AUTHORIZATION_CODE),
				Arrays.asList("everything", "everything.read"));
			createOAuth2Application(
				companyId, user, _CLIENT_ID_OTHER,
				Arrays.asList(
					GrantType.CLIENT_CREDENTIALS, GrantType.REFRESH_TOKEN),
				Arrays.asList("everything", "everything.read"));
			createOAuth2Application(
				companyId, user, _CLIENT_ID_REFRESH,
				Arrays.asList(
					GrantType.CLIENT_CREDENTIALS, GrantType.REFRESH_TOKEN,
					GrantType.RESOURCE_OWNER_PASSWORD),
				Arrays.asList("everything", "everything.read"));
		}

	}

}