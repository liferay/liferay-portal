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

import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;

/**
 * @author Drew Hoffer
 */
public class DataSourceFieldCatalogEntryTest {

	@Before
	public void setUp() {
		JSONFactoryUtil jsonFactoryUtil = new JSONFactoryUtil();

		jsonFactoryUtil.setJSONFactory(new JSONFactoryImpl());
	}

	@Test
	public void testIsSelectable() throws Exception {
		DataSourceFieldCatalogEntry dataSourceFieldCatalogEntry =
			_objectMapper.readValue(
				JSONUtil.put(
					"name", RandomTestUtil.randomString()
				).put(
					"selectable", true
				).toString(),
				DataSourceFieldCatalogEntry.class
			);

		Assert.assertTrue(dataSourceFieldCatalogEntry.isSelectable());
	}

	private static final ObjectMapper _objectMapper = new ObjectMapper();

}