/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.webdav.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.petra.string.StringBundler;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.util.PortalClassLoaderUtil;
import com.liferay.portal.kernel.util.PortalUtil;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;

import jakarta.servlet.http.HttpServlet;

import java.lang.reflect.Constructor;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

/**
 * @author Luis Ortiz
 */
@RunWith(Arquillian.class)
public class SharepointWebServicesServletTest {

	@ClassRule
	@Rule
	public static final LiferayIntegrationTestRule liferayIntegrationTestRule =
		new LiferayIntegrationTestRule();

	@Test
	@TestInfo("LPD-121658")
	public void testVtiBinWebsAsmx() throws Exception {
		ClassLoader classLoader = PortalClassLoaderUtil.getClassLoader();

		Class<?> clazz = classLoader.loadClass(
			"com.liferay.portal.sharepoint.SharepointWebServicesServlet");

		Constructor<?> constructor = clazz.getDeclaredConstructor();

		HttpServlet httpServlet = (HttpServlet)constructor.newInstance();

		MockHttpServletRequest mockHttpServletRequest =
			new MockHttpServletRequest("POST", "/_vti_bin/webs.asmx");

		mockHttpServletRequest.setLocalAddr("10.0.0.1");
		mockHttpServletRequest.setServerName("portal.example.com");
		mockHttpServletRequest.setServerPort(
			PortalUtil.getPortalServerPort(false));

		MockHttpServletResponse mockHttpServletResponse =
			new MockHttpServletResponse();

		httpServlet.service(mockHttpServletRequest, mockHttpServletResponse);

		String content = mockHttpServletResponse.getContentAsString();

		Assert.assertTrue(
			content,
			content.contains(
				StringBundler.concat(
					"<WebUrlFromPageUrlResult>",
					PortalUtil.getPortalURL(
						"portal.example.com",
						PortalUtil.getPortalServerPort(false), false),
					"/sharepoint</WebUrlFromPageUrlResult>")));
	}

}