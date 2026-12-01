/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.multi.factor.authentication.web.internal.portlet.action.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.multi.factor.authentication.spi.checker.browser.BrowserMFAChecker;
import com.liferay.petra.lang.SafeCloseable;
import com.liferay.portal.kernel.model.Portlet;
import com.liferay.portal.kernel.model.PortletApp;
import com.liferay.portal.kernel.portlet.bridges.mvc.MVCActionCommand;
import com.liferay.portal.kernel.service.PortletLocalService;
import com.liferay.portal.kernel.servlet.MultiSessionErrors;
import com.liferay.portal.kernel.servlet.SessionErrors;
import com.liferay.portal.kernel.test.portlet.MockLiferayPortletActionRequest;
import com.liferay.portal.kernel.test.portlet.MockLiferayPortletActionResponse;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.BundleContextTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.HashMapDictionaryBuilder;
import com.liferay.portal.kernel.util.Portal;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

import org.osgi.framework.BundleContext;
import org.osgi.framework.ServiceRegistration;

/**
 * @author Pedro Victor Silvestre
 */
@RunWith(Arquillian.class)
public class VerifyMVCActionCommandTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new LiferayIntegrationTestRule();

	@Test
	public void testProcessAction() throws Exception {
		try (SafeCloseable safeCloseable = _registerBrowserMFAChecker(null)) {
			MockLiferayPortletActionRequest mockLiferayPortletActionRequest =
				_getMockLiferayPortletActionRequest();

			_mvcActionCommand.processAction(
				mockLiferayPortletActionRequest,
				new MockLiferayPortletActionResponse());

			Assert.assertTrue(
				SessionErrors.contains(
					mockLiferayPortletActionRequest, "mfaVerificationFailed"));
			Assert.assertFalse(
				MultiSessionErrors.contains(
					mockLiferayPortletActionRequest,
					"mfaVerificationFailedReason"));
		}

		String mfaVerificationFailedReason = RandomTestUtil.randomString();

		try (SafeCloseable safeCloseable = _registerBrowserMFAChecker(
				mfaVerificationFailedReason)) {

			MockLiferayPortletActionRequest mockLiferayPortletActionRequest =
				_getMockLiferayPortletActionRequest();

			_mvcActionCommand.processAction(
				mockLiferayPortletActionRequest,
				new MockLiferayPortletActionResponse());

			Assert.assertFalse(
				SessionErrors.contains(
					mockLiferayPortletActionRequest, "mfaVerificationFailed"));
			Assert.assertEquals(
				mfaVerificationFailedReason,
				SessionErrors.get(
					mockLiferayPortletActionRequest,
					"mfaVerificationFailedReason"));
			Assert.assertFalse(
				SessionErrors.contains(
					_portal.getHttpServletRequest(
						mockLiferayPortletActionRequest),
					"mfaVerificationFailedReason"));
		}
	}

	private MockLiferayPortletActionRequest
			_getMockLiferayPortletActionRequest()
		throws Exception {

		MockLiferayPortletActionRequest mockLiferayPortletActionRequest =
			new MockLiferayPortletActionRequest() {

				@Override
				public Portlet getPortlet() {
					return _portletLocalService.getPortletById(
						getPortletName());
				}

				@Override
				public String getPortletName() {
					return "com_liferay_multi_factor_authentication_web_" +
						"portlet_MFAVerifyPortlet";
				}

				{
					Portlet portlet = getPortlet();

					PortletApp portletApp = portlet.getPortletApp();

					portletApp.setSpecMajorVersion(2);
				}
			};

		mockLiferayPortletActionRequest.setAttribute(
			WebKeys.THEME_DISPLAY, new ThemeDisplay());

		HttpServletRequest httpServletRequest =
			_portal.getOriginalServletRequest(
				_portal.getHttpServletRequest(mockLiferayPortletActionRequest));

		HttpSession httpSession = httpServletRequest.getSession();

		httpSession.setAttribute("MFA_USER_ID", TestPropsValues.getUserId());

		return mockLiferayPortletActionRequest;
	}

	private SafeCloseable _registerBrowserMFAChecker(
			String mfaVerificationFailedReason)
		throws Exception {

		BundleContext bundleContext = BundleContextTestUtil.getBundleContext(
			VerifyMVCActionCommandTest.class);

		ServiceRegistration<BrowserMFAChecker> serviceRegistration =
			bundleContext.registerService(
				BrowserMFAChecker.class,
				new BrowserMFAChecker() {

					@Override
					public void includeBrowserVerification(
						HttpServletRequest httpServletRequest,
						HttpServletResponse httpServletResponse, long userId) {
					}

					@Override
					public boolean isBrowserVerified(
						HttpServletRequest httpServletRequest, long userId) {

						return false;
					}

					@Override
					public boolean verifyBrowserRequest(
						HttpServletRequest httpServletRequest,
						HttpServletResponse httpServletResponse, long userId) {

						if (mfaVerificationFailedReason != null) {
							SessionErrors.add(
								httpServletRequest,
								"mfaVerificationFailedReason",
								mfaVerificationFailedReason);
						}

						return false;
					}

				},
				HashMapDictionaryBuilder.<String, Object>put(
					"companyId", TestPropsValues.getCompanyId()
				).build());

		return serviceRegistration::unregister;
	}

	@Inject(
		filter = "mvc.command.name=/mfa_verify/verify",
		type = MVCActionCommand.class
	)
	private MVCActionCommand _mvcActionCommand;

	@Inject
	private Portal _portal;

	@Inject
	private PortletLocalService _portletLocalService;

}