/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.paypal;

import com.liferay.portal.kernel.util.HashMapBuilder;

import java.net.URI;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

import org.apache.commons.lang3.RandomStringUtils;

import org.json.JSONObject;

import org.junit.Assert;
import org.junit.Test;

import org.springframework.http.ResponseEntity;
import org.springframework.security.oauth2.jwt.Jwt;

/**
 * @author Stefano Motta
 */
public class SetUpPaymentRestControllerTest {

	@Test
	public void testPost() {
		Map<String, String> authorizations = new HashMap<>();
		String headlessServerAuthorization =
			"Bearer " + RandomStringUtils.randomAlphanumeric(8);

		SetUpPaymentRestController setUpPaymentRestController =
			new SetUpPaymentRestController() {

				@Override
				protected String get(String authorization, URI uri) {
					return new JSONObject(
						HashMapBuilder.<String, Object>put(
							"billingAddress",
							HashMapBuilder.put(
								"countryISOCode",
								RandomStringUtils.randomAlphabetic(2)
							).put(
								"name", RandomStringUtils.randomAlphabetic(8)
							).build()
						).put(
							"shippable", false
						).build()
					).toString();
				}

				@Override
				protected String getHeadlessServerAuthorization() {
					return headlessServerAuthorization;
				}

				@Override
				protected String post(
					String body, Map<String, String> httpHeadersMap, URI uri) {

					return new JSONObject(
						HashMapBuilder.put(
							"access_token",
							RandomStringUtils.randomAlphanumeric(8)
						).put(
							"id", RandomStringUtils.randomAlphanumeric(8)
						).build()
					).toString();
				}

				@Override
				protected String post(
					String authorization, String body, URI uri) {

					authorizations.put(uri.getPath(), authorization);

					return "{}";
				}

			};

		Jwt jwt = Jwt.withTokenValue(
			RandomStringUtils.randomAlphanumeric(8)
		).header(
			"alg", "none"
		).subject(
			RandomStringUtils.randomNumeric(5)
		).build();

		ResponseEntity<String> responseEntity = setUpPaymentRestController.post(
			jwt,
			new JSONObject(
				HashMapBuilder.<String, Object>put(
					"commercePaymentEntry",
					HashMapBuilder.put(
						"callbackURL", RandomStringUtils.randomAlphanumeric(8)
					).put(
						"cancelURL", RandomStringUtils.randomAlphanumeric(8)
					).put(
						"className", RandomStringUtils.randomAlphanumeric(8)
					).put(
						"classPK", RandomStringUtils.randomNumeric(5)
					).put(
						"commercePaymentEntryId",
						RandomStringUtils.randomNumeric(5)
					).build()
				).put(
					"httpServletRequestParameterMap",
					HashMapBuilder.put(
						"fundingSource", Collections.singletonList("paypal")
					).build()
				).put(
					"typeSettings",
					HashMapBuilder.put(
						"clientId", RandomStringUtils.randomAlphanumeric(8)
					).put(
						"clientSecret", RandomStringUtils.randomAlphanumeric(8)
					).put(
						"merchantId", RandomStringUtils.randomAlphanumeric(8)
					).put(
						"mode", "sandbox"
					).put(
						"webhookId", RandomStringUtils.randomAlphanumeric(8)
					).build()
				).build()
			).toString());

		JSONObject responseJSONObject = new JSONObject(
			responseEntity.getBody());

		Assert.assertEquals(
			"18", responseJSONObject.getString("paymentStatus"));

		Assert.assertEquals(
			headlessServerAuthorization,
			authorizations.get("/o/c/b9k3paypalwebhooks"));
	}

}