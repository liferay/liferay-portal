/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.fragment.internal.model.listener;

import com.liferay.fragment.cache.FragmentEntryLinkCache;
import com.liferay.fragment.model.FragmentEntryLink;
import com.liferay.layout.model.LayoutClassedModelUsage;
import com.liferay.portal.kernel.model.BaseModelListener;
import com.liferay.portal.kernel.model.ModelListener;
import com.liferay.portal.kernel.util.GetterUtil;
import com.liferay.portal.kernel.util.Portal;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Lourdes Fernández Besada
 */
@Component(service = ModelListener.class)
public class LayoutClassedModelUsageModelListener
	extends BaseModelListener<LayoutClassedModelUsage> {

	@Override
	public void onAfterRemove(LayoutClassedModelUsage layoutClassedModelUsage) {
		if (layoutClassedModelUsage.getContainerType() !=
				_portal.getClassNameId(FragmentEntryLink.class)) {

			return;
		}

		_fragmentEntryLinkCache.removeFragmentEntryLinkCache(
			GetterUtil.getLong(layoutClassedModelUsage.getContainerKey()));
	}

	@Reference
	private FragmentEntryLinkCache _fragmentEntryLinkCache;

	@Reference
	private Portal _portal;

}