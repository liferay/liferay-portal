/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.osb.faro.web.internal.controller.main;

import com.liferay.osb.faro.model.FaroUser;
import com.liferay.osb.faro.service.FaroUserLocalService;
import com.liferay.osb.faro.web.internal.exception.FaroException;
import com.liferay.petra.function.UnsafeRunnable;
import com.liferay.portal.kernel.model.Role;
import com.liferay.portal.kernel.model.RoleConstants;
import com.liferay.portal.kernel.security.permission.PermissionChecker;
import com.liferay.portal.kernel.security.permission.PermissionThreadLocal;
import com.liferay.portal.kernel.service.GroupLocalService;
import com.liferay.portal.kernel.service.RoleLocalService;
import com.liferay.portal.kernel.service.RoleLocalServiceUtil;
import com.liferay.portal.kernel.service.UserLocalServiceUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;

import jakarta.ws.rs.core.Response;

import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;

import org.mockito.MockedStatic;
import org.mockito.Mockito;

import org.springframework.test.util.ReflectionTestUtils;

/**
 * @author Nilton Vieira
 */
public class UserFaroControllerTest {

	@Before
	public void setUp() {
		ReflectionTestUtils.setField(
			_userFaroController, "_faroUserLocalService",
			_faroUserLocalService);
		ReflectionTestUtils.setField(
			_userFaroController, "_groupLocalService", _groupLocalService);
		ReflectionTestUtils.setField(
			_userFaroController, "_roleLocalService", _roleLocalService);

		Mockito.when(
			_permissionChecker.getUserId()
		).thenReturn(
			_USER_ID
		);
	}

	@Test
	public void testAccept() throws Exception {
		FaroUser faroUser = _mockFaroUser(
			RandomTestUtil.randomLong(), RandomTestUtil.randomLong(),
			RoleConstants.SITE_MEMBER);

		_assertFails(
			() -> _userFaroController.accept(
				_GROUP_ID, faroUser.getFaroUserId()));

		Mockito.verify(
			_faroUserLocalService, Mockito.never()
		).updateFaroUser(
			Mockito.any()
		);

		Mockito.verify(
			_groupLocalService, Mockito.never()
		).addUserGroup(
			Mockito.anyLong(), Mockito.anyLong()
		);
	}

	@Test
	public void testDelete() throws Exception {
		FaroUser faroUser = _mockFaroUser(
			_GROUP_ID, RandomTestUtil.randomLong(), RoleConstants.SITE_MEMBER);

		Mockito.when(
			_faroUserLocalService.deleteFaroUser(faroUser.getFaroUserId())
		).thenReturn(
			faroUser
		);

		try (MockedStatic<PermissionThreadLocal>
				permissionThreadLocalMockedStatic = Mockito.mockStatic(
					PermissionThreadLocal.class);
			MockedStatic<RoleLocalServiceUtil>
				roleLocalServiceUtilMockedStatic = Mockito.mockStatic(
					RoleLocalServiceUtil.class);
			MockedStatic<UserLocalServiceUtil>
				userLocalServiceUtilMockedStatic = Mockito.mockStatic(
					UserLocalServiceUtil.class)) {

			permissionThreadLocalMockedStatic.when(
				PermissionThreadLocal::getPermissionChecker
			).thenReturn(
				_permissionChecker
			);

			FaroUser currentFaroUser = _mockFaroUser(
				_GROUP_ID, _USER_ID, RoleConstants.SITE_ADMINISTRATOR);

			_assertFails(
				() -> _userFaroController.delete(
					_GROUP_ID, currentFaroUser.getFaroUserId()));

			FaroUser otherGroupFaroUser = _mockFaroUser(
				RandomTestUtil.randomLong(), RandomTestUtil.randomLong(),
				RoleConstants.SITE_MEMBER);

			_assertFails(
				() -> _userFaroController.delete(
					_GROUP_ID, otherGroupFaroUser.getFaroUserId()));

			FaroUser ownerFaroUser = _mockFaroUser(
				_GROUP_ID, RandomTestUtil.randomLong(),
				RoleConstants.SITE_OWNER);

			_assertFails(
				() -> _userFaroController.delete(
					_GROUP_ID, ownerFaroUser.getFaroUserId()));

			Mockito.verify(
				_faroUserLocalService, Mockito.never()
			).deleteFaroUser(
				Mockito.anyLong()
			);

			_userFaroController.delete(_GROUP_ID, faroUser.getFaroUserId());
		}

		Mockito.verify(
			_faroUserLocalService
		).deleteFaroUser(
			faroUser.getFaroUserId()
		);
	}

