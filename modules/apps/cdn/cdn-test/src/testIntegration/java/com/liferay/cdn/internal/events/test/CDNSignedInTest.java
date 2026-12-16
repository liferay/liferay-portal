/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.cdn.internal.events.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.layout.test.util.LayoutTestUtil;
import com.liferay.petra.string.StringBundler;
import com.liferay.portal.configuration.test.util.CompanyConfigurationTemporarySwapper;
import com.liferay.portal.kernel.cookies.constants.CookiesConstants;
import com.liferay.portal.kernel.events.Action;
import com.liferay.portal.kernel.events.LifecycleAction;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.rule.DeleteAfterTestRun;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.util.Base64;
import com.liferay.portal.kernel.util.HashMapDictionaryBuilder;
import com.liferay.portal.kernel.util.Http;
import com.liferay.portal.kernel.util.PortalUtil;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.portal.kernel.workflow.WorkflowConstants;
import com.liferay.portal.test.rule.FeatureFlag;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;

import jakarta.servlet.http.Cookie;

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
public class CDNSignedInTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new LiferayIntegrationTestRule();

	@Before
	public void setUp() throws Exception {
		_group = GroupTestUtil.addGroup();

		_layout = LayoutTestUtil.addTypeContentPublishedLayout(
			_group, RandomTestUtil.randomString(),
			WorkflowConstants.STATUS_APPROVED);
	}

	@FeatureFlag("LPD-107638")
	@Test
	@TestInfo("LPD-115501")
	public void testLoginPostAction() throws Exception {
		try (CompanyConfigurationTemporarySwapper
				companyConfigurationTemporarySwapper =
					_getCompanyConfigurationTemporarySwapper(true)) {

			_assertCookie(_getCookie(_loginPostAction, false, null));

			_assertCookie(
				_getCookie(
					_loginPostAction, false, RandomTestUtil.randomString()));

			Assert.assertNull(_getCookie(_loginPostAction, false, "true"));
		}
	}

	@FeatureFlag("LPD-107638")
	@Test
	@TestInfo("LPD-115501")
	public void testLogoutPostAction() throws Exception {
		try (CompanyConfigurationTemporarySwapper
				companyConfigurationTemporarySwapper =
					_getCompanyConfigurationTemporarySwapper(true)) {

			Cookie cookie = _getCookie(_logoutPostAction, false, "true");

			Assert.assertEquals(0, cookie.getMaxAge());
			Assert.assertEquals("/", cookie.getPath());

			Assert.assertNull(_getCookie(_logoutPostAction, false, null));
		}
	}

	@FeatureFlag("LPD-107638")
	@Test
	@TestInfo("LPD-115501")
	public void testServicePreAction() throws Exception {
		try (CompanyConfigurationTemporarySwapper
				companyConfigurationTemporarySwapper =
					_getCompanyConfigurationTemporarySwapper(true)) {

			Assert.assertNull(_getSetCookie(false, null));

			String setCookie = _getSetCookie(false, "true");

			Assert.assertTrue(
				setCookie,
				setCookie.contains(CookiesConstants.NAME_SIGNED_IN + "=;"));
			Assert.assertTrue(setCookie, setCookie.contains("Max-Age=0"));
			Assert.assertTrue(setCookie, setCookie.contains("Path=/"));

			_assertCookie(_getCookie(_servicePreAction, true, null));

			Assert.assertNull(_getCookie(_servicePreAction, true, "true"));

			try (CompanyConfigurationTemporarySwapper
					basicAuthCompanyConfigurationTemporarySwapper =
						new CompanyConfigurationTemporarySwapper(
							_companyId,
							"com.liferay.portal.security.auto.login.basic." +
								"auth.header",
							HashMapDictionaryBuilder.<String, Object>put(
								"enabled", true
							).build())) {

				setCookie = _getSetCookie(true, null);

				Assert.assertTrue(
					setCookie,
					setCookie.contains(
						CookiesConstants.NAME_SIGNED_IN + "=true"));
				Assert.assertTrue(setCookie, setCookie.contains("HttpOnly"));
				Assert.assertTrue(
					setCookie, setCookie.contains("SameSite=Lax"));

				Assert.assertNull(_getSetCookie(true, "true"));
			}
		}
	}

	@FeatureFlag("LPD-107638")
	@Test
	@TestInfo("LPD-115501")
	public void testWhenCDNIsDisabled() throws Exception {
		try (CompanyConfigurationTemporarySwapper
				companyConfigurationTemporarySwapper =
					_getCompanyConfigurationTemporarySwapper(false)) {

			_assertNoCookies();
		}
	}

	@FeatureFlag(enable = false, value = "LPD-107638")
	@Test
	@TestInfo("LPD-115501")
	public void testWhenFeatureFlagIsDisabled() throws Exception {
		try (CompanyConfigurationTemporarySwapper
				companyConfigurationTemporarySwapper =
					_getCompanyConfigurationTemporarySwapper(true)) {

			_assertNoCookies();
		}
	}

	private void _assertCookie(Cookie cookie) {
		Assert.assertTrue(cookie.isHttpOnly());
		Assert.assertEquals(-1, cookie.getMaxAge());
		Assert.assertEquals("/", cookie.getPath());
		Assert.assertEquals("Lax", cookie.getAttribute("SameSite"));
		Assert.assertEquals("true", cookie.getValue());
	}

	private void _assertNoCookies() throws Exception {
		Assert.assertNull(_getSetCookie(false, "true"));
		Assert.assertNull(_getCookie(_loginPostAction, false, null));
		Assert.assertNull(_getCookie(_logoutPostAction, false, "true"));
		Assert.assertNull(_getCookie(_servicePreAction, true, null));
	}

	private CompanyConfigurationTemporarySwapper
			_getCompanyConfigurationTemporarySwapper(boolean enabled)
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

	private Cookie _getCookie(Action action, boolean signedIn, String value)
		throws Exception {

		MockHttpServletRequest mockHttpServletRequest =
			new MockHttpServletRequest();

		mockHttpServletRequest.setAttribute(
			WebKeys.COMPANY_ID, TestPropsValues.getCompanyId());

		if (value != null) {
			mockHttpServletRequest.setCookies(
				new Cookie(CookiesConstants.NAME_SIGNED_IN, value));
		}

		if (signedIn) {
			mockHttpServletRequest.setAttribute(
				WebKeys.USER_ID, TestPropsValues.getUserId());
		}

		MockHttpServletResponse mockHttpServletResponse =
			new MockHttpServletResponse();

		action.run(mockHttpServletRequest, mockHttpServletResponse);

		return mockHttpServletResponse.getCookie(
			CookiesConstants.NAME_SIGNED_IN);
	}

	private String _getSetCookie(boolean signedIn, String value)
		throws Exception {

		Http.Options options = new Http.Options();

		options.setCookieSpec(Http.CookieSpec.IGNORE_COOKIES);
		options.setFollowRedirects(false);
		options.setLocation(
			StringBundler.concat(
				"http://localhost:", PortalUtil.getPortalServerPort(false),
				"/web", _group.getFriendlyURL(), _layout.getFriendlyURL()));

		if (signedIn) {
			options.addHeader(
				"Authorization",
				"Basic " + Base64.encode("test@liferay.com:test".getBytes()));
		}

		if (value != null) {
			options.addHeader(
				"Cookie", CookiesConstants.NAME_SIGNED_IN + "=" + value);
		}

		_http.URLtoString(options);

		Http.Response response = options.getResponse();

		String setCookie = response.getHeader("Set-Cookie");

		if ((setCookie == null) ||
			!setCookie.startsWith(CookiesConstants.NAME_SIGNED_IN + "=")) {

			return null;
		}

		return setCookie;
	}

	@DeleteAfterTestRun
	private Group _group;

	@Inject
	private Http _http;

	private Layout _layout;

	@Inject(
		filter = "component.name=com.liferay.cdn.internal.events.CDNSignedInLoginPostAction",
		type = LifecycleAction.class
	)
	private Action _loginPostAction;

	@Inject(
		filter = "component.name=com.liferay.cdn.internal.events.CDNSignedInLogoutPostAction",
		type = LifecycleAction.class
	)
	private Action _logoutPostAction;

	@Inject(
		filter = "component.name=com.liferay.cdn.internal.events.CDNSignedInServicePreAction",
		type = LifecycleAction.class
	)
	private Action _servicePreAction;

}