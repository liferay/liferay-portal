/**
 * SPDX-FileCopyrightText: (c) 2023 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.search.opensearch2.internal.index;

import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.search.index.IndexNameBuilder;
import com.liferay.portal.search.opensearch2.internal.configuration.OpenSearchConfigurationWrapper;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Michael C. Han
 */
@Component(service = IndexNameBuilder.class)
public class CompanyIdIndexNameBuilder implements IndexNameBuilder {

	@Override
	public String getIndexName(long companyId) {
		return getIndexNamePrefix() + companyId;
	}

	@Override
	public String getIndexNamePrefix() {
		String indexNamePrefix =
			openSearchConfigurationWrapper.indexNamePrefix();

		if (indexNamePrefix == null) {
			return StringPool.BLANK;
		}

		return StringUtil.toLowerCase(StringUtil.trim(indexNamePrefix));
	}

	@Reference
	protected OpenSearchConfigurationWrapper openSearchConfigurationWrapper;

}