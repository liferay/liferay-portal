/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.osb.faro.web.internal.controller.contacts;

import com.liferay.osb.faro.engine.client.ContactsEngineClient;
import com.liferay.osb.faro.engine.client.model.AccountLifecycleMetricDefinition;
import com.liferay.osb.faro.engine.client.model.ErrorResponse;
import com.liferay.osb.faro.model.FaroProject;
import com.liferay.osb.faro.service.FaroProjectLocalService;
import com.liferay.osb.faro.web.internal.exception.FaroException;
import com.liferay.osb.faro.web.internal.model.display.FaroFDSResultsDisplay;
import com.liferay.osb.faro.web.internal.param.FaroParam;
import com.liferay.portal.kernel.security.permission.PermissionChecker;
import com.liferay.portal.kernel.security.permission.PermissionThreadLocal;
import com.liferay.portal.kernel.test.util.RandomTestUtil;

import jakarta.ws.rs.core.Response;

import java.util.List;

import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;

import org.mockito.MockedStatic;
import org.mockito.Mockito;

import org.springframework.test.util.ReflectionTestUtils;

/**
 * @author Leslie Wong
 */
public class AccountLifecycleMetricFaroControllerTest {

	@Before
	public void setUp() throws Exception {
		Mockito.when(
			_faroProjectLocalService.getFaroProjectByGroupId(Mockito.anyLong())
		).thenReturn(
			_faroProject
		);

		Mockito.when(
			_permissionChecker.getUserId()
		).thenReturn(
			_USER_ID
		);

		_permissionThreadLocalMockedStatic.when(
			PermissionThreadLocal::getPermissionChecker
		).thenReturn(
			_permissionChecker
		);

		ReflectionTestUtils.setField(
			_accountLifecycleMetricFaroController, "contactsEngineClient",
			_contactsEngineClient);
		ReflectionTestUtils.setField(
			_accountLifecycleMetricFaroController, "faroProjectLocalService",
			_faroProjectLocalService);
	}

	@After
	public void tearDown() {
		_permissionThreadLocalMockedStatic.close();
	}

	@Test
	public void testCreateAccountLifecycleMetricDefinition() throws Exception {
		AccountLifecycleMetricDefinition accountLifecycleMetricDefinition =
			new AccountLifecycleMetricDefinition();
		String channelId = RandomTestUtil.randomString();

		Mockito.when(
			_contactsEngineClient.addAccountLifecycleMetricDefinition(
				_faroProject, accountLifecycleMetricDefinition, channelId,
				_USER_ID)
		).thenReturn(
			accountLifecycleMetricDefinition
		);

		Assert.assertSame(
			accountLifecycleMetricDefinition,
			_accountLifecycleMetricFaroController.
				createAccountLifecycleMetricDefinition(
					RandomTestUtil.randomLong(),
					new FaroParam<>(accountLifecycleMetricDefinition),
					channelId));

		try {
			_accountLifecycleMetricFaroController.
				createAccountLifecycleMetricDefinition(
					RandomTestUtil.randomLong(),
					new FaroParam<>(accountLifecycleMetricDefinition), null);

			Assert.fail();
		}
		catch (FaroException faroException) {
			Response response = faroException.getResponse();

			ErrorResponse errorResponse = (ErrorResponse)response.getEntity();

			Assert.assertEquals(
				"Invalid channel ID: null", errorResponse.getMessage());

			Assert.assertEquals(
				Response.Status.BAD_REQUEST.getStatusCode(),
				response.getStatus());
		}
	}

	@Test
	public void testDeleteAccountLifecycleMetricDefinition() throws Exception {
		long groupId = RandomTestUtil.randomLong();
		String id = RandomTestUtil.randomString();
		String replacementAccountLifecycleMetricId =
			RandomTestUtil.randomString();

		_accountLifecycleMetricFaroController.
			deleteAccountLifecycleMetricDefinition(
				groupId, id, replacementAccountLifecycleMetricId);

		Mockito.verify(
			_contactsEngineClient
		).deleteAccountLifecycleMetricDefinition(
			_faroProject, id, replacementAccountLifecycleMetricId
		);

		Mockito.verify(
			_faroProjectLocalService
		).getFaroProjectByGroupId(
			groupId
		);
	}

	@Test
	public void testGetAccountLifecycleMetricDefinitionsFaroFDSResultsDisplay()
		throws Exception {

		List<AccountLifecycleMetricDefinition>
			accountLifecycleMetricDefinitions = List.of(
				new AccountLifecycleMetricDefinition(),
				new AccountLifecycleMetricDefinition());
		long channelId = RandomTestUtil.randomLong();
		String source = RandomTestUtil.randomString();

		Mockito.when(
			_contactsEngineClient.getAccountLifecycleMetricDefinitions(
				_faroProject, channelId, source)
		).thenReturn(
			accountLifecycleMetricDefinitions
		);

		long groupId = RandomTestUtil.randomLong();

		FaroFDSResultsDisplay<AccountLifecycleMetricDefinition>
			faroFDSResultsDisplay =
				_accountLifecycleMetricFaroController.
					getAccountLifecycleMetricDefinitionsFaroFDSResultsDisplay(
						groupId, channelId, source);

		Assert.assertEquals(
			accountLifecycleMetricDefinitions,
			faroFDSResultsDisplay.getItems());
		Assert.assertEquals(1, faroFDSResultsDisplay.getLastPage());
		Assert.assertEquals(1, faroFDSResultsDisplay.getPage());
		Assert.assertEquals(2, faroFDSResultsDisplay.getPageSize());
		Assert.assertEquals(2, faroFDSResultsDisplay.getTotalCount());

		Mockito.verify(
			_faroProjectLocalService
		).getFaroProjectByGroupId(
			groupId
		);
	}

	@Test
	public void testUpdateAccountLifecycleMetricDefinition() throws Exception {
		AccountLifecycleMetricDefinition accountLifecycleMetricDefinition =
			new AccountLifecycleMetricDefinition();

		Mockito.when(
			_contactsEngineClient.updateAccountLifecycleMetricDefinition(
				_faroProject, accountLifecycleMetricDefinition, _USER_ID)
		).thenReturn(
			accountLifecycleMetricDefinition
		);

		String id = RandomTestUtil.randomString();

		Assert.assertSame(
			accountLifecycleMetricDefinition,
			_accountLifecycleMetricFaroController.
				updateAccountLifecycleMetricDefinition(
					RandomTestUtil.randomLong(), id,
					new FaroParam<>(accountLifecycleMetricDefinition)));

		Assert.assertEquals(id, accountLifecycleMetricDefinition.getId());
	}

	private static final long _USER_ID = RandomTestUtil.randomLong();

	private final AccountLifecycleMetricFaroController
		_accountLifecycleMetricFaroController =
			new AccountLifecycleMetricFaroController();
	private final ContactsEngineClient _contactsEngineClient = Mockito.mock(
		ContactsEngineClient.class);
	private final FaroProject _faroProject = Mockito.mock(FaroProject.class);
	private final FaroProjectLocalService _faroProjectLocalService =
		Mockito.mock(FaroProjectLocalService.class);
	private final PermissionChecker _permissionChecker = Mockito.mock(
		PermissionChecker.class);
	private final MockedStatic<PermissionThreadLocal>
		_permissionThreadLocalMockedStatic = Mockito.mockStatic(
			PermissionThreadLocal.class);

}