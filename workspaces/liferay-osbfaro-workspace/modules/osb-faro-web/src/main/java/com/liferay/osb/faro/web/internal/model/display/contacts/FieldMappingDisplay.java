/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.osb.faro.web.internal.model.display.contacts;

import com.liferay.osb.faro.engine.client.model.FieldMapping;
import com.liferay.osb.faro.web.internal.model.display.main.EntityDisplay;
import com.liferay.osb.faro.web.internal.util.FieldMappingUtil;
import com.liferay.osb.faro.web.internal.util.SchemaOrgUtil;

import java.util.Map;

/**
 * @author Matthew Kong
 */
@SuppressWarnings({"FieldCanBeLocal", "UnusedDeclaration"})
public class FieldMappingDisplay extends EntityDisplay {

	public FieldMappingDisplay() {
		this(null, null, null, null, null, null, null, null);
	}

	public FieldMappingDisplay(FieldMapping fieldMapping) {
		this(
			fieldMapping.getContext(), fieldMapping.getDataSourceFieldNames(),
			FieldMappingUtil.getDisplayName(fieldMapping),
			fieldMapping.getDisplayType(), fieldMapping.getDisplayName(),
			fieldMapping.getOwnerType(),
			SchemaOrgUtil.getRawType(
				fieldMapping.getDisplayType(), fieldMapping.getFieldType()),
			fieldMapping.getFieldType());

		setId(fieldMapping.getFieldName());
	}

	public String getName() {
		return _name;
	}

	public String getType() {
		return _type;
	}

	private FieldMappingDisplay(
		String context, Map<String, String> dataSourceFieldNames,
		String displayName, String displayType, String name, String ownerType,
		String rawType, String type) {

		_context = context;
		_dataSourceFieldNames = dataSourceFieldNames;
		_displayName = displayName;
		_displayType = displayType;
		_name = name;
		_ownerType = ownerType;
		_rawType = rawType;
		_type = type;
	}

	private final String _context;
	private final Map<String, String> _dataSourceFieldNames;
	private final String _displayName;
	private final String _displayType;
	private final String _name;
	private final String _ownerType;
	private final String _rawType;
	private final String _type;

}