/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.asset.list.web.internal.util;

import com.liferay.asset.list.model.AssetListEntry;
import com.liferay.asset.list.model.AssetListEntryAudienceEntryRel;
import com.liferay.asset.list.service.AssetListEntryAudienceEntryRelLocalServiceUtil;
import com.liferay.audiences.service.AudiencesEntryLocalServiceUtil;
import com.liferay.petra.function.transform.TransformUtil;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.dao.orm.QueryUtil;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.feature.flag.FeatureFlagManagerUtil;
import com.liferay.portal.kernel.model.CompanyConstants;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.service.GroupLocalServiceUtil;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.OrderByComparatorFactoryUtil;
import com.liferay.portal.kernel.util.ParamUtil;
import com.liferay.portal.kernel.util.PortalUtil;

import jakarta.portlet.PortletRequest;

import java.util.List;
import java.util.Map;

/**
 * @author Víctor Galán
 */
public class AssetListEntryAudienceEntryRelUtil {

	public static String getAudienceEntryERC(PortletRequest portletRequest) {
		if (!FeatureFlagManagerUtil.isEnabled(
				PortalUtil.getCompanyId(portletRequest), "LPD-109242") ||
			FeatureFlagManagerUtil.isEnabled(
				CompanyConstants.SYSTEM, "LPD-78863")) {

			return StringPool.BLANK;
		}

		return ParamUtil.getString(portletRequest, "audienceEntryERC");
	}

	public static List<Map<String, Object>> getAudiences(
			AssetListEntry assetListEntry)
		throws PortalException {

		List<String> audienceEntryERCs = TransformUtil.transform(
			AssetListEntryAudienceEntryRelLocalServiceUtil.
				getAssetListEntryAudienceEntryRels(
					assetListEntry.getAssetListEntryId(), QueryUtil.ALL_POS,
					QueryUtil.ALL_POS),
			AssetListEntryAudienceEntryRel::getAudienceEntryERC);

		Group group = GroupLocalServiceUtil.getGroup(
			assetListEntry.getGroupId());

		if (group.isStagingGroup()) {
			group = group.getLiveGroup();
		}

		String groupERC = group.getExternalReferenceCode();

		return TransformUtil.transform(
			AudiencesEntryLocalServiceUtil.getAudiencesEntries(
				assetListEntry.getCompanyId(), QueryUtil.ALL_POS,
				QueryUtil.ALL_POS,
				OrderByComparatorFactoryUtil.create(
					"AudiencesEntry", "name", true)),
			audiencesEntry -> {
				if (audienceEntryERCs.contains(
						audiencesEntry.getExternalReferenceCode())) {

					return null;
				}

				List<String> groupERCs = audiencesEntry.getGroupERCs();

				if (!groupERCs.isEmpty() && !groupERCs.contains(groupERC)) {
					return null;
				}

				return HashMapBuilder.<String, Object>put(
					"label", audiencesEntry.getName()
				).put(
					"value", audiencesEntry.getExternalReferenceCode()
				).build();
			});
	}

}