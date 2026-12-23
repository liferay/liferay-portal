/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.osb.faro.engine.client.model;

import com.fasterxml.jackson.databind.ObjectMapper;

import com.liferay.osb.faro.engine.client.BaseEngineClient;
import com.liferay.osb.faro.engine.client.model.provider.ConnectorProvider;
import com.liferay.osb.faro.engine.client.model.provider.ImportedAccountsProvider;
import com.liferay.osb.faro.engine.client.model.provider.SalesforceProvider;
import com.liferay.portal.json.JSONFactoryImpl;
import com.liferay.portal.kernel.json.JSONFactoryUtil;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.json.JSONUtil;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;

import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;

/**
 * @author Rachael Koestartyo
 */
public class ProviderTest {

	@Before
	public void setUp() {
		JSONFactoryUtil jsonFactoryUtil = new JSONFactoryUtil();

		jsonFactoryUtil.setJSONFactory(new JSONFactoryImpl());
	}

	@Test
	public void testReadValue() throws Exception {
		Provider provider = _objectMapper.readValue(
			JSONUtil.put(
				"type", ImportedAccountsProvider.TYPE
			).toString(),
			Provider.class);

		Assert.assertTrue(provider instanceof ImportedAccountsProvider);
		Assert.assertEquals(ImportedAccountsProvider.TYPE, provider.getType());

		provider = _objectMapper.readValue(
			JSONUtil.put(
				"type", SalesforceProvider.TYPE
			).toString(),
			Provider.class);

		Assert.assertTrue(provider instanceof SalesforceProvider);
	}

	@Test
	public void testReadValueWithUnknownType() throws Exception {
		String type = RandomTestUtil.randomString();

		Provider provider = _objectMapper.readValue(
			JSONUtil.put(
				"type", type
			).toString(),
			Provider.class);

		Assert.assertTrue(provider instanceof ConnectorProvider);
		Assert.assertEquals(type, provider.getType());
	}

	@Test
	public void testWriteValueAsString() throws Exception {
		JSONObject jsonObject = JSONFactoryUtil.createJSONObject(
			_objectMapper.writeValueAsString(new ImportedAccountsProvider()));

		Assert.assertEquals(
			ImportedAccountsProvider.TYPE, jsonObject.getString("type"));

		jsonObject = JSONFactoryUtil.createJSONObject(
			_objectMapper.writeValueAsString(new SalesforceProvider()));

		Assert.assertEquals(
			SalesforceProvider.TYPE, jsonObject.getString("type"));
	}

	private static final ObjectMapper _objectMapper =
		ReflectionTestUtil.getFieldValue(
			BaseEngineClient.class, "objectMapper");

}