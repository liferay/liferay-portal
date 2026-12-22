/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.cdn.internal.events.test;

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
import com.liferay.portal.kernel.test.rule.DeleteAfterTestRun;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.util.Base64;
import com.liferay.portal.kernel.util.HashMapDictionaryBuilder;
import com.liferay.portal.kernel.util.Http;
import com.liferay.portal.kernel.util.PortalUtil;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.kernel.workflow.WorkflowConstants;
import com.liferay.portal.test.rule.FeatureFlag;
import com.liferay.portal.test.rule.Inject;

import java.util.ArrayList;
import java.util.List;

import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;

/**
 * @author Gianmarco Brunialti Masera
 */
@FeatureFlag("LPD-107638")
public class CDNSignedInServicePreActionTest extends BaseActionTestCase {

	@Before
	@Override
	public void setUp() throws Exception {
		super.setUp();

		_group = GroupTestUtil.addGroup();

		_layout = LayoutTestUtil.addTypeContentPublishedLayout(
			_group, RandomTestUtil.randomString(),
			WorkflowConstants.STATUS_APPROVED);
	}

	@Override
	@Test
	@TestInfo("LPD-115501")
	public void testRun() throws Exception {
		super.testRun();

		_testRunWithHttpGuest();
		_testRunWithHttpSignedIn();
		_testRunWithSignedInUser();
	}

	@Override
	protected Action getAction() {
		return _action;
	}

	@Override
	protected void testRunWithoutResponseCookie() throws Exception {
		_testRun(false, Assert::assertNull, "true");
		testRun(true, Assert::assertNull, null);
	}

	private void _testRun(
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

	private void _testRunWithHttpGuest() throws Exception {
		_testRun(false, Assert::assertNull, null);
		_testRun(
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

	private void _testRunWithHttpSignedIn() throws Exception {
		try (CompanyConfigurationTemporarySwapper
				companyConfigurationTemporarySwapper =
					new CompanyConfigurationTemporarySwapper(
						TestPropsValues.getCompanyId(),
						"com.liferay.portal.security.auto.login.basic.auth." +
							"header",
						HashMapDictionaryBuilder.<String, Object>put(
							"enabled", true
						).build())) {

			_testRun(true, Assert::assertNull, "true");
			_testRun(
				true,
				setCookieHeader -> {
					Assert.assertTrue(setCookieHeader.contains("HttpOnly"));
					Assert.assertTrue(
						setCookieHeader.contains(
							CookiesConstants.NAME_SIGNED_IN + "=true"));
					Assert.assertTrue(setCookieHeader.contains("SameSite=Lax"));
				},
				null);
		}
	}

	private void _testRunWithSignedInUser() throws Exception {
		testRun(true, Assert::assertNull, "true");
		testRun(true, this::assertCookie, null);
	}

	@Inject(
		filter = "component.name=com.liferay.cdn.internal.events.CDNSignedInServicePreAction",
		type = LifecycleAction.class
	)
	private Action _action;

	@DeleteAfterTestRun
	private Group _group;

	@Inject
	private Http _http;

	private Layout _layout;

}