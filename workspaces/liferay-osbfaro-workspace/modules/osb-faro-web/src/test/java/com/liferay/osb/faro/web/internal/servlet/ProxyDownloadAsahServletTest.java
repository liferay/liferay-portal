/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.osb.faro.web.internal.servlet;

import com.liferay.osb.faro.constants.FaroUserConstants;
import com.liferay.osb.faro.model.FaroProject;
import com.liferay.osb.faro.model.FaroUser;
import com.liferay.osb.faro.service.FaroUserLocalServiceUtil;
import com.liferay.osb.faro.web.internal.util.FaroProjectThreadLocal;
import com.liferay.portal.kernel.model.Role;
import com.liferay.portal.kernel.model.RoleConstants;
import com.liferay.portal.kernel.security.permission.PermissionChecker;
import com.liferay.portal.kernel.security.permission.PermissionThreadLocal;
import com.liferay.portal.kernel.service.RoleLocalServiceUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;

import jakarta.servlet.ServletOutputStream;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.ByteArrayInputStream;

import java.net.HttpURLConnection;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import org.mockito.MockedStatic;
import org.mockito.Mockito;

/**
 * @author Eudaldo Alonso
 */
public class ProxyDownloadAsahServletTest {

	@Before
	public void setUp() throws Exception {
		_setUpFaroProject();
		_setUpFaroUser();
		_setUpHttpServletResponse();
		_setUpHttpURLConnection();
		_setUpPermissionChecker();
	}

	@After
	public void tearDown() {
		FaroProjectThreadLocal.removeFaroProject();

		_faroUserLocalServiceUtilMockedStatic.close();
		_permissionThreadLocalMockedStatic.close();
		_roleLocalServiceUtilMockedStatic.close();
	}

	@Test
	public void testDoGet() throws Exception {
		_testDoGetWithGroupAdmin();
		_testDoGetWithGroupMember();
	}

	@Test
	public void testDoPost() throws Exception {
		_testDoPostWithGroupAdmin();
		_testDoPostWithGroupMember();
	}

	private void _assertAllowed() throws Exception {
		Mockito.verify(
			_httpServletResponse, Mockito.never()
		).sendError(
			Mockito.anyInt(), Mockito.anyString()
		);

		Mockito.verify(
			_httpURLConnection
		).getInputStream();
	}

	private void _assertForbidden() throws Exception {
		Mockito.verifyNoInteractions(_httpServletRequest);

		Mockito.verify(
			_httpServletResponse
		).sendError(
			HttpServletResponse.SC_FORBIDDEN,
			"You do not have the required permissions"
		);
	}

	private void _setUpFaroProject() {
		Mockito.when(
			_faroProject.getGroupId()
		).thenReturn(
			_GROUP_ID
		);

		FaroProjectThreadLocal.setFaroProject(_faroProject);
	}

	private void _setUpFaroUser() {
		_faroUserLocalServiceUtilMockedStatic.when(
			() -> FaroUserLocalServiceUtil.fetchFaroUser(_GROUP_ID, _USER_ID)
		).thenReturn(
			_faroUser
		);

		Mockito.when(
			_faroUser.getRoleId()
		).thenReturn(
			_ROLE_ID
		);

		Mockito.when(
			_faroUser.getStatus()
		).thenReturn(
			FaroUserConstants.STATUS_APPROVED
		);
	}

	private void _setUpHttpServletResponse() throws Exception {
		Mockito.when(
			_httpServletResponse.getOutputStream()
		).thenReturn(
			_servletOutputStream
		);
	}

	private void _setUpHttpURLConnection() throws Exception {
		Mockito.doReturn(
			_httpURLConnection
		).when(
			_proxyDownloadAsahServlet
		).openHttpURLConnection(
			_httpServletRequest, "/o/proxy/download"
		);

		Mockito.when(
			_httpURLConnection.getInputStream()
		).thenReturn(
			new ByteArrayInputStream(new byte[0])
		);

		Mockito.doNothing(
		).when(
			_proxyDownloadAsahServlet
		).transferRequestBody(
			_httpServletRequest, _httpURLConnection
		);
	}

	private void _setUpPermissionChecker() {
		_permissionThreadLocalMockedStatic.when(
			PermissionThreadLocal::getPermissionChecker
		).thenReturn(
			_permissionChecker
		);

		Mockito.when(
			_permissionChecker.getUserId()
		).thenReturn(
			_USER_ID
		);
	}

	private void _setUpRole(String roleName) {
		_roleLocalServiceUtilMockedStatic.when(
			() -> RoleLocalServiceUtil.fetchRole(_ROLE_ID)
		).thenReturn(
			_role
		);

		Mockito.when(
			_role.getName()
		).thenReturn(
			roleName
		);
	}

	private void _testDoGetWithGroupAdmin() throws Exception {
		_setUpRole(RoleConstants.SITE_ADMINISTRATOR);

		_proxyDownloadAsahServlet.doGet(
			_httpServletRequest, _httpServletResponse);

		_assertAllowed();
	}

	private void _testDoGetWithGroupMember() throws Exception {
		_setUpRole(RoleConstants.SITE_MEMBER);

		_proxyDownloadAsahServlet.doGet(
			_httpServletRequest, _httpServletResponse);

		_assertForbidden();
	}

	private void _testDoPostWithGroupAdmin() throws Exception {
		_setUpRole(RoleConstants.SITE_ADMINISTRATOR);

		_proxyDownloadAsahServlet.doPost(
			_httpServletRequest, _httpServletResponse);

		_assertAllowed();
	}

	private void _testDoPostWithGroupMember() throws Exception {
		_setUpRole(RoleConstants.SITE_MEMBER);

		_proxyDownloadAsahServlet.doPost(
			_httpServletRequest, _httpServletResponse);

		_assertForbidden();
	}

	private static final long _GROUP_ID = RandomTestUtil.randomLong();

	private static final long _ROLE_ID = RandomTestUtil.randomLong();

	private static final long _USER_ID = RandomTestUtil.randomLong();

	private final FaroProject _faroProject = Mockito.mock(FaroProject.class);
	private final FaroUser _faroUser = Mockito.mock(FaroUser.class);
	private final MockedStatic<FaroUserLocalServiceUtil>
		_faroUserLocalServiceUtilMockedStatic = Mockito.mockStatic(
			FaroUserLocalServiceUtil.class);
	private final HttpServletRequest _httpServletRequest = Mockito.mock(
		HttpServletRequest.class);
	private final HttpServletResponse _httpServletResponse = Mockito.mock(
		HttpServletResponse.class);
	private final HttpURLConnection _httpURLConnection = Mockito.mock(
		HttpURLConnection.class);
	private final PermissionChecker _permissionChecker = Mockito.mock(
		PermissionChecker.class);
	private final MockedStatic<PermissionThreadLocal>
		_permissionThreadLocalMockedStatic = Mockito.mockStatic(
			PermissionThreadLocal.class);
	private final ProxyDownloadAsahServlet _proxyDownloadAsahServlet =
		Mockito.spy(new ProxyDownloadAsahServlet());
	private final Role _role = Mockito.mock(Role.class);
	private final MockedStatic<RoleLocalServiceUtil>
		_roleLocalServiceUtilMockedStatic = Mockito.mockStatic(
			RoleLocalServiceUtil.class);
	private final ServletOutputStream _servletOutputStream = Mockito.mock(
		ServletOutputStream.class);

}