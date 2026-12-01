/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.site.cms.site.initializer.internal.upgrade.v3_0_12;

import com.liferay.fragment.constants.FragmentConstants;
import com.liferay.fragment.model.FragmentEntryLink;
import com.liferay.fragment.service.FragmentEntryLinkLocalService;
import com.liferay.layout.page.template.model.LayoutPageTemplateEntry;
import com.liferay.layout.page.template.model.LayoutPageTemplateStructure;
import com.liferay.layout.page.template.service.LayoutPageTemplateEntryLocalService;
import com.liferay.layout.page.template.service.LayoutPageTemplateStructureLocalService;
import com.liferay.layout.page.template.util.CheckUnlockedLayoutThreadLocal;
import com.liferay.layout.util.structure.FragmentDropZoneLayoutStructureItem;
import com.liferay.layout.util.structure.LayoutStructure;
import com.liferay.layout.util.structure.LayoutStructureItem;
import com.liferay.petra.lang.SafeCloseable;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.json.JSONFactoryUtil;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.GroupConstants;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.service.CompanyLocalService;
import com.liferay.portal.kernel.service.GroupLocalService;
import com.liferay.portal.kernel.service.LayoutLocalService;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.upgrade.UpgradeProcess;
import com.liferay.segments.service.SegmentsExperienceLocalService;
import com.liferay.site.cms.site.initializer.internal.fragment.renderer.CMSSidebarFragmentRenderer;

import java.util.Objects;

/**
 * @author Mario Leandro
 */
public class CMSSidebarFragmentUpgradeProcess extends UpgradeProcess {

	public CMSSidebarFragmentUpgradeProcess(
		CompanyLocalService companyLocalService,
		FragmentEntryLinkLocalService fragmentEntryLinkLocalService,
		GroupLocalService groupLocalService,
		LayoutLocalService layoutLocalService,
		LayoutPageTemplateEntryLocalService layoutPageTemplateEntryLocalService,
		LayoutPageTemplateStructureLocalService
			layoutPageTemplateStructureLocalService,
		SegmentsExperienceLocalService segmentsExperienceLocalService) {

		_companyLocalService = companyLocalService;
		_fragmentEntryLinkLocalService = fragmentEntryLinkLocalService;
		_groupLocalService = groupLocalService;
		_layoutLocalService = layoutLocalService;
		_layoutPageTemplateEntryLocalService =
			layoutPageTemplateEntryLocalService;
		_layoutPageTemplateStructureLocalService =
			layoutPageTemplateStructureLocalService;
		_segmentsExperienceLocalService = segmentsExperienceLocalService;
	}

	@Override
	protected void doUpgrade() throws Exception {
		try (SafeCloseable safeCloseable =
				CheckUnlockedLayoutThreadLocal.
					setCheckUnlockedLayoutWithSafeCloseable(false)) {

			_companyLocalService.forEachCompanyId(this::_upgradeCompany);
		}
	}

	private FragmentDropZoneLayoutStructureItem
		_getSidebarBodyFragmentDropZoneLayoutStructureItem(
			LayoutStructure layoutStructure) {

		for (LayoutStructureItem layoutStructureItem :
				layoutStructure.getLayoutStructureItems()) {

			if (!(layoutStructureItem instanceof
					FragmentDropZoneLayoutStructureItem)) {

				continue;
			}

			FragmentDropZoneLayoutStructureItem
				fragmentDropZoneLayoutStructureItem =
					(FragmentDropZoneLayoutStructureItem)layoutStructureItem;

			if (Objects.equals(
					fragmentDropZoneLayoutStructureItem.getFragmentDropZoneId(),
					"sidebarBody") &&
				!layoutStructure.isItemMarkedForDeletion(
					fragmentDropZoneLayoutStructureItem.getItemId())) {

				return fragmentDropZoneLayoutStructureItem;
			}
		}

		return null;
	}

