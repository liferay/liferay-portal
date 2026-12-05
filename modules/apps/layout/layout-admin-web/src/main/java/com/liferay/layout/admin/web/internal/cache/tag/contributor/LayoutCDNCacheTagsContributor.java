/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.layout.admin.web.internal.cache.tag.contributor;

import com.liferay.cdn.cache.tag.contributor.BaseCDNCacheTagsContributor;
import com.liferay.cdn.cache.tag.contributor.CDNCacheTagsContributor;
import com.liferay.cdn.manager.CDNPurgeMode;
import com.liferay.layout.constants.LayoutTypeSettingsConstants;
import com.liferay.layout.page.template.constants.LayoutPageTemplateEntryTypeConstants;
import com.liferay.layout.page.template.model.LayoutPageTemplateEntry;
import com.liferay.layout.page.template.service.LayoutPageTemplateEntryLocalService;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.util.GetterUtil;

import java.util.Objects;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Lourdes Fernández Besada
 */
@Component(service = CDNCacheTagsContributor.class)
public class LayoutCDNCacheTagsContributor
	extends BaseCDNCacheTagsContributor<Layout> {

	@Override
	public CDNPurgeMode getCDNPurgeMode(Layout layout, Layout originalLayout) {
		if (originalLayout == null) {
			return CDNPurgeMode.SKIP;
		}

		Layout currentLayout = (layout != null) ? layout : originalLayout;

		if (!_isPublishedLayout(currentLayout)) {
			return CDNPurgeMode.SKIP;
		}

		if (currentLayout.isTypeAssetDisplay() ||
			currentLayout.isTypeUtility()) {

			return super.getCDNPurgeMode(layout, originalLayout);
		}

		LayoutPageTemplateEntry layoutPageTemplateEntry =
			_layoutPageTemplateEntryLocalService.
				fetchLayoutPageTemplateEntryByPlid(currentLayout.getPlid());

		if ((layoutPageTemplateEntry == null) &&
			currentLayout.isPrivateLayout()) {

			return CDNPurgeMode.SKIP;
		}

		if ((layoutPageTemplateEntry != null) &&
			Objects.equals(
				layoutPageTemplateEntry.getType(),
				LayoutPageTemplateEntryTypeConstants.BASIC)) {

			return CDNPurgeMode.SKIP;
		}

		return super.getCDNPurgeMode(layout, originalLayout);
	}

	@Override
	public Class<Layout> getModelClass() {
		return Layout.class;
	}

	private boolean _isPublishedLayout(Layout layout) {
		if (!layout.isTypeAssetDisplay() && !layout.isTypeContent()) {
			return true;
		}

		if (layout.isDraftLayout()) {
			return false;
		}

		Layout draftLayout = layout.fetchDraftLayout();

		return GetterUtil.getBoolean(
			draftLayout.getTypeSettingsProperty(
				LayoutTypeSettingsConstants.KEY_PUBLISHED));
	}

	@Reference
	private LayoutPageTemplateEntryLocalService
		_layoutPageTemplateEntryLocalService;

}