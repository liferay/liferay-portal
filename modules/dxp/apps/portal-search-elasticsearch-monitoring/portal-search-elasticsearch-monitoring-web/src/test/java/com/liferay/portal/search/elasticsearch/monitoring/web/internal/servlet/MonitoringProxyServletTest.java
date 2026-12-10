/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.search.elasticsearch.monitoring.web.internal.servlet;

import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.security.auth.PrincipalException;
import com.liferay.portal.kernel.security.permission.ActionKeys;
import com.liferay.portal.kernel.security.permission.PermissionChecker;
import com.liferay.portal.kernel.security.permission.PermissionCheckerFactory;
import com.liferay.portal.kernel.util.Portal;
import com.liferay.portal.search.elasticsearch.monitoring.web.internal.constants.MonitoringPortletKeys;
import com.liferay.portal.search.elasticsearch.monitoring.web.internal.constants.MonitoringProxyServletWebKeys;
import com.liferay.portal.search.elasticsearch.monitoring.web.internal.servlet.display.context.ErrorDisplayContext;
import com.liferay.portal.test.rule.LiferayUnitTestRule;

import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

import org.mockito.Mockito;

import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

/**
 * @author Felipe Lorenz
 */
public class MonitoringProxyServletTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Before
	public void setUp() throws Exception {
		Mockito.when(
			_permissionChecker.hasPermission(
				Mockito.anyLong(), Mockito.eq(MonitoringPortletKeys.MONITORING),
				Mockito.eq(MonitoringPortletKeys.MONITORING),
				Mockito.eq(ActionKeys.VIEW))
		).thenReturn(
			true
		);

		Mockito.when(
			_permissionCheckerFactory.create(_user)
		).thenReturn(
			_permissionChecker
		);

		Mockito.when(
			_portal.getUser(_mockHttpServletRequest)
		).thenReturn(
			_user
		);

		_monitoringProxyServlet.permissionCheckerFactory =
			_permissionCheckerFactory;
		_monitoringProxyServlet.portal = _portal;
	}

	@Test
	public void testService() throws Exception {
		_monitoringProxyServlet.service(
			_mockHttpServletRequest, new MockHttpServletResponse());

		Assert.assertTrue(
			_getException() instanceof PrincipalException.MustHavePermission);

		Mockito.when(
			_permissionChecker.isOmniadmin()
		).thenReturn(
			true
		);

		_monitoringProxyServlet.service(
			_mockHttpServletRequest, new MockHttpServletResponse());

		Assert.assertFalse(_getException() instanceof PrincipalException);
	}

	private Exception _getException() {
		ErrorDisplayContext errorDisplayContext =
			(ErrorDisplayContext)_mockHttpServletRequest.getAttribute(
				MonitoringProxyServletWebKeys.ERROR_DISPLAY_CONTEXT);

		return errorDisplayContext.getException();
	}

	private final MockHttpServletRequest _mockHttpServletRequest =
		new MockHttpServletRequest();
	private final MonitoringProxyServlet _monitoringProxyServlet =
		new MonitoringProxyServlet();
	private final PermissionChecker _permissionChecker = Mockito.mock(
		PermissionChecker.class);
	private final PermissionCheckerFactory _permissionCheckerFactory =
		Mockito.mock(PermissionCheckerFactory.class);
	private final Portal _portal = Mockito.mock(Portal.class);
	private final User _user = Mockito.mock(User.class);

}