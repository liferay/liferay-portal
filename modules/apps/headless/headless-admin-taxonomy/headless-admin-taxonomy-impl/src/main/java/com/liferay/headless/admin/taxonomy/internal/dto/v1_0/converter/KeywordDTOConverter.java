/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.headless.admin.taxonomy.internal.dto.v1_0.converter;

import com.liferay.asset.kernel.AssetRendererFactoryRegistryUtil;
import com.liferay.asset.kernel.model.AssetTag;
import com.liferay.asset.kernel.service.AssetTagGroupRelLocalService;
import com.liferay.asset.kernel.service.AssetTagLocalService;
import com.liferay.asset.kernel.service.persistence.AssetEntryQuery;
import com.liferay.asset.util.AssetHelper;
import com.liferay.depot.constants.DepotConstants;
import com.liferay.headless.admin.taxonomy.dto.v1_0.AssetLibrary;
import com.liferay.headless.admin.taxonomy.dto.v1_0.Keyword;
import com.liferay.headless.admin.taxonomy.dto.v1_0.Project;
import com.liferay.headless.admin.taxonomy.internal.dto.v1_0.util.CreatorUtil;
import com.liferay.petra.function.transform.TransformUtil;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.search.BaseSearcher;
import com.liferay.portal.kernel.search.Hits;
import com.liferay.portal.kernel.search.QueryConfig;
import com.liferay.portal.kernel.search.SearchContext;
import com.liferay.portal.kernel.service.GroupLocalService;
import com.liferay.portal.kernel.service.UserLocalService;
import com.liferay.portal.kernel.util.Portal;
import com.liferay.portal.kernel.workflow.WorkflowConstants;
import com.liferay.portal.vulcan.dto.converter.DTOConverter;
import com.liferay.portal.vulcan.dto.converter.DTOConverterContext;
import com.liferay.portal.vulcan.util.GroupUtil;
import com.liferay.portal.vulcan.util.LocalizedMapUtil;
import com.liferay.subscription.service.SubscriptionLocalService;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Rubén Pulido
 * @author Víctor Galán
 */
@Component(
	property = {
		"default=true", "dto.class.name=com.liferay.asset.kernel.model.AssetTag"
	},
	service = DTOConverter.class
)
public class KeywordDTOConverter implements DTOConverter<AssetTag, Keyword> {

	@Override
	public String getContentType() {
		return Keyword.class.getSimpleName();
	}

	@Override
	public Keyword toDTO(
		DTOConverterContext dtoConverterContext, AssetTag assetTag) {

		Group group = _groupLocalService.fetchGroup(assetTag.getGroupId());

		return new Keyword() {
			{
				setActions(dtoConverterContext::getActions);
				setAssetLibraries(
					() -> TransformUtil.transformToArray(
						_assetTagGroupRelLocalService.
							getAssetTagGroupRelsByTagIdAndDepotEntryType(
								assetTag.getTagId(), DepotConstants.TYPE_SPACE),
						assetTagGroupRel -> _toAssetLibrary(
							dtoConverterContext, assetTagGroupRel.getGroupId()),
						AssetLibrary.class));
				setAssetLibraryKey(
					() -> {
						if (group == null) {
							return null;
						}

						return GroupUtil.getAssetLibraryKey(group);
					});
				setCreator(
					() -> {
						if (assetTag.getUserId() == 0) {
							return null;
						}

						return CreatorUtil.toCreator(
							_portal,
							_userLocalService.fetchUser(assetTag.getUserId()));
					});
				setDateCreated(assetTag::getCreateDate);
				setDateModified(assetTag::getModifiedDate);
				setExternalReferenceCode(assetTag::getExternalReferenceCode);
				setId(assetTag::getTagId);
				setKeywordUsageCount(() -> _getKeywordUsageCount(assetTag));
				setName(assetTag::getName);
				setProjects(
					() -> TransformUtil.transformToArray(
						_assetTagGroupRelLocalService.
							getAssetTagGroupRelsByTagIdAndDepotEntryType(
								assetTag.getTagId(),
								DepotConstants.TYPE_PROJECT),
						assetTagGroupRel -> _toProject(
							dtoConverterContext, assetTagGroupRel.getGroupId()),
						Project.class));
				setSiteExternalReferenceCode(
					() -> {
						if (group == null) {
							return null;
						}

						return GroupUtil.getSiteExternalReferenceCode(group);
					});
				setSiteId(
					() -> {
						if (group == null) {
							return null;
						}

						return GroupUtil.getSiteId(group);
					});
				setSubscribed(
					() -> _subscriptionLocalService.isSubscribed(
						assetTag.getCompanyId(),
						dtoConverterContext.getUserId(),
						AssetTag.class.getName(), assetTag.getTagId()));
			}
		};
	}

