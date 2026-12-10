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

import org.junit.BeforeClass;
import org.junit.Test;

import org.skyscreamer.jsonassert.JSONAssert;

/**
 * @author Rachael Koestartyo
 */
public class DataSourceEntityTest {

	@BeforeClass
	public static void setUpClass() {
		JSONFactoryUtil jsonFactoryUtil = new JSONFactoryUtil();

		jsonFactoryUtil.setJSONFactory(new JSONFactoryImpl());
	}

	@Test
	public void testWriteValueAsString() throws Exception {
		DataSourceEntity dataSourceEntity = new DataSourceEntity();

		String entityType = RandomTestUtil.randomString();

		dataSourceEntity.setEnabled(true);
		dataSourceEntity.setEntityType(entityType);
		dataSourceEntity.setRequiredEntityTypes(Collections.emptyList());

		JSONAssert.assertEquals(
			JSONUtil.put(
				"enabled", true
			).put(
				"entityType", entityType
			).put(
				"requiredEntityTypes", JSONFactoryUtil.createJSONArray()
			).toString(),
			_objectMapper.writeValueAsString(dataSourceEntity), true);
	}

	private static final ObjectMapper _objectMapper = new ObjectMapper();

}