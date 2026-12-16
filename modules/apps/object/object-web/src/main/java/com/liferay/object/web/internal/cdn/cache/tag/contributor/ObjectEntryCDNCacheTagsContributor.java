/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.object.web.internal.cdn.cache.tag.contributor;

import com.liferay.cdn.cache.tag.contributor.BaseCDNCacheTagsContributor;
import com.liferay.cdn.cache.tag.contributor.CDNCacheTagsContributor;
import com.liferay.object.model.ObjectEntry;
import com.liferay.portal.kernel.workflow.WorkflowConstants;

import org.osgi.service.component.annotations.Component;

/**
 * @author Lourdes Fernández Besada
 */
@Component(service = CDNCacheTagsContributor.class)
public class ObjectEntryCDNCacheTagsContributor
	extends BaseCDNCacheTagsContributor<ObjectEntry> {

	@Override
	public Class<ObjectEntry> getModelClass() {
		return ObjectEntry.class;
	}

	@Override
	protected boolean isPublished(ObjectEntry objectEntry) {
		if ((objectEntry == null) ||
			(objectEntry.getStatus() != WorkflowConstants.STATUS_APPROVED)) {

			return false;
		}

		return true;
	}

}