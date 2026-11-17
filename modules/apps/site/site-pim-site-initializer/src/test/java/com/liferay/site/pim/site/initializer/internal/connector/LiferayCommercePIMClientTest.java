/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.site.pim.site.initializer.internal.connector;

import com.liferay.petra.function.UnsafeConsumer;
import com.liferay.petra.string.StringBundler;
import com.liferay.portal.kernel.json.JSONArray;
import com.liferay.portal.kernel.json.JSONFactoryUtil;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.json.JSONUtil;
import com.liferay.portal.kernel.servlet.HttpHeaders;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.util.Http;
import com.liferay.portal.test.rule.LiferayUnitTestRule;
import com.liferay.site.pim.site.initializer.exception.PIMConnectorException;

import java.io.IOException;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

import org.mockito.Mockito;

/**
 * @author Tancredi Covioli
 */
public class LiferayCommercePIMClientTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Test
	public void testAuthenticate() throws Exception {
		_mockHttp(401, JSONUtil.put("error", RandomTestUtil.randomString()));

		_assertPIMConnectorException(
			"unable-to-authenticate-with-the-remote-instance",
			LiferayCommercePIMClient::authenticate);

		_mockHttp(
			200,
			JSONUtil.put(
				"access_token", "TOKEN"
			).put(
				"expires_in", 600
			));

		LiferayCommercePIMClient liferayCommercePIMClient =
			_createLiferayCommercePIMClient();

		liferayCommercePIMClient.authenticate();

		Http.Options options = _options.get(0);

		Assert.assertEquals(
			"https://example.com/o/oauth2/token", options.getLocation());
		Assert.assertEquals(Http.Method.POST, options.getMethod());

		JSONArray jsonArray = liferayCommercePIMClient.getLogJSONArray();

		Assert.assertEquals(jsonArray.toString(), 1, jsonArray.length());

		String logJSON = jsonArray.toString();

		Assert.assertFalse(logJSON.contains("SECRET"));
		Assert.assertFalse(logJSON.contains("TOKEN"));

		JSONObject jsonObject = jsonArray.getJSONObject(0);

		JSONObject requestJSONObject = jsonObject.getJSONObject("request");

		Assert.assertEquals("POST", requestJSONObject.getString("method"));

		JSONObject bodyJSONObject = requestJSONObject.getJSONObject("body");

		Assert.assertEquals("CLIENT", bodyJSONObject.getString("client_id"));
		Assert.assertEquals(
			"client_credentials", bodyJSONObject.getString("grant_type"));

		JSONObject responseJSONObject = jsonObject.getJSONObject("response");

		Assert.assertEquals(200, responseJSONObject.getInt("status"));

		bodyJSONObject = responseJSONObject.getJSONObject("body");

		Assert.assertFalse(bodyJSONObject.has("access_token"));
		Assert.assertEquals(600, bodyJSONObject.getInt("expires_in"));

		liferayCommercePIMClient.putOptionByExternalReferenceCode(
			"color", JSONUtil.put("key", "color"));

		options = _options.get(1);

		Assert.assertEquals(
			"https://example.com/o/headless-commerce-admin-catalog/v1.0" +
				"/options/by-externalReferenceCode/color",
			options.getLocation());
		Assert.assertEquals(Http.Method.PUT, options.getMethod());

		Map<String, String> headers = options.getHeaders();

		Assert.assertEquals(
			"Bearer TOKEN", headers.get(HttpHeaders.AUTHORIZATION));

		jsonArray = liferayCommercePIMClient.getLogJSONArray();

		Assert.assertEquals(jsonArray.toString(), 2, jsonArray.length());

		logJSON = jsonArray.toString();

		Assert.assertFalse(logJSON.contains("TOKEN"));
	}

	@Test
	public void testHasSiteTaxonomyVocabulary() throws Exception {
		_mockHttp(404, JSONUtil.put("status", RandomTestUtil.randomString()));

		String externalReferenceCode = RandomTestUtil.randomString();
		LiferayCommercePIMClient liferayCommercePIMClient =
			_createLiferayCommercePIMClient();

		Assert.assertFalse(
			liferayCommercePIMClient.hasSiteTaxonomyVocabulary(
				externalReferenceCode));

		_mockHttp(500, JSONUtil.put("status", RandomTestUtil.randomString()));

		_assertPIMConnectorException(
			"the-remote-instance-returned-an-error",
			liferayCommercePIMClient2 ->
				liferayCommercePIMClient2.hasSiteTaxonomyVocabulary(
					externalReferenceCode));

		_mockHttp(
			200, JSONUtil.put("externalReferenceCode", externalReferenceCode));

		Assert.assertTrue(
			liferayCommercePIMClient.hasSiteTaxonomyVocabulary(
				externalReferenceCode));

		Http.Options options = _options.get(0);

		Assert.assertEquals(
			StringBundler.concat(
				"https://example.com/o/headless-admin-taxonomy/v1.0/sites",
				"/L_GLOBAL/taxonomy-vocabularies/by-external-reference-code/",
				externalReferenceCode),
			options.getLocation());
		Assert.assertEquals(Http.Method.GET, options.getMethod());
	}

	@Test
	public void testPostImportTask() throws Exception {
		_mockHttp(500, JSONUtil.put("status", RandomTestUtil.randomString()));

		_assertPIMConnectorException(
			"the-remote-instance-returned-an-error",
			liferayCommercePIMClient -> liferayCommercePIMClient.postImportTask(
				JSONUtil.putAll()));

		_mockHttp(
			200,
			JSONUtil.put(
				"executeStatus", "INITIAL"
			).put(
				"externalReferenceCode", RandomTestUtil.randomString()
			));

		LiferayCommercePIMClient liferayCommercePIMClient =
			_createLiferayCommercePIMClient();

		String attachment = RandomTestUtil.randomString();
		String image = RandomTestUtil.randomString();

		JSONObject jsonObject = liferayCommercePIMClient.postImportTask(
			JSONUtil.putAll(
				JSONUtil.put(
					"attachments",
					JSONUtil.putAll(JSONUtil.put("attachment", attachment))
				).put(
					"externalReferenceCode", RandomTestUtil.randomString()
				).put(
					"images", JSONUtil.putAll(JSONUtil.put("attachment", image))
				)));

		Assert.assertEquals("INITIAL", jsonObject.getString("executeStatus"));

		Http.Options options = _options.get(0);

		Assert.assertEquals(
			StringBundler.concat(
				"https://example.com/o/headless-batch-engine/v1.0/import-task",
				"/com.liferay.headless.commerce.admin.catalog.dto.v1_0.",
				"Product?createStrategy=UPSERT&importStrategy=",
				"ON_ERROR_CONTINUE"),
			options.getLocation());
		Assert.assertEquals(Http.Method.POST, options.getMethod());

		Http.Body body = options.getBody();

		Assert.assertEquals("application/json", body.getContentType());

		String content = body.getContent();

		Assert.assertTrue(content, content.contains(attachment));
		Assert.assertTrue(content, content.contains(image));

		JSONArray jsonArray = JSONFactoryUtil.createJSONArray(content);

		Assert.assertEquals(jsonArray.toString(), 1, jsonArray.length());

		jsonArray = liferayCommercePIMClient.getLogJSONArray();

		String logString = jsonArray.toString();

		Assert.assertFalse(logString, logString.contains(attachment));
		Assert.assertFalse(logString, logString.contains(image));
		Assert.assertTrue(
			logString,
			logString.contains(
				"<Base64, " + attachment.length() + " characters>"));
	}

	@Test
	public void testPutOptionByExternalReferenceCode() throws Exception {
		Mockito.when(
			_http.URLtoString(Mockito.any(Http.Options.class))
		).thenThrow(
			new IOException("Connection refused")
		);

		LiferayCommercePIMClient liferayCommercePIMClient =
			_assertPIMConnectorException(
				"unable-to-connect-to-the-remote-instance",
				curLiferayCommercePIMClient ->
					curLiferayCommercePIMClient.
						putOptionByExternalReferenceCode(
							"color", JSONUtil.put("key", "color")));

		JSONArray jsonArray = liferayCommercePIMClient.getLogJSONArray();

		JSONObject jsonObject = jsonArray.getJSONObject(0);

		JSONObject responseJSONObject = jsonObject.getJSONObject("response");

		Assert.assertEquals(
			"Connection refused", responseJSONObject.getString("error"));

		Assert.assertEquals(jsonArray.toString(), 1, jsonArray.length());

		_mockHttp(403, JSONUtil.put("status", RandomTestUtil.randomString()));

		_assertPIMConnectorException(
			"unable-to-authenticate-with-the-remote-instance",
			curLiferayCommercePIMClient ->
				curLiferayCommercePIMClient.putOptionByExternalReferenceCode(
					"color", JSONUtil.put("key", "color")));

		_mockHttp(500, JSONUtil.put("status", RandomTestUtil.randomString()));

		_assertPIMConnectorException(
			"the-remote-instance-returned-an-error",
			curLiferayCommercePIMClient ->
				curLiferayCommercePIMClient.putOptionByExternalReferenceCode(
					"color", JSONUtil.put("key", "color")));

		long optionId = RandomTestUtil.randomLong();

		_mockHttp(200, JSONUtil.put("id", optionId));

		liferayCommercePIMClient = _createLiferayCommercePIMClient();

		jsonObject = liferayCommercePIMClient.putOptionByExternalReferenceCode(
			"color", JSONUtil.put("key", "color"));

		Assert.assertEquals(optionId, jsonObject.getLong("id"));

		Http.Options options = _options.get(0);

		Assert.assertEquals(
			"https://example.com/o/headless-commerce-admin-catalog/v1.0" +
				"/options/by-externalReferenceCode/color",
			options.getLocation());
		Assert.assertEquals(Http.Method.PUT, options.getMethod());

		Map<String, String> headers = options.getHeaders();

		Assert.assertEquals(
			"Bearer null", headers.get(HttpHeaders.AUTHORIZATION));
		Assert.assertEquals(
			"application/json", headers.get(HttpHeaders.CONTENT_TYPE));
	}

	@Test
	public void testPutSiteTaxonomyCategoryByExternalReferenceCode()
		throws Exception {

		_mockHttp(200, JSONFactoryUtil.createJSONObject());

		String externalReferenceCode = RandomTestUtil.randomString();
		JSONObject jsonObject = JSONUtil.put(
			"name", RandomTestUtil.randomString());
		LiferayCommercePIMClient liferayCommercePIMClient =
			_createLiferayCommercePIMClient();

		liferayCommercePIMClient.putSiteTaxonomyCategoryByExternalReferenceCode(
			externalReferenceCode, jsonObject);

		Http.Options options = _options.get(0);

		Assert.assertEquals(
			StringBundler.concat(
				"https://example.com/o/headless-admin-taxonomy/v1.0/sites",
				"/L_GLOBAL/taxonomy-categories/by-external-reference-code/",
				externalReferenceCode),
			options.getLocation());
		Assert.assertEquals(Http.Method.PUT, options.getMethod());

		Http.Body body = options.getBody();

		Assert.assertEquals(jsonObject.toString(), body.getContent());
	}

	@Test
	public void testPutSiteTaxonomyVocabularyByExternalReferenceCode()
		throws Exception {

		_mockHttp(200, JSONFactoryUtil.createJSONObject());

		String externalReferenceCode = RandomTestUtil.randomString();
		JSONObject jsonObject = JSONUtil.put(
			"name", RandomTestUtil.randomString());
		LiferayCommercePIMClient liferayCommercePIMClient =
			_createLiferayCommercePIMClient();

		liferayCommercePIMClient.
			putSiteTaxonomyVocabularyByExternalReferenceCode(
				externalReferenceCode, jsonObject);

		Http.Options options = _options.get(0);

		Assert.assertEquals(
			StringBundler.concat(
				"https://example.com/o/headless-admin-taxonomy/v1.0/sites",
				"/L_GLOBAL/taxonomy-vocabularies/by-external-reference-code/",
				externalReferenceCode),
			options.getLocation());
		Assert.assertEquals(Http.Method.PUT, options.getMethod());

		Http.Body body = options.getBody();

		Assert.assertEquals(jsonObject.toString(), body.getContent());
	}

	private LiferayCommercePIMClient _assertPIMConnectorException(
			String expectedMessage,
			UnsafeConsumer<LiferayCommercePIMClient, Exception> unsafeConsumer)
		throws Exception {

		LiferayCommercePIMClient liferayCommercePIMClient =
			_createLiferayCommercePIMClient();

		try {
			unsafeConsumer.accept(liferayCommercePIMClient);

			Assert.fail();
		}
		catch (PIMConnectorException pimConnectorException) {
			Assert.assertEquals(
				expectedMessage, pimConnectorException.getMessage());
		}

		return liferayCommercePIMClient;
	}

	private LiferayCommercePIMClient _createLiferayCommercePIMClient() {
		return new LiferayCommercePIMClient(
			"CLIENT", "SECRET", _http, JSONFactoryUtil.getJSONFactory(),
			"https://example.com");
	}

	private void _mockHttp(int responseCode, JSONObject responseJSONObject)
		throws Exception {

		_options.clear();

		Mockito.when(
			_http.URLtoString(Mockito.any(Http.Options.class))
		).thenAnswer(
			invocationOnMock -> {
				Http.Options options = invocationOnMock.getArgument(
					0, Http.Options.class);

				_options.add(options);

				Http.Response response = options.getResponse();

				response.setResponseCode(responseCode);

				return responseJSONObject.toString();
			}
		);
	}

	private final Http _http = Mockito.mock(Http.class);
	private final List<Http.Options> _options = new ArrayList<>();

}