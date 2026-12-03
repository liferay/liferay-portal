/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.cdn.internal.provider;

import com.liferay.cdn.configuration.CDNConfiguration;
import com.liferay.petra.string.StringBundler;
import com.liferay.portal.configuration.module.configuration.ConfigurationProvider;
import com.liferay.portal.json.JSONFactoryImpl;
import com.liferay.portal.kernel.json.JSONFactoryUtil;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.util.ContentTypes;
import com.liferay.portal.kernel.util.Http;
import com.liferay.portal.test.rule.LiferayUnitTestRule;

import java.util.Arrays;

import org.junit.Assert;
import org.junit.Before;
import org.junit.BeforeClass;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

import org.mockito.Mockito;

/**
 * @author Gianmarco Brunialti Masera
 */
public class WebhookCDNProviderTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@BeforeClass
	public static void setUpClass() {
		JSONFactoryUtil jsonFactoryUtil = new JSONFactoryUtil();

		jsonFactoryUtil.setJSONFactory(new JSONFactoryImpl());
	}

	@Before
	public void setUp() throws Exception {
		Mockito.when(
			_cdnConfiguration.endpoint()
		).thenReturn(
			_ENDPOINT
		);

		Mockito.when(
			_configurationProvider.getCompanyConfiguration(
				CDNConfiguration.class, _COMPANY_ID)
		).thenReturn(
			_cdnConfiguration
		);

		Mockito.when(
			_http.URLtoString(Mockito.any(Http.Options.class))
		).thenAnswer(
			invocation -> {
				_options = invocation.getArgument(0);

				Http.Response response = _options.getResponse();

				response.setResponseCode(_RESPONSE_CODE);

				return null;
			}
		);

		ReflectionTestUtil.setFieldValue(
			_webhookCDNProvider, "configurationProvider",
			_configurationProvider);
		ReflectionTestUtil.setFieldValue(_webhookCDNProvider, "http", _http);
	}

	@Test
	@TestInfo("LPD-118899")
	public void testGetCDNCacheControlHeaderName() {
		Assert.assertEquals(
			"CDN-Cache-Control",
			_webhookCDNProvider.getCDNCacheControlHeaderName());
	}

	@Test
	@TestInfo("LPD-118899")
	public void testPurgeAll() throws Exception {
		Assert.assertEquals(
			_RESPONSE_CODE, _webhookCDNProvider.purgeAll(_COMPANY_ID));

		Assert.assertNull(_options.getHeader("Authorization"));

		JSONObject jsonObject = _assertOptions();

		Assert.assertTrue(jsonObject.getBoolean("purgeAll"));
		Assert.assertFalse(jsonObject.getBoolean("soft"));
		Assert.assertEquals("[]", String.valueOf(jsonObject.get("tags")));
	}

	@Test
	@TestInfo("LPD-118899")
	public void testPurgeByCacheTags() throws Exception {
		String apiKey = RandomTestUtil.randomString();

		Mockito.when(
			_cdnConfiguration.apiKey()
		).thenReturn(
			apiKey
		);

		String cacheTag1 = RandomTestUtil.randomString();
		String cacheTag2 = RandomTestUtil.randomString();

		Assert.assertEquals(
			_RESPONSE_CODE,
			_webhookCDNProvider.purgeByCacheTags(
				Arrays.asList(cacheTag1, cacheTag2), _COMPANY_ID, true));

		Assert.assertEquals(
			"Bearer " + apiKey, _options.getHeader("Authorization"));

		JSONObject jsonObject = _assertOptions();

		Assert.assertFalse(jsonObject.getBoolean("purgeAll"));
		Assert.assertTrue(jsonObject.getBoolean("soft"));
		Assert.assertEquals(
			StringBundler.concat("[\"", cacheTag1, "\",\"", cacheTag2, "\"]"),
			String.valueOf(jsonObject.get("tags")));
	}

	private JSONObject _assertOptions() throws Exception {
		Assert.assertEquals(_ENDPOINT, _options.getLocation());
		Assert.assertTrue(_options.isPost());

		Http.Body body = _options.getBody();

		Assert.assertEquals(
			ContentTypes.APPLICATION_JSON, body.getContentType());

		return JSONFactoryUtil.createJSONObject(body.getContent());
	}

	private static final long _COMPANY_ID = RandomTestUtil.randomLong();

	private static final String _ENDPOINT = RandomTestUtil.randomString();

	private static final int _RESPONSE_CODE = RandomTestUtil.randomInt();

	private final CDNConfiguration _cdnConfiguration = Mockito.mock(
		CDNConfiguration.class);
	private final ConfigurationProvider _configurationProvider = Mockito.mock(
		ConfigurationProvider.class);
	private final Http _http = Mockito.mock(Http.class);
	private Http.Options _options;
	private final WebhookCDNProvider _webhookCDNProvider =
		new WebhookCDNProvider();

}
