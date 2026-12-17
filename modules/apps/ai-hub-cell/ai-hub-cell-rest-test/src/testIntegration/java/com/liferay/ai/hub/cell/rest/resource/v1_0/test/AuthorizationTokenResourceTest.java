/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.ai.hub.cell.rest.resource.v1_0.test;

import com.liferay.ai.hub.cell.configuration.AIHubCellConfiguration;
import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.batch.engine.test.util.BatchEngineTestUtil;
import com.liferay.oauth2.provider.constants.ClientProfile;
import com.liferay.oauth2.provider.constants.GrantType;
import com.liferay.oauth2.provider.model.OAuth2Application;
import com.liferay.oauth2.provider.model.OAuth2Authorization;
import com.liferay.oauth2.provider.service.OAuth2ApplicationLocalService;
import com.liferay.oauth2.provider.service.OAuth2AuthorizationLocalService;
import com.liferay.oauth2.provider.util.OAuth2SecureRandomGenerator;
import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.configuration.test.util.CompanyConfigurationTemporarySwapper;
import com.liferay.portal.configuration.test.util.ConfigurationTestUtil;
import com.liferay.portal.kernel.feature.flag.constants.FeatureFlagConstants;
import com.liferay.portal.kernel.json.JSONFactoryUtil;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.model.GroupConstants;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.servlet.HttpHeaders;
import com.liferay.portal.kernel.test.rule.DeleteAfterTestRun;
import com.liferay.portal.kernel.test.util.HTTPTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.util.ContentTypes;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.HashMapDictionaryBuilder;
import com.liferay.portal.kernel.util.Http;
import com.liferay.portal.kernel.util.ListUtil;
import com.liferay.portal.kernel.util.Portal;
import com.liferay.portal.kernel.util.PortalUtil;
import com.liferay.portal.kernel.util.PropsValues;
import com.liferay.portal.kernel.util.URLCodec;
import com.liferay.portal.kernel.webcache.WebCachePoolUtil;
import com.liferay.portal.props.test.util.PropsTemporarySwapper;
import com.liferay.portal.test.rule.FeatureFlag;
import com.liferay.portal.test.rule.FeatureFlags;
import com.liferay.portal.test.rule.Inject;

import io.modelcontextprotocol.client.McpClient;
import io.modelcontextprotocol.client.McpSyncClient;
import io.modelcontextprotocol.client.transport.HttpClientStreamableHttpTransport;
import io.modelcontextprotocol.spec.McpSchema;

import java.net.HttpURLConnection;

import java.time.Duration;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Feliphe Marinho
 */
