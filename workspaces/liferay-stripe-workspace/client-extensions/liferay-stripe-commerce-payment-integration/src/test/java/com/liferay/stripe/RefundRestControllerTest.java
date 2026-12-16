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

import java.net.URL;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import org.json.JSONObject;

import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;

import org.springframework.security.oauth2.jwt.Jwt;

/**
 * @author Stefano Motta
 */
public class RefundRestControllerTest {

	@Before
	public void setUp() {
		ApiResource.setStripeResponseGetter(
			new LiveStripeResponseGetter(
				new HttpClient() {

					@Override
					public StripeResponse request(StripeRequest stripeRequest) {
						return _getStripeResponse(stripeRequest);
					}

				}));
	}

	@After
	public void tearDown() {
		ApiResource.setStripeResponseGetter(new LiveStripeResponseGetter());
	}

	@Test
	public void testPost() throws Exception {
		Thread thread = new Thread(
			() -> _refundRestController.post(
				_jwt, _getJSONString("sk_a", "cs_a")));

		thread.start();

		Assert.assertTrue(_pausedCountDownLatch.await(10, TimeUnit.SECONDS));

		_refundRestController.post(_jwt, _getJSONString("sk_b", "cs_b"));

		_resumeCountDownLatch.countDown();

		thread.join(TimeUnit.SECONDS.toMillis(10));

		Assert.assertEquals(
			Collections.singletonList("Bearer sk_a"),
			_refundAuthorizations.get("pi_cs_a"));
		Assert.assertEquals(
			Collections.singletonList("Bearer sk_b"),
			_refundAuthorizations.get("pi_cs_b"));
	}

	private String _getJSONString(String apiKey, String transactionCode) {
		JSONObject jsonObject = new JSONObject(
			HashMapBuilder.<String, Object>put(
				"commercePaymentEntry",
				HashMapBuilder.<String, Object>put(
					"amount", 10
				).put(
					"reasonKey", "requested_by_customer"
				).put(
					"transactionCode", transactionCode
				).build()
			).put(
				"typeSettings",
				HashMapBuilder.put(
					"apiKey", apiKey
				).build()
			).build());

		return jsonObject.toString();
	}

	private StripeResponse _getStripeResponse(StripeRequest stripeRequest) {
		URL url = stripeRequest.url();

		String path = url.getPath();

		if (path.startsWith("/v1/checkout/sessions/")) {
			String sessionId = path.substring(path.lastIndexOf('/') + 1);

			if (Objects.equals(sessionId, "cs_a")) {
				_pausedCountDownLatch.countDown();

				try {
					_resumeCountDownLatch.await(10, TimeUnit.SECONDS);
				}
				catch (InterruptedException interruptedException) {
					throw new RuntimeException(interruptedException);
				}
			}

			JSONObject jsonObject = new JSONObject(
				HashMapBuilder.put(
					"id", sessionId
				).put(
					"object", "checkout.session"
				).put(
					"payment_intent", "pi_" + sessionId
				).build());

			return new StripeResponse(
				200, HttpHeaders.of(Collections.emptyMap()),
				jsonObject.toString());
		}

		Map<String, Object> params = stripeRequest.params();

		String paymentIntent = String.valueOf(params.get("payment_intent"));

		HttpHeaders httpHeaders = stripeRequest.headers();

		_refundAuthorizations.put(
			paymentIntent, httpHeaders.allValues("Authorization"));

		JSONObject jsonObject = new JSONObject(
			HashMapBuilder.put(
				"id", "re_" + paymentIntent
			).put(
				"object", "refund"
			).put(
				"status", "succeeded"
			).build());

		return new StripeResponse(
			200, HttpHeaders.of(Collections.emptyMap()), jsonObject.toString());
	}

	private final Jwt _jwt = Jwt.withTokenValue(
		"token"
	).header(
		"alg", "none"
	).subject(
		"subject"
	).build();
	private final CountDownLatch _pausedCountDownLatch = new CountDownLatch(1);
	private final Map<String, List<String>> _refundAuthorizations =
		new ConcurrentHashMap<>();
	private final RefundRestController _refundRestController =
		new RefundRestController();
	private final CountDownLatch _resumeCountDownLatch = new CountDownLatch(1);

}