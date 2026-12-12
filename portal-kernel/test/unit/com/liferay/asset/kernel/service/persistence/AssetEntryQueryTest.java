/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.asset.kernel.service.persistence;

import com.liferay.portal.kernel.test.util.RandomTestUtil;

import org.junit.Assert;
import org.junit.Test;

/**
 * @author Shuyang Zhou
 */
public class AssetEntryQueryTest {

	@Test
	public void testToString() {
		long assetEntryId1 = RandomTestUtil.randomLong();
		long assetEntryId2 = RandomTestUtil.randomLong();
		AssetEntryQuery assetEntryQuery1 = new AssetEntryQuery();

		assetEntryQuery1.setLinkedAssetEntryIds(
			new long[] {assetEntryId1, assetEntryId2});

		AssetEntryQuery assetEntryQuery2 = new AssetEntryQuery();

		assetEntryQuery2.setLinkedAssetEntryIds(
			new long[] {assetEntryId1, assetEntryId2});

		Assert.assertEquals(
			assetEntryQuery1.toString(), assetEntryQuery2.toString());
	}

}