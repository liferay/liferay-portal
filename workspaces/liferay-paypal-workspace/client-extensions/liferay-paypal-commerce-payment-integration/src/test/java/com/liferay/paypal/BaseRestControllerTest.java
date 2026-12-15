/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.paypal;

import com.liferay.client.extension.util.spring.boot3.client.LiferayOAuth2AccessTokenManager;
import com.liferay.portal.kernel.util.ArrayUtil;

import java.io.InputStream;

import java.lang.reflect.Field;

import java.math.BigDecimal;

import java.util.ArrayList;
import java.util.List;
import java.util.Properties;

import org.apache.commons.lang3.RandomStringUtils;
import org.apache.commons.lang3.StringUtils;

import org.junit.Assert;
import org.junit.Test;

/**
 * @author Stefano Motta
 */
public class BaseRestControllerTest {

	@Test
	public void testGetHeadlessServerAuthorization() throws Exception {
		BaseRestController baseRestController = new BaseRestController();

		String authorization =
			"Bearer " + RandomStringUtils.randomAlphanumeric(8);
		List<String> externalReferenceCodes = new ArrayList<>();

		LiferayOAuth2AccessTokenManager liferayOAuth2AccessTokenManager =
			new LiferayOAuth2AccessTokenManager() {

				@Override
				public String getAuthorization(String externalReferenceCode) {
					externalReferenceCodes.add(externalReferenceCode);

					return authorization;
				}

			};

		Field field = BaseRestController.class.getDeclaredField(
			"_liferayOAuth2AccessTokenManager");

		field.setAccessible(true);

		field.set(baseRestController, liferayOAuth2AccessTokenManager);

		Assert.assertEquals(
			authorization, baseRestController.getHeadlessServerAuthorization());

		Properties properties = new Properties();

		try (InputStream inputStream =
				BaseRestControllerTest.class.getResourceAsStream(
					"/application-default.properties")) {

			properties.load(inputStream);
		}

		String[] configuredExternalReferenceCodes = StringUtils.split(
			properties.getProperty(
				"liferay.oauth.application.external.reference.codes"),
			',');

		Assert.assertTrue(
			ArrayUtil.contains(
				configuredExternalReferenceCodes,
				externalReferenceCodes.get(0)));

		Assert.assertEquals(
			externalReferenceCodes.toString(), 1,
			externalReferenceCodes.size());
	}

	@Test
	public void testGetPayPalValue() {
		BaseRestController baseRestController = new BaseRestController();

		Assert.assertEquals(
			"12.00", baseRestController.getPayPalValue(new BigDecimal("12")));
		Assert.assertEquals(
			"12.50", baseRestController.getPayPalValue(new BigDecimal("12.5")));
		Assert.assertEquals(
			"12.52",
			baseRestController.getPayPalValue(new BigDecimal("12.515")));
	}

}