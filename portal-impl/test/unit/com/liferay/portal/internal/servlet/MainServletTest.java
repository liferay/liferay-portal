/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.internal.servlet;

import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.service.UserLocalService;
import com.liferay.portal.kernel.service.UserLocalServiceUtil;
import com.liferay.portal.kernel.service.UserLocalServiceWrapper;
import com.liferay.portal.kernel.servlet.ProtectedServletRequest;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.util.PortalUtil;
import com.liferay.portal.model.impl.UserImpl;
import com.liferay.portal.test.rule.LiferayUnitTestRule;
import com.liferay.portal.util.PortalImpl;

import jakarta.servlet.http.HttpServletRequest;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

import org.springframework.mock.web.MockHttpServletRequest;

/**
 * @author Shuyang Zhou
 */
public class MainServletTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Test
	public void testHideRemoteUserOfAnotherCompany() throws Exception {
		PortalUtil portalUtil = new PortalUtil();

		portalUtil.setPortal(new PortalImpl());

		long companyId = RandomTestUtil.randomLong();

		User user = new UserImpl();

		user.setUserId(RandomTestUtil.randomLong());
		user.setCompanyId(companyId);

		UserLocalService userLocalService = UserLocalServiceUtil.getService();

		UserLocalServiceUtil.setService(
			new UserLocalServiceWrapper() {

				@Override
				public User fetchUserById(long userId) {
					if (userId == user.getUserId()) {
						return user;
					}

					return null;
				}

			});

		try {
			String remoteUser = String.valueOf(user.getUserId());

			HttpServletRequest httpServletRequest =
				_hideRemoteUserOfAnotherCompany(companyId, remoteUser);

			Assert.assertEquals(remoteUser, httpServletRequest.getRemoteUser());

			String deletedRemoteUser = String.valueOf(
				RandomTestUtil.randomLong());

			httpServletRequest = _hideRemoteUserOfAnotherCompany(
				companyId, deletedRemoteUser);

			Assert.assertEquals(
				deletedRemoteUser, httpServletRequest.getRemoteUser());

			user.setCompanyId(RandomTestUtil.randomLong());

			httpServletRequest = _hideRemoteUserOfAnotherCompany(
				companyId, remoteUser);

			Assert.assertNull(PortalUtil.getUser(httpServletRequest));
			Assert.assertNull(httpServletRequest.getRemoteUser());
			Assert.assertNull(httpServletRequest.getUserPrincipal());
		}
		finally {
			UserLocalServiceUtil.setService(userLocalService);
		}
	}

	private HttpServletRequest _hideRemoteUserOfAnotherCompany(
		long companyId, String remoteUser) {

		return ReflectionTestUtil.invoke(
			new MainServlet(), "_hideRemoteUserOfAnotherCompany",
			new Class<?>[] {HttpServletRequest.class, long.class},
			new ProtectedServletRequest(
				new MockHttpServletRequest(), remoteUser),
			companyId);
	}

}