/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.adyen;

import com.adyen.model.RequestOptions;
import com.adyen.model.checkout.SessionResultResponse;
import com.adyen.service.checkout.PaymentsApi;

import com.liferay.portal.kernel.util.HashMapBuilder;

import java.net.URI;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

import org.apache.commons.lang3.RandomStringUtils;

import org.json.JSONObject;

import org.junit.Assert;
import org.junit.Test;

import org.mockito.ArgumentMatchers;
import org.mockito.MockedConstruction;
import org.mockito.Mockito;

import org.springframework.http.ResponseEntity;
import org.springframework.security.oauth2.jwt.Jwt;

/**
 * @author Stefano Motta
 */
public class AuthorizeRestControllerTest {

	@Test
	public void testPost() throws Exception {
		Map<String, String> authorizations = new HashMap<>();
		String headlessServerAuthorization =
			"Bearer " + RandomStringUtils.randomAlphanumeric(8);

		AuthorizeRestController authorizeRestController =
			new AuthorizeRestController() {

				@Override
				protected String delete(
					String authorization, String body, URI uri) {

					authorizations.put(uri.getPath(), authorization);

					return null;
				}

				@Override
				protected String getHeadlessServerAuthorization() {
					return headlessServerAuthorization;
				}

			};

		String id = RandomStringUtils.randomAlphanumeric(8);
		Jwt jwt = Jwt.withTokenValue(
			RandomStringUtils.randomAlphanumeric(8)
		).header(
			"alg", "none"
		).subject(
			RandomStringUtils.randomNumeric(5)
		).build();
		ResponseEntity<String> responseEntity = null;

		SessionResultResponse sessionResultResponse =
			new SessionResultResponse();

		sessionResultResponse.setStatus(
			SessionResultResponse.StatusEnum.CANCELED);

		try (MockedConstruction<PaymentsApi> mockedConstruction =
				Mockito.mockConstruction(
					PaymentsApi.class,
					(paymentsApi, context) -> Mockito.when(
						paymentsApi.getResultOfPaymentSession(
							ArgumentMatchers.anyString(),
							ArgumentMatchers.anyString(),
							ArgumentMatchers.<RequestOptions>isNull())
					).thenReturn(
						sessionResultResponse
					))) {

			responseEntity = authorizeRestController.post(
				jwt,
				new JSONObject(
					HashMapBuilder.<String, Object>put(
						"commercePaymentEntry",
						HashMapBuilder.put(
							"payload",
							new JSONObject(
								Collections.singletonMap("id", id)
							).toString()
						).put(
							"transactionCode",
							RandomStringUtils.randomAlphanumeric(8)
						).build()
					).put(
						"httpServletRequestParameterMap",
						Collections.singletonMap(
							"sessionResult",
							Collections.singletonList(
								RandomStringUtils.randomAlphanumeric(8)))
					).put(
						"typeSettings",
						HashMapBuilder.put(
							"apiKey", RandomStringUtils.randomAlphanumeric(8)
						).put(
							"environment", "TEST"
						).build()
					).build()
				).toString());
		}

		JSONObject responseJSONObject = new JSONObject(
			responseEntity.getBody());

		Assert.assertEquals("8", responseJSONObject.getString("paymentStatus"));

		Assert.assertEquals(
			headlessServerAuthorization,
			authorizations.get(
				"/o/c/n1a0adyenwebhooks/by-external-reference-code/" + id));

		Assert.assertEquals(
			authorizations.toString(), 1, authorizations.size());
	}

}