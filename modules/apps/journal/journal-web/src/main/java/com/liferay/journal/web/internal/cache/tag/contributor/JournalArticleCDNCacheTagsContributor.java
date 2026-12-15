/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.journal.web.internal.cache.tag.contributor;

import com.liferay.cdn.cache.tag.contributor.BaseCDNCacheTagsContributor;
import com.liferay.cdn.cache.tag.contributor.CDNCacheTagsContributor;
import com.liferay.cdn.manager.CDNPurgeMode;
import com.liferay.journal.model.JournalArticle;
import com.liferay.portal.kernel.workflow.WorkflowConstants;

import org.osgi.service.component.annotations.Component;

/**
 * @author Lourdes Fernández Besada
 */
@Component(service = CDNCacheTagsContributor.class)
public class JournalArticleCDNCacheTagsContributor
	extends BaseCDNCacheTagsContributor<JournalArticle> {

	@Override
	public CDNPurgeMode getCDNPurgeMode(
		JournalArticle journalArticle, JournalArticle originalJournalArticle) {

		if (!_isPublished(journalArticle) &&
			!_isPublished(originalJournalArticle)) {

			return CDNPurgeMode.SKIP;
		}

		return super.getCDNPurgeMode(journalArticle, originalJournalArticle);
	}

	@Override
	public Class<JournalArticle> getModelClass() {
		return JournalArticle.class;
	}

	@Override
	protected long getClassPK(JournalArticle journalArticle) {
		return journalArticle.getResourcePrimKey();
	}

	private boolean _isPublished(JournalArticle journalArticle) {
		if ((journalArticle == null) ||
			(journalArticle.getStatus() != WorkflowConstants.STATUS_APPROVED)) {

			return false;
		}

		return true;
	}

}