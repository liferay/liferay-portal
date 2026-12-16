/**
 * SPDX-FileCopyrightText: (c) 2024 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.stripe;

import com.liferay.client.extension.util.spring.boot3.BaseRestController;

import com.stripe.model.checkout.Session;
import com.stripe.net.RequestOptions;

import java.math.BigDecimal;

import java.util.Objects;

import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.exception.ExceptionUtils;
import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;

import org.json.JSONObject;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * @author Crescenzo Rega
 */
@RequestMapping("/capture")
@RestController
public class CaptureRestController extends BaseRestController {

	@PostMapping
	public ResponseEntity<String> post(
		@AuthenticationPrincipal Jwt jwt, @RequestBody String json) {

		log(jwt, _log, json);

		String errorMessages = null;
		String paymentStatus = "4";

		try {
			JSONObject jsonObject = new JSONObject(json);

			JSONObject typeSettingsJSONObject = jsonObject.getJSONObject(
				"typeSettings");

			JSONObject commercePaymentEntryJSONObject =
				jsonObject.getJSONObject("commercePaymentEntry");

			Session session = Session.retrieve(
				commercePaymentEntryJSONObject.getString("transactionCode"),
				RequestOptions.builder(
				).setApiKey(
					typeSettingsJSONObject.getString("apiKey")
				).build());

			BigDecimal amount = commercePaymentEntryJSONObject.getBigDecimal(
				"amount");

			BigDecimal maxAmountTotal = amount.multiply(
				BigDecimal.valueOf(100));

			if (Objects.equals(
					session.getClientReferenceId(),
					String.valueOf(
						commercePaymentEntryJSONObject.getLong(
							"commercePaymentEntryId"))) &&
				StringUtils.equalsIgnoreCase(
					session.getCurrency(),
					commercePaymentEntryJSONObject.getString("currencyCode")) &&
				(session.getAmountTotal() <= maxAmountTotal.longValue()) &&
				Objects.equals(session.getPaymentStatus(), "paid")) {

				paymentStatus = "0";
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
				"redirectURL", ""
			).toString(),
			HttpStatus.OK);
	}

	private static final Log _log = LogFactory.getLog(
		CaptureRestController.class);

}