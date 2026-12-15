/**
 * SPDX-FileCopyrightText: (c) 2024 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.paypal;

import com.liferay.client.extension.util.spring.boot3.client.LiferayOAuth2AccessTokenManager;
import com.liferay.portal.kernel.util.HashMapBuilder;

import java.math.BigDecimal;
import java.math.RoundingMode;

import org.apache.tomcat.util.codec.binary.Base64;

import org.json.JSONObject;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.web.util.UriComponents;
import org.springframework.web.util.UriComponentsBuilder;

/**
 * @author Raymond Augé
 * @author Gregory Amerson
 * @author Brian Wing Shun Chan
 */
public class BaseRestController
	extends com.liferay.client.extension.util.spring.boot3.BaseRestController {

	protected String getAuthorization(JSONObject jsonObject) {
		UriComponents uriComponents = UriComponentsBuilder.fromUriString(
			getPayPalURL(jsonObject.getString("mode"))
		).path(
			"/v1/oauth2/token"
		).build();

		JSONObject authorizationRequestJSONObject = new JSONObject(
			post(
				"grant_type=client_credentials",
				HashMapBuilder.put(
					HttpHeaders.AUTHORIZATION,
					() -> {
						String authorization =
							jsonObject.getString("clientId") + ":" +
								jsonObject.getString("clientSecret");

						return "Basic " +
							Base64.encodeBase64String(authorization.getBytes());
					}
				).put(
					HttpHeaders.CONTENT_TYPE,
					MediaType.APPLICATION_FORM_URLENCODED_VALUE
				).build(),
				uriComponents.toUri()));

		return authorizationRequestJSONObject.getString("access_token");
	}

	protected String getHeadlessServerAuthorization() {
		return _liferayOAuth2AccessTokenManager.getAuthorization(
			"liferay-paypal-commerce-payment-integration-oahs");
	}

	protected String getPayPalURL(String mode) {
		if (mode.equals("live")) {
			return "https://api-m.paypal.com";
		}

		return "https://api-m.sandbox.paypal.com";
	}

	protected String getPayPalValue(BigDecimal value) {
		BigDecimal payPalValue = value.setScale(2, RoundingMode.HALF_EVEN);

		return payPalValue.toPlainString();
	}

	@Autowired
	private LiferayOAuth2AccessTokenManager _liferayOAuth2AccessTokenManager;

}