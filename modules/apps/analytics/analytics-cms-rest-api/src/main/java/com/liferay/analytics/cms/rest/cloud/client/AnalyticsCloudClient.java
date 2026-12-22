/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.analytics.cms.rest.cloud.client;

import com.liferay.analytics.cms.rest.dto.v1_0.IndividualSegment;
import com.liferay.analytics.cms.rest.dto.v1_0.ObjectEntryAcquisitionChannel;
import com.liferay.analytics.cms.rest.dto.v1_0.ObjectEntryHistogramMetric;
import com.liferay.analytics.cms.rest.dto.v1_0.ObjectEntryMetric;
import com.liferay.analytics.cms.rest.dto.v1_0.ObjectEntryTopPages;
import com.liferay.analytics.cms.rest.dto.v1_0.PerformanceAssetConsumption;
import com.liferay.analytics.cms.rest.dto.v1_0.PerformanceHistogramMetric;
import com.liferay.analytics.cms.rest.dto.v1_0.PerformanceMetric;
import com.liferay.analytics.cms.rest.dto.v1_0.PerformanceOverviewMetric;
import com.liferay.analytics.cms.rest.dto.v1_0.PerformanceTopAsset;
import com.liferay.analytics.settings.configuration.AnalyticsConfiguration;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.search.Sort;
import com.liferay.portal.vulcan.pagination.Page;
import com.liferay.portal.vulcan.pagination.Pagination;

import java.io.InputStream;

import java.util.List;
import java.util.Locale;

import org.osgi.annotation.versioning.ProviderType;

/**
 * @author Rachael Koestartyo
 */
@ProviderType
public interface AnalyticsCloudClient {

	public Page<IndividualSegment> getIndividualSegmentsPage(
			AnalyticsConfiguration analyticsConfiguration, Long channelId,
			Pagination pagination, String[] segmentCategories,
			String[] segmentTypes)
		throws Exception;

	public InputStream getInputStream(
			AnalyticsConfiguration analyticsConfiguration,
			List<Long> cmpProjectIds, String filterString, List<Long> groupIds,
			String keywords, String metricType, String path, Integer rangeKey,
			Sort[] sorts)
		throws PortalException;

	public List<ObjectEntryAcquisitionChannel>
			getObjectEntryAcquisitionChannels(
				AnalyticsConfiguration analyticsConfiguration,
				String externalReferenceCode, Long groupId, Integer rangeKey)
		throws Exception;

	public ObjectEntryHistogramMetric getObjectEntryHistogramMetric(
			AnalyticsConfiguration analyticsConfiguration,
			String externalReferenceCode, Long groupId, Integer rangeKey,
			String[] selectedMetrics)
		throws Exception;

	public ObjectEntryMetric getObjectEntryMetric(
			AnalyticsConfiguration analyticsConfiguration,
			String externalReferenceCode, Long groupId, Integer rangeKey,
			String[] selectedMetrics)
		throws Exception;

	public ObjectEntryTopPages getObjectEntryTopPages(
			AnalyticsConfiguration analyticsConfiguration,
			String externalReferenceCode, Long groupId, Integer rangeKey)
		throws Exception;

	public PerformanceAssetConsumption getPerformanceAssetConsumption(
			AnalyticsConfiguration analyticsConfiguration, Long categoryId,
			List<Long> cmpProjectIds, String groupBy, List<Long> groupIds,
			Locale locale, String metricType, String objectType, int page,
			Integer rangeKey, int size, Long tagId, Long vocabularyId)
		throws PortalException;

	public PerformanceHistogramMetric getPerformanceHistogramMetric(
			AnalyticsConfiguration analyticsConfiguration,
			List<Long> cmpProjectIds, List<Long> groupIds, Integer rangeKey,
			String selectedMetric)
		throws Exception;

	public PerformanceMetric getPerformanceMetric(
			AnalyticsConfiguration analyticsConfiguration,
			List<Long> cmpProjectIds, List<Long> groupIds, String metricType,
			String path, Integer rangeKey)
		throws Exception;

	public PerformanceOverviewMetric getPerformanceOverviewMetric(
			AnalyticsConfiguration analyticsConfiguration,
			List<Long> cmpProjectIds, List<Long> groupIds, Integer rangeKey)
		throws Exception;

	public Page<PerformanceTopAsset> getPerformanceTopAssetsPage(
			AnalyticsConfiguration analyticsConfiguration, String filterString,
			List<Long> groupIds, String keywords, Pagination pagination,
			Integer rangeKey, Sort[] sorts)
		throws Exception;

}