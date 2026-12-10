/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.security.sso.openid.connect.internal.configuration.instance.lifecycle.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.oauth.client.persistence.constants.OAuthClientEntryConstants;
import com.liferay.oauth.client.persistence.model.OAuthClientASLocalMetadata;
import com.liferay.oauth.client.persistence.model.OAuthClientEntry;
import com.liferay.oauth.client.persistence.service.OAuthClientASLocalMetadataLocalService;
import com.liferay.oauth.client.persistence.service.OAuthClientEntryLocalService;
import com.liferay.petra.string.StringBundler;
import com.liferay.portal.configuration.test.util.ConfigurationTestUtil;
import com.liferay.portal.instance.lifecycle.PortalInstanceLifecycleListener;
import com.liferay.portal.kernel.json.JSONFactoryUtil;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.model.Company;
import com.liferay.portal.kernel.service.CompanyLocalService;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.util.Base64;
import com.liferay.portal.kernel.util.HashMapDictionaryBuilder;
import com.liferay.portal.kernel.util.Validator;
import com.liferay.portal.test.log.LogCapture;
import com.liferay.portal.test.log.LoggerTestUtil;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;

import java.net.URI;

import java.security.MessageDigest;

import java.util.Dictionary;
import java.util.List;

import org.junit.After;
import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

import org.osgi.service.cm.ManagedServiceFactory;

/**
 * @author Christian Moura
 */
@RunWith(Arquillian.class)
public class OpenIdConnectProviderPortalInstanceLifecycleListenerTest {

	@ClassRule
	@Rule
	public static final LiferayIntegrationTestRule liferayIntegrationTestRule =
		new LiferayIntegrationTestRule();

	@After
	public void tearDown() throws Exception {
		if (Validator.isNotNull(_pid1)) {
			ConfigurationTestUtil.deleteConfiguration(_pid1);
		}

		if (Validator.isNotNull(_pid2)) {
			ConfigurationTestUtil.deleteConfiguration(_pid2);
		}
	}

	@Test
	public void testGetTokenConnectionTimeout() throws Exception {
		String clientId1 = RandomTestUtil.randomString();
		String issuerURL1 = "http://" + RandomTestUtil.randomString();
		int tokenConnectionTimeout = RandomTestUtil.randomInt();
		String tokenEndpoint1 = "http://" + RandomTestUtil.randomString();

		_pid1 = ConfigurationTestUtil.createFactoryConfiguration(
			"com.liferay.portal.security.sso.openid.connect.internal." +
				"configuration.OpenIdConnectProviderConfiguration",
			HashMapDictionaryBuilder.<String, Object>put(
				"authorizationEndpoint",
				"http://" + RandomTestUtil.randomString()
			).put(
				"companyId", TestPropsValues.getCompanyId()
			).put(
				"issuerURL", issuerURL1
			).put(
				"jwksURI", "http://" + RandomTestUtil.randomString()
			).put(
				"openIdConnectClientId", clientId1
			).put(
				"subjectTypes", new String[] {"public"}
			).put(
				"tokenConnectionTimeout", tokenConnectionTimeout
			).put(
				"tokenEndpoint", tokenEndpoint1
			).put(
				"userInfoEndpoint", "http://" + RandomTestUtil.randomString()
			).build());

		OAuthClientEntry oAuthClientEntry1 =
			_oAuthClientEntryLocalService.fetchOAuthClientEntry(
				TestPropsValues.getCompanyId(),
				_generateLocalWellKnownURI(issuerURL1, tokenEndpoint1),
				clientId1);

		Assert.assertEquals(
			tokenConnectionTimeout,
			oAuthClientEntry1.getTokenConnectionTimeout());

		String clientId2 = RandomTestUtil.randomString();
		String issuerURL2 = "http://" + RandomTestUtil.randomString();
		String tokenEndpoint2 = "http://" + RandomTestUtil.randomString();

		_pid2 = ConfigurationTestUtil.createFactoryConfiguration(
			"com.liferay.portal.security.sso.openid.connect.internal." +
				"configuration.OpenIdConnectProviderConfiguration",
			HashMapDictionaryBuilder.<String, Object>put(
				"authorizationEndpoint",
				"http://" + RandomTestUtil.randomString()
			).put(
				"companyId", TestPropsValues.getCompanyId()
			).put(
				"issuerURL", issuerURL2
			).put(
				"jwksURI", "http://" + RandomTestUtil.randomString()
			).put(
				"openIdConnectClientId", clientId2
			).put(
				"subjectTypes", new String[] {"public"}
			).put(
				"tokenEndpoint", tokenEndpoint2
			).put(
				"userInfoEndpoint", "http://" + RandomTestUtil.randomString()
			).build());

		OAuthClientEntry oAuthClientEntry2 =
			_oAuthClientEntryLocalService.fetchOAuthClientEntry(
				TestPropsValues.getCompanyId(),
				_generateLocalWellKnownURI(issuerURL2, tokenEndpoint2),
				clientId2);

		Assert.assertEquals(
			OAuthClientEntryConstants.TOKEN_CONNECTION_TIMEOUT_DEFAULT,
			oAuthClientEntry2.getTokenConnectionTimeout());
	}

