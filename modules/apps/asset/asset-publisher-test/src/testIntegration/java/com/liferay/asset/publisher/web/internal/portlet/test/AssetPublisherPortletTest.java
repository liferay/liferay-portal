/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.asset.publisher.web.internal.portlet.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.asset.publisher.constants.AssetPublisherPortletKeys;
import com.liferay.layout.test.util.LayoutTestUtil;
import com.liferay.petra.string.StringBundler;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.Http;
import com.liferay.portal.kernel.util.HttpComponentsUtil;
import com.liferay.portal.kernel.util.PortalUtil;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;

import jakarta.servlet.http.HttpServletResponse;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Akhash Ramprakash
 */
@RunWith(Arquillian.class)
public class AssetPublisherPortletTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@Test
	@TestInfo("LPD-119971")
	public void testServeResource() throws Exception {
		Group group = GroupTestUtil.addGroup();

		Layout layout = LayoutTestUtil.addTypePortletLayout(group);

		String portletId = LayoutTestUtil.addPortletToLayout(
			layout, AssetPublisherPortletKeys.ASSET_PUBLISHER,
			HashMapBuilder.put(
				"enableRss", new String[] {"true"}
			).build());

		String url = HttpComponentsUtil.addParameter(
			StringBundler.concat(
				"http://localhost:", PortalUtil.getPortalServerPort(false),
				PortalUtil.getPathFriendlyURLPublic(), group.getFriendlyURL(),
				layout.getFriendlyURL(), "?p_p_id=", portletId,
				"&p_p_lifecycle=2&p_p_resource_id=getRSS"),
			"currentURL",
			"http://example.com/?p_p_cacheability=cacheLevelFull");

		_testServeResource(null, HttpServletResponse.SC_OK, url);
		_testServeResource(
			url, HttpServletResponse.SC_MOVED_TEMPORARILY,
			url + "&p_p_cacheability=cacheLevelFull");
	}

	private void _testServeResource(
			String expectedLocation, int expectedResponseCode, String url)
		throws Exception {

		Http.Options options = new Http.Options();

		options.setFollowRedirects(false);
		options.setLocation(url);

		_http.URLtoByteArray(options);

		Http.Response response = options.getResponse();

		Assert.assertEquals(expectedLocation, response.getHeader("Location"));
		Assert.assertEquals(expectedResponseCode, response.getResponseCode());
	}

	@Inject
	private Http _http;

}