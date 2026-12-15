/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.ai.hub.cell.rest.internal.client;

import com.liferay.ai.hub.cell.authorization.AIHubCellAuthorizationTokenProvider;
import com.liferay.ai.hub.cell.configuration.AIHubCellConfiguration;
import com.liferay.ai.hub.cell.rest.internal.web.cache.AIHubCellAccessTokenWebCacheItem;
import com.liferay.ai.hub.cell.rest.internal.web.cache.AIHubCellUserTokenWebCacheItem;
import com.liferay.ai.hub.cell.util.AIHubAgentDefinitionServiceAccountUtil;
import com.liferay.oauth.client.LocalOAuthClient;
import com.liferay.oauth2.provider.model.OAuth2Application;
import com.liferay.oauth2.provider.service.OAuth2ApplicationLocalService;
import com.liferay.oauth2.provider.service.OAuth2AuthorizationLocalService;
import com.liferay.petra.string.StringBundler;
import com.liferay.portal.configuration.module.configuration.ConfigurationProvider;
import com.liferay.portal.kernel.exception.NoSuchModelException;
import com.liferay.portal.kernel.exception.NoSuchUserException;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.json.JSONArray;
import com.liferay.portal.kernel.json.JSONFactory;
import com.liferay.portal.kernel.json.JSONFactoryUtil;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.json.JSONUtil;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.service.UserLocalService;
import com.liferay.portal.kernel.servlet.HttpHeaders;
import com.liferay.portal.kernel.test.AssertUtils;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.util.Http;
import com.liferay.portal.test.rule.LiferayUnitTestRule;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Test;

import org.mockito.MockedStatic;
import org.mockito.Mockito;

/**
 * @author Stefano Motta
 */
public class AIHubClientImplTest {

	@ClassRule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Before
	public void setUp() throws Exception {
		ConfigurationProvider configurationProvider = Mockito.mock(
			ConfigurationProvider.class);

		Mockito.when(
			configurationProvider.getCompanyConfiguration(
				AIHubCellConfiguration.class, _COMPANY_ID)
		).thenReturn(
			_aiHubCellConfiguration
		);

		ReflectionTestUtil.setFieldValue(
			_aiHubClientImpl, "_configurationProvider", configurationProvider);

		Mockito.when(
			_aiHubCellConfiguration.clientId()
		).thenReturn(
			RandomTestUtil.randomString()
		);

		Mockito.when(
			_aiHubCellConfiguration.clientSecret()
		).thenReturn(
			RandomTestUtil.randomString()
		);

		Mockito.when(
			_aiHubCellConfiguration.serviceURL()
		).thenReturn(
			_SERVICE_URL
		);

		ReflectionTestUtil.setFieldValue(
			_aiHubClientImpl, "_aiHubCellAuthorizationTokenProvider",
			_aiHubCellAuthorizationTokenProvider);
		ReflectionTestUtil.setFieldValue(_aiHubClientImpl, "_http", _http);
		ReflectionTestUtil.setFieldValue(
			_aiHubClientImpl, "_jsonFactory", _jsonFactory);
		ReflectionTestUtil.setFieldValue(
			_aiHubClientImpl, "_localOAuthClient", _localOAuthClient);
		ReflectionTestUtil.setFieldValue(
			_aiHubClientImpl, "_oAuth2ApplicationLocalService",
			_oAuth2ApplicationLocalService);
		ReflectionTestUtil.setFieldValue(
			_aiHubClientImpl, "_oAuth2AuthorizationLocalService",
			_oAuth2AuthorizationLocalService);
		ReflectionTestUtil.setFieldValue(
			_aiHubClientImpl, "_userLocalService", _userLocalService);
	}

