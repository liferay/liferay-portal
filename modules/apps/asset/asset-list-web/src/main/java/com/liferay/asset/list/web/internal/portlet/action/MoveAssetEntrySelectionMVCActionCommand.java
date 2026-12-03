/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.asset.list.web.internal.portlet.action;

import com.liferay.asset.list.constants.AssetListPortletKeys;
import com.liferay.asset.list.service.AssetListEntryService;
import com.liferay.asset.list.web.internal.util.AssetListEntryAudienceEntryRelUtil;
import com.liferay.portal.kernel.portlet.bridges.mvc.BaseMVCActionCommand;
import com.liferay.portal.kernel.portlet.bridges.mvc.MVCActionCommand;
import com.liferay.portal.kernel.util.ParamUtil;
import com.liferay.portal.kernel.util.Validator;

import jakarta.portlet.ActionRequest;
import jakarta.portlet.ActionResponse;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Jürgen Kappler
 */
@Component(
	property = {
		"jakarta.portlet.name=" + AssetListPortletKeys.ASSET_LIST,
		"mvc.command.name=/asset_list/move_asset_entry_selection"
	},
	service = MVCActionCommand.class
)
public class MoveAssetEntrySelectionMVCActionCommand
	extends BaseMVCActionCommand {

	@Override
	protected void doProcessAction(
			ActionRequest actionRequest, ActionResponse actionResponse)
		throws Exception {

		long assetListEntryId = ParamUtil.getLong(
			actionRequest, "assetListEntryId");

		String audienceEntryERC =
			AssetListEntryAudienceEntryRelUtil.getAudienceEntryERC(
				actionRequest);
		int position = ParamUtil.getInteger(actionRequest, "position");
		int newPosition = ParamUtil.getInteger(actionRequest, "newPosition");

		if (Validator.isNotNull(audienceEntryERC)) {
			_assetListEntryService.moveAssetEntrySelection(
				assetListEntryId, audienceEntryERC, position, newPosition);
		}
		else {
			long segmentsEntryId = ParamUtil.getLong(
				actionRequest, "segmentsEntryId");

			_assetListEntryService.moveAssetEntrySelection(
				assetListEntryId, segmentsEntryId, position, newPosition);
		}
	}

	@Reference
	private AssetListEntryService _assetListEntryService;

}