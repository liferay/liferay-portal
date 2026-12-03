/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.cdn.internal.provider;

import com.liferay.cdn.provider.CDNProvider;
import com.liferay.petra.string.StringBundler;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.test.rule.LiferayUnitTestRule;

import java.util.List;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;

/**
 * @author Gianmarco Brunialti Masera
 */
public class FastlyCDNProviderTest extends BaseCDNProviderTestCase {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Override
	protected void assertPurgeOptions() {
		_assertOptions(
			StringBundler.concat(
				"https://api.fastly.com/service/", SERVICE_ID, "/purge_all"),
			null, null);
	}

	@Override
	protected void assertPurgeOptions(
		List<String> cacheTags, boolean softPurge) {

		_assertOptions(
			StringBundler.concat(
				"https://api.fastly.com/service/", SERVICE_ID, "/purge"),
			softPurge ? "1" : null, StringUtil.merge(cacheTags, " "));
	}

	@Override
	protected CDNProvider getCDNProvider() {
		return _fastlyCDNProvider;
	}

	@Override
	protected String getExpectedCDNCacheControlHeaderName() {
		return "Surrogate-Control";
	}

	private void _assertOptions(
		String location, String softPurgeHeader, String surrogateKeyHeader) {

		Assert.assertEquals(API_KEY, options.getHeader("Fastly-Key"));
		Assert.assertEquals(
			softPurgeHeader, options.getHeader("Fastly-Soft-Purge"));
		Assert.assertEquals(
			surrogateKeyHeader, options.getHeader("Surrogate-Key"));
		Assert.assertEquals(location, options.getLocation());
		Assert.assertTrue(options.isPost());
	}

	private final FastlyCDNProvider _fastlyCDNProvider =
		new FastlyCDNProvider();

}