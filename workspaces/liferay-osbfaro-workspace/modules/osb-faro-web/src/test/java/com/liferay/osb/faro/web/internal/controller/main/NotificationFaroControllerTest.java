/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.osb.faro.web.internal.controller.main;

import com.liferay.osb.faro.model.FaroNotification;
import com.liferay.osb.faro.service.FaroNotificationLocalService;
import com.liferay.portal.kernel.security.permission.PermissionChecker;
import com.liferay.portal.kernel.security.permission.PermissionThreadLocal;
import com.liferay.portal.kernel.test.util.RandomTestUtil;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import org.mockito.Mockito;

import org.springframework.test.util.ReflectionTestUtils;

/**
 * @author Eudaldo Alonso
 */
public class NotificationFaroControllerTest {

	@Before
	public void setUp() {
		ReflectionTestUtils.setField(
			_notificationFaroController, "_faroNotificationLocalService",
			_faroNotificationLocalService);

		Mockito.when(
			_permissionChecker.getUserId()
		).thenReturn(
			_USER_ID
		);

		PermissionThreadLocal.setPermissionChecker(_permissionChecker);
	}

	@After
	public void tearDown() {
		PermissionThreadLocal.setPermissionChecker(null);
	}

	@Test
	public void testDeleteNotification() throws Exception {
		long faroNotificationId = RandomTestUtil.randomLong();
		long groupId = RandomTestUtil.randomLong();

		_notificationFaroController.deleteNotification(
			groupId, faroNotificationId);

		Mockito.verify(
			_faroNotificationLocalService
		).deleteFaroNotification(
			faroNotificationId, groupId, _USER_ID
		);
	}

	@Test
	public void testReadNotification() throws Exception {
		long faroNotificationId = RandomTestUtil.randomLong();
		long groupId = RandomTestUtil.randomLong();

		Mockito.when(
			_faroNotificationLocalService.getFaroNotification(
				faroNotificationId, groupId, _USER_ID)
		).thenReturn(
			_faroNotification
		);

		_notificationFaroController.readNotification(
			groupId, faroNotificationId);

		Mockito.verify(
			_faroNotification
		).setRead(
			true
		);

		Mockito.verify(
			_faroNotificationLocalService
		).updateFaroNotification(
			_faroNotification
		);
	}

	private static final long _USER_ID = RandomTestUtil.randomLong();

	private final FaroNotification _faroNotification = Mockito.mock(
		FaroNotification.class);
	private final FaroNotificationLocalService _faroNotificationLocalService =
		Mockito.mock(FaroNotificationLocalService.class);
	private final NotificationFaroController _notificationFaroController =
		new NotificationFaroController();
	private final PermissionChecker _permissionChecker = Mockito.mock(
		PermissionChecker.class);

}