/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.commerce.punchout.portal.security.auto.login.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.commerce.punchout.oauth2.provider.PunchOutAccessTokenProvider;
import com.liferay.commerce.punchout.oauth2.provider.model.PunchOutAccessToken;
import com.liferay.petra.lang.SafeCloseable;
import com.liferay.portal.kernel.model.Company;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.GroupConstants;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.security.auth.CompanyThreadLocal;
import com.liferay.portal.kernel.security.auto.login.AutoLogin;
import com.liferay.portal.kernel.service.CompanyLocalService;
import com.liferay.portal.kernel.service.GroupLocalService;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.CompanyTestUtil;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.util.Base64;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;

import java.util.HashMap;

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
 * @author Brian Wulbern
 */
@RunWith(Arquillian.class)
public class PunchOutAccessTokenAutoLoginSupportTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new LiferayIntegrationTestRule();

	@Before
	public void setUp() throws Exception {
		_company = CompanyTestUtil.addCompany();
	}

	@After
	public void tearDown() throws Exception {
		_companyLocalService.deleteCompany(_company);
	}

	@Test
	@TestInfo("LPD-119534")
	public void testLogin() throws Exception {
		Group group1 = _groupLocalService.getGroup(
			_company.getCompanyId(), GroupConstants.GUEST);
		User user1 = UserTestUtil.addUser();
		User user2 = UserTestUtil.getAdminUser(_company.getCompanyId());

		User user3 = UserTestUtil.addUser(
			_company.getCompanyId(), user2.getUserId(),
			RandomTestUtil.randomString(), user1.getEmailAddress(),
			RandomTestUtil.randomString(), LocaleUtil.getDefault(),
			RandomTestUtil.randomString(), RandomTestUtil.randomString(),
			new long[] {group1.getGroupId()},
			ServiceContextTestUtil.getServiceContext(
				_company.getCompanyId(), group1.getGroupId(),
				user2.getUserId()));

		Group group2 = GroupTestUtil.addGroup();

		PunchOutAccessToken punchOutAccessToken =
			_punchOutAccessTokenProvider.generatePunchOutAccessToken(
				group2.getGroupId(), RandomTestUtil.randomLong(),
				RandomTestUtil.randomString(), user1.getEmailAddress(),
				RandomTestUtil.randomString(), new HashMap<>());

		String token = Base64.encodeToURL(punchOutAccessToken.getToken());

		try (SafeCloseable safeCloseable1 = CompanyThreadLocal.unlock();
			SafeCloseable safeCloseable2 =
				CompanyThreadLocal.setCompanyIdWithSafeCloseable(
					_company.getCompanyId())) {

			Assert.assertNull(
				_autoLogin.login(
					_getMockHttpServletRequest(_company.getCompanyId(), token),
					new MockHttpServletResponse()));
		}

		String[] credentials = _autoLogin.login(
			_getMockHttpServletRequest(user1.getCompanyId(), token),
			new MockHttpServletResponse());

		Assert.assertEquals(String.valueOf(user1.getUserId()), credentials[0]);
		Assert.assertNotEquals(
			String.valueOf(user3.getUserId()), credentials[0]);
	}

	private MockHttpServletRequest _getMockHttpServletRequest(
		long companyId, String token) {

		MockHttpServletRequest mockHttpServletRequest =
			new MockHttpServletRequest();

		mockHttpServletRequest.setAttribute(WebKeys.COMPANY_ID, companyId);
		mockHttpServletRequest.setParameter("punchOutAccessToken", token);

		return mockHttpServletRequest;
	}

	@Inject(filter = "type=punchout.access.token")
	private AutoLogin _autoLogin;

	private Company _company;

	@Inject
	private CompanyLocalService _companyLocalService;

	@Inject
	private GroupLocalService _groupLocalService;

	@Inject
	private PunchOutAccessTokenProvider _punchOutAccessTokenProvider;

}