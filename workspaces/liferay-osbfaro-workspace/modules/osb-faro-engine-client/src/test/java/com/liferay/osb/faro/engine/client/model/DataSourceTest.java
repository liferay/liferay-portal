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
import com.liferay.portal.kernel.util.HashMapBuilder;

import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;

/**
 * @author Marcos Martins
 */
public class DataSourceTest {

	@Before
	public void setUp() {
		JSONFactoryUtil jsonFactoryUtil = new JSONFactoryUtil();

		jsonFactoryUtil.setJSONFactory(new JSONFactoryImpl());
	}

	@Test
	public void testReadValue() throws Exception {
		String message = RandomTestUtil.randomString();

		DataSource dataSource = _objectMapper.readValue(
			JSONUtil.put(
				"connectionTestResult",
				JSONUtil.put(
					"connectionErrorCategory", "TOOL_UNREACHABLE"
				).put(
					"message", message
				).put(
					"success", false
				)
			).toString(),
			DataSource.class);

		Assert.assertEquals(
			HashMapBuilder.<String, Object>put(
				"connectionErrorCategory", "TOOL_UNREACHABLE"
			).put(
				"message", message
			).put(
				"success", false
			).build(),
			dataSource.getConnectionTestResult());
	}

	private static final ObjectMapper _objectMapper = new ObjectMapper();

}