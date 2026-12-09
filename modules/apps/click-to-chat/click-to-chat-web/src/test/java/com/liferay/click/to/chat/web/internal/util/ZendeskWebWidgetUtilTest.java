/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.click.to.chat.web.internal.util;

import com.liferay.petra.string.CharPool;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.json.JSONFactoryImpl;
import com.liferay.portal.kernel.json.JSONFactoryUtil;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.test.rule.LiferayUnitTestRule;

import java.nio.charset.StandardCharsets;

import java.util.Arrays;
import java.util.Base64;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

import org.mockito.Mockito;

/**
 * @author Jonathan McCann
 */
public class ZendeskWebWidgetUtilTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Before
	public void setUp() {
		JSONFactoryUtil jsonFactoryUtil = new JSONFactoryUtil();

		jsonFactoryUtil.setJSONFactory(new JSONFactoryImpl());
	}

	@Test
	public void testGetJWT() throws Exception {
		User user = Mockito.mock(User.class);

		String emailAddress = RandomTestUtil.randomString();

		Mockito.when(
			user.getEmailAddress()
		).thenReturn(
			emailAddress
		);

		String fullName = RandomTestUtil.randomString();

		Mockito.when(
			user.getFullName()
		).thenReturn(
			fullName
		);

		long userId = RandomTestUtil.randomLong();

		Mockito.when(
			user.getUserId()
		).thenReturn(
			userId
		);

		String chatProviderKeyId = RandomTestUtil.randomString();
		String chatProviderSecretKey = RandomTestUtil.randomString();

		String jwt = ZendeskWebWidgetUtil.getJWT(
			chatProviderKeyId, chatProviderSecretKey, user);

		Assert.assertFalse(jwt.contains(StringPool.EQUAL));

		String[] parts = StringUtil.split(jwt, CharPool.PERIOD);

		Assert.assertEquals(Arrays.toString(parts), 3, parts.length);

		Base64.Decoder decoder = Base64.getUrlDecoder();

		JSONObject headerJSONObject = JSONFactoryUtil.createJSONObject(
			new String(decoder.decode(parts[0]), StandardCharsets.UTF_8));

		Assert.assertEquals("HS256", headerJSONObject.getString("alg"));
		Assert.assertEquals(
			chatProviderKeyId, headerJSONObject.getString("kid"));
		Assert.assertEquals("JWT", headerJSONObject.getString("typ"));

		JSONObject payloadJSONObject = JSONFactoryUtil.createJSONObject(
			new String(decoder.decode(parts[1]), StandardCharsets.UTF_8));

		Assert.assertEquals(emailAddress, payloadJSONObject.getString("email"));
		Assert.assertEquals(
			String.valueOf(userId), payloadJSONObject.getString("external_id"));
		Assert.assertEquals(fullName, payloadJSONObject.getString("name"));
		Assert.assertEquals("user", payloadJSONObject.getString("scope"));

		Mac mac = Mac.getInstance("HmacSHA256");

		mac.init(
			new SecretKeySpec(
				chatProviderSecretKey.getBytes(StandardCharsets.UTF_8),
				"HmacSHA256"));

		String signingInput = parts[0] + StringPool.PERIOD + parts[1];

		Assert.assertArrayEquals(
			mac.doFinal(signingInput.getBytes(StandardCharsets.UTF_8)),
			decoder.decode(parts[2]));
	}

}