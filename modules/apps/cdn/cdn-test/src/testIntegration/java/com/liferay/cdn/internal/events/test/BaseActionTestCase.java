/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.cdn.internal.events.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.petra.function.UnsafeConsumer;
import com.liferay.petra.lang.SafeCloseable;
import com.liferay.portal.configuration.test.util.CompanyConfigurationTemporarySwapper;
import com.liferay.portal.kernel.cookies.constants.CookiesConstants;
import com.liferay.portal.kernel.events.Action;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.FeatureFlagTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.util.HashMapDictionaryBuilder;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;

import jakarta.servlet.http.Cookie;

import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

/**
 * @author Gianmarco Brunialti Masera
 */
@RunWith(Arquillian.class)
public abstract class BaseActionTestCase {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new LiferayIntegrationTestRule();

	@Before
	public void setUp() throws Exception {
		_companyConfigurationTemporarySwapper =
			_createCompanyConfigurationTemporarySwapper(true);
	}

	@After
	public void tearDown() throws Exception {
		_companyConfigurationTemporarySwapper.close();
	}

	@Test
	@TestInfo("LPD-115501")
	public void testRun() throws Exception {
		_testRunWhenCDNIsDisabled();
		_testRunWhenFeatureFlagIsDisabled();
	}

	protected void assertCookie(Cookie cookie) {
		Assert.assertEquals("Lax", cookie.getAttribute("SameSite"));
		Assert.assertEquals(-1, cookie.getMaxAge());
		Assert.assertEquals("/", cookie.getPath());
		Assert.assertEquals("true", cookie.getValue());
		Assert.assertTrue(cookie.isHttpOnly());
	}

	protected abstract Action getAction();

	protected void testRun(
			boolean signedIn, UnsafeConsumer<Cookie, Exception> unsafeConsumer,
			String value)
		throws Exception {

		MockHttpServletRequest mockHttpServletRequest =
			new MockHttpServletRequest();

		mockHttpServletRequest.setAttribute(
			WebKeys.COMPANY_ID, TestPropsValues.getCompanyId());

		if (signedIn) {
			mockHttpServletRequest.setAttribute(
				WebKeys.USER_ID, TestPropsValues.getUserId());
		}

		if (value != null) {
			mockHttpServletRequest.setCookies(
				new Cookie(CookiesConstants.NAME_SIGNED_IN, value));
		}

		MockHttpServletResponse mockHttpServletResponse =
			new MockHttpServletResponse();

		Action action = getAction();

		action.run(mockHttpServletRequest, mockHttpServletResponse);

		unsafeConsumer.accept(
			mockHttpServletResponse.getCookie(CookiesConstants.NAME_SIGNED_IN));
	}

	protected abstract void testRunWithoutResponseCookie() throws Exception;

	private CompanyConfigurationTemporarySwapper
			_createCompanyConfigurationTemporarySwapper(boolean enabled)
		throws Exception {

		return new CompanyConfigurationTemporarySwapper(
			TestPropsValues.getCompanyId(),
			"com.liferay.cdn.configuration.CDNConfiguration",
			HashMapDictionaryBuilder.<String, Object>put(
				"enabled", enabled
			).put(
				"providerKey", "webhook"
			).build());
	}

	private void _testRunWhenCDNIsDisabled() throws Exception {
		try (CompanyConfigurationTemporarySwapper
				companyConfigurationTemporarySwapper =
					_createCompanyConfigurationTemporarySwapper(false)) {

			testRunWithoutResponseCookie();
		}
	}

	private void _testRunWhenFeatureFlagIsDisabled() throws Exception {
		try (SafeCloseable safeCloseable =
				FeatureFlagTestUtil.setFeatureFlagsWithSafeCloseable(
					false, "LPD-107638")) {

			testRunWithoutResponseCookie();
		}
	}

	private CompanyConfigurationTemporarySwapper
		_companyConfigurationTemporarySwapper;

}