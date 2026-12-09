/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.layout.seo.internal.structured.data;

import com.liferay.info.field.type.BooleanInfoFieldType;
import com.liferay.info.field.type.DateInfoFieldType;
import com.liferay.info.field.type.DateTimeInfoFieldType;
import com.liferay.info.field.type.FileInfoFieldType;
import com.liferay.info.field.type.HTMLInfoFieldType;
import com.liferay.info.field.type.ImageInfoFieldType;
import com.liferay.info.field.type.LongTextInfoFieldType;
import com.liferay.info.field.type.NumberInfoFieldType;
import com.liferay.info.field.type.SelectInfoFieldType;
import com.liferay.info.field.type.TextInfoFieldType;
import com.liferay.info.field.type.URLInfoFieldType;
import com.liferay.layout.seo.structured.data.LayoutSEOStructuredDataProperty;
import com.liferay.layout.seo.structured.data.LayoutSEOStructuredDataType;
import com.liferay.petra.function.transform.TransformUtil;
import com.liferay.portal.json.JSONFactoryImpl;
import com.liferay.portal.kernel.json.JSONArray;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.json.JSONUtil;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.test.rule.LiferayUnitTestRule;

import java.util.Arrays;
import java.util.List;
import java.util.Set;

import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

/**
 * @author Mikel Lorza
 */
public class LayoutSEOStructuredDataTypeRegistryImplTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Before
	public void setUp() throws Exception {
		ReflectionTestUtil.setFieldValue(
			_layoutSEOStructuredDataTypeRegistryImpl, "_jsonFactory",
			new JSONFactoryImpl());

		_layoutSEOStructuredDataTypeRegistryImpl.activate();
	}

	@Test
	public void testGetLayoutSEOStructuredDataType() {
		Assert.assertNull(
			_layoutSEOStructuredDataTypeRegistryImpl.
				getLayoutSEOStructuredDataType("Thing"));

		LayoutSEOStructuredDataType layoutSEOStructuredDataType =
			_layoutSEOStructuredDataTypeRegistryImpl.
				getLayoutSEOStructuredDataType("Event");

		JSONObject jsonObject = layoutSEOStructuredDataType.getJSONObject();

		Assert.assertEquals("Event", jsonObject.getString("name"));

		List<LayoutSEOStructuredDataProperty>
			layoutSEOStructuredDataProperties =
				layoutSEOStructuredDataType.
					getLayoutSEOStructuredDataProperties();

		JSONArray propertiesJSONArray = jsonObject.getJSONArray("properties");

		Assert.assertEquals(
			layoutSEOStructuredDataProperties.size(),
			propertiesJSONArray.length());

		LayoutSEOStructuredDataProperty layoutSEOStructuredDataProperty =
			_getLayoutSEOStructuredDataProperty(
				layoutSEOStructuredDataProperties, "location");

		Assert.assertEquals("Place", layoutSEOStructuredDataProperty.getType());

		layoutSEOStructuredDataProperty = _getLayoutSEOStructuredDataProperty(
			layoutSEOStructuredDataProperty.
				getLayoutSEOStructuredDataProperties(),
			"address");

		Assert.assertEquals(
			"PostalAddress", layoutSEOStructuredDataProperty.getType());
	}

	@Test
	public void testGetLayoutSEOStructuredDataTypes() {
		List<LayoutSEOStructuredDataType> layoutSEOStructuredDataTypes =
			_layoutSEOStructuredDataTypeRegistryImpl.
				getLayoutSEOStructuredDataTypes();

		Assert.assertEquals(
			Arrays.asList(
				"Article", "BlogPosting", "Event", "JobPosting", "NewsArticle",
				"Product"),
			TransformUtil.transform(
				layoutSEOStructuredDataTypes,
				LayoutSEOStructuredDataType::getName));

		for (LayoutSEOStructuredDataType layoutSEOStructuredDataType :
				layoutSEOStructuredDataTypes) {

			JSONObject jsonObject = layoutSEOStructuredDataType.getJSONObject();

			_testGetLayoutSEOStructuredDataTypesFieldTypes(
				jsonObject.getJSONArray("properties"));
		}

		List<String> articleLayoutSEOStructuredDataPropertyNames =
			_getLayoutSEOStructuredDataPropertyNames(
				_layoutSEOStructuredDataTypeRegistryImpl.
					getLayoutSEOStructuredDataType("Article"));

		Assert.assertEquals(
			articleLayoutSEOStructuredDataPropertyNames,
			_getLayoutSEOStructuredDataPropertyNames(
				_layoutSEOStructuredDataTypeRegistryImpl.
					getLayoutSEOStructuredDataType("BlogPosting")));
		Assert.assertEquals(
			articleLayoutSEOStructuredDataPropertyNames,
			_getLayoutSEOStructuredDataPropertyNames(
				_layoutSEOStructuredDataTypeRegistryImpl.
					getLayoutSEOStructuredDataType("NewsArticle")));
	}

	private LayoutSEOStructuredDataProperty _getLayoutSEOStructuredDataProperty(
		List<LayoutSEOStructuredDataProperty> layoutSEOStructuredDataProperties,
		String name) {

		for (LayoutSEOStructuredDataProperty layoutSEOStructuredDataProperty :
				layoutSEOStructuredDataProperties) {

			if (name.equals(layoutSEOStructuredDataProperty.getName())) {
				return layoutSEOStructuredDataProperty;
			}
		}

		throw new AssertionError("No property " + name);
	}

	private List<String> _getLayoutSEOStructuredDataPropertyNames(
		LayoutSEOStructuredDataType layoutSEOStructuredDataType) {

		return TransformUtil.transform(
			layoutSEOStructuredDataType.getLayoutSEOStructuredDataProperties(),
			LayoutSEOStructuredDataProperty::getName);
	}

	private void _testGetLayoutSEOStructuredDataTypesFieldTypes(
		JSONArray jsonArray) {

		if (jsonArray == null) {
			return;
		}

		for (int i = 0; i < jsonArray.length(); i++) {
			JSONObject jsonObject = jsonArray.getJSONObject(i);

			for (String fieldType :
					JSONUtil.toStringList(
						jsonObject.getJSONArray("fieldTypes"))) {

				Assert.assertTrue(_fieldTypes.contains(fieldType));
			}

			_testGetLayoutSEOStructuredDataTypesFieldTypes(
				jsonObject.getJSONArray("properties"));
		}
	}

	private static final Set<String> _fieldTypes = Set.of(
		BooleanInfoFieldType.INSTANCE.getName(),
		DateInfoFieldType.INSTANCE.getName(),
		DateTimeInfoFieldType.INSTANCE.getName(),
		FileInfoFieldType.INSTANCE.getName(),
		HTMLInfoFieldType.INSTANCE.getName(),
		ImageInfoFieldType.INSTANCE.getName(),
		LongTextInfoFieldType.INSTANCE.getName(),
		NumberInfoFieldType.INSTANCE.getName(),
		SelectInfoFieldType.INSTANCE.getName(),
		TextInfoFieldType.INSTANCE.getName(),
		URLInfoFieldType.INSTANCE.getName());

	private final LayoutSEOStructuredDataTypeRegistryImpl
		_layoutSEOStructuredDataTypeRegistryImpl =
			new LayoutSEOStructuredDataTypeRegistryImpl();

}