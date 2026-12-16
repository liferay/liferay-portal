/**
 * SPDX-FileCopyrightText: (c) 2024 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.stripe;

import com.liferay.client.extension.util.spring.boot.BaseRestController;

import com.stripe.model.tax.Calculation;
import com.stripe.net.RequestOptions;
import com.stripe.param.tax.CalculationCreateParams;

import java.math.BigDecimal;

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
 * @author Ivica Cardic
 */
@RequestMapping("/calculate-tax")
@RestController
public class CalculateTaxRestController extends BaseRestController {

	@PostMapping
	public ResponseEntity<String> post(
		@AuthenticationPrincipal Jwt jwt, @RequestBody String json) {

		log(jwt, _log, json);

		String errorMessages = null;
		BigDecimal taxValue = null;

		try {
			JSONObject jsonObject = new JSONObject(json);

			JSONObject typeSettingsJSONObject = jsonObject.getJSONObject(
				"typeSettings");

			Calculation calculation = _createCalculation(
				jsonObject.getJSONObject("commerceTaxCalculateRequest"),
				RequestOptions.builder(
				).setApiKey(
					typeSettingsJSONObject.getString("apiKey")
				).build());

			taxValue = BigDecimal.valueOf(calculation.getTaxAmountExclusive());
		}
		catch (Exception exception) {
			errorMessages = ExceptionUtils.getStackTrace(exception);

			_log.error(errorMessages);
		}

		return new ResponseEntity<>(
			new JSONObject(
			).put(
				"amount", taxValue
			).put(
				"errorMessages", errorMessages
			).toString(),
			HttpStatus.OK);
	}

	private Calculation _createCalculation(
			JSONObject jsonObject, RequestOptions requestOptions)
		throws Exception {

		CalculationCreateParams params = CalculationCreateParams.builder(
		).addLineItem(
			_getLineItem(jsonObject)
		).setCurrency(
			jsonObject.getString("currencyCode")
		).setCustomerDetails(
			CalculationCreateParams.CustomerDetails.builder(
			).setAddress(
				_getCustomerDetailsAddress(
					jsonObject.getJSONObject("shippingAddress"))
			).setAddressSource(
				CalculationCreateParams.CustomerDetails.AddressSource.SHIPPING
			).build()
		).build();

		return Calculation.create(params, requestOptions);
	}

	private CalculationCreateParams.CustomerDetails.Address
		_getCustomerDetailsAddress(JSONObject jsonObject) {

		return CalculationCreateParams.CustomerDetails.Address.builder(
		).setCity(
			jsonObject.getString("city")
		).setCountry(
			jsonObject.getString("countryISOCode")
		).setLine1(
			jsonObject.getString("street1")
		).setPostalCode(
			jsonObject.getString("zip")
		).setState(
			jsonObject.getString("regionISOCode")
		).build();
	}

	private CalculationCreateParams.LineItem _getLineItem(
		JSONObject jsonObject) {

		return CalculationCreateParams.LineItem.builder(
		).setAmount(
			jsonObject.getLong("price")
		).setReference(
			"L1"
		).setTaxBehavior(
			CalculationCreateParams.LineItem.TaxBehavior.EXCLUSIVE
		).setTaxCode(
			_getTaxCode(jsonObject)
		).build();
	}

	private String _getTaxCode(JSONObject jsonObject) {
		if (jsonObject.has("taxCode")) {
			return jsonObject.getString("taxCode");
		}

		return null;
	}

	private static final Log _log = LogFactory.getLog(
		CalculateTaxRestController.class);

}