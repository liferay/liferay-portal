/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.configuration.admin.web.internal.portlet.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.configuration.admin.constants.ConfigurationAdminPortletKeys;
import com.liferay.portal.kernel.model.Company;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.security.auth.PrincipalException;
import com.liferay.portal.kernel.service.CompanyLocalService;
import com.liferay.portal.kernel.test.context.ContextUserReplace;
import com.liferay.portal.kernel.test.portlet.MockLiferayPortletActionRequest;
import com.liferay.portal.kernel.test.portlet.MockLiferayPortletActionResponse;
import com.liferay.portal.kernel.test.rule.DeleteAfterTestRun;
import com.liferay.portal.kernel.test.util.CompanyTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.util.Portal;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;

import jakarta.portlet.Portlet;
import jakarta.portlet.PortletException;

import jakarta.servlet.http.HttpSession;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

import org.springframework.mock.web.MockHttpServletRequest;

/**
 * @author Brian Wulbern
 */
@RunWith(Arquillian.class)
public class InstanceSettingsPortletTest {

	@ClassRule
	@Rule
	public static final LiferayIntegrationTestRule liferayIntegrationTestRule =
		new LiferayIntegrationTestRule();

	@Test
	public void testProcessAction() throws Exception {
		_user = UserTestUtil.addCompanyAdminUser(
			_companyLocalService.getCompany(TestPropsValues.getCompanyId()));

		MockHttpServletRequest mockHttpServletRequest =
			_getMockHttpServletRequest(_user);

		User user = _portal.initUser(mockHttpServletRequest);

		Assert.assertEquals(_user, user);

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				user)) {

			_portlet.processAction(
				new MockLiferayPortletActionRequest(mockHttpServletRequest),
				new MockLiferayPortletActionResponse());
		}

		_testProcessActionWithCompanyAdminOfAnotherCompany();
	}

	private MockHttpServletRequest _getMockHttpServletRequest(User user)
		throws Exception {

		MockHttpServletRequest mockHttpServletRequest =
			new MockHttpServletRequest();

		HttpSession httpSession = mockHttpServletRequest.getSession();

		httpSession.setAttribute(WebKeys.USER, user);
		httpSession.setAttribute(WebKeys.USER_ID, user.getUserId());

		mockHttpServletRequest.setAttribute(
			WebKeys.COMPANY_ID, TestPropsValues.getCompanyId());

		return mockHttpServletRequest;
	}

	private void _testProcessActionWithCompanyAdminOfAnotherCompany()
		throws Exception {

		Company company = CompanyTestUtil.addCompany();

		MockHttpServletRequest mockHttpServletRequest =
			_getMockHttpServletRequest(
				UserTestUtil.addCompanyAdminUser(company));

		User user = _portal.initUser(mockHttpServletRequest);

		Assert.assertTrue(user.isGuestUser());

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				user)) {

			PortletException portletException = Assert.assertThrows(
				PortletException.class,
				() -> _portlet.processAction(
					new MockLiferayPortletActionRequest(mockHttpServletRequest),
					new MockLiferayPortletActionResponse()));

			Assert.assertTrue(
				portletException.getCause() instanceof
					PrincipalException.MustBeCompanyAdmin);
		}

		_companyLocalService.deleteCompany(company);
	}

	@Inject
	private CompanyLocalService _companyLocalService;

	@Inject
	private Portal _portal;

	@Inject(
		filter = "jakarta.portlet.name=" + ConfigurationAdminPortletKeys.INSTANCE_SETTINGS,
		type = Portlet.class
	)
	private Portlet _portlet;

	@DeleteAfterTestRun
	private User _user;

}