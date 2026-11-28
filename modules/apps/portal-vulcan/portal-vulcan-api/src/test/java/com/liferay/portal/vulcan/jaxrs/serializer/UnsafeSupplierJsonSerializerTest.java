/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.vulcan.jaxrs.serializer;

import com.fasterxml.jackson.databind.ObjectMapper;

import com.liferay.petra.function.UnsafeSupplier;
import com.liferay.portal.test.rule.LiferayUnitTestRule;
import com.liferay.portal.vulcan.jackson.databind.ObjectMapperProviderUtil;

import java.math.BigDecimal;

import java.util.Arrays;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.Map;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

/**
 * @author Shuyang Zhou
 */
public class UnsafeSupplierJsonSerializerTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Test
	public void testSerialize() throws Exception {
		_testSerialize(ObjectMapperProviderUtil.getBatchEngineObjectMapper());
		_testSerialize(ObjectMapperProviderUtil.getObjectMapper());
	}

	private void _testSerialize(ObjectMapper objectMapper) throws Exception {
		Object[] values = {
			"", "text", "\"\\\t\n\u0000\u00e9\u4e2d\ud83d\ude00</script>",
			Boolean.FALSE, Boolean.TRUE, 0D, -0D, 1.5D, Double.MAX_VALUE,
			Double.MIN_VALUE, Double.NaN, Double.NEGATIVE_INFINITY,
			Double.POSITIVE_INFINITY, 0, Integer.MAX_VALUE, Integer.MIN_VALUE,
			0L, Long.MAX_VALUE, Long.MIN_VALUE, new BigDecimal("1.10"),
			new Date(0), Arrays.asList("a", 1)
		};

		Map<String, Object> map = new LinkedHashMap<>();
		Map<String, Object> unsafeSupplierMap = new LinkedHashMap<>();

		for (int index = 0; index < values.length; index++) {
			Object value = values[index];

			map.put(String.valueOf(index), value);
			unsafeSupplierMap.put(
				String.valueOf(index),
				(UnsafeSupplier<Object, Exception>)() -> value);
		}

		Assert.assertEquals(
			objectMapper.writeValueAsString(map),
			objectMapper.writeValueAsString(unsafeSupplierMap));
	}

}