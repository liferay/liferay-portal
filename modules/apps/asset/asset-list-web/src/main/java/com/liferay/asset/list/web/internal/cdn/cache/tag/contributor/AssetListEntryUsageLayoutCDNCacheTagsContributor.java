/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.asset.list.web.internal.cdn.cache.tag.contributor;

import com.liferay.asset.list.model.AssetListEntry;
import com.liferay.asset.list.model.AssetListEntryUsage;
import com.liferay.asset.list.service.AssetListEntryAudienceEntryRelLocalService;
import com.liferay.asset.list.service.AssetListEntrySegmentsEntryRelLocalService;
import com.liferay.asset.list.service.AssetListEntryUsageLocalService;
import com.liferay.cdn.cache.tag.CDNCacheTagBuilder;
import com.liferay.cdn.cache.tag.contributor.LayoutCDNCacheTagsContributor;
import com.liferay.portal.kernel.util.GetterUtil;

import java.util.Objects;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Lourdes Fernández Besada
 */
@Component(service = LayoutCDNCacheTagsContributor.class)
public class AssetListEntryUsageLayoutCDNCacheTagsContributor
	implements LayoutCDNCacheTagsContributor {

	@Override
	public void contribute(
		CDNCacheTagBuilder cdnCacheTagBuilder, long companyId, long[] plids) {

		for (long plid : plids) {
			for (AssetListEntryUsage assetListEntryUsage :
					_assetListEntryUsageLocalService.
						getAssetEntryListUsagesByPlid(plid)) {

				if (!Objects.equals(
						assetListEntryUsage.getClassName(),
						AssetListEntry.class.getName())) {

					continue;
				}

				cdnCacheTagBuilder.add(
					AssetListEntry.class.getName(),
					GetterUtil.getLong(assetListEntryUsage.getKey()));
			}
		}
	}

	@Override
	public boolean isShareable(long companyId, long[] plids) {
		for (long plid : plids) {
			for (AssetListEntryUsage assetListEntryUsage :
					_assetListEntryUsageLocalService.
						getAssetEntryListUsagesByPlid(plid)) {

				if (!Objects.equals(
						assetListEntryUsage.getClassName(),
						AssetListEntry.class.getName())) {

					continue;
				}

				if (_isTargeted(
						GetterUtil.getLong(assetListEntryUsage.getKey()))) {

					return false;
				}
			}
		}

		return true;
	}

	private boolean _isTargeted(long assetListEntryId) {
		int assetListEntryAudienceEntryRelsCount =
			_assetListEntryAudienceEntryRelLocalService.
				getAssetListEntryAudienceEntryRelsCount(assetListEntryId);

		if (assetListEntryAudienceEntryRelsCount > 0) {
			return true;
		}

		int assetListEntrySegmentsEntryRelsCount =
			_assetListEntrySegmentsEntryRelLocalService.
				getAssetListEntrySegmentsEntryRelsCount(assetListEntryId);

		if (assetListEntrySegmentsEntryRelsCount > 1) {
			return true;
		}

		return false;
	}

	@Reference
	private AssetListEntryAudienceEntryRelLocalService
		_assetListEntryAudienceEntryRelLocalService;

	@Reference
	private AssetListEntrySegmentsEntryRelLocalService
		_assetListEntrySegmentsEntryRelLocalService;

	@Reference
	private AssetListEntryUsageLocalService _assetListEntryUsageLocalService;

}