	@Test
	public void testGetTokenRequestParametersJSON() throws Exception {
		String clientId1 = RandomTestUtil.randomString();
		String issuerURL1 = "http://" + RandomTestUtil.randomString();
		String tokenEndpoint1 = "http://" + RandomTestUtil.randomString();

		_pid1 = ConfigurationTestUtil.createFactoryConfiguration(
			"com.liferay.portal.security.sso.openid.connect.internal." +
				"configuration.OpenIdConnectProviderConfiguration",
			HashMapDictionaryBuilder.<String, Object>put(
				"allowUpstreamTokenForwarding", true
			).put(
				"authorizationEndpoint",
				"http://" + RandomTestUtil.randomString()
			).put(
				"companyId", TestPropsValues.getCompanyId()
			).put(
				"issuerURL", issuerURL1
			).put(
				"jwksURI", "http://" + RandomTestUtil.randomString()
			).put(
				"openIdConnectClientId", clientId1
			).put(
				"subjectTypes", new String[] {"public"}
			).put(
				"tokenEndpoint", tokenEndpoint1
			).put(
				"userInfoEndpoint", "http://" + RandomTestUtil.randomString()
			).build());

		OAuthClientEntry oAuthClientEntry1 =
			_oAuthClientEntryLocalService.fetchOAuthClientEntry(
				TestPropsValues.getCompanyId(),
				_generateLocalWellKnownURI(issuerURL1, tokenEndpoint1),
				clientId1);

		JSONObject tokenRequestParametersJSONObject1 =
			JSONFactoryUtil.createJSONObject(
				oAuthClientEntry1.getTokenRequestParametersJSON());

		Assert.assertEquals(
			Boolean.TRUE,
			tokenRequestParametersJSONObject1.get(
				"allow_upstream_token_forwarding"));

		String clientId2 = RandomTestUtil.randomString();
		String issuerURL2 = "http://" + RandomTestUtil.randomString();
		String tokenEndpoint2 = "http://" + RandomTestUtil.randomString();

		_pid2 = ConfigurationTestUtil.createFactoryConfiguration(
			"com.liferay.portal.security.sso.openid.connect.internal." +
				"configuration.OpenIdConnectProviderConfiguration",
			HashMapDictionaryBuilder.<String, Object>put(
				"authorizationEndpoint",
				"http://" + RandomTestUtil.randomString()
			).put(
				"companyId", TestPropsValues.getCompanyId()
			).put(
				"issuerURL", issuerURL2
			).put(
				"jwksURI", "http://" + RandomTestUtil.randomString()
			).put(
				"openIdConnectClientId", clientId2
			).put(
				"subjectTypes", new String[] {"public"}
			).put(
				"tokenEndpoint", tokenEndpoint2
			).put(
				"userInfoEndpoint", "http://" + RandomTestUtil.randomString()
			).build());

		OAuthClientEntry oAuthClientEntry2 =
			_oAuthClientEntryLocalService.fetchOAuthClientEntry(
				TestPropsValues.getCompanyId(),
				_generateLocalWellKnownURI(issuerURL2, tokenEndpoint2),
				clientId2);

		JSONObject tokenRequestParametersJSONObject2 =
			JSONFactoryUtil.createJSONObject(
				oAuthClientEntry2.getTokenRequestParametersJSON());

		Assert.assertFalse(
			tokenRequestParametersJSONObject2.has(
				"allow_upstream_token_forwarding"));
	}

