/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.layout.admin.web.internal.cdn.cache.tag.contributor;

import com.liferay.cdn.cache.tag.CDNCacheTagBuilder;
import com.liferay.cdn.cache.tag.contributor.BaseCDNCacheTagsContributor;
import com.liferay.cdn.cache.tag.contributor.CDNCacheTagsContributor;
import com.liferay.cdn.manager.CDNPurgeMode;
import com.liferay.layout.constants.LayoutTypeSettingsConstants;
import com.liferay.layout.page.template.constants.LayoutPageTemplateEntryTypeConstants;
import com.liferay.layout.page.template.model.LayoutPageTemplateEntry;
import com.liferay.layout.page.template.service.LayoutPageTemplateEntryLocalService;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.model.Group;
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
	public void contribute(
			CDNCacheTagBuilder cdnCacheTagBuilder, Layout layout,
			Layout originalLayout)
		throws PortalException {

		super.contribute(cdnCacheTagBuilder, layout, originalLayout);

		if (_isContentLayoutPublishTransition(layout, originalLayout) ||
			_isPublicNavigableLayoutChanged(layout, originalLayout)) {

			Layout currentLayout = (layout != null) ? layout : originalLayout;

			cdnCacheTagBuilder.add(
				Group.class.getName(), currentLayout.getGroupId());
		}
	}

	@Override
	public CDNPurgeMode getCDNPurgeMode(Layout layout, Layout originalLayout) {
		if (originalLayout == null) {
			if (_isPublicNavigableLayout(layout, originalLayout)) {
				return super.getCDNPurgeMode(layout, originalLayout);
			}

			return CDNPurgeMode.SKIP;
		}

		Layout currentLayout = (layout != null) ? layout : originalLayout;

		if (currentLayout.isDraftLayout()) {
			if (_isContentLayoutPublishTransition(layout, originalLayout)) {
				return super.getCDNPurgeMode(layout, originalLayout);
			}

			return CDNPurgeMode.SKIP;
		}

		if (!_isPublishedLayout(currentLayout)) {
			return CDNPurgeMode.SKIP;
		}

		if (currentLayout.isTypeAssetDisplay() ||
			currentLayout.isTypeUtility()) {

			return _getCDNPurgeMode(layout, originalLayout);
		}

		LayoutPageTemplateEntry layoutPageTemplateEntry =
			_layoutPageTemplateEntryLocalService.
				fetchLayoutPageTemplateEntryByPlid(currentLayout.getPlid());

		if ((layoutPageTemplateEntry == null) &&
			currentLayout.isPrivateLayout()) {

			return CDNPurgeMode.SKIP;
		}

		if ((layoutPageTemplateEntry != null) &&
			(Objects.equals(
				layoutPageTemplateEntry.getType(),
				LayoutPageTemplateEntryTypeConstants.BASIC) ||
			 Objects.equals(
				 layoutPageTemplateEntry.getType(),
				 LayoutPageTemplateEntryTypeConstants.WIDGET_PAGE))) {

			return CDNPurgeMode.SKIP;
		}

		return _getCDNPurgeMode(layout, originalLayout);
	}

	@Override
	public Class<Layout> getModelClass() {
		return Layout.class;
	}

	@Override
	protected long getClassPK(Layout layout) {
		if (layout.isDraftLayout()) {
			return layout.getClassPK();
		}

		return layout.getPlid();
	}

	private CDNPurgeMode _getCDNPurgeMode(
		Layout layout, Layout originalLayout) {

		if (layout == null) {
			return CDNPurgeMode.HARD;
		}

		return super.getCDNPurgeMode(layout, originalLayout);
	}

	private boolean _isContentLayoutPublishTransition(
		Layout layout, Layout originalLayout) {

		if ((layout == null) || (originalLayout == null) ||
			!layout.isDraftLayout() || layout.isTypeAssetDisplay() ||
			layout.isTypeUtility()) {

			return false;
		}

		boolean originalPublished = GetterUtil.getBoolean(
			originalLayout.getTypeSettingsProperty(
				LayoutTypeSettingsConstants.KEY_PUBLISHED));
		boolean published = GetterUtil.getBoolean(
			layout.getTypeSettingsProperty(
				LayoutTypeSettingsConstants.KEY_PUBLISHED));

		if (published == originalPublished) {
			return false;
		}

		LayoutPageTemplateEntry layoutPageTemplateEntry =
			_layoutPageTemplateEntryLocalService.
				fetchLayoutPageTemplateEntryByPlid(layout.getClassPK());

		if (layoutPageTemplateEntry != null) {
			return false;
		}

		return true;
	}

	private boolean _isPublicNavigableLayout(
		Layout layout, Layout originalLayout) {

		Layout currentLayout = (layout != null) ? layout : originalLayout;

		if (currentLayout.isPrivateLayout() || !currentLayout.isPublished() ||
			currentLayout.isTypeAssetDisplay() ||
			currentLayout.isTypeUtility() || currentLayout.isSystem()) {

			return false;
		}

		if (_isVisible(layout) || _isVisible(originalLayout)) {
			return true;
		}

		return false;
	}

	private boolean _isPublicNavigableLayoutChanged(
		Layout layout, Layout originalLayout) {

		if (!_isPublicNavigableLayout(layout, originalLayout)) {
			return false;
		}

		if (((layout == null) && _isVisible(originalLayout)) ||
			((originalLayout == null) && _isVisible(layout))) {

			return true;
		}

		if (!Objects.equals(
				layout.getFriendlyURL(), originalLayout.getFriendlyURL()) ||
			!Objects.equals(layout.getName(), originalLayout.getName()) ||
			(layout.getParentLayoutId() !=
				originalLayout.getParentLayoutId()) ||
			(layout.getPriority() != originalLayout.getPriority()) ||
			(layout.isHidden() != originalLayout.isHidden())) {

			return true;
		}

		return false;
	}

	private boolean _isPublishedLayout(Layout layout) {
		if (!layout.isTypeAssetDisplay() && !layout.isTypeContent()) {
			return true;
		}

		if (layout.isDraftLayout()) {
			return false;
		}

		Layout draftLayout = layout.fetchDraftLayout();

		if (draftLayout == null) {
			return true;
		}

		return GetterUtil.getBoolean(
			draftLayout.getTypeSettingsProperty(
				LayoutTypeSettingsConstants.KEY_PUBLISHED));
	}

	private boolean _isVisible(Layout layout) {
		if ((layout != null) && !layout.isHidden()) {
			return true;
		}

		return false;
	}

	@Reference
	private LayoutPageTemplateEntryLocalService
		_layoutPageTemplateEntryLocalService;

}