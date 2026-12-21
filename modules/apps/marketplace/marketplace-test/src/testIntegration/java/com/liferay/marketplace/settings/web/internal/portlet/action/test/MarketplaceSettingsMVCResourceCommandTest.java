/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.marketplace.settings.web.internal.portlet.action.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.portal.kernel.portlet.bridges.mvc.MVCResourceCommand;
import com.liferay.portal.kernel.security.auth.AuthTokenUtil;
import com.liferay.portal.kernel.security.auth.PrincipalException;
import com.liferay.portal.kernel.security.permission.PermissionThreadLocal;
import com.liferay.portal.kernel.service.CompanyLocalServiceUtil;
import com.liferay.portal.kernel.test.portlet.MockLiferayResourceRequest;
import com.liferay.portal.kernel.test.portlet.MockLiferayResourceResponse;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.PrefsPropsUtil;
import com.liferay.portal.kernel.util.Validator;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;

import jakarta.portlet.PortletException;
import jakarta.portlet.PortletPreferences;

import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Ryan Schuhler
 */
@RunWith(Arquillian.class)
public class MarketplaceSettingsMVCResourceCommandTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@Before
	public void setUp() throws Exception {
		PortletPreferences portletPreferences = PrefsPropsUtil.getPreferences(
			TestPropsValues.getCompanyId());

		portletPreferences.setValue("marketplaceServiceURL", _SERVICE_URL);

		portletPreferences.store();
	}

	@After
	public void tearDown() throws Exception {
		PortletPreferences portletPreferences = PrefsPropsUtil.getPreferences(
			TestPropsValues.getCompanyId());

		portletPreferences.reset("marketplaceServiceURL");

		portletPreferences.store();
	}

	@Test
	public void testConnectWithoutCSRFToken() throws Exception {
		_assertRefused(
			_connectMVCResourceCommand,
			_getMockLiferayResourceRequest(RandomTestUtil.randomString()));
		_assertRefused(
			_connectMVCResourceCommand, _getMockLiferayResourceRequest(null));
	}

	@Test
	public void testDisconnect() throws Exception {
		MockLiferayResourceRequest mockLiferayResourceRequest =
			_getMockLiferayResourceRequest(null);

		mockLiferayResourceRequest.setParameter(
			"p_auth",
			AuthTokenUtil.getToken(
				mockLiferayResourceRequest.getHttpServletRequest()));

		_disconnectMVCResourceCommand.serveResource(
			mockLiferayResourceRequest, new MockLiferayResourceResponse());

		Assert.assertTrue(
			Validator.isNull(
				PrefsPropsUtil.getString(
					TestPropsValues.getCompanyId(), "marketplaceServiceURL")));
	}

	@Test
	public void testDisconnectWithoutCSRFToken() throws Exception {
		_assertRefused(
			_disconnectMVCResourceCommand,
			_getMockLiferayResourceRequest(RandomTestUtil.randomString()));
		_assertRefused(
			_disconnectMVCResourceCommand,
			_getMockLiferayResourceRequest(null));
	}

	private void _assertRefused(
			MVCResourceCommand mvcResourceCommand,
			MockLiferayResourceRequest mockLiferayResourceRequest)
		throws Exception {

		try {
			mvcResourceCommand.serveResource(
				mockLiferayResourceRequest, new MockLiferayResourceResponse());

			Assert.fail();
		}
		catch (PortletException portletException) {
			Assert.assertTrue(
				portletException.getCause() instanceof
					PrincipalException.MustHaveValidCSRFToken);
		}

		Assert.assertEquals(
			_SERVICE_URL,
			PrefsPropsUtil.getString(
				TestPropsValues.getCompanyId(), "marketplaceServiceURL"));
	}

	private MockLiferayResourceRequest _getMockLiferayResourceRequest(
			String authToken)
		throws Exception {

		MockLiferayResourceRequest mockLiferayResourceRequest =
			new MockLiferayResourceRequest();

		AuthTokenUtil.getToken(
			mockLiferayResourceRequest.getHttpServletRequest());

		if (authToken != null) {
			mockLiferayResourceRequest.setParameter("p_auth", authToken);
		}

		mockLiferayResourceRequest.setAttribute(
			WebKeys.COMPANY_ID, TestPropsValues.getCompanyId());
		mockLiferayResourceRequest.setAttribute(
			WebKeys.THEME_DISPLAY, _getThemeDisplay());

		return mockLiferayResourceRequest;
	}

	private ThemeDisplay _getThemeDisplay() throws Exception {
		ThemeDisplay themeDisplay = new ThemeDisplay();

		themeDisplay.setCompany(
			CompanyLocalServiceUtil.getCompany(TestPropsValues.getCompanyId()));
		themeDisplay.setPermissionChecker(
			PermissionThreadLocal.getPermissionChecker());
		themeDisplay.setUser(TestPropsValues.getUser());

		return themeDisplay;
	}

	private static final String _SERVICE_URL =
		"http://" + RandomTestUtil.randomString() + ".com";

	@Inject(filter = "mvc.command.name=/marketplace_settings/connect")
	private MVCResourceCommand _connectMVCResourceCommand;

	@Inject(filter = "mvc.command.name=/marketplace_settings/disconnect")
	private MVCResourceCommand _disconnectMVCResourceCommand;

}