	private boolean _hasCMSSidebarFragmentEntryLink(
		Layout layout, LayoutStructure layoutStructure) {

		for (FragmentEntryLink fragmentEntryLink :
				_fragmentEntryLinkLocalService.getFragmentEntryLinksByPlid(
					layout.getGroupId(), layout.getPlid())) {

			if (!Objects.equals(
					fragmentEntryLink.getRendererKey(),
					CMSSidebarFragmentRenderer.class.getName())) {

				continue;
			}

			LayoutStructureItem layoutStructureItem =
				layoutStructure.getLayoutStructureItemByFragmentEntryLinkId(
					fragmentEntryLink.getFragmentEntryLinkId());

			if ((layoutStructureItem != null) &&
				!layoutStructure.isItemMarkedForDeletion(
					layoutStructureItem.getItemId())) {

				return true;
			}
		}

		return false;
	}

	private void _upgradeCompany(long companyId) throws Exception {
		Group group = _groupLocalService.fetchGroup(
			companyId, GroupConstants.CMS);

		if (group == null) {
			return;
		}

		for (String layoutPageTemplateEntryKey :
				_LAYOUT_PAGE_TEMPLATE_ENTRY_KEYS) {

			LayoutPageTemplateEntry layoutPageTemplateEntry =
				_layoutPageTemplateEntryLocalService.
					fetchLayoutPageTemplateEntry(
						group.getGroupId(), layoutPageTemplateEntryKey);

			if (layoutPageTemplateEntry == null) {
				continue;
			}

			Layout layout = _layoutLocalService.fetchLayout(
				layoutPageTemplateEntry.getPlid());

			if (layout == null) {
				continue;
			}

			_upgradeLayout(layout);

			Layout draftLayout = layout.fetchDraftLayout();

			if (draftLayout == null) {
				continue;
			}

			_upgradeLayout(draftLayout);
		}
	}

	private void _upgradeLayout(Layout layout) throws Exception {
		LayoutPageTemplateStructure layoutPageTemplateStructure =
			_layoutPageTemplateStructureLocalService.
				fetchLayoutPageTemplateStructure(
					layout.getGroupId(), layout.getPlid());

		if (layoutPageTemplateStructure == null) {
			return;
		}

		long segmentsExperienceId =
			_segmentsExperienceLocalService.fetchDefaultSegmentsExperienceId(
				layout.getPlid());

		LayoutStructure layoutStructure = LayoutStructure.of(
			layoutPageTemplateStructure.getData(segmentsExperienceId));

		if (_hasCMSSidebarFragmentEntryLink(layout, layoutStructure)) {
			return;
		}

		FragmentDropZoneLayoutStructureItem
			sidebarBodyFragmentDropZoneLayoutStructureItem =
				_getSidebarBodyFragmentDropZoneLayoutStructureItem(
					layoutStructure);

		if (sidebarBodyFragmentDropZoneLayoutStructureItem == null) {
			return;
		}

		FragmentEntryLink fragmentEntryLink =
			_fragmentEntryLinkLocalService.addFragmentEntryLink(
				null, layout.getUserId(), layout.getGroupId(), null, null, null,
				segmentsExperienceId, layout.getPlid(), StringPool.BLANK,
				StringPool.BLANK, StringPool.BLANK, StringPool.BLANK,
				JSONFactoryUtil.getNullJSON(), StringPool.BLANK, 0,
				CMSSidebarFragmentRenderer.class.getName(),
				FragmentConstants.TYPE_COMPONENT, new ServiceContext());

		layoutStructure.addFragmentStyledLayoutStructureItem(
			fragmentEntryLink.getFragmentEntryLinkId(),
			sidebarBodyFragmentDropZoneLayoutStructureItem.getItemId(), 0);

		_layoutPageTemplateStructureLocalService.
			updateLayoutPageTemplateStructureData(
				layout.getUserId(), layout.getGroupId(), layout.getPlid(),
				segmentsExperienceId, layoutStructure.toString());
	}

	private static final String[] _LAYOUT_PAGE_TEMPLATE_ENTRY_KEYS = {
		"cms-master", "cms-space-master"
	};

	private final CompanyLocalService _companyLocalService;
	private final FragmentEntryLinkLocalService _fragmentEntryLinkLocalService;
	private final GroupLocalService _groupLocalService;
	private final LayoutLocalService _layoutLocalService;
	private final LayoutPageTemplateEntryLocalService
		_layoutPageTemplateEntryLocalService;
	private final LayoutPageTemplateStructureLocalService
		_layoutPageTemplateStructureLocalService;
	private final SegmentsExperienceLocalService
		_segmentsExperienceLocalService;

}