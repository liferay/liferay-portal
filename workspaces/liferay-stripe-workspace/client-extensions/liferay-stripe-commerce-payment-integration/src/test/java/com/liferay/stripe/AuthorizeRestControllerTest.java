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

import java.net.URI;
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
public class AuthorizeRestControllerTest {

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
			() -> _authorizeRestController.post(
				_jwt, _getJSONString("sk_a", 1)));

		thread.start();

		Assert.assertTrue(_pausedCountDownLatch.await(10, TimeUnit.SECONDS));

		_authorizeRestController.post(_jwt, _getJSONString("sk_b", 2));

		_resumeCountDownLatch.countDown();

		thread.join(TimeUnit.SECONDS.toMillis(10));

		Assert.assertEquals(
			Collections.singletonList("Bearer sk_a"),
			_sessionAuthorizations.get("1"));
		Assert.assertEquals(
			Collections.singletonList("Bearer sk_b"),
			_sessionAuthorizations.get("2"));
	}

	private String _getJSONString(String apiKey, long classPK) {
		JSONObject jsonObject = new JSONObject(
			HashMapBuilder.<String, Object>put(
				"commercePaymentEntry",
				HashMapBuilder.<String, Object>put(
					"callbackURL", "http://localhost/callback"
				).put(
					"cancelURL", "http://localhost/cancel"
				).put(
					"className", "com.liferay.commerce.model.CommerceOrder"
				).put(
					"classNameLabel", "Order"
				).put(
					"classPK", classPK
				).put(
					"commercePaymentEntryId", classPK
				).put(
					"languageId", "en_US"
				).build()
			).put(
				"typeSettings",
				HashMapBuilder.put(
					"apiKey", apiKey
				).build()
			).build());

		return jsonObject.toString();
	}

	private String _getOrderJSONString(URI uri) {
		JSONObject jsonObject = new JSONObject(
			HashMapBuilder.<String, Object>put(
				"currencyCode", "usd"
			).put(
				"orderItems",
				Collections.singletonList(
					HashMapBuilder.<String, Object>put(
						"finalPrice", 10
					).put(
						"finalPriceWithTaxAmount", 11
					).put(
						"name",
						HashMapBuilder.put(
							"en_US",
							() -> {
								String path = uri.getPath();

								return path.substring(
									path.lastIndexOf('/') + 1);
							}
						).build()
					).put(
						"quantity", 1
					).build())
			).put(
				"shippable", false
			).build());

		return jsonObject.toString();
	}

	private StripeResponse _getStripeResponse(StripeRequest stripeRequest) {
		URL url = stripeRequest.url();

		String path = url.getPath();

		Map<String, Object> params = stripeRequest.params();

		if (Objects.equals(path, "/v1/tax_rates")) {
			String displayName = String.valueOf(params.get("display_name"));

			if (Objects.equals(displayName, "1")) {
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
					"id", "txr_" + displayName
				).put(
					"object", "tax_rate"
				).build());

			return new StripeResponse(
				200, HttpHeaders.of(Collections.emptyMap()),
				jsonObject.toString());
		}

		String clientReferenceId = String.valueOf(
			params.get("client_reference_id"));

		HttpHeaders httpHeaders = stripeRequest.headers();

		_sessionAuthorizations.put(
			clientReferenceId, httpHeaders.allValues("Authorization"));

		JSONObject jsonObject = new JSONObject(
			HashMapBuilder.put(
				"id", "cs_" + clientReferenceId
			).put(
				"object", "checkout.session"
			).put(
				"status", "open"
			).put(
				"url", "https://checkout.stripe.com/" + clientReferenceId
			).build());

		return new StripeResponse(
			200, HttpHeaders.of(Collections.emptyMap()), jsonObject.toString());
	}

	private final AuthorizeRestController _authorizeRestController =
		new AuthorizeRestController() {

			@Override
			protected String get(String authorization, URI uri) {
				return _getOrderJSONString(uri);
			}

		};

	private final Jwt _jwt = Jwt.withTokenValue(
		"token"
	).header(
		"alg", "none"
	).subject(
		"subject"
	).build();
	private final CountDownLatch _pausedCountDownLatch = new CountDownLatch(1);
	private final CountDownLatch _resumeCountDownLatch = new CountDownLatch(1);
	private final Map<String, List<String>> _sessionAuthorizations =
		new ConcurrentHashMap<>();

}