/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.osb.faro.web.internal.util;

import com.liferay.osb.faro.engine.client.ContactsEngineClient;
import com.liferay.osb.faro.engine.client.model.CatalogField;
import com.liferay.osb.faro.engine.client.model.FieldMapping;
import com.liferay.osb.faro.engine.client.model.Results;
import com.liferay.osb.faro.model.FaroProject;

import java.util.List;

import org.junit.Assert;
import org.junit.Test;

import org.mockito.Mockito;

/**
 * @author Marcos Martins
 */
public class FieldMappingUtilTest {

	@Test
	public void testGetCalculatedFieldMappings() {
		List<CatalogField> catalogFields = List.of(
			_createCatalogField("Text", null, "accountName", null),
			_createCatalogField(
				"Number", "Example Intent Score", "example/intentScore",
				"calculatedFields"),
			_createCatalogField(
				"Date", null, "example/lastSeenDate", "calculatedFields"),
			_createCatalogField(
				"Number", null, "intentScore", "calculatedFields"),
			_createCatalogField(
				"Boolean", null, "example/isActive", "calculatedFields"));

		Mockito.when(
			_contactsEngineClient.getCatalogFields(
				_faroProject, "FILTER", null, "account", 1, 200,
				"displayName:asc")
		).thenReturn(
			new Results<>(catalogFields, catalogFields.size())
		);

		List<FieldMapping> fieldMappings =
			FieldMappingUtil.getCalculatedFieldMappings(
				_contactsEngineClient, _faroProject);

		FieldMapping fieldMapping = fieldMappings.get(0);

		Assert.assertEquals("example", fieldMapping.getContext());
		Assert.assertEquals(
			"Example Intent Score", fieldMapping.getDisplayName());
		Assert.assertEquals("input-field", fieldMapping.getDisplayType());
		Assert.assertEquals("example/intentScore", fieldMapping.getFieldName());
		Assert.assertEquals("Number", fieldMapping.getFieldType());
		Assert.assertEquals("account", fieldMapping.getOwnerType());

		fieldMapping = fieldMappings.get(1);

		Assert.assertEquals("example", fieldMapping.getContext());
		Assert.assertEquals(
			"example/lastSeenDate", fieldMapping.getDisplayName());
		Assert.assertEquals("input-field", fieldMapping.getDisplayType());
		Assert.assertEquals(
			"example/lastSeenDate", fieldMapping.getFieldName());
		Assert.assertEquals("Date", fieldMapping.getFieldType());
		Assert.assertEquals("account", fieldMapping.getOwnerType());

		Assert.assertEquals(fieldMappings.toString(), 2, fieldMappings.size());
	}

	private CatalogField _createCatalogField(
		String dataCategory, String displayName, String name,
		String parentField) {

		CatalogField catalogField = new CatalogField();

		catalogField.setDataCategory(dataCategory);
		catalogField.setDisplayName(displayName);
		catalogField.setName(name);
		catalogField.setParentField(parentField);

		return catalogField;
	}

	private final ContactsEngineClient _contactsEngineClient = Mockito.mock(
		ContactsEngineClient.class);
	private final FaroProject _faroProject = Mockito.mock(FaroProject.class);

}