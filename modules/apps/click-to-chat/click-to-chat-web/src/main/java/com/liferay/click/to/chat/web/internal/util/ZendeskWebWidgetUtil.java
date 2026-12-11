/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.click.to.chat.web.internal.util;

import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.json.JSONUtil;
import com.liferay.portal.kernel.model.User;

import java.nio.charset.StandardCharsets;

import java.security.GeneralSecurityException;

import java.util.Base64;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

/**
 * @author Jonathan McCann
 */
public class ZendeskWebWidgetUtil {

	public static String getJWT(
			String chatProviderKeyId, String chatProviderSecretKey, User user)
		throws GeneralSecurityException {

		Mac mac = Mac.getInstance(_ALGORITHM);

		String headerJSON = JSONUtil.put(
			"alg", "HS256"
		).put(
			"kid", chatProviderKeyId
		).put(
			"typ", "JWT"
		).toString();

		String payloadJSON = JSONUtil.put(
			"email", user.getEmailAddress()
		).put(
			"external_id", String.valueOf(user.getUserId())
		).put(
			"name", user.getFullName()
		).put(
			"scope", "user"
		).toString();

		String signingInput =
			_encode(headerJSON.getBytes(StandardCharsets.UTF_8)) +
				StringPool.PERIOD +
					_encode(payloadJSON.getBytes(StandardCharsets.UTF_8));

		byte[] chatProviderSecretKeyBytes = chatProviderSecretKey.getBytes(
			StandardCharsets.UTF_8);

		mac.init(new SecretKeySpec(chatProviderSecretKeyBytes, _ALGORITHM));

		String signature = _encode(
			mac.doFinal(signingInput.getBytes(StandardCharsets.UTF_8)));

		return signingInput + StringPool.PERIOD + signature;
	}

	private static String _encode(byte[] bytes) {
		Base64.Encoder base64Encoder = Base64.getUrlEncoder();

		Base64.Encoder encoder = base64Encoder.withoutPadding();

		return encoder.encodeToString(bytes);
	}

	private static final String _ALGORITHM = "HmacSHA256";

}