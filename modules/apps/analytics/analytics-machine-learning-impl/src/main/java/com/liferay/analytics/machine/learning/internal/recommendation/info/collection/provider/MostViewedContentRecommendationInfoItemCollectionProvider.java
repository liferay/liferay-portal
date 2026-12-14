/**
 * SPDX-FileCopyrightText: (c) 2023 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.analytics.machine.learning.internal.recommendation.info.collection.provider;

import com.liferay.analytics.machine.learning.content.MostViewedContentRecommendationManager;
import com.liferay.analytics.settings.rest.manager.AnalyticsSettingsManager;
import com.liferay.asset.kernel.model.AssetEntry;
import com.liferay.asset.kernel.service.AssetEntryLocalService;
import com.liferay.info.collection.provider.BetaInfoCollectionProvider;
import com.liferay.info.collection.provider.CollectionQuery;
import com.liferay.info.collection.provider.FilteredInfoCollectionProvider;
import com.liferay.info.collection.provider.InfoCollectionProvider;
import com.liferay.info.filter.CategoriesInfoFilter;
import com.liferay.info.filter.InfoFilter;
import com.liferay.info.pagination.InfoPage;
import com.liferay.info.pagination.Pagination;
import com.liferay.petra.function.transform.TransformUtil;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.feature.flag.FeatureFlagManagerUtil;
import com.liferay.portal.kernel.language.Language;
import com.liferay.portal.kernel.log.Log;
import com.liferay.portal.kernel.log.LogFactoryUtil;
import com.liferay.portal.kernel.security.permission.ActionKeys;
import com.liferay.portal.kernel.security.permission.PermissionThreadLocal;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.service.ServiceContextThreadLocal;
import com.liferay.portal.kernel.util.ArrayUtil;
import com.liferay.portlet.asset.service.permission.AssetEntryPermission;

import java.util.Collections;
import java.util.List;
import java.util.Locale;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Eudaldo Alonso
 */
@Component(service = InfoCollectionProvider.class)
public class MostViewedContentRecommendationInfoItemCollectionProvider
	implements BetaInfoCollectionProvider<AssetEntry>,
			   FilteredInfoCollectionProvider<AssetEntry> {

	@Override
	public InfoPage<AssetEntry> getCollectionInfoPage(
		CollectionQuery collectionQuery) {

		Pagination pagination = collectionQuery.getPagination();

		try {
			long[] assetCategoryIds = null;

			CategoriesInfoFilter categoriesInfoFilter =
				collectionQuery.getInfoFilter(CategoriesInfoFilter.class);

			if (categoriesInfoFilter != null) {
				assetCategoryIds = ArrayUtil.append(
					categoriesInfoFilter.getCategoryIds());

				assetCategoryIds = ArrayUtil.unique(assetCategoryIds);
			}

			ServiceContext serviceContext =
				ServiceContextThreadLocal.getServiceContext();

			long count =
				_mostViewedContentRecommendationManager.
					getMostViewedContentRecommendationsCount(
						assetCategoryIds, serviceContext.getCompanyId(),
						serviceContext.getUserId());

			if (count <= 0) {
				return InfoPage.of(
					Collections.emptyList(), collectionQuery.getPagination(),
					0);
			}

			return InfoPage.of(
				TransformUtil.transform(
					_mostViewedContentRecommendationManager.
						getMostViewedContentRecommendations(
							assetCategoryIds, serviceContext.getCompanyId(),
							pagination.getEnd(), pagination.getStart(),
							serviceContext.getUserId()),
					mostViewedContentRecommendation -> {
						AssetEntry assetEntry =
							_assetEntryLocalService.fetchEntry(
								mostViewedContentRecommendation.
									getRecommendedEntryClassPK());

						if (assetEntry == null) {
							return null;
						}

						try {
							if (AssetEntryPermission.contains(
									PermissionThreadLocal.
										getPermissionChecker(),
									assetEntry, ActionKeys.VIEW)) {

								return assetEntry;
							}
						}
						catch (Exception exception) {
							if (_log.isDebugEnabled()) {
								_log.debug(exception);
							}
						}

						return null;
					}),
				collectionQuery.getPagination(), (int)count);
		}
		catch (PortalException portalException) {
			_log.error(portalException);
		}

		return InfoPage.of(Collections.emptyList(), pagination, 0);
	}

	@Override
	public String getLabel(Locale locale) {
		return _language.get(locale, "most-popular-content");
	}

	@Override
	public List<InfoFilter> getSupportedInfoFilters() {
		return Collections.singletonList(new CategoriesInfoFilter());
	}

	@Override
	public boolean isAvailable() {
		ServiceContext serviceContext =
			ServiceContextThreadLocal.getServiceContext();

		try {
			if (FeatureFlagManagerUtil.isEnabled("LRAC-14771") &&
				_analyticsSettingsManager.isAnalyticsEnabled(
					serviceContext.getCompanyId())) {

				return true;
			}
		}
		catch (Exception exception) {
			if (_log.isDebugEnabled()) {
				_log.debug(exception);
			}
		}

		return false;
	}

	private static final Log _log = LogFactoryUtil.getLog(
		MostViewedContentRecommendationInfoItemCollectionProvider.class);

	@Reference
	private AnalyticsSettingsManager _analyticsSettingsManager;

	@Reference
	private AssetEntryLocalService _assetEntryLocalService;

	@Reference
	private Language _language;

	@Reference
	private MostViewedContentRecommendationManager
		_mostViewedContentRecommendationManager;

}