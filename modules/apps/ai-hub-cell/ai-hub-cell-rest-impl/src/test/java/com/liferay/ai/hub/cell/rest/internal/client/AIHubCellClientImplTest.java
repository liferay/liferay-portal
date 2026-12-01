/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.ai.hub.cell.rest.internal.client;

import com.liferay.ai.hub.cell.configuration.AIHubCellConfiguration;
import com.liferay.ai.hub.cell.rest.internal.web.cache.AIHubCellAccessTokenWebCacheItem;
import com.liferay.petra.string.StringBundler;
import com.liferay.portal.configuration.module.configuration.ConfigurationProvider;
import com.liferay.portal.kernel.exception.NoSuchModelException;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.json.JSONArray;
import com.liferay.portal.kernel.json.JSONFactory;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.json.JSONUtil;
import com.liferay.portal.kernel.servlet.HttpHeaders;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.util.Http;
import com.liferay.portal.test.rule.LiferayUnitTestRule;

import java.util.ArrayList;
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
public class AIHubCellClientImplTest {

	@ClassRule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Before
	public void setUp() throws Exception {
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

		ConfigurationProvider configurationProvider = Mockito.mock(
			ConfigurationProvider.class);

		Mockito.when(
			configurationProvider.getCompanyConfiguration(
				AIHubCellConfiguration.class, _COMPANY_ID)
		).thenReturn(
			_aiHubCellConfiguration
		);

		ReflectionTestUtil.setFieldValue(
			_aiHubCellClientImpl, "_configurationProvider",
			configurationProvider);

		ReflectionTestUtil.setFieldValue(_aiHubCellClientImpl, "_http", _http);
		ReflectionTestUtil.setFieldValue(
			_aiHubCellClientImpl, "_jsonFactory", _jsonFactory);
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

			Assert.assertEquals(
				jsonObject,
				_aiHubCellClientImpl.getAIHubAgentDefinitionJSONObject(
					_COMPANY_ID, externalReferenceCode, languageId));

			Http.Options options = optionsList.get(0);

			Assert.assertEquals(
				"Bearer " + accessToken,
				options.getHeader(HttpHeaders.AUTHORIZATION));
			Assert.assertEquals("en-US", options.getHeader("Accept-Language"));
			Assert.assertEquals(
				StringBundler.concat(
					_SERVICE_URL, "/o/ai-hub/v1.0/agent-definitions",
					"/by-external-reference-code/", externalReferenceCode),
				options.getLocation());

			_mockHttp(json, optionsList, 404);

			try {
				_aiHubCellClientImpl.getAIHubAgentDefinitionJSONObject(
					_COMPANY_ID, externalReferenceCode, languageId);

				Assert.fail();
			}
			catch (NoSuchModelException noSuchModelException) {
				Assert.assertNotNull(noSuchModelException);
			}

			_mockHttp(json, optionsList, 500);

			try {
				_aiHubCellClientImpl.getAIHubAgentDefinitionJSONObject(
					_COMPANY_ID, externalReferenceCode, languageId);

				Assert.fail();
			}
			catch (PortalException portalException) {
				Assert.assertFalse(
					portalException instanceof NoSuchModelException);
			}

			Mockito.when(
				_aiHubCellConfiguration.serviceURL()
			).thenReturn(
				null
			);

			try {
				_aiHubCellClientImpl.getAIHubAgentDefinitionJSONObject(
					_COMPANY_ID, externalReferenceCode, languageId);

				Assert.fail();
			}
			catch (PortalException portalException) {
				Assert.assertEquals(
					"The AI Hub Cell is not configured",
					portalException.getMessage());
			}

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
					_aiHubCellClientImpl.getAIHubAgentDefinitionsJSONArray(
						_COMPANY_ID, languageId)));

			Http.Options options = optionsList.get(0);

			Assert.assertEquals(
				_SERVICE_URL + "/o/ai-hub/v1.0/agent-definitions?pageSize=1000",
				options.getLocation());
		}
	}

	@Test
	public void testIsAIHubCellConfigured() {
		Assert.assertTrue(
			_aiHubCellClientImpl.isAIHubCellConfigured(_COMPANY_ID));

		Mockito.when(
			_aiHubCellConfiguration.clientId()
		).thenReturn(
			null
		);

		Assert.assertFalse(
			_aiHubCellClientImpl.isAIHubCellConfigured(_COMPANY_ID));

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

		Assert.assertFalse(
			_aiHubCellClientImpl.isAIHubCellConfigured(_COMPANY_ID));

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

		Assert.assertFalse(
			_aiHubCellClientImpl.isAIHubCellConfigured(_COMPANY_ID));

		Mockito.when(
			_aiHubCellConfiguration.serviceURL()
		).thenReturn(
			_SERVICE_URL
		);

		Assert.assertTrue(
			_aiHubCellClientImpl.isAIHubCellConfigured(_COMPANY_ID));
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

	private final AIHubCellClientImpl _aiHubCellClientImpl =
		new AIHubCellClientImpl();
	private final AIHubCellConfiguration _aiHubCellConfiguration = Mockito.mock(
		AIHubCellConfiguration.class);
	private final Http _http = Mockito.mock(Http.class);
	private final JSONFactory _jsonFactory = Mockito.mock(JSONFactory.class);

}