	@Test
	public void testGetAIHubAgentDefinitionJSONObject() throws Exception {
		String json = RandomTestUtil.randomString();
		JSONObject jsonObject = JSONUtil.put(
			RandomTestUtil.randomString(), RandomTestUtil.randomString());

		Mockito.when(
			_jsonFactory.createJSONObject(json)
		).thenReturn(
			jsonObject
		);

		try (MockedStatic<AIHubCellAccessTokenWebCacheItem>
				aiHubCellAccessTokenWebCacheItemMockedStatic =
					Mockito.mockStatic(
						AIHubCellAccessTokenWebCacheItem.class)) {

			String accessToken = RandomTestUtil.randomString();

			aiHubCellAccessTokenWebCacheItemMockedStatic.when(
				() -> AIHubCellAccessTokenWebCacheItem.get(
					_aiHubCellConfiguration, _COMPANY_ID)
			).thenReturn(
				JSONUtil.put("access_token", accessToken)
			);

			List<Http.Options> optionsList = new ArrayList<>();

			_mockHttp(json, optionsList, 200);

			String externalReferenceCode = RandomTestUtil.randomString();
			String languageId = "en_US";

			String path =
				"/o/ai-hub/v1.0/agent-definitions/by-external-reference-code/" +
					externalReferenceCode;

			String location = _SERVICE_URL + path;

			Assert.assertEquals(
				jsonObject,
				_aiHubClientImpl.getAIHubAgentDefinitionJSONObject(
					_COMPANY_ID, externalReferenceCode, languageId));

			Http.Options options = optionsList.get(0);

			Assert.assertEquals("en-US", options.getHeader("Accept-Language"));
			Assert.assertEquals(
				"Bearer " + accessToken,
				options.getHeader(HttpHeaders.AUTHORIZATION));
			Assert.assertEquals(location, options.getLocation());

			_mockHttp(json, optionsList, 404);

			AssertUtils.assertFailure(
				NoSuchModelException.class,
				"No AI Hub resource was found at " + location,
				() -> _aiHubClientImpl.getAIHubAgentDefinitionJSONObject(
					_COMPANY_ID, externalReferenceCode, languageId));

			_mockHttp(json, optionsList, 500);

			AssertUtils.assertFailure(
				PortalException.class,
				StringBundler.concat(
					"Request to ", location,
					" returned response code 500 with body ", json),
				() -> _aiHubClientImpl.getAIHubAgentDefinitionJSONObject(
					_COMPANY_ID, externalReferenceCode, languageId));

			Mockito.when(
				_aiHubCellConfiguration.serviceURL()
			).thenReturn(
				null
			);

			AssertUtils.assertFailure(
				PortalException.class, "The AI Hub Cell is not configured",
				() -> _aiHubClientImpl.getAIHubAgentDefinitionJSONObject(
					_COMPANY_ID, externalReferenceCode, languageId));

			Assert.assertEquals(optionsList.toString(), 3, optionsList.size());
		}
	}

	@Test
	public void testGetAIHubAgentDefinitionsJSONArray() throws Exception {
		String json = RandomTestUtil.randomString();
		JSONArray jsonArray = JSONUtil.putAll(RandomTestUtil.randomString());

		Mockito.when(
			_jsonFactory.createJSONObject(json)
		).thenReturn(
			JSONUtil.put("items", jsonArray)
		);

		try (MockedStatic<AIHubCellAccessTokenWebCacheItem>
				aiHubCellAccessTokenWebCacheItemMockedStatic =
					Mockito.mockStatic(
						AIHubCellAccessTokenWebCacheItem.class)) {

			aiHubCellAccessTokenWebCacheItemMockedStatic.when(
				() -> AIHubCellAccessTokenWebCacheItem.get(
					_aiHubCellConfiguration, _COMPANY_ID)
			).thenReturn(
				JSONUtil.put("access_token", RandomTestUtil.randomString())
			);

			List<Http.Options> optionsList = new ArrayList<>();

			_mockHttp(json, optionsList, 200);

			String languageId = RandomTestUtil.randomString();

			Assert.assertEquals(
				jsonArray.toString(),
				String.valueOf(
					_aiHubClientImpl.getAIHubAgentDefinitionsJSONArray(
						_COMPANY_ID, languageId)));

			Http.Options options = optionsList.get(0);

			Assert.assertEquals(
				_SERVICE_URL + "/o/ai-hub/v1.0/agent-definitions?pageSize=1000",
				options.getLocation());
		}
	}

	@Test
	public void testIsAIHubCellConfigured() {
		Assert.assertTrue(_aiHubClientImpl.isAIHubCellConfigured(_COMPANY_ID));

		Mockito.when(
			_aiHubCellConfiguration.clientId()
		).thenReturn(
			null
		);

		Assert.assertFalse(_aiHubClientImpl.isAIHubCellConfigured(_COMPANY_ID));

		Mockito.when(
			_aiHubCellConfiguration.clientId()
		).thenReturn(
			RandomTestUtil.randomString()
		);

		Mockito.when(
			_aiHubCellConfiguration.clientSecret()
		).thenReturn(
			null
		);

		Assert.assertFalse(_aiHubClientImpl.isAIHubCellConfigured(_COMPANY_ID));

		Mockito.when(
			_aiHubCellConfiguration.clientSecret()
		).thenReturn(
			RandomTestUtil.randomString()
		);

		Mockito.when(
			_aiHubCellConfiguration.serviceURL()
		).thenReturn(
			null
		);

		Assert.assertFalse(_aiHubClientImpl.isAIHubCellConfigured(_COMPANY_ID));

		Mockito.when(
			_aiHubCellConfiguration.serviceURL()
		).thenReturn(
			_SERVICE_URL
		);

		Assert.assertTrue(_aiHubClientImpl.isAIHubCellConfigured(_COMPANY_ID));
	}

