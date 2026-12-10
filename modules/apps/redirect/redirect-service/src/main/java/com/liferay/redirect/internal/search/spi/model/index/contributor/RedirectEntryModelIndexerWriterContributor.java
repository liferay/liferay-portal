/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.redirect.internal.search.spi.model.index.contributor;

import com.liferay.portal.kernel.dao.orm.IndexableActionableDynamicQuery;
import com.liferay.portal.kernel.dao.orm.Property;
import com.liferay.portal.kernel.dao.orm.PropertyFactoryUtil;
import com.liferay.portal.search.indexer.IndexerDocumentBuilder;
import com.liferay.portal.search.spi.model.index.contributor.ModelIndexerWriterContributor;
import com.liferay.portal.search.spi.model.index.contributor.helper.IndexerWriterMode;
import com.liferay.redirect.constants.RedirectEntryConstants;
import com.liferay.redirect.model.RedirectEntry;
import com.liferay.redirect.service.RedirectEntryLocalService;

/**
 * @author Jonathan McCann
 */
public class RedirectEntryModelIndexerWriterContributor
	extends ModelIndexerWriterContributor<RedirectEntry> {

	public RedirectEntryModelIndexerWriterContributor(
		RedirectEntryLocalService redirectEntryLocalService) {

		super(redirectEntryLocalService::getIndexableActionableDynamicQuery);
	}

	@Override
	public void customize(
		IndexableActionableDynamicQuery indexableActionableDynamicQuery,
		IndexerDocumentBuilder indexerDocumentBuilder) {

		indexableActionableDynamicQuery.setAddCriteriaMethod(
			dynamicQuery -> {
				Property typeProperty = PropertyFactoryUtil.forName("type");

				dynamicQuery.add(
					typeProperty.eq(RedirectEntryConstants.TYPE_ALIAS));
			});
		indexableActionableDynamicQuery.setPerformActionMethod(
			indexerDocumentBuilder::getDocument);
	}

	@Override
	public IndexerWriterMode getIndexerWriterMode(RedirectEntry redirectEntry) {
		if (redirectEntry.getType() == RedirectEntryConstants.TYPE_ALIAS) {
			return IndexerWriterMode.UPDATE;
		}

		return IndexerWriterMode.SKIP;
	}

}