@FeatureFlags(
	featureFlags = {
		@FeatureFlag("LPD-62272"), @FeatureFlag("LPD-63311"),
		@FeatureFlag("LPD-63415"), @FeatureFlag("LPD-63416")
	}
)
@RunWith(Arquillian.class)
public class AuthorizationTokenResourceTest
	extends BaseAuthorizationTokenResourceTestCase {

	@Before
	@Override
	public void setUp() throws Exception {
		super.setUp();

		String prefix = ".com.liferay.mcp.server.rest.internal.batch.";

		BatchEngineTestUtil.processBatchEngineUnits(
			"com.liferay.mcp.server.rest.impl",
			AuthorizationTokenResourceTest.class,
			new String[] {
				prefix + "00.list.type.definition",
				prefix + "01.object.definition",
				prefix + "02.object.definition",
				prefix + "03.object.definition",
				prefix + "04.object.definition", prefix + "05.object.entry",
				prefix + "06.object.entry"
			});
	}

	@After
	public void tearDown() {
		try {
			ConfigurationTestUtil.deleteConfiguration(
				AIHubCellConfiguration.class.getName());

			WebCachePoolUtil.clear();
		}
		catch (Exception exception) {
			throw new RuntimeException(exception);
		}
	}

	@Override
	@Test
	public void testPostAuthorizationToken() throws Exception {
		_testPostAuthorizationTokenGuest();
		_testPostAuthorizationTokenLocal();
		_testPostAuthorizationTokenRemote();
		_testPostAuthorizationTokenWithFeatureFlagDisabled();
		_testPostAuthorizationTokenWithOAuth2Application();
		_testPostAuthorizationTokenWithPortalSession();
	}

	private void _assertAudiencesList(
			String accessToken, List<String> expectedAudiencesList)
		throws Exception {

		OAuth2Application oAuth2Application =
			_oAuth2ApplicationLocalService.
				getOAuth2ApplicationByExternalReferenceCode(
					"AI-HUB-CELL", TestPropsValues.getCompanyId());
		OAuth2Authorization oAuth2Authorization =
			_oAuth2AuthorizationLocalService.
				getOAuth2AuthorizationByAccessTokenContent(accessToken);

		Assert.assertEquals(
			expectedAudiencesList, oAuth2Authorization.getAudiencesList());
		Assert.assertEquals(
			oAuth2Application.getOAuth2ApplicationId(),
			oAuth2Authorization.getOAuth2ApplicationId());
	}

	private List<String> _getAudiencesList() throws Exception {
		List<String> audiencesList = new ArrayList<>();

		audiencesList.add(_getHomePageURL());
		audiencesList.add(
			StringBundler.concat(
				PortalUtil.getPortalURL(
					testCompany.getVirtualHostname(),
					PortalUtil.getPortalServerPort(true), true),
				PortalUtil.getPathContext(), Portal.PATH_MODULE, "/mcp"));
		audiencesList.add(
			StringBundler.concat(
				testCompany.getPortalURL(
					GroupConstants.DEFAULT_PARENT_GROUP_ID),
				PortalUtil.getPathContext(), Portal.PATH_MODULE, "/mcp"));
		audiencesList.add(_getMCPURL());

		return ListUtil.unique(audiencesList);
	}

	private String _getAuthToken() throws Exception {
		Http.Options options = new Http.Options();

		options.setCookies(_http.getCookies());
		options.setLocation(_getPortalURL() + "/web/guest");

		Matcher matcher = _authTokenPattern.matcher(_http.URLtoString(options));

		Assert.assertTrue(matcher.find());

		return matcher.group(2);
	}

	private String _getHomePageURL() throws Exception {
		OAuth2Application oAuth2Application =
			_oAuth2ApplicationLocalService.
				getOAuth2ApplicationByExternalReferenceCode(
					"AI-HUB-CELL", TestPropsValues.getCompanyId());

		return oAuth2Application.getHomePageURL();
	}

	private String _getMCPURL() {
		return _getPortalURL() + "/o/mcp";
	}

	private String _getPortalURL() {
		return "http://localhost:" + PortalUtil.getPortalServerPort(false);
	}

	private JSONObject _postAuthorizationToken(Http.Options options)
		throws Exception {

		options.setBody("{}", ContentTypes.APPLICATION_JSON, StringPool.UTF8);
		options.setLocation(
			_getPortalURL() + "/o/ai-hub-cell/v1.0/authorization-tokens");
		options.setPost(true);

		return JSONFactoryUtil.createJSONObject(_http.URLtoString(options));
	}

	private JSONObject _postAuthorizationTokenWithMCPServer(String accessToken)
		throws Exception {

		McpSyncClient mcpSyncClient = McpClient.sync(
			HttpClientStreamableHttpTransport.builder(
				_getPortalURL() + "/o/"
			).customizeRequest(
				builder -> builder.header(
					HttpHeaders.AUTHORIZATION, "Bearer " + accessToken)
			).endpoint(
				"mcp"
			).build()
		).requestTimeout(
			Duration.ofMinutes(5)
		).build();

		try {
			mcpSyncClient.initialize();

			McpSchema.CallToolResult callToolResult = mcpSyncClient.callTool(
				new McpSchema.CallToolRequest(
					"postToolSetToolSetNameToolInvoke",
					HashMapBuilder.<String, Object>put(
						"body", Collections.emptyMap()
					).put(
						"toolName", "postAuthorizationToken"
					).put(
						"toolSetName", "ai-hub-cell-v1.0"
					).build()));

			Assert.assertFalse(callToolResult.isError());

			List<McpSchema.Content> contents = callToolResult.content();

			McpSchema.TextContent textContent =
				(McpSchema.TextContent)contents.get(0);

			return JSONFactoryUtil.createJSONObject(textContent.text());
		}
		finally {
			mcpSyncClient.closeGracefully();
		}
	}

	private JSONObject _postAuthorizationTokenWithPortalSession()
		throws Exception {

		Http.Options options = new Http.Options();

		options.addHeader("X-CSRF-Token", _getAuthToken());
		options.setCookies(_http.getCookies());

		return _postAuthorizationToken(options);
	}

	private void _saveLocalAIHubCellConfiguration() throws Exception {
		WebCachePoolUtil.clear();

		ConfigurationTestUtil.saveConfiguration(
			AIHubCellConfiguration.class.getName(),
			HashMapDictionaryBuilder.<String, Object>put(
				"clientId", RandomTestUtil.randomString()
			).put(
				"clientSecret", RandomTestUtil.randomString()
			).put(
				"companyId", TestPropsValues.getCompanyId()
			).put(
				"serviceURL",
				StringBundler.concat(
					"http://", testCompany.getVirtualHostname(), ":",
					PortalUtil.getPortalServerPort(false))
			).build());
	}

	private void _signIn() throws Exception {
		User user = TestPropsValues.getUser();

		Http.Options options = new Http.Options();

		options.setBody(
			StringBundler.concat(
				"login=", URLCodec.encodeURL(user.getEmailAddress()),
				"&p_auth=", _getAuthToken(), "&password=",
				URLCodec.encodeURL(PropsValues.DEFAULT_ADMIN_PASSWORD)),
			ContentTypes.APPLICATION_X_WWW_FORM_URLENCODED, StringPool.UTF8);
		options.setCookies(_http.getCookies());
		options.setLocation(_getPortalURL() + "/c/portal/login");
		options.setPost(true);

		_http.URLtoString(options);
	}

	private void _testPostAuthorizationTokenGuest() throws Exception {
		HTTPTestUtil.customize(
		).withGuest(
		).apply(
			() -> Assert.assertEquals(
				HttpURLConnection.HTTP_FORBIDDEN,
				HTTPTestUtil.invokeToHttpCode(
					null, "ai-hub-cell/v1.0/authorization-tokens",
					Http.Method.POST))
		);
	}

	private void _testPostAuthorizationTokenLocal() throws Exception {
		_saveLocalAIHubCellConfiguration();

		JSONObject jsonObject = HTTPTestUtil.invokeToJSONObject(
			null, "ai-hub-cell/v1.0/authorization-tokens", Http.Method.POST);

		String accessToken = jsonObject.getString("accessToken");

		Assert.assertEquals(accessToken, jsonObject.getString("userToken"));
		_assertAudiencesList(accessToken, Arrays.asList(_getHomePageURL()));

		OAuth2Authorization oAuth2Authorization =
			_oAuth2AuthorizationLocalService.
				getOAuth2AuthorizationByAccessTokenContent(accessToken);

		Assert.assertEquals(
			TestPropsValues.getUserId(), oAuth2Authorization.getUserId());
	}

	private void _testPostAuthorizationTokenRemote() throws Exception {
		Assert.assertNotEquals("127.0.0.1", testCompany.getVirtualHostname());

		WebCachePoolUtil.clear();

		User user = TestPropsValues.getUser();

		String serviceURL =
			"http://127.0.0.1:" + PortalUtil.getPortalServerPort(false);

		OAuth2Application oAuth2Application =
			_oAuth2ApplicationLocalService.addOAuth2Application(
				user.getCompanyId(), user.getUserId(), user.getFullName(),
				List.of(GrantType.CLIENT_CREDENTIALS), "client_secret_post",
				user.getUserId(),
				OAuth2SecureRandomGenerator.generateClientId(),
				ClientProfile.WEB_APPLICATION.id(),
				OAuth2SecureRandomGenerator.generateClientSecret(), "",
				List.of(), serviceURL, 0, null, "AI Hub", "",
				List.of(serviceURL), false,
				Arrays.asList("Liferay.AI.Hub.REST.everything"), false,
				new ServiceContext());

		ConfigurationTestUtil.saveConfiguration(
			AIHubCellConfiguration.class.getName(),
			HashMapDictionaryBuilder.<String, Object>put(
				"clientId", oAuth2Application.getClientId()
			).put(
				"clientSecret", oAuth2Application.getClientSecret()
			).put(
				"companyId", user.getCompanyId()
			).put(
				"serviceURL", serviceURL
			).build());

		JSONObject jsonObject1 = HTTPTestUtil.invokeToJSONObject(
			null, "ai-hub-cell/v1.0/authorization-tokens", Http.Method.POST);

		Assert.assertTrue(jsonObject1.has("scope"));

		String accessToken = jsonObject1.getString("accessToken");

		Assert.assertNotEquals(accessToken, jsonObject1.getString("userToken"));

		OAuth2Authorization oAuth2Authorization =
			_oAuth2AuthorizationLocalService.
				getOAuth2AuthorizationByAccessTokenContent(accessToken);

		Assert.assertEquals(
			oAuth2Application.getOAuth2ApplicationId(),
			oAuth2Authorization.getOAuth2ApplicationId());

		JSONObject jsonObject2 = HTTPTestUtil.invokeToJSONObject(
			null, "ai-hub-cell/v1.0/authorization-tokens", Http.Method.POST);

		Assert.assertEquals(accessToken, jsonObject2.getString("accessToken"));
	}

	private void _testPostAuthorizationTokenWithFeatureFlagDisabled()
		throws Exception {

		try (PropsTemporarySwapper propsTemporarySwapper =
				new PropsTemporarySwapper(
					FeatureFlagConstants.getKey("LPD-63311"),
					Boolean.FALSE.toString())) {

			_saveLocalAIHubCellConfiguration();

			_signIn();

			JSONObject jsonObject = _postAuthorizationTokenWithPortalSession();

			_assertAudiencesList(
				jsonObject.getString("accessToken"),
				Arrays.asList(_getHomePageURL()));
		}
	}

	private void _testPostAuthorizationTokenWithOAuth2Application()
		throws Exception {

		_saveLocalAIHubCellConfiguration();

		User user = TestPropsValues.getUser();

		_oAuth2Application =
			_oAuth2ApplicationLocalService.addOAuth2Application(
				user.getCompanyId(), user.getUserId(), user.getFullName(),
				List.of(GrantType.CLIENT_CREDENTIALS), "client_secret_post",
				user.getUserId(),
				OAuth2SecureRandomGenerator.generateClientId(),
				ClientProfile.WEB_APPLICATION.id(),
				OAuth2SecureRandomGenerator.generateClientSecret(), "",
				List.of(), "http://" + RandomTestUtil.randomString(), 0, null,
				RandomTestUtil.randomString(), "", List.of(), false,
				Arrays.asList("Liferay.AI.Hub.Cell.REST.everything"), false,
				new ServiceContext());

		Http.Options options = new Http.Options();

		options.setBody(
			StringBundler.concat(
				"client_id=",
				URLCodec.encodeURL(_oAuth2Application.getClientId()),
				"&client_secret=",
				URLCodec.encodeURL(_oAuth2Application.getClientSecret()),
				"&grant_type=client_credentials"),
			ContentTypes.APPLICATION_X_WWW_FORM_URLENCODED, StringPool.UTF8);
		options.setLocation(_getPortalURL() + "/o/oauth2/token");
		options.setPost(true);

		JSONObject tokenJSONObject = JSONFactoryUtil.createJSONObject(
			_http.URLtoString(options));

		options = new Http.Options();

		options.addHeader(
			HttpHeaders.AUTHORIZATION,
			"Bearer " + tokenJSONObject.getString("access_token"));

		JSONObject jsonObject = _postAuthorizationToken(options);

		String accessToken = jsonObject.getString("accessToken");

		_assertAudiencesList(accessToken, Arrays.asList(_getHomePageURL()));

		try (CompanyConfigurationTemporarySwapper
				companyConfigurationTemporarySwapper =
					new CompanyConfigurationTemporarySwapper(
						TestPropsValues.getCompanyId(),
						"com.liferay.mcp.server.rest.internal.configuration." +
							"MCPServerConfiguration",
						HashMapDictionaryBuilder.<String, Object>put(
							"enabled", true
						).build())) {

			options = new Http.Options();

			options.addHeader(
				HttpHeaders.AUTHORIZATION, "Bearer " + accessToken);
			options.setLocation(_getMCPURL());

			_http.URLtoString(options);

			Http.Response response = options.getResponse();

			Assert.assertEquals(401, response.getResponseCode());
		}
	}

	private void _testPostAuthorizationTokenWithPortalSession()
		throws Exception {

		_saveLocalAIHubCellConfiguration();

		_signIn();

		JSONObject jsonObject1 = _postAuthorizationTokenWithPortalSession();

		String accessToken = jsonObject1.getString("accessToken");

		Assert.assertEquals(accessToken, jsonObject1.getString("userToken"));
		_assertAudiencesList(accessToken, _getAudiencesList());

		try (CompanyConfigurationTemporarySwapper
				companyConfigurationTemporarySwapper =
					new CompanyConfigurationTemporarySwapper(
						TestPropsValues.getCompanyId(),
						"com.liferay.mcp.server.rest.internal.configuration." +
							"MCPServerConfiguration",
						HashMapDictionaryBuilder.<String, Object>put(
							"enabled", true
						).build())) {

			JSONObject jsonObject2 = _postAuthorizationTokenWithMCPServer(
				accessToken);

			_assertAudiencesList(
				jsonObject2.getString("accessToken"),
				Arrays.asList(_getHomePageURL()));
		}

		OAuth2Authorization oAuth2Authorization =
			_oAuth2AuthorizationLocalService.
				getOAuth2AuthorizationByAccessTokenContent(accessToken);

		_oAuth2AuthorizationLocalService.deleteOAuth2Authorization(
			oAuth2Authorization.getOAuth2AuthorizationId());

		JSONObject jsonObject3 = _postAuthorizationTokenWithPortalSession();

		Assert.assertNotEquals(
			accessToken, jsonObject3.getString("accessToken"));
		_assertAudiencesList(
			jsonObject3.getString("accessToken"), _getAudiencesList());
	}

	private static final Pattern _authTokenPattern = Pattern.compile(
		"authToken:\\s*(['\"])(((?!\\1).)*)\\1,");

	@Inject
	private Http _http;

	@DeleteAfterTestRun
	private OAuth2Application _oAuth2Application;

	@Inject
	private OAuth2ApplicationLocalService _oAuth2ApplicationLocalService;

	@Inject
	private OAuth2AuthorizationLocalService _oAuth2AuthorizationLocalService;

}