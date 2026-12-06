/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.kernel.util;

import com.liferay.portal.json.JSONFactoryImpl;
import com.liferay.portal.kernel.json.JSONArray;
import com.liferay.portal.kernel.json.JSONFactoryUtil;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.test.rule.LiferayUnitTestRule;

import java.util.Arrays;
import java.util.Map;

import org.junit.Assert;
import org.junit.BeforeClass;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

/**
 * @author Shuyang Zhou
 */
public class AutocompleteTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@BeforeClass
	public static void setUpClass() {
		JSONFactoryUtil jsonFactoryUtil = new JSONFactoryUtil();

		jsonFactoryUtil.setJSONFactory(new JSONFactoryImpl());
	}

	@Test
	public void testArrayToJSONArray() throws Exception {
		Map<String, Integer> map = HashMapBuilder.put(
			"a", 1
		).build();

		JSONArray jsonArray = JSONFactoryUtil.createJSONArray(
			String.valueOf(
				Autocomplete.arrayToJSONArray(
					Arrays.asList("a", "b"), String::toUpperCase, map::get)));

		JSONObject jsonObject = jsonArray.getJSONObject(0);

		Assert.assertEquals("A", jsonObject.getString("text"));
		Assert.assertEquals("1", jsonObject.getString("value"));

		jsonObject = jsonArray.getJSONObject(1);

		Assert.assertEquals("B", jsonObject.getString("text"));
		Assert.assertEquals("", jsonObject.getString("value"));

		Assert.assertEquals(jsonArray.toString(), 2, jsonArray.length());
	}

}