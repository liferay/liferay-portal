/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.headless.commerce.admin.order.internal.odata.entity.v1_0;

import com.liferay.portal.kernel.search.Field;
import com.liferay.portal.odata.entity.CollectionEntityField;
import com.liferay.portal.odata.entity.DateTimeEntityField;
import com.liferay.portal.odata.entity.DoubleEntityField;
import com.liferay.portal.odata.entity.EntityField;
import com.liferay.portal.odata.entity.EntityModel;
import com.liferay.portal.odata.entity.IntegerEntityField;
import com.liferay.portal.odata.entity.StringEntityField;

import java.util.Map;

/**
 * @author Alessio Antonio Rendina
 */
public class OrderEntityModel implements EntityModel {

	public OrderEntityModel() {
		_entityFieldsMap = EntityModel.toEntityFieldsMap(
			new CollectionEntityField(
				new IntegerEntityField(
					"accountId", locale -> "commerceAccountId")),
			new CollectionEntityField(
				new IntegerEntityField("orderStatus", locale -> "orderStatus")),
			new DateTimeEntityField(
				"createDate",
				locale -> Field.getSortableFieldName(Field.CREATE_DATE),
				locale -> Field.CREATE_DATE),
			new DateTimeEntityField(
				"dateCreated",
				locale -> Field.getSortableFieldName(Field.CREATE_DATE),
				locale -> Field.CREATE_DATE),
			new DateTimeEntityField(
				"dateModified",
				locale -> Field.getSortableFieldName(Field.MODIFIED_DATE),
				locale -> Field.MODIFIED_DATE),
			new DateTimeEntityField(
				"modifiedDate",
				locale -> Field.getSortableFieldName(Field.MODIFIED_DATE),
				locale -> Field.MODIFIED_DATE),
			new DateTimeEntityField(
				"orderDate", locale -> Field.getSortableFieldName("orderDate"),
				locale -> "orderDate"),
			new DoubleEntityField("totalAmount", locale -> "totalAmount"),
			new IntegerEntityField("channelId", locale -> "commerceChannelId"),
			new IntegerEntityField("orderId", locale -> Field.ENTRY_CLASS_PK),
			new IntegerEntityField(
				"orderTypeId", locale -> "commerceOrderTypeId"),
			new IntegerEntityField("paymentStatus", locale -> "paymentStatus"),
			new StringEntityField(
				"creatorEmailAddress", locale -> "orderCreatorEmailAddress"),
			new StringEntityField(
				"externalReferenceCode",
				locale -> Field.getSortableFieldName("externalReferenceCode"),
				locale -> "externalReferenceCode"),
			new StringEntityField(
				"orderTypeExternalReferenceCode",
				locale -> "commerceOrderTypeExternalReferenceCode"));
	}

	@Override
	public Map<String, EntityField> getEntityFieldsMap() {
		return _entityFieldsMap;
	}

	private final Map<String, EntityField> _entityFieldsMap;

}