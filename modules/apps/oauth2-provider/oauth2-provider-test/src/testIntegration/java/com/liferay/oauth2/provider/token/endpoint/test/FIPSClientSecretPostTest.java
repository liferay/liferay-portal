/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.oauth2.provider.token.endpoint.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.oauth2.provider.internal.test.ClientPasswordClientAuthentication;
import com.liferay.oauth2.provider.internal.test.PasswordAuthorizationGrant;
import com.liferay.oauth2.provider.model.OAuth2Application;
import com.liferay.oauth2.provider.service.OAuth2ApplicationLocalService;
import com.liferay.petra.lang.SafeCloseable;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.security.pwd.PasswordEncryptorUtil;
import com.liferay.portal.kernel.test.util.PropsValuesTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.util.PropsValues;
import com.liferay.portal.test.rule.Inject;

import jakarta.ws.rs.core.Response;

import org.junit.Assert;
import org.junit.Test;
import org.junit.runner.RunWith;

import org.osgi.framework.BundleActivator;

/**
 * @author Christopher Kian
 */
@RunWith(Arquillian.class)
public class FIPSClientSecretPostTest extends BaseTokenEndpointTestCase {

	@Test
	public void test() throws Exception {
		try (SafeCloseable safeCloseable =
				PropsValuesTestUtil.swapWithSafeCloseable(
					"FIPS_ENABLED", true)) {

			Response response = _getTokenResponse(
				RandomTestUtil.randomString());

			Assert.assertEquals(401, response.getStatus());

			OAuth2Application oAuth2Application =
				_oAuth2ApplicationLocalService.getOAuth2Application(
					TestPropsValues.getCompanyId(), TEST_CLIENT_ID_1);

			Assert.assertEquals(
				CLIENT_SECRET, oAuth2Application.getClientSecret());

			response = _getTokenResponse(CLIENT_SECRET);

			Assert.assertEquals(200, response.getStatus());

			oAuth2Application =
				_oAuth2ApplicationLocalService.getOAuth2Application(
					TestPropsValues.getCompanyId(), TEST_CLIENT_ID_1);

			Assert.assertEquals(
				"PBKDF2WithHmacSHA256/256/600000",
				PasswordEncryptorUtil.getEncryptedPasswordAlgorithmSettings(
					oAuth2Application.getClientSecret()));

			response = _getTokenResponse(RandomTestUtil.randomString());

			Assert.assertEquals(401, response.getStatus());

			response = _getTokenResponse(CLIENT_SECRET);

			Assert.assertEquals(200, response.getStatus());
		}

		Response response = _getTokenResponse(CLIENT_SECRET);

		Assert.assertEquals(200, response.getStatus());
	}

	@Override
	protected BundleActivator getBundleActivator() {
		return new TestPreparatorBundleActivator() {
		};
	}

	private Response _getTokenResponse(String clientSecret) throws Exception {
		User user = UserTestUtil.getAdminUser(TestPropsValues.getCompanyId());

		return getTokenResponse(
			new PasswordAuthorizationGrant(
				user.getEmailAddress(), PropsValues.DEFAULT_ADMIN_PASSWORD),
			new ClientPasswordClientAuthentication(
				TEST_CLIENT_ID_1, clientSecret));
	}

	@Inject
	private OAuth2ApplicationLocalService _oAuth2ApplicationLocalService;

}