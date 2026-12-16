/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.stripe;

import com.liferay.portal.kernel.util.HashMapBuilder;

import com.stripe.net.ApiResource;
import com.stripe.net.HttpClient;
import com.stripe.net.HttpHeaders;
import com.stripe.net.LiveStripeResponseGetter;
import com.stripe.net.StripeRequest;
import com.stripe.net.StripeResponse;

import java.util.Collections;
import java.util.Map;

import org.json.JSONObject;

import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;

import org.springframework.http.ResponseEntity;
import org.springframework.security.oauth2.jwt.Jwt;

/**
 * @author Stefano Motta
 */
public class CaptureRestControllerTest {

	@Before
	public void setUp() {
		ApiResource.setStripeResponseGetter(
			new LiveStripeResponseGetter(
				new HttpClient() {

					@Override
					public StripeResponse request(StripeRequest stripeRequest) {
						return _getStripeResponse();
					}

				}));
	}

	@After
	public void tearDown() {
		ApiResource.setStripeResponseGetter(new LiveStripeResponseGetter());
	}

	@Test
	public void testPost() {
		Assert.assertEquals("0", _getPaymentStatus());

		_sessionMap.put("amount_total", 999);

		Assert.assertEquals("0", _getPaymentStatus());

		_sessionMap.put("amount_total", 1001);

		Assert.assertEquals("4", _getPaymentStatus());

		_sessionMap.put("amount_total", 1000);
		_sessionMap.put("client_reference_id", "2");

		Assert.assertEquals("4", _getPaymentStatus());

		_sessionMap.put("client_reference_id", "1");
		_sessionMap.put("currency", "eur");

		Assert.assertEquals("4", _getPaymentStatus());

		_sessionMap.put("currency", "usd");
		_sessionMap.put("payment_status", "unpaid");

		Assert.assertEquals("4", _getPaymentStatus());
	}

	private String _getPaymentStatus() {
		JSONObject jsonObject = new JSONObject(
			HashMapBuilder.<String, Object>put(
				"commercePaymentEntry",
				HashMapBuilder.<String, Object>put(
					"amount", 10
				).put(
					"commercePaymentEntryId", 1
				).put(
					"currencyCode", "USD"
				).put(
					"transactionCode", "cs_1"
				).build()
			).put(
				"typeSettings",
				HashMapBuilder.put(
					"apiKey", "sk_test"
				).build()
			).build());

		ResponseEntity<String> responseEntity = _captureRestController.post(
			_jwt, jsonObject.toString());

		JSONObject responseJSONObject = new JSONObject(
			responseEntity.getBody());

		return responseJSONObject.getString("paymentStatus");
	}

	private StripeResponse _getStripeResponse() {
		JSONObject jsonObject = new JSONObject(_sessionMap);

		return new StripeResponse(
			200, HttpHeaders.of(Collections.emptyMap()), jsonObject.toString());
	}

	private final CaptureRestController _captureRestController =
		new CaptureRestController();
	private final Jwt _jwt = Jwt.withTokenValue(
		"token"
	).header(
		"alg", "none"
	).subject(
		"subject"
	).build();
	private final Map<String, Object> _sessionMap =
		HashMapBuilder.<String, Object>put(
			"amount_total", 1000
		).put(
			"client_reference_id", "1"
		).put(
			"currency", "usd"
		).put(
			"id", "cs_1"
		).put(
			"object", "checkout.session"
		).put(
			"payment_status", "paid"
		).build();

}