/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.asset.list.internal.util;

import com.liferay.asset.list.exception.NoSuchEntryException;
import com.liferay.asset.list.model.AssetListEntry;
import com.liferay.asset.list.service.AssetListEntryLocalServiceUtil;
import com.liferay.exportimport.kernel.lar.PortletDataContext;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.util.MapUtil;

import java.util.Map;
import java.util.function.ToLongFunction;

/**
 * @author Brian Wulbern
 */
public class AssetListEntryRelImportUtil {

	public static <T> long getAssetListEntryId(
			T existingModel, T model, PortletDataContext portletDataContext,
			ToLongFunction<T> toLongFunction)
		throws PortalException {

		long assetListEntryId = toLongFunction.applyAsLong(model);

		if ((existingModel != null) &&
			portletDataContext.isDataStrategyMirror()) {

			assetListEntryId = toLongFunction.applyAsLong(existingModel);
		}
		else {
			Map<Long, Long> assetListEntryIds =
				(Map<Long, Long>)portletDataContext.getNewPrimaryKeysMap(
					AssetListEntry.class);

			assetListEntryId = MapUtil.getLong(
				assetListEntryIds, assetListEntryId, assetListEntryId);
		}

		AssetListEntry assetListEntry =
			AssetListEntryLocalServiceUtil.fetchAssetListEntry(
				assetListEntryId);

		if ((assetListEntry == null) ||
			(assetListEntry.getGroupId() !=
				portletDataContext.getScopeGroupId())) {

			throw new NoSuchEntryException(
				"No AssetListEntry exists with the primary key " +
					assetListEntryId);
		}

		return assetListEntryId;
	}

}