	@Test
	public void testPostAIHubAgentInstanceAsServiceAccount() throws Exception {
		String json = RandomTestUtil.randomString();
		JSONObject jsonObject = JSONUtil.put(
			RandomTestUtil.randomString(), RandomTestUtil.randomString());

		Mockito.when(
			_jsonFactory.createJSONObject(json)
		).thenReturn(
			jsonObject
		);

		List<Http.Options> optionsList = new ArrayList<>();

		_mockHttp(json, optionsList, 200);

		try (MockedStatic<AIHubAgentDefinitionServiceAccountUtil>
				aiHubAgentDefinitionServiceAccountUtilMockedStatic =
					Mockito.mockStatic(
						AIHubAgentDefinitionServiceAccountUtil.class);
			MockedStatic<AIHubCellAccessTokenWebCacheItem>
				aiHubCellAccessTokenWebCacheItemMockedStatic =
					Mockito.mockStatic(AIHubCellAccessTokenWebCacheItem.class);
			MockedStatic<AIHubCellUserTokenWebCacheItem>
				aiHubCellUserTokenWebCacheItemMockedStatic = Mockito.mockStatic(
					AIHubCellUserTokenWebCacheItem.class)) {

			String aiHubAgentDefinitionExternalReferenceCode =
				RandomTestUtil.randomString();
			boolean asynchronous = RandomTestUtil.randomBoolean();
			JSONObject contextJSONObject = JSONUtil.put(
				RandomTestUtil.randomString(), RandomTestUtil.randomString());
			int timeout = RandomTestUtil.randomInt();

			aiHubAgentDefinitionServiceAccountUtilMockedStatic.when(
				() ->
					AIHubAgentDefinitionServiceAccountUtil.
						getServiceAccountUser(
							aiHubAgentDefinitionExternalReferenceCode,
							_COMPANY_ID, _userLocalService)
			).thenThrow(
				new NoSuchUserException()
			);

			AssertUtils.assertFailure(
				NoSuchUserException.class, null,
				() -> _aiHubClientImpl.postAIHubAgentInstanceAsServiceAccount(
					aiHubAgentDefinitionExternalReferenceCode, asynchronous,
					_COMPANY_ID, contextJSONObject, timeout));

			OAuth2Application oAuth2Application = Mockito.mock(
				OAuth2Application.class);

			String homePageURL = RandomTestUtil.randomString();

			Mockito.when(
				oAuth2Application.getHomePageURL()
			).thenReturn(
				homePageURL
			);

			Mockito.when(
				_oAuth2ApplicationLocalService.
					getOAuth2ApplicationByExternalReferenceCode(
						"AI-HUB-CELL", _COMPANY_ID)
			).thenReturn(
				oAuth2Application
			);

			User user = Mockito.mock(User.class);

			long userId = RandomTestUtil.randomLong();

			Mockito.when(
				user.getUserId()
			).thenReturn(
				userId
			);

			aiHubAgentDefinitionServiceAccountUtilMockedStatic.when(
				() ->
					AIHubAgentDefinitionServiceAccountUtil.
						getServiceAccountUser(
							aiHubAgentDefinitionExternalReferenceCode,
							_COMPANY_ID, _userLocalService)
			).thenReturn(
				user
			);

			String accessToken = RandomTestUtil.randomString();

			aiHubCellAccessTokenWebCacheItemMockedStatic.when(
				() -> AIHubCellAccessTokenWebCacheItem.get(
					_aiHubCellConfiguration, _COMPANY_ID)
			).thenReturn(
				JSONUtil.put("access_token", accessToken)
			);

			String userToken = RandomTestUtil.randomString();

			aiHubCellUserTokenWebCacheItemMockedStatic.when(
				() -> AIHubCellUserTokenWebCacheItem.get(
					Collections.singletonList(homePageURL), _localOAuthClient,
					oAuth2Application, _oAuth2AuthorizationLocalService, userId)
			).thenReturn(
				userToken
			);

			Assert.assertEquals(
				jsonObject,
				_aiHubClientImpl.postAIHubAgentInstanceAsServiceAccount(
					aiHubAgentDefinitionExternalReferenceCode, asynchronous,
					_COMPANY_ID, contextJSONObject, timeout));

			_assertOptions(
				aiHubAgentDefinitionExternalReferenceCode, accessToken,
				asynchronous, contextJSONObject, _SERVICE_URL, timeout,
				userToken, optionsList.get(0));

			Assert.assertEquals(optionsList.toString(), 1, optionsList.size());
		}
	}

