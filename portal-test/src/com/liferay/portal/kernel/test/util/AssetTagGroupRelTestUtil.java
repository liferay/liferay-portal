/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.kernel.test.util;

import com.liferay.asset.kernel.model.AssetTagGroupRel;
import com.liferay.asset.kernel.service.persistence.AssetTagGroupRelUtil;

import java.util.List;

/**
 * @author Shuyang Zhou
 */
public class AssetTagGroupRelTestUtil {

	public static List<AssetTagGroupRel> getAssetTagGroupRelsByGroupId(
			long groupId)
		throws Exception {

		return TransactionTestUtil.invoke(
			AssetTagGroupRelUtil.getPersistence(),
			assetTagGroupRelPersistence ->
				assetTagGroupRelPersistence.findByGroupId(groupId));
	}

}