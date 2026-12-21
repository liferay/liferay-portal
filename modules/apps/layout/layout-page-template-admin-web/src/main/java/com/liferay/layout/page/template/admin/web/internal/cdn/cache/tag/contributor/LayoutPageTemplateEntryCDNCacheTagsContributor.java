/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.layout.page.template.admin.web.internal.cdn.cache.tag.contributor;

import com.liferay.cdn.cache.tag.CDNCacheTagBuilder;
import com.liferay.cdn.cache.tag.contributor.BaseCDNCacheTagsContributor;
import com.liferay.cdn.cache.tag.contributor.CDNCacheTagsContributor;
import com.liferay.cdn.manager.CDNPurgeMode;
import com.liferay.layout.page.template.constants.LayoutPageTemplateEntryTypeConstants;
import com.liferay.layout.page.template.model.LayoutPageTemplateEntry;
import com.liferay.portal.kernel.model.Layout;

import java.util.Objects;

import org.osgi.service.component.annotations.Component;

/**
 * @author Lourdes Fernández Besada
 */
@Component(service = CDNCacheTagsContributor.class)
public class LayoutPageTemplateEntryCDNCacheTagsContributor
	extends BaseCDNCacheTagsContributor<LayoutPageTemplateEntry> {

	@Override
	public void contribute(
		CDNCacheTagBuilder cdnCacheTagBuilder,
		LayoutPageTemplateEntry layoutPageTemplateEntry,
		LayoutPageTemplateEntry originalLayoutPageTemplateEntry) {

		cdnCacheTagBuilder.add(
			Layout.class.getName(), layoutPageTemplateEntry.getPlid());
	}

	@Override
	public CDNPurgeMode getCDNPurgeMode(
		LayoutPageTemplateEntry layoutPageTemplateEntry,
		LayoutPageTemplateEntry originalLayoutPageTemplateEntry) {

		if ((layoutPageTemplateEntry == null) ||
			(originalLayoutPageTemplateEntry == null) ||
			!Objects.equals(
				layoutPageTemplateEntry.getType(),
				LayoutPageTemplateEntryTypeConstants.DISPLAY_PAGE) ||
			(layoutPageTemplateEntry.isDefaultTemplate() ==
				originalLayoutPageTemplateEntry.isDefaultTemplate())) {

			return CDNPurgeMode.SKIP;
		}

		return super.getCDNPurgeMode(
			layoutPageTemplateEntry, originalLayoutPageTemplateEntry);
	}

	@Override
	public Class<LayoutPageTemplateEntry> getModelClass() {
		return LayoutPageTemplateEntry.class;
	}

}