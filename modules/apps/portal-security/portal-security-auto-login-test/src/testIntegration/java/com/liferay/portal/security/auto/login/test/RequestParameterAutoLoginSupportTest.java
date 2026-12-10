/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.security.auto.login.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.portal.kernel.model.PasswordPolicy;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.security.auto.login.AutoLogin;
import com.liferay.portal.kernel.service.CompanyLocalService;
import com.liferay.portal.kernel.service.PasswordPolicyLocalService;
import com.liferay.portal.kernel.service.UserLocalService;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.rule.DeleteAfterTestRun;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;

import java.util.ArrayList;
import java.util.List;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

/**
 * @author Álvaro Saugar
 */
@RunWith(Arquillian.class)
public class RequestParameterAutoLoginSupportTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new LiferayIntegrationTestRule();

	@Test
	public void testLogin() throws Exception {
		_testLogin();
		_testLoginWithEncryptedPassword();
		_testLoginWithWrongPassword();
	}

	private String[] _login(String login, String password) throws Exception {
		MockHttpServletRequest mockHttpServletRequest =
			new MockHttpServletRequest();

		mockHttpServletRequest.addParameter("parameterAutoLoginLogin", login);
		mockHttpServletRequest.addParameter(
			"parameterAutoLoginPassword", password);
		mockHttpServletRequest.setAttribute(
			WebKeys.COMPANY_ID, TestPropsValues.getCompanyId());

		return _autoLogin.login(
			mockHttpServletRequest, new MockHttpServletResponse());
	}

	private void _testLogin() throws Exception {
		User user = UserTestUtil.addUser(
			_companyLocalService.getCompany(TestPropsValues.getCompanyId()),
			_PASSWORD);

		_users.add(user);

		Assert.assertArrayEquals(
			new String[] {
				String.valueOf(user.getUserId()), _PASSWORD,
				Boolean.FALSE.toString()
			},
			_login(user.getEmailAddress(), _PASSWORD));
	}

	private void _testLoginWithEncryptedPassword() throws Exception {
		User user = UserTestUtil.addUser(
			_companyLocalService.getCompany(TestPropsValues.getCompanyId()),
			_PASSWORD);

		_users.add(user);

		Assert.assertNull(_login(user.getEmailAddress(), user.getPassword()));
	}

	private void _testLoginWithWrongPassword() throws Exception {
		PasswordPolicy passwordPolicy =
			_passwordPolicyLocalService.getDefaultPasswordPolicy(
				TestPropsValues.getCompanyId());

		PasswordPolicy originalPasswordPolicy =
			(PasswordPolicy)passwordPolicy.clone();

		passwordPolicy.setLockout(true);
		passwordPolicy.setMaxFailure(3);

		passwordPolicy = _passwordPolicyLocalService.updatePasswordPolicy(
			passwordPolicy);

		try {
			User user = UserTestUtil.addUser(
				_companyLocalService.getCompany(TestPropsValues.getCompanyId()),
				_PASSWORD);

			_users.add(user);

			Assert.assertNull(
				_login(user.getEmailAddress(), RandomTestUtil.randomString()));
			Assert.assertNull(
				_login(user.getEmailAddress(), RandomTestUtil.randomString()));
			Assert.assertNull(
				_login(user.getEmailAddress(), RandomTestUtil.randomString()));

			user = _userLocalService.getUser(user.getUserId());

			Assert.assertEquals(3, user.getFailedLoginAttempts());
			Assert.assertTrue(user.isLockout());
		}
		finally {
			passwordPolicy.setLockout(originalPasswordPolicy.isLockout());
			passwordPolicy.setMaxFailure(
				originalPasswordPolicy.getMaxFailure());

			_passwordPolicyLocalService.updatePasswordPolicy(passwordPolicy);
		}
	}

	private static final String _PASSWORD = RandomTestUtil.randomString();

	@Inject(
		filter = "component.name=com.liferay.portal.security.auto.login.request.parameter.RequestParameterAutoLoginSupport"
	)
	private AutoLogin _autoLogin;

	@Inject
	private CompanyLocalService _companyLocalService;

	@Inject
	private PasswordPolicyLocalService _passwordPolicyLocalService;

	@Inject
	private UserLocalService _userLocalService;

	@DeleteAfterTestRun
	private final List<User> _users = new ArrayList<>();

}