	private int _getKeywordUsageCount(AssetTag assetTag) throws Exception {
		long[] groupIds = {assetTag.getGroupId()};

		AssetEntryQuery assetEntryQuery = new AssetEntryQuery();

		assetEntryQuery.setAnyTagIds(
			_assetTagLocalService.getTagIds(groupIds, assetTag.getName()));
		assetEntryQuery.setClassNameIds(
			AssetRendererFactoryRegistryUtil.getClassNameIds(
				assetTag.getCompanyId(), true));

		SearchContext searchContext = new SearchContext();

		searchContext.setAssetTagNames(new String[] {assetTag.getName()});
		searchContext.setAttribute("paginationType", "regular");
		searchContext.setAttribute("showNonindexable", Boolean.TRUE);
		searchContext.setAttribute(
			"status",
			new int[] {
				WorkflowConstants.STATUS_APPROVED,
				WorkflowConstants.STATUS_PENDING,
				WorkflowConstants.STATUS_SCHEDULED
			});
		searchContext.setCompanyId(assetTag.getCompanyId());
		searchContext.setEnd(1);
		searchContext.setGroupIds(groupIds);
		searchContext.setStart(0);
		searchContext.setUserId(assetTag.getUserId());

		QueryConfig queryConfig = searchContext.getQueryConfig();

		queryConfig.setHighlightEnabled(false);
		queryConfig.setScoreEnabled(false);

		BaseSearcher baseSearcher = _assetHelper.createBaseSearcher(
			assetEntryQuery);

		Hits hits = baseSearcher.search(searchContext);

		return hits.getLength();
	}

	private AssetLibrary _toAssetLibrary(
		DTOConverterContext dtoConverterContext, long groupId) {

		Group group = _groupLocalService.fetchGroup(groupId);

		if (group == null) {
			return new AssetLibrary() {
				{
					setId(() -> groupId);
				}
			};
		}

		return new AssetLibrary() {
			{
				setExternalReferenceCode(group::getExternalReferenceCode);
				setId(() -> groupId);
				setName(
					() -> group.getDescriptiveName(
						dtoConverterContext.getLocale()));
				setName_i18n(
					() -> LocalizedMapUtil.getI18nMap(
						dtoConverterContext.isAcceptAllLanguages(),
						group.getNameMap()));
				setScopeKey(group::getGroupKey);
			}
		};
	}

	private Project _toProject(
		DTOConverterContext dtoConverterContext, long groupId) {

		Group group = _groupLocalService.fetchGroup(groupId);

		if (group == null) {
			return new Project() {
				{
					setId(() -> groupId);
				}
			};
		}

		return new Project() {
			{
				setExternalReferenceCode(group::getExternalReferenceCode);
				setId(() -> groupId);
				setName(
					() -> group.getDescriptiveName(
						dtoConverterContext.getLocale()));
				setName_i18n(
					() -> LocalizedMapUtil.getI18nMap(
						dtoConverterContext.isAcceptAllLanguages(),
						group.getNameMap()));
				setScopeKey(group::getGroupKey);
			}
		};
	}

	@Reference
	private AssetHelper _assetHelper;

	@Reference
	private AssetTagGroupRelLocalService _assetTagGroupRelLocalService;

	@Reference
	private AssetTagLocalService _assetTagLocalService;

	@Reference
	private GroupLocalService _groupLocalService;

	@Reference
	private Portal _portal;

	@Reference
	private SubscriptionLocalService _subscriptionLocalService;

	@Reference
	private UserLocalService _userLocalService;

}