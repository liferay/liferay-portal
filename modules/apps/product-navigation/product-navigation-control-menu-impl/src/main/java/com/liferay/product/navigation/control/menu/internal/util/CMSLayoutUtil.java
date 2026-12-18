/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.product.navigation.control.menu.internal.util;

import com.liferay.layout.page.template.model.LayoutPageTemplateEntry;
import com.liferay.layout.page.template.service.LayoutPageTemplateEntryLocalService;
import com.liferay.portal.kernel.feature.flag.FeatureFlagManagerUtil;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.module.service.Snapshot;
import com.liferay.portal.kernel.util.SetUtil;

import java.util.Set;

/**
 * @author Mario Leandro
 */
public class CMSLayoutUtil {

	public static boolean isUnifiedSidebarLayout(Group group, Layout layout) {
		if (!group.isCMS() || (layout == null) || layout.isDraftLayout() ||
			layout.isTypeControlPanel() ||
			!FeatureFlagManagerUtil.isEnabled(
				group.getCompanyId(), "LPD-88120")) {

			return false;
		}

		LayoutPageTemplateEntryLocalService
			layoutPageTemplateEntryLocalService =
				_layoutPageTemplateEntryLocalServiceSnapshot.get();

		LayoutPageTemplateEntry layoutPageTemplateEntry =
			layoutPageTemplateEntryLocalService.
				fetchLayoutPageTemplateEntryByPlid(
					layout.getMasterLayoutPlid());

		if (layoutPageTemplateEntry == null) {
			return false;
		}

		return _sidebarMasterLayoutPageTemplateEntryKeys.contains(
			layoutPageTemplateEntry.getLayoutPageTemplateEntryKey());
	}

	private static final Snapshot<LayoutPageTemplateEntryLocalService>
		_layoutPageTemplateEntryLocalServiceSnapshot = new Snapshot<>(
			CMSLayoutUtil.class, LayoutPageTemplateEntryLocalService.class);
	private static final Set<String> _sidebarMasterLayoutPageTemplateEntryKeys =
		SetUtil.fromArray("cms-master", "cms-space-master");

}