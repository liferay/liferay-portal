/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.adyen;

import com.adyen.model.checkout.CreateCheckoutSessionRequest;
import com.adyen.model.checkout.CreateCheckoutSessionResponse;
import com.adyen.service.checkout.PaymentsApi;

import com.liferay.portal.kernel.util.HashMapBuilder;

import java.net.URI;

import java.util.HashMap;
import java.util.Map;

import org.apache.commons.lang3.RandomStringUtils;

import org.json.JSONObject;

import org.junit.Assert;
import org.junit.Test;

import org.mockito.ArgumentMatchers;
import org.mockito.MockedConstruction;
import org.mockito.Mockito;

import org.springframework.security.oauth2.jwt.Jwt;

/**
 * @author Stefano Motta
 */
public class SetUpPaymentRestControllerTest {

	@Test
	public void testPost() throws Exception {
		Map<String, String> authorizations = new HashMap<>();
		Map<String, String> bodies = new HashMap<>();
		String headlessServerAuthorization =
			"Bearer " + RandomStringUtils.randomAlphanumeric(8);

		SetUpPaymentRestController setUpPaymentRestController =
			new SetUpPaymentRestController() {

				@Override
				protected String getHeadlessServerAuthorization() {
					return headlessServerAuthorization;
				}

				@Override
				protected String post(
					String authorization, String body, URI uri) {

					authorizations.put(uri.getPath(), authorization);
					bodies.put(uri.getPath(), body);

					return "{}";
				}

			};

		String hmacSignature = RandomStringUtils.randomAlphanumeric(8);
		Jwt jwt = Jwt.withTokenValue(
			RandomStringUtils.randomAlphanumeric(8)
		).header(
			"alg", "none"
		).subject(
			RandomStringUtils.randomNumeric(5)
		).build();
		String transactionCode = RandomStringUtils.randomAlphanumeric(8);
		String webhookPassword = RandomStringUtils.randomAlphanumeric(8);
		String webhookUserName = RandomStringUtils.randomAlphanumeric(8);

		CreateCheckoutSessionResponse createCheckoutSessionResponse =
			new CreateCheckoutSessionResponse();

		createCheckoutSessionResponse.setId(transactionCode);
		createCheckoutSessionResponse.setUrl(
			"https://" + RandomStringUtils.randomAlphabetic(8));

		try (MockedConstruction<PaymentsApi> mockedConstruction =
				Mockito.mockConstruction(
					PaymentsApi.class,
					(paymentsApi, context) -> Mockito.when(
						paymentsApi.sessions(
							ArgumentMatchers.any(
								CreateCheckoutSessionRequest.class))
					).thenReturn(
						createCheckoutSessionResponse
					))) {

			setUpPaymentRestController.post(
				jwt,
				new JSONObject(
					HashMapBuilder.<String, Object>put(
						"commercePaymentEntry",
						HashMapBuilder.<String, Object>put(
							"amount", 10
						).put(
							"callbackURL",
							"https://" + RandomStringUtils.randomAlphabetic(8)
						).put(
							"currencyCode", "USD"
						).put(
							"externalReferenceCode",
							RandomStringUtils.randomAlphanumeric(8)
						).build()
					).put(
						"typeSettings",
						HashMapBuilder.put(
							"apiKey", RandomStringUtils.randomAlphanumeric(8)
						).put(
							"environment", "TEST"
						).put(
							"hmacSignature", hmacSignature
						).put(
							"merchantAccount",
							RandomStringUtils.randomAlphanumeric(8)
						).put(
							"themeId", RandomStringUtils.randomAlphanumeric(8)
						).put(
							"webhookPassword", webhookPassword
						).put(
							"webhookUsername", webhookUserName
						).build()
					).build()
				).toString());
		}

		Assert.assertEquals(
			headlessServerAuthorization,
			authorizations.get("/o/c/n1a0adyenwebhooks"));

		JSONObject bodyJSONObject = new JSONObject(
			bodies.get("/o/c/n1a0adyenwebhooks"));

		Assert.assertEquals(
			transactionCode, bodyJSONObject.getString("externalReferenceCode"));
		Assert.assertEquals(
			hmacSignature, bodyJSONObject.getString("hmacSignature"));
		Assert.assertEquals(
			webhookPassword, bodyJSONObject.getString("webhookPassword"));
		Assert.assertEquals(
			webhookUserName, bodyJSONObject.getString("webhookUsername"));

		Assert.assertEquals(
			authorizations.toString(), 1, authorizations.size());
	}

}