	@Test
	public void testPortalInstanceRegistered() throws Exception {
		String clientId = RandomTestUtil.randomString();
		String issuerURL = "http://" + RandomTestUtil.randomString();
		int tokenConnectionTimeout = RandomTestUtil.randomInt();
		String tokenEndpoint = "http://" + RandomTestUtil.randomString();

		Company company = _companyLocalService.getCompany(
			TestPropsValues.getCompanyId());

		_portalInstanceLifecycleListener.portalInstanceUnregistered(company);

		try {
			_pid1 = ConfigurationTestUtil.createFactoryConfiguration(
				"com.liferay.portal.security.sso.openid.connect.internal." +
					"configuration.OpenIdConnectProviderConfiguration",
				HashMapDictionaryBuilder.<String, Object>put(
					"authorizationEndpoint",
					"http://" + RandomTestUtil.randomString()
				).put(
					"companyId", TestPropsValues.getCompanyId()
				).put(
					"issuerURL", issuerURL
				).put(
					"jwksURI", "http://" + RandomTestUtil.randomString()
				).put(
					"openIdConnectClientId", clientId
				).put(
					"subjectTypes", new String[] {"public"}
				).put(
					"tokenConnectionTimeout", tokenConnectionTimeout
				).put(
					"tokenEndpoint", tokenEndpoint
				).put(
					"userInfoEndpoint",
					"http://" + RandomTestUtil.randomString()
				).build());

			Assert.assertNull(
				_oAuthClientEntryLocalService.fetchOAuthClientEntry(
					TestPropsValues.getCompanyId(),
					_generateLocalWellKnownURI(issuerURL, tokenEndpoint),
					clientId));
		}
		finally {
			_portalInstanceLifecycleListener.portalInstanceRegistered(company);
		}

		OAuthClientEntry oAuthClientEntry =
			_oAuthClientEntryLocalService.getOAuthClientEntry(
				TestPropsValues.getCompanyId(),
				_generateLocalWellKnownURI(issuerURL, tokenEndpoint), clientId);

		oAuthClientEntry.setTokenConnectionTimeout(RandomTestUtil.randomInt());

		oAuthClientEntry = _oAuthClientEntryLocalService.updateOAuthClientEntry(
			oAuthClientEntry);

		Class<?> clazz = _portalInstanceLifecycleListener.getClass();

		try (LogCapture logCapture = LoggerTestUtil.configureLog4JLogger(
				clazz.getName(), LoggerTestUtil.WARN)) {

			_portalInstanceLifecycleListener.portalInstanceRegistered(company);

			List<String> messages = logCapture.getMessages();

			Assert.assertEquals(messages.toString(), 0, messages.size());
		}

		oAuthClientEntry = _oAuthClientEntryLocalService.getOAuthClientEntry(
			oAuthClientEntry.getOAuthClientEntryId());

		Assert.assertEquals(
			tokenConnectionTimeout,
			oAuthClientEntry.getTokenConnectionTimeout());
	}

	@Test
	public void testUpdated() throws Exception {
		_testUpdated();
		_testUpdatedWithDuplicateIssuerURL();
		_testUpdatedWithLongIssuerURL();
		_testUpdatedWithSystemClientSecret();
	}

	private void _assertDuplicateIssuerURL(
			String clientId1, String clientId2, String issuerURL,
			String tokenEndpoint)
		throws Exception {

		String pid = RandomTestUtil.randomString();

		Class<?> clazz = _portalInstanceLifecycleListener.getClass();

		try (LogCapture logCapture = LoggerTestUtil.configureLog4JLogger(
				clazz.getName(), LoggerTestUtil.WARN)) {

			_managedServiceFactory.updated(
				pid,
				HashMapDictionaryBuilder.<String, Object>put(
					"authorizationEndpoint",
					"http://" + RandomTestUtil.randomString()
				).put(
					"companyId", TestPropsValues.getCompanyId()
				).put(
					"issuerURL", issuerURL
				).put(
					"jwksURI", "http://" + RandomTestUtil.randomString()
				).put(
					"openIdConnectClientId", clientId2
				).put(
					"subjectTypes", new String[] {"public"}
				).put(
					"tokenEndpoint", "http://" + RandomTestUtil.randomString()
				).put(
					"userInfoEndpoint",
					"http://" + RandomTestUtil.randomString()
				).build());

			List<String> messages = logCapture.getMessages();

			Assert.assertEquals(
				"Unable to update OAuth client entry", messages.get(0));

			Assert.assertEquals(messages.toString(), 1, messages.size());
		}

		_managedServiceFactory.deleted(pid);

		OAuthClientASLocalMetadata oAuthClientASLocalMetadata =
			_oAuthClientASLocalMetadataLocalService.
				fetchOAuthClientASLocalMetadata(
					TestPropsValues.getCompanyId(), issuerURL);

		JSONObject jsonObject = JSONFactoryUtil.createJSONObject(
			oAuthClientASLocalMetadata.getMetadataJSON());

		Assert.assertEquals(
			tokenEndpoint, jsonObject.getString("token_endpoint"));

		Assert.assertNotNull(
			_oAuthClientEntryLocalService.fetchOAuthClientEntry(
				TestPropsValues.getCompanyId(),
				oAuthClientASLocalMetadata.getLocalWellKnownURI(), clientId1));
	}

