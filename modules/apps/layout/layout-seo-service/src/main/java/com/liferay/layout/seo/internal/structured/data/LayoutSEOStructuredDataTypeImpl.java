/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.layout.seo.internal.structured.data;

import com.liferay.layout.seo.structured.data.LayoutSEOStructuredDataProperty;
import com.liferay.layout.seo.structured.data.LayoutSEOStructuredDataType;
import com.liferay.portal.kernel.json.JSONObject;

import java.util.List;

/**
 * @author Mikel Lorza
 */
public class LayoutSEOStructuredDataTypeImpl
	implements LayoutSEOStructuredDataType {

	public LayoutSEOStructuredDataTypeImpl(
		JSONObject jsonObject,
		List<LayoutSEOStructuredDataProperty>
			layoutSEOStructuredDataProperties) {

		_jsonObject = jsonObject;
		_layoutSEOStructuredDataProperties = layoutSEOStructuredDataProperties;

		_name = jsonObject.getString("name");
	}

	@Override
	public JSONObject getJSONObject() {
		return _jsonObject;
	}

	@Override
	public List<LayoutSEOStructuredDataProperty>
		getLayoutSEOStructuredDataProperties() {

		return _layoutSEOStructuredDataProperties;
	}

	@Override
	public String getName() {
		return _name;
	}

	private final JSONObject _jsonObject;
	private final List<LayoutSEOStructuredDataProperty>
		_layoutSEOStructuredDataProperties;
	private final String _name;

}