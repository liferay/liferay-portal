/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.paypal;

import com.liferay.portal.kernel.util.GetterUtil;
import com.liferay.portal.kernel.util.HashMapBuilder;

import java.net.URI;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

import org.apache.commons.lang3.RandomStringUtils;

import org.json.JSONObject;

import org.junit.Assert;
import org.junit.Test;

import org.springframework.security.oauth2.jwt.Jwt;

/**
 * @author Stefano Motta
 */
public class RenderRestControllerTest {

	@Test
	public void testPost() {
		Map<String, String> authorizations = new HashMap<>();
		String headlessServerAuthorization =
			"Bearer " + RandomStringUtils.randomAlphanumeric(8);
		String transactionCode1 = RandomStringUtils.randomAlphanumeric(8);

		RenderRestController renderRestController = new RenderRestController() {

			@Override
			protected String delete(
				String authorization, String body, URI uri) {

				authorizations.put(uri.getPath(), authorization);

				return "{}";
			}

			@Override
			protected String get(Map<String, String> httpHeadersMap, URI uri) {
				return RandomStringUtils.randomAlphanumeric(8);
			}

			@Override
			protected String get(String authorization, URI uri) {
				return new JSONObject(
					HashMapBuilder.put(
						"items",
						Collections.singletonList(
							HashMapBuilder.<String, Object>put(
								"id",
								GetterUtil.getInteger(
									RandomStringUtils.randomNumeric(5))
							).put(
								"transactionCode", transactionCode1
							).build())
					).build()
				).toString();
			}

			@Override
			protected String getHeadlessServerAuthorization() {
				return headlessServerAuthorization;
			}

		};

		Jwt jwt = Jwt.withTokenValue(
			RandomStringUtils.randomAlphanumeric(8)
		).header(
			"alg", "none"
		).subject(
			RandomStringUtils.randomNumeric(5)
		).build();

		renderRestController.post(
			jwt,
			new JSONObject(
				HashMapBuilder.<String, Object>put(
					"cancel", true
				).put(
					"orderId", RandomStringUtils.randomNumeric(5)
				).put(
					"transactionCode", transactionCode1
				).build()
			).toString());

		Assert.assertEquals(
			headlessServerAuthorization,
			authorizations.get(
				"/o/c/b9k3paypalwebhooks/by-external-reference-code/" +
					transactionCode1));

		String transactionCode2 = RandomStringUtils.randomAlphanumeric(8);

		renderRestController.post(
			jwt,
			new JSONObject(
				HashMapBuilder.<String, Object>put(
					"cancel", true
				).put(
					"orderId", RandomStringUtils.randomNumeric(5)
				).put(
					"transactionCode", transactionCode2
				).build()
			).toString());

		Assert.assertFalse(
			authorizations.containsKey(
				"/o/c/b9k3paypalwebhooks/by-external-reference-code/" +
					transactionCode2));
	}

}