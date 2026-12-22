/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.cdn.internal.events.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.layout.test.util.LayoutTestUtil;
import com.liferay.petra.function.UnsafeConsumer;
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
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.portal.kernel.workflow.WorkflowConstants;
import com.liferay.portal.test.rule.FeatureFlag;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;

import jakarta.servlet.http.Cookie;

import java.util.ArrayList;
import java.util.List;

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
public class CDNSignedInTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new LiferayIntegrationTestRule();

	@Before
	public void setUp() throws Exception {
		_companyConfigurationTemporarySwapper =
			_createCompanyConfigurationTemporarySwapper(true);

		_group = GroupTestUtil.addGroup();

		_layout = LayoutTestUtil.addTypeContentPublishedLayout(
			_group, RandomTestUtil.randomString(),
			WorkflowConstants.STATUS_APPROVED);
	}

	@After
	public void tearDown() throws Exception {
		_companyConfigurationTemporarySwapper.close();
	}

	@FeatureFlag("LPD-107638")
	@Test
	@TestInfo("LPD-115501")
	public void testLoginPostAction() throws Exception {
		_testRun(_loginPostAction, false, this::_assertCookie, null);
		_testRun(
			_loginPostAction, false, this::_assertCookie,
			RandomTestUtil.randomString());
		_testRun(_loginPostAction, false, Assert::assertNull, "true");
	}

	@FeatureFlag("LPD-107638")
	@Test
	@TestInfo("LPD-115501")
	public void testLogoutPostAction() throws Exception {
		_testRun(
			_logoutPostAction, false,
			cookie -> {
				Assert.assertEquals(0, cookie.getMaxAge());
				Assert.assertEquals("/", cookie.getPath());
			},
			"true");
		_testRun(_logoutPostAction, false, Assert::assertNull, null);
	}

	@FeatureFlag("LPD-107638")
	@Test
	@TestInfo("LPD-115501")
	public void testServicePreAction() throws Exception {
		_testServicePreActionWithHttpGuest();
		_testServicePreActionWithHttpSignedIn();
		_testServicePreActionWithSignedInUser();
	}

	@FeatureFlag("LPD-107638")
	@Test
	@TestInfo("LPD-115501")
	public void testWhenCDNIsDisabled() throws Exception {
		_testWhenCDNIsDisabled();
	}

	@FeatureFlag(enable = false, value = "LPD-107638")
	@Test
	@TestInfo("LPD-115501")
	public void testWhenFeatureFlagIsDisabled() throws Exception {
		_testWhenFeatureFlagIsDisabled();
	}

	private void _assertCookie(Cookie cookie) {
		Assert.assertEquals("Lax", cookie.getAttribute("SameSite"));
		Assert.assertEquals(-1, cookie.getMaxAge());
		Assert.assertEquals("/", cookie.getPath());
		Assert.assertEquals("true", cookie.getValue());
		Assert.assertTrue(cookie.isHttpOnly());
	}

	private void _assertNoCookies() throws Exception {
		_testGetSetCookieHeader(false, Assert::assertNull, "true");
		_testRun(_loginPostAction, false, Assert::assertNull, null);
		_testRun(_logoutPostAction, false, Assert::assertNull, "true");
		_testRun(_servicePreAction, true, Assert::assertNull, null);
	}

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

	private void _testGetSetCookieHeader(
			boolean signedIn, UnsafeConsumer<String, Exception> unsafeConsumer,
			String value)
		throws Exception {

		Http.Options options = new Http.Options();

		if (signedIn) {
			options.addHeader(
				"Authorization",
				"Basic " + Base64.encode("test@liferay.com:test".getBytes()));
		}

		if (value != null) {
			options.addHeader(
				"Cookie", CookiesConstants.NAME_SIGNED_IN + "=" + value);
		}

		options.setCookieSpec(Http.CookieSpec.IGNORE_COOKIES);
		options.setFollowRedirects(false);
		options.setLocation(
			StringBundler.concat(
				"http://localhost:", PortalUtil.getPortalServerPort(false),
				"/web", _group.getFriendlyURL(), _layout.getFriendlyURL()));

		List<String> setCookieHeaders = new ArrayList<>();

		options.setResponse(
			new Http.Response() {

				@Override
				public void addHeader(String name, String value) {
					super.addHeader(name, value);

					if (StringUtil.equalsIgnoreCase(name, "Set-Cookie")) {
						setCookieHeaders.add(value);
					}
				}

			});

		_http.URLtoString(options);

		String setCookieHeader = null;

		for (String header : setCookieHeaders) {
			if (!header.startsWith(CookiesConstants.NAME_SIGNED_IN + "=")) {
				continue;
			}

			setCookieHeader = header;
		}

		unsafeConsumer.accept(setCookieHeader);
	}

	private void _testRun(
			Action action, boolean signedIn,
			UnsafeConsumer<Cookie, Exception> unsafeConsumer, String value)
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

		action.run(mockHttpServletRequest, mockHttpServletResponse);

		unsafeConsumer.accept(
			mockHttpServletResponse.getCookie(CookiesConstants.NAME_SIGNED_IN));
	}

	private void _testServicePreActionWithHttpGuest() throws Exception {
		_testGetSetCookieHeader(false, Assert::assertNull, null);
		_testGetSetCookieHeader(
			false,
			setCookieHeader -> {
				Assert.assertTrue(setCookieHeader.contains("Max-Age=0"));
				Assert.assertTrue(setCookieHeader.contains("Path=/"));
				Assert.assertTrue(
					setCookieHeader.contains(
						CookiesConstants.NAME_SIGNED_IN + "=;"));
			},
			"true");
	}

	private void _testServicePreActionWithHttpSignedIn() throws Exception {
		try (CompanyConfigurationTemporarySwapper
				companyConfigurationTemporarySwapper =
					new CompanyConfigurationTemporarySwapper(
						TestPropsValues.getCompanyId(),
						"com.liferay.portal.security.auto.login.basic.auth." +
							"header",
						HashMapDictionaryBuilder.<String, Object>put(
							"enabled", true
						).build())) {

			_testGetSetCookieHeader(
				true,
				setCookieHeader -> {
					Assert.assertTrue(setCookieHeader.contains("HttpOnly"));
					Assert.assertTrue(
						setCookieHeader.contains(
							CookiesConstants.NAME_SIGNED_IN + "=true"));
					Assert.assertTrue(setCookieHeader.contains("SameSite=Lax"));
				},
				null);
			_testGetSetCookieHeader(true, Assert::assertNull, "true");
		}
	}

	private void _testServicePreActionWithSignedInUser() throws Exception {
		_testRun(_servicePreAction, true, this::_assertCookie, null);
		_testRun(_servicePreAction, true, Assert::assertNull, "true");
	}

	private void _testWhenCDNIsDisabled() throws Exception {
		try (CompanyConfigurationTemporarySwapper
				companyConfigurationTemporarySwapper =
					_createCompanyConfigurationTemporarySwapper(false)) {

			_assertNoCookies();
		}
	}

	private void _testWhenFeatureFlagIsDisabled() throws Exception {
		_assertNoCookies();
	}

	private CompanyConfigurationTemporarySwapper
		_companyConfigurationTemporarySwapper;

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