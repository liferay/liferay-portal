/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.cdn.internal.provider;

import com.liferay.cdn.provider.CDNProvider;
import com.liferay.portal.kernel.json.JSONFactoryUtil;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.json.JSONUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.util.ContentTypes;
import com.liferay.portal.kernel.util.Http;
import com.liferay.portal.test.rule.LiferayUnitTestRule;

import java.util.List;

import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;

import org.mockito.Mockito;

/**
 * @author Gianmarco Brunialti Masera
 */
public class WebhookCDNProviderTest extends BaseCDNProviderTestCase {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Before
	@Override
	public void setUp() throws Exception {
		super.setUp();

		Mockito.when(
			cdnConfiguration.endpoint()
		).thenReturn(
			_ENDPOINT
		);
	}

	@Override
	protected void assertPurgeOptions() throws Exception {
		JSONObject jsonObject = _assertAuthorizedBody();

		Assert.assertTrue(jsonObject.getBoolean("purgeAll"));
		Assert.assertFalse(jsonObject.getBoolean("soft"));
		Assert.assertEquals("[]", String.valueOf(jsonObject.get("tags")));
	}

	@Override
	protected void assertPurgeOptions(List<String> cacheTags, boolean softPurge)
		throws Exception {

		JSONObject jsonObject = _assertAuthorizedBody();

		Assert.assertFalse(jsonObject.getBoolean("purgeAll"));
		Assert.assertEquals(softPurge, jsonObject.getBoolean("soft"));
		Assert.assertEquals(
			JSONUtil.putAll(
				cacheTags.toArray()
			).toString(),
			String.valueOf(jsonObject.get("tags")));
	}

	@Override
	protected CDNProvider getCDNProvider() {
		return _webhookCDNProvider;
	}

	@Override
	protected String getExpectedCDNCacheControlHeaderName() {
		return "CDN-Cache-Control";
	}

	private JSONObject _assertAuthorizedBody() throws Exception {
		Http.Body body = options.getBody();

		Assert.assertEquals(
			ContentTypes.APPLICATION_JSON, body.getContentType());

		Assert.assertEquals(
			"Bearer " + API_KEY, options.getHeader("Authorization"));
		Assert.assertEquals(_ENDPOINT, options.getLocation());
		Assert.assertTrue(options.isPost());

		return JSONFactoryUtil.createJSONObject(body.getContent());
	}

	private static final String _ENDPOINT = RandomTestUtil.randomString();

	private final WebhookCDNProvider _webhookCDNProvider =
		new WebhookCDNProvider();

}