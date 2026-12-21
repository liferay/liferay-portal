/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.layout.admin.web.internal.cdn.cache.tag.contributor;

import com.liferay.cdn.cache.tag.CDNCacheTagBuilder;
import com.liferay.cdn.cache.tag.contributor.BaseCDNCacheTagsContributor;
import com.liferay.cdn.cache.tag.contributor.CDNCacheTagsContributor;
import com.liferay.cdn.manager.CDNPurgeMode;
import com.liferay.layout.utility.page.model.LayoutUtilityPageEntry;
import com.liferay.portal.kernel.model.Group;

import org.osgi.service.component.annotations.Component;

/**
 * @author Lourdes Fernández Besada
 */
@Component(service = CDNCacheTagsContributor.class)
public class LayoutUtilityPageEntryCDNCacheTagsContributor
	extends BaseCDNCacheTagsContributor<LayoutUtilityPageEntry> {

	@Override
	public void contribute(
		CDNCacheTagBuilder cdnCacheTagBuilder,
		LayoutUtilityPageEntry layoutUtilityPageEntry,
		LayoutUtilityPageEntry originalLayoutUtilityPageEntry) {

		LayoutUtilityPageEntry currentLayoutUtilityPageEntry =
			(layoutUtilityPageEntry != null) ? layoutUtilityPageEntry :
				originalLayoutUtilityPageEntry;

		cdnCacheTagBuilder.add(
			Group.class.getName(), currentLayoutUtilityPageEntry.getGroupId());
	}

	@Override
	public CDNPurgeMode getCDNPurgeMode(
		LayoutUtilityPageEntry layoutUtilityPageEntry,
		LayoutUtilityPageEntry originalLayoutUtilityPageEntry) {

		if (_isDefaultLayoutUtilityPageEntry(layoutUtilityPageEntry) ==
				_isDefaultLayoutUtilityPageEntry(
					originalLayoutUtilityPageEntry)) {

			return CDNPurgeMode.SKIP;
		}

		return super.getCDNPurgeMode(
			layoutUtilityPageEntry, originalLayoutUtilityPageEntry);
	}

	@Override
	public Class<LayoutUtilityPageEntry> getModelClass() {
		return LayoutUtilityPageEntry.class;
	}

	private boolean _isDefaultLayoutUtilityPageEntry(
		LayoutUtilityPageEntry layoutUtilityPageEntry) {

		if ((layoutUtilityPageEntry != null) &&
			layoutUtilityPageEntry.isDefaultLayoutUtilityPageEntry()) {

			return true;
		}

		return false;
	}

}