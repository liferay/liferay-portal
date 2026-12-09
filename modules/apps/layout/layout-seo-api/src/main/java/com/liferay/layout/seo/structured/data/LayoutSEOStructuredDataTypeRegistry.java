/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.layout.seo.structured.data;

import java.util.List;

import org.osgi.annotation.versioning.ProviderType;

/**
 * @author Mikel Lorza
 */
@ProviderType
public interface LayoutSEOStructuredDataTypeRegistry {

	public LayoutSEOStructuredDataType getLayoutSEOStructuredDataType(
		String name);

	public List<LayoutSEOStructuredDataType> getLayoutSEOStructuredDataTypes();

}