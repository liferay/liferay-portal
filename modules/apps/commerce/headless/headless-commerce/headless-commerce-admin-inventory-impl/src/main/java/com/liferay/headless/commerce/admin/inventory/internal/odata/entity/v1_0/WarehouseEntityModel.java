/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.headless.commerce.admin.inventory.internal.odata.entity.v1_0;

import com.liferay.portal.kernel.search.Field;
import com.liferay.portal.odata.entity.BooleanEntityField;
import com.liferay.portal.odata.entity.DateTimeEntityField;
import com.liferay.portal.odata.entity.DoubleEntityField;
import com.liferay.portal.odata.entity.EntityField;
import com.liferay.portal.odata.entity.EntityModel;
import com.liferay.portal.odata.entity.StringEntityField;

import java.util.Map;

/**
 * @author Alessio Antonio Rendina
 */
public class WarehouseEntityModel implements EntityModel {

	public WarehouseEntityModel() {
		_entityFieldsMap = EntityModel.toEntityFieldsMap(
			new BooleanEntityField("active", locale -> "active"),
			new DateTimeEntityField(
				"dateCreated",
				locale -> Field.getSortableFieldName(Field.CREATE_DATE),
				locale -> Field.CREATE_DATE),
			new DateTimeEntityField(
				"dateModified",
				locale -> Field.getSortableFieldName(Field.MODIFIED_DATE),
				locale -> Field.MODIFIED_DATE),
			new DoubleEntityField("latitude", locale -> "latitude"),
			new DoubleEntityField("longitude", locale -> "longitude"),
			new StringEntityField("city", locale -> "city"),
			new StringEntityField(
				"countryISOCode", locale -> "countryTwoLettersISOCode"),
			new StringEntityField(
				"externalReferenceCode",
				locale -> Field.getSortableFieldName("externalReferenceCode"),
				locale -> "externalReferenceCode"),
			new StringEntityField("name", locale -> "name"),
			new StringEntityField("regionISOCode", locale -> "regionCode"),
			new StringEntityField("street1", locale -> "street1"));
	}

	@Override
	public Map<String, EntityField> getEntityFieldsMap() {
		return _entityFieldsMap;
	}

	private final Map<String, EntityField> _entityFieldsMap;

}