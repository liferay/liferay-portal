/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.blogs.web.internal.cache.tag.contributor;

import com.liferay.blogs.model.BlogsEntry;
import com.liferay.cdn.cache.tag.contributor.BaseCDNCacheTagsContributor;
import com.liferay.cdn.cache.tag.contributor.CDNCacheTagsContributor;
import com.liferay.cdn.manager.CDNPurgeMode;
import com.liferay.portal.kernel.workflow.WorkflowConstants;

import org.osgi.service.component.annotations.Component;

/**
 * @author Lourdes Fernández Besada
 */
@Component(service = CDNCacheTagsContributor.class)
public class BlogsEntryCDNCacheTagsContributor
	extends BaseCDNCacheTagsContributor<BlogsEntry> {

	@Override
	public CDNPurgeMode getCDNPurgeMode(
		BlogsEntry blogsEntry, BlogsEntry originalBlogsEntry) {

		if (!_isPublished(blogsEntry) && !_isPublished(originalBlogsEntry)) {
			return CDNPurgeMode.SKIP;
		}

		return super.getCDNPurgeMode(blogsEntry, originalBlogsEntry);
	}

	@Override
	public Class<BlogsEntry> getModelClass() {
		return BlogsEntry.class;
	}

	private boolean _isPublished(BlogsEntry blogsEntry) {
		if ((blogsEntry == null) ||
			(blogsEntry.getStatus() != WorkflowConstants.STATUS_APPROVED)) {

			return false;
		}

		return true;
	}

}