	@Test
	public void testGetFaroUserDisplay() throws Exception {
		FaroUser faroUser = _mockFaroUser(
			RandomTestUtil.randomLong(), RandomTestUtil.randomLong(),
			RoleConstants.SITE_MEMBER);

		_assertFails(
			() -> _userFaroController.getFaroUserDisplay(
				_GROUP_ID, faroUser.getFaroUserId()));
	}

	@Test
	public void testUpdate() throws Exception {
		try (MockedStatic<PermissionThreadLocal>
				permissionThreadLocalMockedStatic = Mockito.mockStatic(
					PermissionThreadLocal.class)) {

			permissionThreadLocalMockedStatic.when(
				PermissionThreadLocal::getPermissionChecker
			).thenReturn(
				_permissionChecker
			);

			FaroUser currentFaroUser = _mockFaroUser(
				_GROUP_ID, _USER_ID, RoleConstants.SITE_ADMINISTRATOR);

			_assertFails(
				() -> _userFaroController.update(
					_GROUP_ID, currentFaroUser.getFaroUserId(),
					RoleConstants.SITE_MEMBER, RandomTestUtil.randomString()));

			FaroUser otherGroupFaroUser = _mockFaroUser(
				RandomTestUtil.randomLong(), RandomTestUtil.randomLong(),
				RoleConstants.SITE_MEMBER);

			_assertFails(
				() -> _userFaroController.update(
					_GROUP_ID, otherGroupFaroUser.getFaroUserId(),
					RoleConstants.SITE_ADMINISTRATOR,
					RandomTestUtil.randomString()));
		}

		Mockito.verify(
			_faroUserLocalService, Mockito.never()
		).updateFaroUser(
			Mockito.any()
		);
	}

	private void _assertFails(UnsafeRunnable<Exception> unsafeRunnable)
		throws Exception {

		try {
			unsafeRunnable.run();

			Assert.fail();
		}
		catch (FaroException faroException) {
			Response response = faroException.getResponse();

			Assert.assertEquals(
				Response.Status.BAD_REQUEST.getStatusCode(),
				response.getStatus());
		}
	}

	private FaroUser _mockFaroUser(
			long groupId, long liveUserId, String roleName)
		throws Exception {

		FaroUser faroUser = Mockito.mock(FaroUser.class);

		long faroUserId = RandomTestUtil.randomLong();

		Mockito.when(
			faroUser.getFaroUserId()
		).thenReturn(
			faroUserId
		);

		Mockito.when(
			faroUser.getGroupId()
		).thenReturn(
			groupId
		);

		Mockito.when(
			faroUser.getLiveUserId()
		).thenReturn(
			liveUserId
		);

		long roleId = RandomTestUtil.randomLong();

		Mockito.when(
			faroUser.getRoleId()
		).thenReturn(
			roleId
		);

		Mockito.when(
			_faroUserLocalService.fetchFaroUser(faroUserId)
		).thenReturn(
			faroUser
		);

		Mockito.when(
			_faroUserLocalService.getFaroUser(faroUserId)
		).thenReturn(
			faroUser
		);

		Role role = Mockito.mock(Role.class);

		Mockito.when(
			role.getName()
		).thenReturn(
			roleName
		);

		Mockito.when(
			_roleLocalService.getRole(roleId)
		).thenReturn(
			role
		);

		return faroUser;
	}

	private static final long _GROUP_ID = RandomTestUtil.randomLong();

	private static final long _USER_ID = RandomTestUtil.randomLong();

	private final FaroUserLocalService _faroUserLocalService = Mockito.mock(
		FaroUserLocalService.class);
	private final GroupLocalService _groupLocalService = Mockito.mock(
		GroupLocalService.class);
	private final PermissionChecker _permissionChecker = Mockito.mock(
		PermissionChecker.class);
	private final RoleLocalService _roleLocalService = Mockito.mock(
		RoleLocalService.class);
	private final UserFaroController _userFaroController =
		new UserFaroController();

}