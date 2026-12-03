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
public class CloudflareCDNProviderTest {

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
			_cdnConfiguration.apiKey()
		).thenReturn(
			_API_KEY
		);

		Mockito.when(
			_cdnConfiguration.serviceId()
		).thenReturn(
			_SERVICE_ID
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
			_cloudflareCDNProvider, "_configurationProvider",
			_configurationProvider);
		ReflectionTestUtil.setFieldValue(
			_cloudflareCDNProvider, "_http", _http);
	}

	@Test
	@TestInfo("LPD-118899")
	public void testGetCDNCacheControlHeaderName() {
		Assert.assertEquals(
			"CDN-Cache-Control",
			_cloudflareCDNProvider.getCDNCacheControlHeaderName());
	}

	@Test
	@TestInfo("LPD-118899")
	public void testPurgeAll() throws Exception {
		Assert.assertEquals(
			_RESPONSE_CODE, _cloudflareCDNProvider.purgeAll(_COMPANY_ID));

		_assertOptions(
			"{\"purge_everything\":true}",
			StringBundler.concat(
				"https://api.cloudflare.com/client/v4/zones/", _SERVICE_ID,
				"/purge_cache"));
	}

	@Test
	@TestInfo("LPD-118899")
	public void testPurgeByCacheTags() throws Exception {
		String endpoint = RandomTestUtil.randomString();

		Mockito.when(
			_cdnConfiguration.endpoint()
		).thenReturn(
			endpoint
		);

		String cacheTag1 = RandomTestUtil.randomString();
		String cacheTag2 = RandomTestUtil.randomString();

		Assert.assertEquals(
			_RESPONSE_CODE,
			_cloudflareCDNProvider.purgeByCacheTags(
				Arrays.asList(cacheTag1, cacheTag2), _COMPANY_ID,
				RandomTestUtil.randomBoolean()));

		_assertOptions(
			StringBundler.concat(
				"{\"tags\":[\"", cacheTag1, "\",\"", cacheTag2, "\"]}"),
			StringBundler.concat(
				endpoint, "/client/v4/zones/", _SERVICE_ID, "/purge_cache"));
	}

	private void _assertOptions(String content, String location) {
		Assert.assertEquals(
			"Bearer " + _API_KEY, _options.getHeader("Authorization"));
		Assert.assertEquals(location, _options.getLocation());
		Assert.assertTrue(_options.isPost());

		Http.Body body = _options.getBody();

		Assert.assertEquals(content, body.getContent());
		Assert.assertEquals(
			ContentTypes.APPLICATION_JSON, body.getContentType());
	}

	private static final String _API_KEY = RandomTestUtil.randomString();

	private static final long _COMPANY_ID = RandomTestUtil.randomLong();

	private static final int _RESPONSE_CODE = RandomTestUtil.randomInt();

	private static final String _SERVICE_ID = RandomTestUtil.randomString();

	private final CDNConfiguration _cdnConfiguration = Mockito.mock(
		CDNConfiguration.class);
	private final CloudflareCDNProvider _cloudflareCDNProvider =
		new CloudflareCDNProvider();
	private final ConfigurationProvider _configurationProvider = Mockito.mock(
		ConfigurationProvider.class);
	private final Http _http = Mockito.mock(Http.class);
	private Http.Options _options;

}