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
import java.util.concurrent.atomic.AtomicInteger;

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
public class CalculateTaxRestControllerTest {

	@Before
	public void setUp() {
		ApiResource.setGlobalResponseGetter(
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
		ApiResource.setGlobalResponseGetter(new LiveStripeResponseGetter());
	}

	@Test
	public void testPost() {
		String json1 = _getJSONString("Aa");
		String json2 = _getJSONString("BB");

		Assert.assertNotEquals(json1, json2);
		Assert.assertEquals(json1.hashCode(), json2.hashCode());

		Assert.assertEquals(
			1, _getAmount(_calculateTaxRestController.post(_jwt, json1)));
		Assert.assertEquals(
			2, _getAmount(_calculateTaxRestController.post(_jwt, json2)));
		Assert.assertEquals(2, _count.get());
	}

	private int _getAmount(ResponseEntity<String> responseEntity) {
		JSONObject jsonObject = new JSONObject(responseEntity.getBody());

		return jsonObject.getInt("amount");
	}

	private String _getJSONString(String street1) {
		JSONObject jsonObject = new JSONObject(
			HashMapBuilder.<String, Object>put(
				"commerceTaxCalculateRequest",
				HashMapBuilder.<String, Object>put(
					"currencyCode", "usd"
				).put(
					"price", 1000
				).put(
					"shippingAddress",
					HashMapBuilder.put(
						"city", "Diamond Bar"
					).put(
						"countryISOCode", "US"
					).put(
						"regionISOCode", "CA"
					).put(
						"street1", street1
					).put(
						"zip", "91765"
					).build()
				).build()
			).put(
				"typeSettings",
				HashMapBuilder.put(
					"apiKey", "sk_test"
				).build()
			).build());

		return jsonObject.toString();
	}

	private StripeResponse _getStripeResponse() {
		int count = _count.incrementAndGet();

		JSONObject jsonObject = new JSONObject(
			HashMapBuilder.<String, Object>put(
				"id", "taxcalc_" + count
			).put(
				"object", "tax.calculation"
			).put(
				"tax_amount_exclusive", count
			).build());

		return new StripeResponse(
			200, HttpHeaders.of(Collections.emptyMap()), jsonObject.toString());
	}

	private final CalculateTaxRestController _calculateTaxRestController =
		new CalculateTaxRestController();
	private final AtomicInteger _count = new AtomicInteger();
	private final Jwt _jwt = Jwt.withTokenValue(
		"token"
	).header(
		"alg", "none"
	).subject(
		"subject"
	).build();

}