/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.osb.faro.web.internal.events.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.portal.kernel.events.Action;
import com.liferay.portal.kernel.events.LifecycleAction;
import com.liferay.portal.kernel.service.CompanyLocalService;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.portal.kernel.webdav.methods.Method;
import com.liferay.portal.test.rule.FeatureFlag;
import com.liferay.portal.test.rule.FeatureFlags;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

/**
 * @author Eudaldo Alonso
 */
@RunWith(Arquillian.class)
public class FaroLoginPreActionTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new LiferayIntegrationTestRule();

	@FeatureFlags(featureFlags = @FeatureFlag("LPD-114293"))
	@Test
	public void testRun() throws Exception {
		Assert.assertEquals("/", _getRedirectedURL("//example.com/web/acme"));
		Assert.assertEquals(
			"/web/acme/sites?channelId=1",
			_getRedirectedURL("/web/acme/sites?channelId=1"));
		Assert.assertEquals("/", _getRedirectedURL(null));
	}

	@FeatureFlags(
		featureFlags = @FeatureFlag(enable = false, value = "LPD-114293")
	)
	@Test
	public void testRunWithoutFeatureFlag() throws Exception {
		Assert.assertEquals(
			"/", _getRedirectedURL("/web/acme/sites?channelId=1"));
		Assert.assertEquals(
			"/workspace/123/456/sites",
			_getRedirectedURL("/workspace/123/456/sites"));
		Assert.assertEquals("/", _getRedirectedURL(null));
	}

	private String _getRedirectedURL(String redirect) throws Exception {
		MockHttpServletRequest mockHttpServletRequest =
			new MockHttpServletRequest(Method.GET, "/c/portal/login");

		ThemeDisplay themeDisplay = new ThemeDisplay();

		themeDisplay.setCompany(
			_companyLocalService.getCompany(TestPropsValues.getCompanyId()));
		themeDisplay.setSignedIn(true);

		mockHttpServletRequest.setAttribute(
			WebKeys.THEME_DISPLAY, themeDisplay);

		mockHttpServletRequest.setParameter("redirect", redirect);

		MockHttpServletResponse mockHttpServletResponse =
			new MockHttpServletResponse();

		_faroLoginPreAction.run(
			mockHttpServletRequest, mockHttpServletResponse);

		return mockHttpServletResponse.getRedirectedUrl();
	}

	@Inject
	private CompanyLocalService _companyLocalService;

	@Inject(
		filter = "component.name=com.liferay.osb.faro.web.internal.events.FaroLoginPreAction",
		type = LifecycleAction.class
	)
	private Action _faroLoginPreAction;

}