	@Test
	public void testPostAIHubAgentInstanceAsUser() throws Exception {
		String json = RandomTestUtil.randomString();
		JSONObject jsonObject = JSONUtil.put(
			RandomTestUtil.randomString(), RandomTestUtil.randomString());

		Mockito.when(
			_jsonFactory.createJSONObject(json)
		).thenReturn(
			jsonObject
		);

		List<Http.Options> optionsList = new ArrayList<>();

		_mockHttp(json, optionsList, 200);

		String accessToken = RandomTestUtil.randomString();
		String serviceURL = RandomTestUtil.randomString();
		String portalURL = RandomTestUtil.randomString();
		long userId = RandomTestUtil.randomLong();
		String userToken = RandomTestUtil.randomString();

		Mockito.when(
			_aiHubCellAuthorizationTokenProvider.
				getMCPAuthorizationTokenJSONObject(
					_COMPANY_ID, portalURL, userId)
		).thenReturn(
			JSONUtil.put(
				"accessToken", accessToken
			).put(
				"serviceURL", serviceURL
			).put(
				"userToken", userToken
			)
		);

		String aiHubAgentDefinitionExternalReferenceCode =
			RandomTestUtil.randomString();
		boolean asynchronous = RandomTestUtil.randomBoolean();
		JSONObject contextJSONObject = JSONUtil.put(
			RandomTestUtil.randomString(), RandomTestUtil.randomString());
		int timeout = RandomTestUtil.randomInt();

		Assert.assertEquals(
			jsonObject,
			_aiHubClientImpl.postAIHubAgentInstanceAsUser(
				aiHubAgentDefinitionExternalReferenceCode, asynchronous,
				_COMPANY_ID, contextJSONObject, portalURL, timeout, userId));

		_assertOptions(
			aiHubAgentDefinitionExternalReferenceCode, accessToken,
			asynchronous, contextJSONObject, serviceURL, timeout, userToken,
			optionsList.get(0));

		Assert.assertEquals(optionsList.toString(), 1, optionsList.size());
	}

	private void _assertOptions(
			String expectedAIHubAgentDefinitionExternalReferenceCode,
			String expectedAccessToken, boolean expectedAsynchronous,
			JSONObject expectedContextJSONObject, String expectedServiceURL,
			int expectedTimeout, String expectedUserToken, Http.Options options)
		throws Exception {

		Assert.assertEquals(
			expectedUserToken,
			options.getHeader("Liferay-AI-Hub-Cell-On-Behalf-Of"));
		Assert.assertEquals(
			"Bearer " + expectedAccessToken,
			options.getHeader(HttpHeaders.AUTHORIZATION));
		Assert.assertEquals(
			expectedServiceURL + "/o/ai-hub/v1.0/agent-instances",
			options.getLocation());
		Assert.assertEquals(Http.Method.POST, options.getMethod());
		Assert.assertEquals(expectedTimeout, options.getTimeout());

		Http.Body body = options.getBody();

		JSONObject bodyJSONObject = JSONFactoryUtil.createJSONObject(
			body.getContent());

		Assert.assertEquals(
			expectedAIHubAgentDefinitionExternalReferenceCode,
			bodyJSONObject.getString("agentDefinitionExternalReferenceCode"));
		Assert.assertEquals(
			expectedAsynchronous, bodyJSONObject.getBoolean("asynchronous"));
		Assert.assertEquals(
			expectedContextJSONObject.toString(),
			String.valueOf(bodyJSONObject.getJSONObject("context")));
	}

	private void _mockHttp(
			String json, List<Http.Options> optionsList, int responseCode)
		throws Exception {

		Mockito.when(
			_http.URLtoString(Mockito.any(Http.Options.class))
		).thenAnswer(
			invocation -> {
				Http.Options options = invocation.getArgument(0);

				optionsList.add(options);

				Http.Response response = options.getResponse();

				response.setResponseCode(responseCode);

				return json;
			}
		);
	}

	private static final long _COMPANY_ID = RandomTestUtil.randomLong();

	private static final String _SERVICE_URL = RandomTestUtil.randomString();

	private final AIHubCellAuthorizationTokenProvider
		_aiHubCellAuthorizationTokenProvider = Mockito.mock(
			AIHubCellAuthorizationTokenProvider.class);
	private final AIHubCellConfiguration _aiHubCellConfiguration = Mockito.mock(
		AIHubCellConfiguration.class);
	private final AIHubClientImpl _aiHubClientImpl = new AIHubClientImpl();
	private final Http _http = Mockito.mock(Http.class);
	private final JSONFactory _jsonFactory = Mockito.mock(JSONFactory.class);
	private final LocalOAuthClient _localOAuthClient = Mockito.mock(
		LocalOAuthClient.class);
	private final OAuth2ApplicationLocalService _oAuth2ApplicationLocalService =
		Mockito.mock(OAuth2ApplicationLocalService.class);
	private final OAuth2AuthorizationLocalService
		_oAuth2AuthorizationLocalService = Mockito.mock(
			OAuth2AuthorizationLocalService.class);
	private final UserLocalService _userLocalService = Mockito.mock(
		UserLocalService.class);

}