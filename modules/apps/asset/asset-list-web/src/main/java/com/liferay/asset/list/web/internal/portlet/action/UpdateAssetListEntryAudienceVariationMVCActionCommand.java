/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.asset.list.web.internal.portlet.action;

import com.liferay.asset.list.constants.AssetListPortletKeys;
import com.liferay.asset.list.model.AssetListEntryAssetEntryRel;
import com.liferay.asset.list.model.AssetListEntryAudienceEntryRel;
import com.liferay.asset.list.model.AssetListEntrySegmentsEntryRel;
import com.liferay.asset.list.service.AssetListEntryAssetEntryRelLocalService;
import com.liferay.asset.list.service.AssetListEntryAudienceEntryRelLocalService;
import com.liferay.asset.list.service.AssetListEntrySegmentsEntryRelLocalService;
import com.liferay.asset.list.service.AssetListEntryService;
import com.liferay.asset.list.web.internal.util.AudienceVariationUtil;
import com.liferay.petra.function.transform.TransformUtil;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.dao.orm.QueryUtil;
import com.liferay.portal.kernel.language.Language;
import com.liferay.portal.kernel.portlet.bridges.mvc.BaseTransactionalMVCActionCommand;
import com.liferay.portal.kernel.portlet.bridges.mvc.MVCActionCommand;
import com.liferay.portal.kernel.portlet.url.builder.PortletURLBuilder;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.service.ServiceContextFactory;
import com.liferay.portal.kernel.util.ArrayUtil;
import com.liferay.portal.kernel.util.ParamUtil;
import com.liferay.portal.kernel.util.Portal;
import com.liferay.portal.kernel.util.Validator;
import com.liferay.segments.constants.SegmentsEntryConstants;

import jakarta.portlet.ActionRequest;
import jakarta.portlet.ActionResponse;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Víctor Galán
 */
@Component(
	property = {
		"jakarta.portlet.name=" + AssetListPortletKeys.ASSET_LIST,
		"mvc.command.name=/asset_list/update_asset_list_entry_audience_variation"
	},
	service = MVCActionCommand.class
)
public class UpdateAssetListEntryAudienceVariationMVCActionCommand
	extends BaseTransactionalMVCActionCommand {

	@Override
	protected void doTransactionalCommand(
			ActionRequest actionRequest, ActionResponse actionResponse)
		throws Exception {

		String audienceEntryERC = AudienceVariationUtil.getAudienceEntryERC(
			actionRequest);

		if (Validator.isNull(audienceEntryERC)) {
			return;
		}

		long assetListEntryId = ParamUtil.getLong(
			actionRequest, "assetListEntryId");

		_updateAssetListEntryAudienceVariation(
			actionRequest, assetListEntryId, audienceEntryERC);

		sendRedirect(
			actionRequest, actionResponse,
			PortletURLBuilder.createRenderURL(
				_portal.getLiferayPortletResponse(actionResponse)
			).setMVCPath(
				"/edit_asset_list_entry.jsp"
			).setBackURL(
				ParamUtil.getString(actionRequest, "backURL")
			).setParameter(
				"assetListEntryId", assetListEntryId
			).setParameter(
				"audienceEntryERC", audienceEntryERC
			).setParameter(
				"backURLTitle",
				_language.get(_portal.getLocale(actionRequest), "collections")
			).buildString());
	}

	private void _updateAssetListEntryAudienceVariation(
			ActionRequest actionRequest, long assetListEntryId,
			String audienceEntryERC)
		throws Exception {

		AssetListEntryAudienceEntryRel assetListEntryAudienceEntryRel =
			_assetListEntryAudienceEntryRelLocalService.
				fetchAssetListEntryAudienceEntryRel(
					assetListEntryId, audienceEntryERC);

		long segmentsEntryId = ParamUtil.getLong(
			actionRequest, "segmentsEntryId");

		AssetListEntrySegmentsEntryRel assetListEntrySegmentsEntryRel =
			_assetListEntrySegmentsEntryRelLocalService.
				fetchAssetListEntrySegmentsEntryRel(
					assetListEntryId, segmentsEntryId);

		if ((assetListEntryAudienceEntryRel != null) ||
			(assetListEntrySegmentsEntryRel == null) ||
			(segmentsEntryId == SegmentsEntryConstants.ID_DEFAULT)) {

			return;
		}

		ServiceContext serviceContext = ServiceContextFactory.getInstance(
			actionRequest);

		_assetListEntryService.updateAssetListEntry(
			assetListEntryId, audienceEntryERC,
			assetListEntrySegmentsEntryRel.getTypeSettings(), serviceContext);

		long[] assetEntryIds = TransformUtil.transformToLongArray(
			_assetListEntryAssetEntryRelLocalService.
				getAssetListEntryAssetEntryRels(
					assetListEntryId, StringPool.BLANK, segmentsEntryId,
					QueryUtil.ALL_POS, QueryUtil.ALL_POS),
			AssetListEntryAssetEntryRel::getAssetEntryId);

		if (ArrayUtil.isNotEmpty(assetEntryIds)) {
			_assetListEntryService.addAssetEntrySelections(
				assetListEntryId, assetEntryIds, audienceEntryERC,
				serviceContext);
		}

		_assetListEntryService.deleteAssetListEntry(
			assetListEntryId, segmentsEntryId);
	}

	@Reference
	private AssetListEntryAssetEntryRelLocalService
		_assetListEntryAssetEntryRelLocalService;

	@Reference
	private AssetListEntryAudienceEntryRelLocalService
		_assetListEntryAudienceEntryRelLocalService;

	@Reference
	private AssetListEntrySegmentsEntryRelLocalService
		_assetListEntrySegmentsEntryRelLocalService;

	@Reference
	private AssetListEntryService _assetListEntryService;

	@Reference
	private Language _language;

	@Reference
	private Portal _portal;

}