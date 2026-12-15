/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.paypal;

import com.liferay.portal.kernel.util.HashMapBuilder;

import java.net.URI;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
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
public class RefundRestControllerTest {

	@Test
	public void testPost() {
		Map<String, String> bodies = new HashMap<>();
		List<String> paths = new ArrayList<>();
		String refundId = RandomStringUtils.randomAlphanumeric(8);

		RefundRestController refundRestController = new RefundRestController() {

			@Override
			protected String post(
				String body, Map<String, String> httpHeadersMap, URI uri) {

				bodies.put(uri.getPath(), body);
				paths.add(uri.getPath());

				return new JSONObject(
					HashMapBuilder.put(
						"access_token", RandomStringUtils.randomAlphanumeric(8)
					).put(
						"id", refundId
					).put(
						"status", "COMPLETED"
					).build()
				).toString();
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

		ResponseEntity<String> responseEntity = refundRestController.post(
			jwt,
			new JSONObject(
				HashMapBuilder.<String, Object>put(
					"commercePaymentEntry",
					HashMapBuilder.<String, Object>put(
						"amount", 12.5
					).put(
						"currencyCode", RandomStringUtils.randomAlphabetic(3)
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
					).build()
				).build()
			).toString());

		JSONObject responseJSONObject = new JSONObject(
			responseEntity.getBody());

		Assert.assertEquals(
			"17", responseJSONObject.getString("paymentStatus"));
		Assert.assertEquals(
			refundId, responseJSONObject.getString("transactionCode"));

		JSONObject refundJSONObject = new JSONObject(
			bodies.get("/v2/payments/captures/" + transactionCode + "/refund"));

		JSONObject amountJSONObject = refundJSONObject.getJSONObject("amount");

		Assert.assertEquals("12.50", amountJSONObject.getString("value"));

		Assert.assertEquals(
			Arrays.asList(
				"/v1/oauth2/token",
				"/v2/payments/captures/" + transactionCode + "/refund"),
			paths);
	}

}