	private String _generateLocalWellKnownURI(
			String issuerURL, String tokenEndpoint)
		throws Exception {

		MessageDigest messageDigest = MessageDigest.getInstance("MD5");
		URI issuerURI = URI.create(issuerURL);

		return StringBundler.concat(
			issuerURI.getScheme(), "://", issuerURI.getAuthority(),
			"/.well-known/openid-configuration", issuerURI.getPath(), '/',
			Base64.encodeToURL(messageDigest.digest(tokenEndpoint.getBytes())),
			"/local");
	}

	private void _testUpdated() throws Exception {
		String clientId1 = RandomTestUtil.randomString();
		String issuerURL = "http://" + RandomTestUtil.randomString();
		String tokenEndpoint = "http://" + RandomTestUtil.randomString();

		Dictionary<String, Object> properties =
			HashMapDictionaryBuilder.<String, Object>put(
				"authorizationEndpoint",
				"http://" + RandomTestUtil.randomString()
			).put(
				"companyId", TestPropsValues.getCompanyId()
			).put(
				"issuerURL", issuerURL
			).put(
				"jwksURI", "http://" + RandomTestUtil.randomString()
			).put(
				"openIdConnectClientId", clientId1
			).put(
				"subjectTypes", new String[] {"public"}
			).put(
				"tokenEndpoint", tokenEndpoint
			).put(
				"userInfoEndpoint", "http://" + RandomTestUtil.randomString()
			).build();

		String pid = RandomTestUtil.randomString();

		_managedServiceFactory.updated(pid, properties);

		String clientId2 = RandomTestUtil.randomString();

		_managedServiceFactory.updated(
			pid,
			HashMapDictionaryBuilder.<String, Object>putAll(
				properties
			).put(
				"openIdConnectClientId", clientId2
			).build());

		Assert.assertNull(
			_oAuthClientEntryLocalService.fetchOAuthClientEntry(
				TestPropsValues.getCompanyId(),
				_generateLocalWellKnownURI(issuerURL, tokenEndpoint),
				clientId1));
		Assert.assertNotNull(
			_oAuthClientEntryLocalService.fetchOAuthClientEntry(
				TestPropsValues.getCompanyId(),
				_generateLocalWellKnownURI(issuerURL, tokenEndpoint),
				clientId2));

		_managedServiceFactory.deleted(pid);
	}

	private void _testUpdatedWithDuplicateIssuerURL() throws Exception {
		String clientId = RandomTestUtil.randomString();
		String issuerURL = "http://" + RandomTestUtil.randomString();
		String pid = RandomTestUtil.randomString();
		String tokenEndpoint = "http://" + RandomTestUtil.randomString();

		_managedServiceFactory.updated(
			pid,
			HashMapDictionaryBuilder.<String, Object>put(
				"authorizationEndpoint",
				"http://" + RandomTestUtil.randomString()
			).put(
				"companyId", TestPropsValues.getCompanyId()
			).put(
				"issuerURL", issuerURL
			).put(
				"jwksURI", "http://" + RandomTestUtil.randomString()
			).put(
				"openIdConnectClientId", clientId
			).put(
				"subjectTypes", new String[] {"public"}
			).put(
				"tokenEndpoint", tokenEndpoint
			).put(
				"userInfoEndpoint", "http://" + RandomTestUtil.randomString()
			).build());

		_assertDuplicateIssuerURL(
			clientId, RandomTestUtil.randomString(), issuerURL, tokenEndpoint);
		_assertDuplicateIssuerURL(clientId, clientId, issuerURL, tokenEndpoint);

		_managedServiceFactory.deleted(pid);
	}

