/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.asset.list.web.internal.portlet.action;

import com.liferay.asset.list.constants.AssetListPortletKeys;
import com.liferay.asset.list.service.AssetListEntryAudienceEntryRelService;
import com.liferay.asset.list.web.internal.util.AssetListEntryAudienceEntryRelUtil;
import com.liferay.portal.kernel.portlet.bridges.mvc.BaseMVCActionCommand;
import com.liferay.portal.kernel.portlet.bridges.mvc.MVCActionCommand;
import com.liferay.portal.kernel.util.ParamUtil;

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
		"mvc.command.name=/asset_list/update_asset_list_entry_audience_entry_rel"
	},
	service = MVCActionCommand.class
)
public class UpdateAssetListEntryAudienceEntryRelMVCActionCommand
	extends BaseMVCActionCommand {

	@Override
	protected void doProcessAction(
			ActionRequest actionRequest, ActionResponse actionResponse)
		throws Exception {

		_assetListEntryAudienceEntryRelService.
			updateAssetListEntryAudienceEntryRel(
				ParamUtil.getLong(actionRequest, "assetListEntryId"),
				AssetListEntryAudienceEntryRelUtil.getAudienceEntryERC(
					actionRequest),
				ParamUtil.getBoolean(actionRequest, "active"));
	}

	@Reference
	private AssetListEntryAudienceEntryRelService
		_assetListEntryAudienceEntryRelService;

}