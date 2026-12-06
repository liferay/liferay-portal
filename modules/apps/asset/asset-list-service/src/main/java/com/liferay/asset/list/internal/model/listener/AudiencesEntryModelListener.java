/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.asset.list.internal.model.listener;

import com.liferay.asset.list.model.AssetListEntryAssetEntryRel;
import com.liferay.asset.list.model.AssetListEntryAudienceEntryRel;
import com.liferay.asset.list.service.AssetListEntryAssetEntryRelLocalService;
import com.liferay.asset.list.service.AssetListEntryAudienceEntryRelLocalService;
import com.liferay.audiences.model.AudiencesEntry;
import com.liferay.portal.kernel.dao.orm.QueryUtil;
import com.liferay.portal.kernel.model.BaseModelListener;
import com.liferay.portal.kernel.model.ModelListener;

import java.util.Objects;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Víctor Galán
 */
@Component(service = ModelListener.class)
public class AudiencesEntryModelListener
	extends BaseModelListener<AudiencesEntry> {

	@Override
	public void onAfterUpdate(
		AudiencesEntry originalAudiencesEntry, AudiencesEntry audiencesEntry) {

		if (Objects.equals(
				originalAudiencesEntry.getExternalReferenceCode(),
				audiencesEntry.getExternalReferenceCode())) {

			return;
		}

		for (AssetListEntryAudienceEntryRel assetListEntryAudienceEntryRel :
				_assetListEntryAudienceEntryRelLocalService.
					getAssetListEntryAudienceEntryRelsByAudienceEntryERC(
						audiencesEntry.getCompanyId(),
						originalAudiencesEntry.getExternalReferenceCode())) {

			for (AssetListEntryAssetEntryRel assetListEntryAssetEntryRel :
					_assetListEntryAssetEntryRelLocalService.
						getAssetListEntryAssetEntryRels(
							assetListEntryAudienceEntryRel.
								getAssetListEntryId(),
							originalAudiencesEntry.getExternalReferenceCode(),
							0, QueryUtil.ALL_POS, QueryUtil.ALL_POS)) {

				assetListEntryAssetEntryRel.setAudienceEntryERC(
					audiencesEntry.getExternalReferenceCode());

				_assetListEntryAssetEntryRelLocalService.
					updateAssetListEntryAssetEntryRel(
						assetListEntryAssetEntryRel);
			}

			assetListEntryAudienceEntryRel.setAudienceEntryERC(
				audiencesEntry.getExternalReferenceCode());

			_assetListEntryAudienceEntryRelLocalService.
				updateAssetListEntryAudienceEntryRel(
					assetListEntryAudienceEntryRel);
		}
	}

	@Override
	public void onBeforeRemove(AudiencesEntry audiencesEntry) {
		_assetListEntryAudienceEntryRelLocalService.
			deleteAssetListEntryAudienceEntryRelByAudienceEntryERC(
				audiencesEntry.getCompanyId(),
				audiencesEntry.getExternalReferenceCode());
	}

	@Reference
	private AssetListEntryAssetEntryRelLocalService
		_assetListEntryAssetEntryRelLocalService;

	@Reference
	private AssetListEntryAudienceEntryRelLocalService
		_assetListEntryAudienceEntryRelLocalService;

}