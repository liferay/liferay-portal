/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.cdn.internal.provider;

import com.liferay.cdn.provider.CDNProvider;
import com.liferay.petra.string.StringBundler;
import com.liferay.portal.kernel.util.ContentTypes;
import com.liferay.portal.kernel.util.Http;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.test.rule.LiferayUnitTestRule;

import java.util.List;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;

/**
 * @author Gianmarco Brunialti Masera
 */
public class CloudflareCDNProviderTest extends BaseCDNProviderTestCase {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Override
	protected void assertPurgeOptions() {
		_assertOptions("{\"purge_everything\":true}");
	}

	@Override
	protected void assertPurgeOptions(
		List<String> cacheTags, boolean softPurge) {

		_assertOptions(
			StringBundler.concat(
				"{\"tags\":[\"", StringUtil.merge(cacheTags, "\",\""), "\"]}"));
	}

	@Override
	protected CDNProvider getCDNProvider() {
		return _cloudflareCDNProvider;
	}

	@Override
	protected String getExpectedCDNCacheControlHeaderName() {
		return "CDN-Cache-Control";
	}

	private void _assertOptions(String content) {
		Http.Body body = options.getBody();

		Assert.assertEquals(content, body.getContent());
		Assert.assertEquals(
			ContentTypes.APPLICATION_JSON, body.getContentType());

		Assert.assertEquals(
			"Bearer " + API_KEY, options.getHeader("Authorization"));
		Assert.assertEquals(
			StringBundler.concat(
				"https://api.cloudflare.com/client/v4/zones/", SERVICE_ID,
				"/purge_cache"),
			options.getLocation());
		Assert.assertTrue(options.isPost());
	}

	private final CloudflareCDNProvider _cloudflareCDNProvider =
		new CloudflareCDNProvider();

}