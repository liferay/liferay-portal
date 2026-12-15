/**
 * SPDX-FileCopyrightText: (c) 2024 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.paypal;

import com.liferay.portal.kernel.util.HashMapBuilder;

import java.math.BigDecimal;

import java.util.Objects;

import org.apache.commons.lang3.exception.ExceptionUtils;
import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;

import org.json.JSONObject;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.util.UriComponents;
import org.springframework.web.util.UriComponentsBuilder;

/**
 * @author Brian I. Kim
 */
@RequestMapping("/refund")
@RestController
public class RefundRestController extends BaseRestController {

	@PostMapping
	public ResponseEntity<String> post(
		@AuthenticationPrincipal Jwt jwt, @RequestBody String json) {

		log(jwt, _log, json);

		String errorMessages = null;
		String paymentStatus = "4";
		String transactionCode = null;

		try {
			JSONObject jsonObject = new JSONObject(json);

			JSONObject commercePaymentEntryJSONObject =
				jsonObject.getJSONObject("commercePaymentEntry");

			JSONObject typeSettingsJSONObject = jsonObject.getJSONObject(
				"typeSettings");

			UriComponents uriComponents = UriComponentsBuilder.fromUriString(
				getPayPalURL(typeSettingsJSONObject.getString("mode"))
			).path(
				"/v2/payments/captures"
			).pathSegment(
				commercePaymentEntryJSONObject.getString("transactionCode"),
				"refund"
			).build();

			JSONObject refundResponseJSONObject = new JSONObject(
				post(
					new JSONObject(
					).put(
						"amount",
						new JSONObject(
						).put(
							"currency_code",
							commercePaymentEntryJSONObject.getString(
								"currencyCode")
						).put(
							"value",
							getPayPalValue(
								BigDecimal.valueOf(
									commercePaymentEntryJSONObject.getDouble(
										"amount")))
						)
					).toString(),
					HashMapBuilder.put(
						HttpHeaders.AUTHORIZATION,
						"Bearer " + getAuthorization(typeSettingsJSONObject)
					).put(
						"PayPal-Partner-Attribution-Id", "Liferay_SP_PPCP_API"
					).put(
						"Prefer", "return=representation"
					).build(),
					uriComponents.toUri()));

			if (Objects.equals(
					refundResponseJSONObject.getString("status"),
					"COMPLETED")) {

				paymentStatus = "17";
				transactionCode = refundResponseJSONObject.getString("id");
			}
		}
		catch (Exception exception) {
			errorMessages = ExceptionUtils.getStackTrace(exception);

			_log.error(errorMessages);
		}

		return new ResponseEntity<>(
			new JSONObject(
			).put(
				"errorMessages", errorMessages
			).put(
				"paymentStatus", paymentStatus
			).put(
				"transactionCode", transactionCode
			).toString(),
			HttpStatus.OK);
	}

	private static final Log _log = LogFactory.getLog(
		RefundRestController.class);

}