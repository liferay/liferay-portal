/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.users.admin.web.internal.portlet.action.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.portal.kernel.model.Company;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.portlet.bridges.mvc.MVCResourceCommand;
import com.liferay.portal.kernel.service.CompanyLocalService;
import com.liferay.portal.kernel.test.portlet.MockLiferayResourceRequest;
import com.liferay.portal.kernel.test.portlet.MockLiferayResourceResponse;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;

import jakarta.portlet.ResourceResponse;

import jakarta.servlet.http.HttpServletResponse;

import java.util.HashMap;
import java.util.Map;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Regisson Aguiar
 */
@RunWith(Arquillian.class)
public class AuthenticateUserMVCResourceCommandTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new LiferayIntegrationTestRule();

	@Test
	public void testServeResource() throws Exception {
		Company company = _companyLocalService.getCompany(
			TestPropsValues.getCompanyId());
		String password1 = RandomTestUtil.randomString();

		User user1 = UserTestUtil.addUser(company, password1);

		String password2 = RandomTestUtil.randomString();

		User user2 = UserTestUtil.addUser(company, password2);

		_testServeResource(HttpServletResponse.SC_OK, password1, user1, user2);
		_testServeResource(
			HttpServletResponse.SC_UNAUTHORIZED, password2, user1, user2);
	}

	private void _testServeResource(
			int expectedStatusCode, String password, User signedInUser,
			User user)
		throws Exception {

		MockLiferayResourceRequest mockLiferayResourceRequest =
			new MockLiferayResourceRequest();

		mockLiferayResourceRequest.setAttribute(
			WebKeys.USER_ID, signedInUser.getUserId());
		mockLiferayResourceRequest.setParameter("password", password);
		mockLiferayResourceRequest.setParameter(
			"userId", String.valueOf(user.getUserId()));

		MockLiferayResourceResponse mockLiferayResourceResponse =
			new TestMockLiferayResourceResponse();

		_mvcResourceCommand.serveResource(
			mockLiferayResourceRequest, mockLiferayResourceResponse);

		Assert.assertEquals(
			String.valueOf(expectedStatusCode),
			mockLiferayResourceResponse.getProperty(
				ResourceResponse.HTTP_STATUS_CODE));
	}

	@Inject
	private CompanyLocalService _companyLocalService;

	@Inject(filter = "mvc.command.name=/users_admin/authenticate_user")
	private MVCResourceCommand _mvcResourceCommand;

	private static class TestMockLiferayResourceResponse
		extends MockLiferayResourceResponse {

		@Override
		public String getProperty(String name) {
			return _properties.get(name);
		}

		@Override
		public void setProperty(String property, String value) {
			_properties.put(property, value);
		}

		private final Map<String, String> _properties = new HashMap<>();

	}

}