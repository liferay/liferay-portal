/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.commerce.machine.learning.internal.search.index;

import com.liferay.portal.kernel.model.CompanyConstants;
import com.liferay.portal.search.capabilities.SearchCapabilities;
import com.liferay.portal.search.engine.adapter.SearchEngineAdapter;
import com.liferay.portal.search.index.IndexNameBuilder;
import com.liferay.portal.search.spi.reindexer.IndexReindexer;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Shuyang Zhou
 */
@Component(
	property = "search.index.category=commerce", service = IndexReindexer.class
)
public class CommerceMLIndexReindexer implements IndexReindexer {

	@Override
	public boolean isEnabled(long companyId) {
		if ((companyId != CompanyConstants.SYSTEM) &&
			_searchCapabilities.isCommerceSupported()) {

			return true;
		}

		return false;
	}

	@Override
	public void reindex(long companyId, ExecutionMode executionMode)
		throws Exception {

		CommerceMLIndexerUtil.createIndexes(
			companyId, _indexNameBuilder, _searchCapabilities,
			_searchEngineAdapter);
	}

	@Reference
	private IndexNameBuilder _indexNameBuilder;

	@Reference
	private SearchCapabilities _searchCapabilities;

	@Reference
	private SearchEngineAdapter _searchEngineAdapter;

}