	private void _testUpdatedWithLongIssuerURL() throws Exception {
		String pid = RandomTestUtil.randomString();

		Class<?> clazz = _portalInstanceLifecycleListener.getClass();

		try (LogCapture logCapture = LoggerTestUtil.configureLog4JLogger(
				clazz.getName(), LoggerTestUtil.WARN)) {

			_managedServiceFactory.updated(
				pid,
				HashMapDictionaryBuilder.<String, Object>put(
					"authorizationEndpoint",
					"http://" + RandomTestUtil.randomString()
				).put(
					"companyId", TestPropsValues.getCompanyId()
				).put(
					"issuerURL", "http://" + RandomTestUtil.randomString(240)
				).put(
					"jwksURI", "http://" + RandomTestUtil.randomString()
				).put(
					"openIdConnectClientId", RandomTestUtil.randomString()
				).put(
					"subjectTypes", new String[] {"public"}
				).put(
					"tokenEndpoint", "http://" + RandomTestUtil.randomString()
				).put(
					"userInfoEndpoint",
					"http://" + RandomTestUtil.randomString()
				).build());

			List<String> messages = logCapture.getMessages();

			Assert.assertEquals(
				"Unable to update OAuth client entry", messages.get(0));

			Assert.assertEquals(messages.toString(), 1, messages.size());
		}

		_managedServiceFactory.deleted(pid);
	}

	private void _testUpdatedWithSystemClientSecret() throws Exception {
		String clientId = RandomTestUtil.randomString();
		String issuerURL = "http://" + RandomTestUtil.randomString();
		String tokenEndpoint = "http://" + RandomTestUtil.randomString();

		Dictionary<String, Object> properties =
			HashMapDictionaryBuilder.<String, Object>put(
				"authorizationEndpoint",
				"http://" + RandomTestUtil.randomString()
			).put(
				"issuerURL", issuerURL
			).put(
				"jwksURI", "http://" + RandomTestUtil.randomString()
			).put(
				"openIdConnectClientId", clientId
			).put(
				"openIdConnectClientSecret", RandomTestUtil.randomString()
			).put(
				"subjectTypes", new String[] {"public"}
			).put(
				"tokenEndpoint", tokenEndpoint
			).put(
				"userInfoEndpoint", "http://" + RandomTestUtil.randomString()
			).build();

		String pid = RandomTestUtil.randomString();

		_managedServiceFactory.updated(pid, properties);

		OAuthClientEntry oAuthClientEntry =
			_oAuthClientEntryLocalService.getOAuthClientEntry(
				TestPropsValues.getCompanyId(),
				_generateLocalWellKnownURI(issuerURL, tokenEndpoint), clientId);

		JSONObject jsonObject = JSONFactoryUtil.createJSONObject(
			oAuthClientEntry.getInfoJSON());

		Assert.assertFalse(jsonObject.has("client_secret"));

		_managedServiceFactory.deleted(pid);

		String clientSecret = RandomTestUtil.randomString();

		_managedServiceFactory.updated(
			pid,
			HashMapDictionaryBuilder.<String, Object>putAll(
				properties
			).put(
				"companyId", TestPropsValues.getCompanyId()
			).put(
				"openIdConnectClientSecret", clientSecret
			).build());

		oAuthClientEntry = _oAuthClientEntryLocalService.getOAuthClientEntry(
			TestPropsValues.getCompanyId(),
			_generateLocalWellKnownURI(issuerURL, tokenEndpoint), clientId);

		jsonObject = JSONFactoryUtil.createJSONObject(
			oAuthClientEntry.getInfoJSON());

		Assert.assertEquals(
			clientSecret, jsonObject.getString("client_secret"));

		_managedServiceFactory.deleted(pid);
	}

	@Inject
	private CompanyLocalService _companyLocalService;

	@Inject(
		filter = "service.pid=com.liferay.portal.security.sso.openid.connect.internal.configuration.OpenIdConnectProviderConfiguration"
	)
	private ManagedServiceFactory _managedServiceFactory;

	@Inject
	private OAuthClientASLocalMetadataLocalService
		_oAuthClientASLocalMetadataLocalService;

	@Inject
	private OAuthClientEntryLocalService _oAuthClientEntryLocalService;

	private String _pid1;
	private String _pid2;

	@Inject(
		filter = "component.name=com.liferay.portal.security.sso.openid.connect.internal.configuration.instance.lifecycle.OpenIdConnectProviderPortalInstanceLifecycleListener"
	)
	private PortalInstanceLifecycleListener _portalInstanceLifecycleListener;

}