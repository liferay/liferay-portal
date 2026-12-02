/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.cdn.internal.provider;

import com.liferay.cdn.configuration.CDNConfiguration;
import com.liferay.petra.string.StringBundler;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.util.Http;
import com.liferay.portal.test.rule.LiferayUnitTestRule;

import java.util.Arrays;

import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

import org.mockito.Mockito;

/**
 * @author Gianmarco Brunialti Masera
 */
public class FastlyCDNProviderTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Before
	public void setUp() throws Exception {
		Mockito.when(
			_cdnConfiguration.serviceId()
		).thenReturn(
			_SERVICE_ID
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

		ReflectionTestUtil.setFieldValue(_fastlyCDNProvider, "_http", _http);
	}

	@Test
	@TestInfo("LPD-115488")
	public void testGetCDNCacheControlHeaderName() {
		Assert.assertEquals(
			"Surrogate-Control",
			_fastlyCDNProvider.getCDNCacheControlHeaderName());
	}

	@Test
	@TestInfo("LPD-115488")
	public void testPurgeAll() throws Exception {
		Assert.assertEquals(
			_RESPONSE_CODE,
			_fastlyCDNProvider.purgeAll(_cdnConfiguration, _CREDENTIAL));

		_assertOptions(
			StringBundler.concat(
				"https://api.fastly.com/service/", _SERVICE_ID, "/purge_all"),
			null, null);
	}

	@Test
	@TestInfo("LPD-115488")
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
			_fastlyCDNProvider.purgeByCacheTags(
				Arrays.asList(cacheTag1, cacheTag2), _cdnConfiguration,
				_CREDENTIAL, true));

		_assertOptions(
			StringBundler.concat(endpoint, "/service/", _SERVICE_ID, "/purge"),
			"1", StringBundler.concat(cacheTag1, " ", cacheTag2));

		String cacheTag3 = RandomTestUtil.randomString();

		_fastlyCDNProvider.purgeByCacheTags(
			Arrays.asList(cacheTag3), _cdnConfiguration, _CREDENTIAL, false);

		_assertOptions(
			StringBundler.concat(endpoint, "/service/", _SERVICE_ID, "/purge"),
			null, cacheTag3);
	}

	private void _assertOptions(
		String location, String softPurgeHeader, String surrogateKeyHeader) {

		Assert.assertEquals(_CREDENTIAL, _options.getHeader("Fastly-Key"));
		Assert.assertEquals(
			softPurgeHeader, _options.getHeader("Fastly-Soft-Purge"));
		Assert.assertEquals(
			surrogateKeyHeader, _options.getHeader("Surrogate-Key"));
		Assert.assertEquals(location, _options.getLocation());
		Assert.assertTrue(_options.isPost());
	}

	private static final String _CREDENTIAL = RandomTestUtil.randomString();

	private static final int _RESPONSE_CODE = RandomTestUtil.randomInt();

	private static final String _SERVICE_ID = RandomTestUtil.randomString();

	private final CDNConfiguration _cdnConfiguration = Mockito.mock(
		CDNConfiguration.class);
	private final FastlyCDNProvider _fastlyCDNProvider =
		new FastlyCDNProvider();
	private final Http _http = Mockito.mock(Http.class);
	private Http.Options _options;

}