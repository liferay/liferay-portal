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
public class CaptureRestControllerTest {

	@Test
	public void testPost() {
		Map<String, String> authorizations = new HashMap<>();
		Map<String, String> bodies = new HashMap<>();
		String headlessServerAuthorization =
			"Bearer " + RandomStringUtils.randomAlphanumeric(8);

		CaptureRestController captureRestController =
			new CaptureRestController() {

				@Override
				protected String getHeadlessServerAuthorization() {
					return headlessServerAuthorization;
				}

				@Override
				protected String post(
					String body, Map<String, String> httpHeadersMap, URI uri) {

					bodies.put(uri.getPath(), body);

					return new JSONObject(
						HashMapBuilder.<String, Object>put(
							"access_token",
							RandomStringUtils.randomAlphanumeric(8)
						).put(
							"purchase_units",
							Collections.singletonList(
								HashMapBuilder.put(
									"payments",
									HashMapBuilder.put(
										"captures",
										Collections.singletonList(
											HashMapBuilder.put(
												"id",
												RandomStringUtils.
													randomAlphanumeric(8)
											).build())
									).build()
								).build())
						).put(
							"status", "COMPLETED"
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

		String transactionCode = RandomStringUtils.randomAlphanumeric(8);

		ResponseEntity<String> responseEntity = captureRestController.post(
			jwt,
			new JSONObject(
				HashMapBuilder.put(
					"commercePaymentEntry",
					HashMapBuilder.put(
						"commercePaymentEntryId",
						RandomStringUtils.randomNumeric(5)
					).put(
						"transactionCode", transactionCode
					).build()
				).put(
					"typeSettings",
					HashMapBuilder.put(
						"clientId", RandomStringUtils.randomAlphanumeric(8)
					).put(
						"clientSecret", RandomStringUtils.randomAlphanumeric(8)
					).put(
						"mode", "sandbox"
					).put(
						"webhookId", RandomStringUtils.randomAlphanumeric(8)
					).build()
				).build()
			).toString());

		JSONObject responseJSONObject = new JSONObject(
			responseEntity.getBody());

		Assert.assertEquals("0", responseJSONObject.getString("paymentStatus"));

		Assert.assertEquals(
			"{}",
			bodies.get("/v2/checkout/orders/" + transactionCode + "/capture"));
		Assert.assertEquals(
			headlessServerAuthorization,
			authorizations.get("/o/c/b9k3paypalwebhooks"));
		Assert.assertEquals(
			"{}",
			bodies.get("/v2/checkout/orders/" + transactionCode + "/capture"));
	}

}