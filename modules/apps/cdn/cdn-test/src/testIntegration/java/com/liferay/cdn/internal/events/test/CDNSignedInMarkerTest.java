/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.cdn.internal.events.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.cdn.constants.CDNConstants;
import com.liferay.layout.test.util.LayoutTestUtil;
import com.liferay.petra.io.StreamUtil;
import com.liferay.petra.string.StringBundler;
import com.liferay.portal.configuration.test.util.CompanyConfigurationTemporarySwapper;
import com.liferay.portal.kernel.events.LifecycleAction;
import com.liferay.portal.kernel.events.LifecycleEvent;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.rule.DeleteAfterTestRun;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.util.HashMapDictionaryBuilder;
import com.liferay.portal.kernel.util.PortalUtil;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.portal.kernel.workflow.WorkflowConstants;
import com.liferay.portal.test.rule.FeatureFlag;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;

import jakarta.servlet.http.Cookie;

import java.io.InputStream;

import java.net.HttpURLConnection;
import java.net.URL;

import java.util.List;
import java.util.Map;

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
public class CDNSignedInMarkerTest {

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

			Cookie cookie = _getCookie(null, _loginPostLifecycleAction, false);

			Assert.assertEquals("Lax", cookie.getAttribute("SameSite"));
			Assert.assertEquals(-1, cookie.getMaxAge());
			Assert.assertEquals("/", cookie.getPath());
			Assert.assertEquals("true", cookie.getValue());
			Assert.assertTrue(cookie.isHttpOnly());

			cookie = _getCookie(
				RandomTestUtil.randomString(), _loginPostLifecycleAction,
				false);

			Assert.assertEquals("true", cookie.getValue());

			Assert.assertNull(
				_getCookie("true", _loginPostLifecycleAction, false));
		}
	}

	@FeatureFlag("LPD-107638")
	@Test
	@TestInfo("LPD-115501")
	public void testLogoutPostAction() throws Exception {
		try (CompanyConfigurationTemporarySwapper
				companyConfigurationTemporarySwapper =
					_getCompanyConfigurationTemporarySwapper(true)) {

			Cookie cookie = _getCookie(
				"true", _logoutPostLifecycleAction, true);

			Assert.assertEquals(0, cookie.getMaxAge());
			Assert.assertEquals("/", cookie.getPath());

			Assert.assertNull(
				_getCookie(null, _logoutPostLifecycleAction, true));
		}
	}

	@FeatureFlag("LPD-107638")
	@Test
	@TestInfo("LPD-115501")
	public void testServicePreAction() throws Exception {
		try (CompanyConfigurationTemporarySwapper
				companyConfigurationTemporarySwapper =
					_getCompanyConfigurationTemporarySwapper(true)) {

			Assert.assertNull(_getSetCookie(null));

			String setCookie = _getSetCookie("true");

			Assert.assertTrue(setCookie, setCookie.contains("Max-Age=0"));

			Cookie cookie = _getCookie(null, _servicePreLifecycleAction, true);

			Assert.assertEquals("true", cookie.getValue());

			Assert.assertNull(
				_getCookie("true", _servicePreLifecycleAction, true));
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

	private void _assertNoCookies() throws Exception {
		Assert.assertNull(_getSetCookie("true"));
		Assert.assertNull(_getCookie(null, _loginPostLifecycleAction, false));
		Assert.assertNull(
			_getCookie("true", _logoutPostLifecycleAction, false));
		Assert.assertNull(_getCookie(null, _servicePreLifecycleAction, true));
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

	private Cookie _getCookie(
			String cookieValue, LifecycleAction lifecycleAction,
			boolean signedIn)
		throws Exception {

		MockHttpServletRequest mockHttpServletRequest =
			new MockHttpServletRequest();

		mockHttpServletRequest.setAttribute(
			WebKeys.COMPANY_ID, TestPropsValues.getCompanyId());

		if (cookieValue != null) {
			mockHttpServletRequest.setCookies(
				new Cookie(
					CDNConstants.COOKIE_NAME_SIGNED_IN_MARKER, cookieValue));
		}

		if (signedIn) {
			mockHttpServletRequest.setAttribute(
				WebKeys.USER_ID, TestPropsValues.getUserId());
		}

		MockHttpServletResponse mockHttpServletResponse =
			new MockHttpServletResponse();

		lifecycleAction.processLifecycleEvent(
			new LifecycleEvent(
				mockHttpServletRequest, mockHttpServletResponse));

		return mockHttpServletResponse.getCookie(
			CDNConstants.COOKIE_NAME_SIGNED_IN_MARKER);
	}

	private String _getSetCookie(String cookieValue) throws Exception {
		URL url = new URL(
			StringBundler.concat(
				"http://localhost:", PortalUtil.getPortalServerPort(false),
				"/web", _group.getFriendlyURL(), _layout.getFriendlyURL()));

		HttpURLConnection httpURLConnection =
			(HttpURLConnection)url.openConnection();

		httpURLConnection.setInstanceFollowRedirects(false);

		if (cookieValue != null) {
			httpURLConnection.setRequestProperty(
				"Cookie",
				CDNConstants.COOKIE_NAME_SIGNED_IN_MARKER + "=" + cookieValue);
		}

		try (InputStream inputStream = httpURLConnection.getInputStream()) {
			StreamUtil.toByteArray(inputStream);

			Map<String, List<String>> headerFields =
				httpURLConnection.getHeaderFields();

			List<String> setCookies = headerFields.get("Set-Cookie");

			if (setCookies == null) {
				return null;
			}

			for (String setCookie : setCookies) {
				if (setCookie.startsWith(
						CDNConstants.COOKIE_NAME_SIGNED_IN_MARKER + "=")) {

					return setCookie;
				}
			}

			return null;
		}
		finally {
			httpURLConnection.disconnect();
		}
	}

	@DeleteAfterTestRun
	private Group _group;

	private Layout _layout;

	@Inject(
		filter = "component.name=com.liferay.cdn.internal.events.CDNSignedInMarkerLoginPostAction"
	)
	private LifecycleAction _loginPostLifecycleAction;

	@Inject(
		filter = "component.name=com.liferay.cdn.internal.events.CDNSignedInMarkerLogoutPostAction"
	)
	private LifecycleAction _logoutPostLifecycleAction;

	@Inject(
		filter = "component.name=com.liferay.cdn.internal.events.CDNSignedInMarkerServicePreAction"
	)
	private LifecycleAction _servicePreLifecycleAction;

}