/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.cdn.internal.provider;

import com.liferay.cdn.configuration.CDNConfiguration;
import com.liferay.cdn.provider.CDNProvider;
import com.liferay.portal.configuration.module.configuration.ConfigurationProvider;
import com.liferay.portal.json.JSONFactoryImpl;
import com.liferay.portal.kernel.json.JSONFactoryUtil;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.util.Http;

import java.util.Arrays;
import java.util.List;

import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;

import org.mockito.Mockito;

/**
 * @author Lourdes Fernández Besada
 */
public abstract class BaseCDNProviderTestCase {

	@Before
	public void setUp() throws Exception {
		CDNProvider cdnProvider = getCDNProvider();

		ReflectionTestUtil.setFieldValue(
			cdnProvider, "configurationProvider", configurationProvider);
		ReflectionTestUtil.setFieldValue(cdnProvider, "http", http);

		Mockito.when(
			http.URLtoString(Mockito.any(Http.Options.class))
		).thenAnswer(
			invocation -> {
				options = invocation.getArgument(0);

				Http.Response response = options.getResponse();

				response.setResponseCode(responseCode);

				return null;
			}
		);

		JSONFactoryUtil jsonFactoryUtil = new JSONFactoryUtil();

		jsonFactoryUtil.setJSONFactory(new JSONFactoryImpl());

		_setUpConfigurationProvider();
	}

	@Test
	@TestInfo("LPD-118899")
	public void testGetCDNCacheControlHeaderName() {
		CDNProvider cdnProvider = getCDNProvider();

		Assert.assertEquals(
			getExpectedCDNCacheControlHeaderName(),
			cdnProvider.getCDNCacheControlHeaderName());
	}

	@Test
	@TestInfo("LPD-118899")
	public void testPurgeAll() throws Exception {
		CDNProvider cdnProvider = getCDNProvider();

		int actualResponseCode = cdnProvider.purgeAll(companyId);

		Assert.assertEquals(responseCode, actualResponseCode);

		assertPurgeOptions();
	}

	@Test
	@TestInfo("LPD-118899")
	public void testPurgeByCacheTags() throws Exception {
		List<String> cacheTags = Arrays.asList(
			RandomTestUtil.randomString(), RandomTestUtil.randomString());
		boolean softPurge = RandomTestUtil.randomBoolean();

		CDNProvider cdnProvider = getCDNProvider();

		int actualResponseCode = cdnProvider.purgeByCacheTags(
			cacheTags, companyId, softPurge);

		Assert.assertEquals(responseCode, actualResponseCode);

		assertPurgeOptions(cacheTags, softPurge);
	}

	protected abstract void assertPurgeOptions() throws Exception;

	protected abstract void assertPurgeOptions(
			List<String> cacheTags, boolean softPurge)
		throws Exception;

	protected abstract CDNProvider getCDNProvider();

	protected abstract String getExpectedCDNCacheControlHeaderName();

	protected static final String API_KEY = RandomTestUtil.randomString();

	protected static final String SERVICE_ID = RandomTestUtil.randomString();

	protected final CDNConfiguration cdnConfiguration = Mockito.mock(
		CDNConfiguration.class);
	protected final long companyId = RandomTestUtil.randomLong();
	protected final ConfigurationProvider configurationProvider = Mockito.mock(
		ConfigurationProvider.class);
	protected final Http http = Mockito.mock(Http.class);
	protected Http.Options options;
	protected final int responseCode = RandomTestUtil.randomInt();

	private void _setUpConfigurationProvider() throws Exception {
		Mockito.when(
			cdnConfiguration.apiKey()
		).thenReturn(
			API_KEY
		);

		Mockito.when(
			cdnConfiguration.serviceId()
		).thenReturn(
			SERVICE_ID
		);

		Mockito.when(
			configurationProvider.getCompanyConfiguration(
				CDNConfiguration.class, companyId)
		).thenReturn(
			cdnConfiguration
		);
	}

}