/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.vulcan.jackson.databind.ser;

import com.fasterxml.jackson.annotation.JsonFilter;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.ObjectWriter;
import com.fasterxml.jackson.databind.ser.impl.SimpleFilterProvider;

import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.SetUtil;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.test.rule.LiferayUnitTestRule;

import java.util.Map;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

/**
 * @author Shuyang Zhou
 */
public class VulcanPropertyFilterTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Test
	public void testSerializeAsFieldWithRestrictFieldNames() throws Exception {
		_assertSerialize(
			"{'map': {'a': 3, 'a.b': 4}, 'number': 1, 'testEntity': {'map': " +
				"{'a': 5}, 'number': 2, 'testEntity': null}}");
		_assertSerialize(
			"{'map': {'a': 3, 'a.b': 4}, 'number': 1, 'testEntity': {'map': " +
				"{'a': 5}, 'testEntity': null}}",
			"testEntity.number");
		_assertSerialize(
			"{'map': {'a': 3, 'a.b': 4}, 'testEntity': {'map': {'a': 5}, " +
				"'number': 2, 'testEntity': null}}",
			"number");
		_assertSerialize(
			"{'map': {'a': 3}, 'number': 1, 'testEntity': {'map': {'a': 5}, " +
				"'number': 2, 'testEntity': null}}",
			"map.a.b");
		_assertSerialize(
			"{'map': {'a.b': 4}, 'number': 1, 'testEntity': {'map': {'a': " +
				"5}, 'number': 2, 'testEntity': null}}",
			"map.a");
	}

	private void _assertSerialize(
			String expectedJSON, String... restrictFieldNames)
		throws Exception {

		Assert.assertEquals(
			_objectMapper.readTree(StringUtil.replace(expectedJSON, '\'', '"')),
			_objectMapper.readTree(_serialize(restrictFieldNames)));
	}

	private String _serialize(String... restrictFieldNames) throws Exception {
		ObjectWriter objectWriter = _objectMapper.writer(
			new SimpleFilterProvider() {
				{
					addFilter(
						"Liferay.Vulcan",
						VulcanPropertyFilter.of(
							null, SetUtil.fromArray(restrictFieldNames)));
				}
			});

		return objectWriter.writeValueAsString(
			new TestEntity(
				HashMapBuilder.<String, Object>put(
					"a", 3
				).put(
					"a.b", 4
				).build(),
				1,
				new TestEntity(
					HashMapBuilder.<String, Object>put(
						"a", 5
					).build(),
					2, null)));
	}

	private final ObjectMapper _objectMapper = new ObjectMapper();

	@JsonFilter("Liferay.Vulcan")
	private static class TestEntity {

		public TestEntity(
			Map<String, Object> map, int number, TestEntity testEntity) {

			this.map = map;
			this.number = number;
			this.testEntity = testEntity;
		}

		@JsonFilter("Liferay.Vulcan")
		public final Map<String, Object> map;

		public final int number;
		public final TestEntity testEntity;

	}

}