/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.osb.faro.web.internal.controller.contacts;

import com.liferay.osb.faro.engine.client.ContactsEngineClient;
import com.liferay.osb.faro.model.FaroProject;
import com.liferay.osb.faro.service.FaroProjectLocalService;
import com.liferay.osb.faro.web.internal.param.FaroParam;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.util.HashMapBuilder;

import java.util.List;
import java.util.Map;

import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;

import org.mockito.Mockito;

import org.springframework.test.util.ReflectionTestUtils;

/**
 * @author Rachael Koestartyo
 */
public class ConnectorFaroControllerTest {

	@Before
	public void setUp() throws Exception {
		Mockito.when(
			_faroProjectLocalService.getFaroProjectByGroupId(Mockito.anyLong())
		).thenReturn(
			_faroProject
		);

		ReflectionTestUtils.setField(
			_connectorFaroController, "contactsEngineClient",
			_contactsEngineClient);
		ReflectionTestUtils.setField(
			_connectorFaroController, "faroProjectLocalService",
			_faroProjectLocalService);
	}

	@Test
	public void testGetConnector() throws Exception {
		Map<String, Object> connector = HashMapBuilder.<String, Object>put(
			RandomTestUtil.randomString(), RandomTestUtil.randomString()
		).build();
		String providerType = RandomTestUtil.randomString();

		Mockito.when(
			_contactsEngineClient.getConnector(_faroProject, providerType)
		).thenReturn(
			connector
		);

		long groupId = RandomTestUtil.randomLong();

		Assert.assertSame(
			connector,
			_connectorFaroController.getConnector(groupId, providerType));

		Mockito.verify(
			_faroProjectLocalService
		).getFaroProjectByGroupId(
			groupId
		);
	}

	@Test
	public void testGetConnectorInputOptions() throws Exception {
		List<Map<String, Object>> connectorInputOptions = List.of(
			HashMapBuilder.<String, Object>put(
				RandomTestUtil.randomString(), RandomTestUtil.randomString()
			).put(
				RandomTestUtil.randomString(), RandomTestUtil.randomString()
			).build());
		String dataSourceId = RandomTestUtil.randomString();
		String inputKey = RandomTestUtil.randomString();
		Map<String, String> inputs = HashMapBuilder.put(
			RandomTestUtil.randomString(), RandomTestUtil.randomString()
		).build();
		String providerType = RandomTestUtil.randomString();

		Mockito.when(
			_contactsEngineClient.getConnectorInputOptions(
				_faroProject, dataSourceId, inputKey, inputs, providerType)
		).thenReturn(
			connectorInputOptions
		);

		long groupId = RandomTestUtil.randomLong();

		Assert.assertSame(
			connectorInputOptions,
			_connectorFaroController.getConnectorInputOptions(
				groupId, dataSourceId, inputKey, new FaroParam<>(inputs),
				providerType));

		Mockito.verify(
			_faroProjectLocalService
		).getFaroProjectByGroupId(
			groupId
		);
	}

	@Test
	public void testGetConnectors() throws Exception {
		List<Map<String, Object>> connectors = List.of(
			HashMapBuilder.<String, Object>put(
				RandomTestUtil.randomString(), RandomTestUtil.randomString()
			).build());

		Mockito.when(
			_contactsEngineClient.getConnectors(_faroProject)
		).thenReturn(
			connectors
		);

		long groupId = RandomTestUtil.randomLong();

		Assert.assertSame(
			connectors, _connectorFaroController.getConnectors(groupId));

		Mockito.verify(
			_faroProjectLocalService
		).getFaroProjectByGroupId(
			groupId
		);
	}

	private final ConnectorFaroController _connectorFaroController =
		new ConnectorFaroController();
	private final ContactsEngineClient _contactsEngineClient = Mockito.mock(
		ContactsEngineClient.class);
	private final FaroProject _faroProject = Mockito.mock(FaroProject.class);
	private final FaroProjectLocalService _faroProjectLocalService =
		Mockito.mock(FaroProjectLocalService.class);

}