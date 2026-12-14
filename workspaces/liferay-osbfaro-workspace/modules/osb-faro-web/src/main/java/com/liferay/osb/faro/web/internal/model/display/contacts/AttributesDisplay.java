/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.osb.faro.web.internal.model.display.contacts;

import com.liferay.osb.faro.engine.client.model.FieldMapping;

import java.util.Date;
import java.util.List;

/**
 * @author Rachael Koestartyo
 */
@SuppressWarnings({"FieldCanBeLocal", "UnusedDeclaration"})
public class AttributesDisplay {

	public AttributesDisplay() {
		this(null, null, null);
	}

	public AttributesDisplay(FieldMapping fieldMapping) {
		this(
			fieldMapping.getDataSources(), fieldMapping.getDateModified(),
			fieldMapping.getDisplayName());
	}

	private AttributesDisplay(
		List<FieldMapping.DataSourceFieldName> dataSources, Date dateModified,
		String fieldName) {

		_dataSources = dataSources;
		_dateModified = dateModified;
		_fieldName = fieldName;
	}

	private final List<FieldMapping.DataSourceFieldName> _dataSources;
	private final Date _dateModified;
	private final String _fieldName;

}