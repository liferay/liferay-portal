/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.osb.faro.engine.client.model;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import com.liferay.portal.kernel.test.util.RandomTestUtil;

import java.util.Collections;

import org.junit.Assert;
import org.junit.Test;

/**
 * @author Rachael Koestartyo
 */
public class DataSourceEntityTest {

	@Test
	public void testWriteValueAsString() throws Exception {
		DataSourceEntity dataSourceEntity = new DataSourceEntity();

		String entityType = RandomTestUtil.randomString();

		dataSourceEntity.setEnabled(true);
		dataSourceEntity.setEntityType(entityType);
		dataSourceEntity.setRequiredEntityTypes(Collections.emptyList());

		JsonNode jsonNode = _objectMapper.readTree(
			_objectMapper.writeValueAsString(dataSourceEntity));

		Assert.assertEquals(
			_objectMapper.readTree(
				"{\"enabled\": true, \"entityType\": \"" + entityType +
					"\", \"requiredEntityTypes\": []}"),
			jsonNode);
	}

	private static final ObjectMapper _objectMapper = new ObjectMapper();

}