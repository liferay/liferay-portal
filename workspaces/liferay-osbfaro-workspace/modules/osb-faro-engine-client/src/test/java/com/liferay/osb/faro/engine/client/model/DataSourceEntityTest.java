/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.osb.faro.engine.client.model;

import com.fasterxml.jackson.databind.ObjectMapper;

import com.liferay.portal.json.JSONFactoryImpl;
import com.liferay.portal.kernel.json.JSONFactoryUtil;
import com.liferay.portal.kernel.json.JSONUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;

import java.util.Collections;

import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;

import org.skyscreamer.jsonassert.JSONAssert;

/**
 * @author Rachael Koestartyo
 */
public class DataSourceEntityTest {

	@Before
	public void setUp() {
		JSONFactoryUtil jsonFactoryUtil = new JSONFactoryUtil();

		jsonFactoryUtil.setJSONFactory(new JSONFactoryImpl());
	}

	@Test
	public void testReadValue() throws Exception {
		String entityType = RandomTestUtil.randomString();
		String label = RandomTestUtil.randomString();

		DataSourceEntity dataSourceEntity = _objectMapper.readValue(
			JSONUtil.put(
				"entityType", entityType
			).put(
				"label", label
			).toString(),
			DataSourceEntity.class);

		Assert.assertEquals(entityType, dataSourceEntity.getEntityType());
		Assert.assertEquals(label, dataSourceEntity.getLabel());

		_testReadValueWithMarketoActivitiesImport();
	}

	@Test
	public void testWriteValueAsString() throws Exception {
		DataSourceEntity dataSourceEntity = new DataSourceEntity();

		dataSourceEntity.setEnabled(true);

		String entityType = RandomTestUtil.randomString();

		dataSourceEntity.setEntityType(entityType);

		String filterValue = RandomTestUtil.randomString();

		dataSourceEntity.setFilterValues(Collections.singleton(filterValue));

		String label = RandomTestUtil.randomString();

		dataSourceEntity.setLabel(label);

		dataSourceEntity.setRequiredEntityTypes(Collections.emptyList());

		JSONAssert.assertEquals(
			JSONUtil.put(
				"enabled", true
			).put(
				"entityType", entityType
			).put(
				"filterValues", JSONUtil.put(filterValue)
			).put(
				"label", label
			).put(
				"requiredEntityTypes", JSONFactoryUtil.createJSONArray()
			).toString(),
			_objectMapper.writeValueAsString(dataSourceEntity), true);
	}

	private void _testReadValueWithMarketoActivitiesImport() throws Exception {
		String errorMessage = RandomTestUtil.randomString();
		String status = RandomTestUtil.randomString();

		String json = JSONUtil.put(
			"enabled", RandomTestUtil.randomBoolean()
		).put(
			"marketoActivitiesImport",
			JSONUtil.put(
				"errorMessage", errorMessage
			).put(
				"status", status
			)
		).toString();

		DataSourceEntity dataSourceEntity = _objectMapper.readValue(
			json, DataSourceEntity.class);

		MarketoActivitiesImport marketoActivitiesImport =
			dataSourceEntity.getMarketoActivitiesImport();

		Assert.assertEquals(
			errorMessage, marketoActivitiesImport.getErrorMessage());
		Assert.assertEquals(status, marketoActivitiesImport.getStatus());

		JSONAssert.assertEquals(
			json, _objectMapper.writeValueAsString(dataSourceEntity), true);
	}

	private static final ObjectMapper _objectMapper = new ObjectMapper();

}