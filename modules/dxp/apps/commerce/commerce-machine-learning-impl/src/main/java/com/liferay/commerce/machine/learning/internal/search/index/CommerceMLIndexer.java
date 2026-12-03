/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.commerce.machine.learning.internal.search.index;

import com.liferay.commerce.machine.learning.internal.search.constants.IndexMappingFileNames;
import com.liferay.commerce.machine.learning.internal.search.constants.IndexNamePatterns;

/**
 * @author Riccardo Ferrari
 */
public enum CommerceMLIndexer {

	FORECAST(IndexMappingFileNames.FORECAST, IndexNamePatterns.FORECAST),
	FREQUENT_PATTERN_RECOMMENDATION(
		IndexMappingFileNames.FREQUENT_PATTERN_RECOMMENDATION,
		IndexNamePatterns.FREQUENT_PATTERN_RECOMMENDATION),
	PRODUCT_CONTENT_RECOMMENDATION(
		IndexMappingFileNames.PRODUCT_RECOMMENDATION,
		IndexNamePatterns.PRODUCT_CONTENT_RECOMMENDATION),
	PRODUCT_INTERACTION_RECOMMENDATION(
		IndexMappingFileNames.PRODUCT_RECOMMENDATION,
		IndexNamePatterns.PRODUCT_INTERACTION_RECOMMENDATION),
	USER_RECOMMENDATION(
		IndexMappingFileNames.USER_RECOMMENDATION,
		IndexNamePatterns.USER_RECOMMENDATION);

	public String getIndexMappingFileName() {
		return _indexMappingFileName;
	}

	public String getIndexNamePattern() {
		return _indexNamePattern;
	}

	private CommerceMLIndexer(
		String indexMappingFileName, String indexNamePattern) {

		_indexMappingFileName = indexMappingFileName;
		_indexNamePattern = indexNamePattern;
	}

	private final String _indexMappingFileName;
	private final String _indexNamePattern;

}