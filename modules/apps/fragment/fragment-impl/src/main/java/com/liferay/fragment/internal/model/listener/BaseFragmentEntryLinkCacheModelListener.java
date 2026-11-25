/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.fragment.internal.model.listener;

import com.liferay.fragment.cache.FragmentEntryLinkCache;
import com.liferay.fragment.model.FragmentEntryLink;
import com.liferay.layout.model.LayoutClassedModelUsage;
import com.liferay.layout.service.LayoutClassedModelUsageLocalService;
import com.liferay.portal.kernel.model.BaseModel;
import com.liferay.portal.kernel.model.BaseModelListener;
import com.liferay.portal.kernel.util.GetterUtil;
import com.liferay.portal.kernel.util.Portal;

import org.osgi.service.component.annotations.Reference;

/**
 * @author Alvaro Fernandez Gonzalez
 */
public abstract class BaseFragmentEntryLinkCacheModelListener
	<T extends BaseModel<T>>
		extends BaseModelListener<T> {

	protected void removeFragmentEntryLinkCaches(
		long classNameId, long classPK) {

		long fragmentEntryLinkClassNameId = portal.getClassNameId(
			FragmentEntryLink.class);

		for (LayoutClassedModelUsage layoutClassedModelUsage :
				layoutClassedModelUsageLocalService.getLayoutClassedModelUsages(
					classNameId, classPK)) {

			if (layoutClassedModelUsage.getContainerType() !=
					fragmentEntryLinkClassNameId) {

				continue;
			}

			fragmentEntryLinkCache.removeFragmentEntryLinkCache(
				GetterUtil.getLong(layoutClassedModelUsage.getContainerKey()));
		}
	}

	@Reference
	protected FragmentEntryLinkCache fragmentEntryLinkCache;

	@Reference
	protected LayoutClassedModelUsageLocalService
		layoutClassedModelUsageLocalService;

	@Reference
	protected Portal portal;

}