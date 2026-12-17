/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.servlet.filters.autologin;

import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.module.util.SystemBundleUtil;
import com.liferay.portal.kernel.security.auth.CompanyThreadLocal;
import com.liferay.portal.kernel.security.auto.login.AutoLogin;
import com.liferay.portal.kernel.security.auto.login.BaseAutoLogin;
import com.liferay.portal.kernel.service.UserLocalService;
import com.liferay.portal.kernel.service.UserLocalServiceUtil;
import com.liferay.portal.kernel.service.UserLocalServiceWrapper;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.util.PortalUtil;
import com.liferay.portal.kernel.util.ProxyFactory;
import com.liferay.portal.model.impl.UserImpl;
import com.liferay.portal.test.rule.LiferayUnitTestRule;
import com.liferay.portal.util.PortalImpl;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

import org.osgi.framework.BundleContext;
import org.osgi.framework.ServiceRegistration;

import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

/**
 * @author Leon Chi
 */
public class AutoLoginFilterTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Test
	public void testDoFilter() throws IOException, ServletException {
		PortalUtil portalUtil = new PortalUtil();

		portalUtil.setPortal(new PortalImpl());

		BundleContext bundleContext = SystemBundleUtil.getBundleContext();

		boolean[] calledLogin = {false};

		ServiceRegistration<AutoLogin> serviceRegistration =
			bundleContext.registerService(
				AutoLogin.class,
				new BaseAutoLogin() {

					@Override
					protected String[] doLogin(
						HttpServletRequest httpServletRequest,
						HttpServletResponse httpServletResponse) {

						calledLogin[0] = true;

						return null;
					}

				},
				null);

		AutoLoginFilter autoLoginFilter = new AutoLoginFilter();

		autoLoginFilter.doFilter(
			new HttpServletRequestWrapper(
				ProxyFactory.newDummyInstance(HttpServletRequest.class)) {

				@Override
				public String getRequestURI() {
					return StringPool.BLANK;
				}

				@Override
				public HttpSession getSession() {
					return ProxyFactory.newDummyInstance(HttpSession.class);
				}

			},
			null, ProxyFactory.newDummyInstance(FilterChain.class));

		try {
			Assert.assertTrue("Login method should be invoked", calledLogin[0]);
		}
		finally {
			serviceRegistration.unregister();
		}

		_testDoFilterWithUserOfAnotherCompany();
	}

	private String _getRemoteUser() throws IOException, ServletException {
		AutoLoginFilter autoLoginFilter = new AutoLoginFilter();
		MockFilterChain mockFilterChain = new MockFilterChain();

		autoLoginFilter.doFilter(
			new MockHttpServletRequest(), new MockHttpServletResponse(),
			mockFilterChain);

		HttpServletRequest httpServletRequest =
			(HttpServletRequest)mockFilterChain.getRequest();

		return httpServletRequest.getRemoteUser();
	}

	private void _testDoFilterWithUserOfAnotherCompany()
		throws IOException, ServletException {

		User user = new UserImpl();

		user.setUserId(RandomTestUtil.randomLong());
		user.setCompanyId(CompanyThreadLocal.getCompanyId());

		UserLocalService userLocalService = UserLocalServiceUtil.getService();

		UserLocalServiceUtil.setService(
			new UserLocalServiceWrapper() {

				@Override
				public User fetchUserById(long userId) {
					return user;
				}

			});

		BundleContext bundleContext = SystemBundleUtil.getBundleContext();

		ServiceRegistration<AutoLogin> serviceRegistration =
			bundleContext.registerService(
				AutoLogin.class,
				new BaseAutoLogin() {

					@Override
					protected String[] doLogin(
						HttpServletRequest httpServletRequest,
						HttpServletResponse httpServletResponse) {

						return new String[] {
							String.valueOf(user.getUserId()), StringPool.BLANK,
							Boolean.FALSE.toString()
						};
					}

				},
				null);

		try {
			Assert.assertEquals(
				String.valueOf(user.getUserId()), _getRemoteUser());

			user.setCompanyId(RandomTestUtil.randomLong());

			Assert.assertNull(_getRemoteUser());
		}
		finally {
			serviceRegistration.unregister();

			UserLocalServiceUtil.setService(userLocalService);
		}
	}

}