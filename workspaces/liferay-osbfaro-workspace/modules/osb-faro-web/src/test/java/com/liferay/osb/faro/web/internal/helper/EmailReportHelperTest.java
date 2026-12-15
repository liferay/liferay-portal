/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.osb.faro.web.internal.helper;

import com.liferay.osb.faro.constants.FaroUserConstants;
import com.liferay.osb.faro.model.FaroProject;
import com.liferay.osb.faro.model.FaroUser;
import com.liferay.osb.faro.service.FaroProjectLocalService;
import com.liferay.osb.faro.service.FaroUserLocalService;
import com.liferay.portal.kernel.service.UserLocalService;
import com.liferay.portal.kernel.test.util.RandomTestUtil;

import org.junit.Before;
import org.junit.Test;

import org.mockito.Mockito;

import org.springframework.test.util.ReflectionTestUtils;

/**
 * @author Eudaldo Alonso
 */
public class EmailReportHelperTest {

	@Before
	public void setUp() {
		ReflectionTestUtils.setField(
			_emailReportHelper, "_faroProjectLocalService",
			_faroProjectLocalService);
		ReflectionTestUtils.setField(
			_emailReportHelper, "_faroUserLocalService", _faroUserLocalService);
		ReflectionTestUtils.setField(
			_emailReportHelper, "_userLocalService", _userLocalService);

		Mockito.when(
			_faroProjectLocalService.fetchFaroProjectByGroupId(
				Mockito.anyLong())
		).thenReturn(
			Mockito.mock(FaroProject.class)
		);
	}

	@Test
	public void testSendEmail() throws Exception {
		_testSendEmailWithApprovedFaroUser();
		_testSendEmailWithPendingFaroUser();
		_testSendEmailWithoutFaroUser();
	}

	private void _setUpFaroUser(int status, long userId) {
		Mockito.when(
			_faroUser.getStatus()
		).thenReturn(
			status
		);

		Mockito.when(
			_faroUserLocalService.fetchFaroUser(
				Mockito.anyLong(), Mockito.eq(userId))
		).thenReturn(
			_faroUser
		);
	}

	private void _testSendEmailWithApprovedFaroUser() throws Exception {
		long userId = RandomTestUtil.randomLong();

		_setUpFaroUser(FaroUserConstants.STATUS_APPROVED, userId);

		_emailReportHelper.sendEmail(
			RandomTestUtil.randomString(), RandomTestUtil.randomString(),
			RandomTestUtil.randomLong(), userId);

		Mockito.verify(
			_userLocalService
		).fetchUser(
			userId
		);
	}

	private void _testSendEmailWithPendingFaroUser() throws Exception {
		long userId = RandomTestUtil.randomLong();

		_setUpFaroUser(FaroUserConstants.STATUS_PENDING, userId);

		_emailReportHelper.sendEmail(
			RandomTestUtil.randomString(), RandomTestUtil.randomString(),
			RandomTestUtil.randomLong(), userId);

		Mockito.verify(
			_userLocalService, Mockito.never()
		).fetchUser(
			userId
		);
	}

	private void _testSendEmailWithoutFaroUser() throws Exception {
		long userId = RandomTestUtil.randomLong();

		_emailReportHelper.sendEmail(
			RandomTestUtil.randomString(), RandomTestUtil.randomString(),
			RandomTestUtil.randomLong(), userId);

		Mockito.verify(
			_userLocalService, Mockito.never()
		).fetchUser(
			userId
		);
	}

	private final EmailReportHelper _emailReportHelper =
		new EmailReportHelper();
	private final FaroProjectLocalService _faroProjectLocalService =
		Mockito.mock(FaroProjectLocalService.class);
	private final FaroUser _faroUser = Mockito.mock(FaroUser.class);
	private final FaroUserLocalService _faroUserLocalService = Mockito.mock(
		FaroUserLocalService.class);
	private final UserLocalService _userLocalService = Mockito.mock(
		UserLocalService.class);

}