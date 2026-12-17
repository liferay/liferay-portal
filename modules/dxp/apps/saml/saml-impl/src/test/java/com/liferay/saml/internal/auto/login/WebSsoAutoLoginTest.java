/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.saml.internal.auto.login;

import com.liferay.portal.kernel.cookies.CookiesManager;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.module.util.SystemBundleUtil;
import com.liferay.portal.kernel.service.UserLocalService;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.test.rule.LiferayUnitTestRule;
import com.liferay.saml.constants.SamlWebKeys;
import com.liferay.saml.persistence.model.SamlIdpSsoSession;
import com.liferay.saml.persistence.service.SamlIdpSsoSessionLocalService;
import com.liferay.saml.runtime.configuration.SamlProviderConfigurationHelper;
import com.liferay.saml.util.SamlIdpSsoSessionKeyUtil;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

import org.mockito.Mockito;

import org.osgi.framework.BundleContext;
import org.osgi.framework.ServiceRegistration;

/**
 * @author Pedro Victor Silvestre
 */
public class WebSsoAutoLoginTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Before
	public void setUp() {
		BundleContext bundleContext = SystemBundleUtil.getBundleContext();

		_cookiesManagerServiceRegistration = bundleContext.registerService(
			CookiesManager.class, _cookiesManager, null);

		Mockito.when(
			_samlProviderConfigurationHelper.isEnabled()
		).thenReturn(
			true
		);

		ReflectionTestUtil.setFieldValue(
			_webSsoAutoLogin, "_samlIdpSsoSessionLocalService",
			_samlIdpSsoSessionLocalService);
		ReflectionTestUtil.setFieldValue(
			_webSsoAutoLogin, "_samlProviderConfigurationHelper",
			_samlProviderConfigurationHelper);
		ReflectionTestUtil.setFieldValue(
			_webSsoAutoLogin, "_userLocalService", _userLocalService);
	}

	@After
	public void tearDown() {
		_cookiesManagerServiceRegistration.unregister();
	}

	@Test
	public void testDoLogin() throws Exception {
		SamlIdpSsoSession samlIdpSsoSession = Mockito.mock(
			SamlIdpSsoSession.class);

		User user = Mockito.mock(User.class);

		long userId = RandomTestUtil.randomLong();

		Mockito.when(
			user.getUserId()
		).thenReturn(
			userId
		);

		Mockito.when(
			_userLocalService.fetchUserById(userId)
		).thenReturn(
			user
		);

		Mockito.when(
			samlIdpSsoSession.getUserId()
		).thenReturn(
			userId
		);

		String samlSsoSessionId = RandomTestUtil.randomString();

		String samlIdpSsoSessionKey =
			SamlIdpSsoSessionKeyUtil.getSamlIdpSsoSessionKey(samlSsoSessionId);

		Mockito.when(
			_samlIdpSsoSessionLocalService.fetchSamlIdpSso(samlIdpSsoSessionKey)
		).thenReturn(
			samlIdpSsoSession
		);

		String[] credentials = _login(samlSsoSessionId);

		Assert.assertEquals(String.valueOf(userId), credentials[0]);

		Assert.assertNull(_login(samlIdpSsoSessionKey));
	}

	private String[] _login(String samlSsoSessionId) throws Exception {
		HttpServletRequest httpServletRequest = Mockito.mock(
			HttpServletRequest.class);

		Mockito.when(
			_cookiesManager.getCookieValue(
				SamlWebKeys.SAML_SSO_SESSION_ID, httpServletRequest)
		).thenReturn(
			samlSsoSessionId
		);

		return _webSsoAutoLogin.doLogin(
			httpServletRequest, Mockito.mock(HttpServletResponse.class));
	}

	private final CookiesManager _cookiesManager = Mockito.mock(
		CookiesManager.class);
	private ServiceRegistration<CookiesManager>
		_cookiesManagerServiceRegistration;
	private final SamlIdpSsoSessionLocalService _samlIdpSsoSessionLocalService =
		Mockito.mock(SamlIdpSsoSessionLocalService.class);
	private final SamlProviderConfigurationHelper
		_samlProviderConfigurationHelper = Mockito.mock(
			SamlProviderConfigurationHelper.class);
	private final UserLocalService _userLocalService = Mockito.mock(
		UserLocalService.class);
	private final WebSsoAutoLogin _webSsoAutoLogin = new WebSsoAutoLogin();

}