/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.fragment.internal.model.listener;

import com.liferay.asset.kernel.model.AssetEntry;
import com.liferay.info.search.InfoSearchClassMapperRegistry;
import com.liferay.portal.kernel.model.ModelListener;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Lourdes Fernández Besada
 */
@Component(service = ModelListener.class)
public class AssetEntryModelListener
	extends BaseFragmentEntryLinkCacheModelListener<AssetEntry> {

	@Override
	public void onAfterUpdate(
		AssetEntry originalAssetEntry, AssetEntry assetEntry) {

		_removeFragmentEntryLinkCaches(assetEntry);
	}

	private void _removeFragmentEntryLinkCaches(AssetEntry assetEntry) {
		removeFragmentEntryLinkCaches(
			portal.getClassNameId(
				_infoSearchClassMapperRegistry.getClassName(
					assetEntry.getClassName())),
			assetEntry.getClassPK());
	}

	@Reference
	private InfoSearchClassMapperRegistry _infoSearchClassMapperRegistry;

}