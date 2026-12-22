/**
 * SPDX-FileCopyrightText: (c) 2025 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.analytics.cms.rest.internal.client;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.ObjectReader;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.fasterxml.jackson.databind.type.TypeFactory;

import com.liferay.analytics.cms.rest.cloud.client.AnalyticsCloudClient;
import com.liferay.analytics.cms.rest.cloud.client.constants.IndividualSegmentConstants;
import com.liferay.analytics.cms.rest.dto.v1_0.IndividualSegment;
import com.liferay.analytics.cms.rest.dto.v1_0.Metric;
import com.liferay.analytics.cms.rest.dto.v1_0.ObjectEntryAcquisitionChannel;
import com.liferay.analytics.cms.rest.dto.v1_0.ObjectEntryHistogramMetric;
import com.liferay.analytics.cms.rest.dto.v1_0.ObjectEntryMetric;
import com.liferay.analytics.cms.rest.dto.v1_0.ObjectEntryTopPages;
import com.liferay.analytics.cms.rest.dto.v1_0.PerformanceAssetConsumption;
import com.liferay.analytics.cms.rest.dto.v1_0.PerformanceAssetConsumptionItem;
import com.liferay.analytics.cms.rest.dto.v1_0.PerformanceHistogramMetric;
import com.liferay.analytics.cms.rest.dto.v1_0.PerformanceMetric;
import com.liferay.analytics.cms.rest.dto.v1_0.PerformanceOverviewMetric;
import com.liferay.analytics.cms.rest.dto.v1_0.PerformanceTopAsset;
import com.liferay.analytics.cms.rest.dto.v1_0.Trend;
import com.liferay.analytics.settings.configuration.AnalyticsConfiguration;
import com.liferay.object.model.ObjectDefinition;
import com.liferay.object.model.ObjectDefinitionTable;
import com.liferay.object.service.ObjectDefinitionLocalService;
import com.liferay.petra.function.transform.TransformUtil;
import com.liferay.petra.sql.dsl.DSLQueryFactoryUtil;
import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.log.Log;
import com.liferay.portal.kernel.log.LogFactoryUtil;
import com.liferay.portal.kernel.search.Sort;
import com.liferay.portal.kernel.security.auth.CompanyThreadLocal;
import com.liferay.portal.kernel.settings.CompanyServiceSettingsLocator;
import com.liferay.portal.kernel.util.ArrayUtil;
import com.liferay.portal.kernel.util.ContentTypes;
import com.liferay.portal.kernel.util.Http;
import com.liferay.portal.kernel.util.HttpComponentsUtil;
import com.liferay.portal.kernel.util.ListUtil;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.kernel.util.Validator;
import com.liferay.portal.security.key.secret.SecretContextFactory;
import com.liferay.portal.security.key.secret.SecretResolverUtil;
import com.liferay.portal.vulcan.pagination.Page;
import com.liferay.portal.vulcan.pagination.Pagination;

import java.io.InputStream;

import java.net.HttpURLConnection;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Rachael Koestartyo
 */
@Component(service = AnalyticsCloudClient.class)
public class AnalyticsCloudClientImpl implements AnalyticsCloudClient {

	@Override
	public Page<IndividualSegment> getIndividualSegmentsPage(
			AnalyticsConfiguration analyticsConfiguration, Long channelId,
			Pagination pagination, String[] segmentCategories,
			String[] segmentTypes)
		throws Exception {

		_validateValues(
			"segment category",
			new String[] {
				IndividualSegmentConstants.SEGMENT_CATEGORY_ACCOUNT,
				IndividualSegmentConstants.SEGMENT_CATEGORY_INDIVIDUAL
			},
			segmentCategories);
		_validateValues("segment type", _SEGMENT_TYPES, segmentTypes);

		try {
			Http.Options options = _getOptions(analyticsConfiguration);

			options.addHeader("Accept", ContentTypes.APPLICATION_JSON);

			String location = String.join(
				StringPool.BLANK,
				analyticsConfiguration.liferayAnalyticsFaroBackendURL(),
				"/api/1.0/individual-segments");

			location = HttpComponentsUtil.addParameter(
				location, "dataSourceId",
				analyticsConfiguration.liferayAnalyticsDataSourceId());
			location = HttpComponentsUtil.addParameter(
				location, "filter",
				_getIndividualSegmentsFilterString(
					channelId, segmentCategories, segmentTypes));
			location = HttpComponentsUtil.addParameter(
				location, "page", pagination.getPage() - 1);
			location = HttpComponentsUtil.addParameter(
				location, "size", pagination.getPageSize());

			options.setLocation(location);

			String content = _http.URLtoString(options);

			Http.Response response = options.getResponse();

			if (response.getResponseCode() != HttpURLConnection.HTTP_OK) {
				if (_log.isDebugEnabled()) {
					_log.debug("Response code " + response.getResponseCode());
				}

				throw new PortalException("Unable to get individual segments");
			}

			ObjectMapper objectMapper = ObjectMapperHolder._objectMapper;

			JsonNode jsonNode = objectMapper.readTree(content);

			List<IndividualSegment> individualSegments = new ArrayList<>();

			JsonNode individualSegmentsJsonNode = jsonNode.at(
				"/_embedded/individual-segments");

			if (individualSegmentsJsonNode.isArray()) {
				_renameKey(
					individualSegmentsJsonNode, "individualsCount",
					"individualCount");

				TypeFactory typeFactory = TypeFactory.defaultInstance();

				ObjectReader objectReader = objectMapper.readerFor(
					typeFactory.constructCollectionType(
						List.class, IndividualSegment.class));

				individualSegments = objectReader.readValue(
					individualSegmentsJsonNode);
			}

			JsonNode totalElementsJsonNode = jsonNode.at("/page/totalElements");

			return Page.of(
				individualSegments, pagination,
				totalElementsJsonNode.isNumber() ?
					totalElementsJsonNode.asLong() : individualSegments.size());
		}
		catch (Exception exception) {
			if (_log.isDebugEnabled()) {
				_log.debug(exception);
			}

			throw new PortalException(
				"Unable to get individual segments", exception);
		}
	}

	@Override
	public InputStream getInputStream(
			AnalyticsConfiguration analyticsConfiguration,
			List<Long> cmpProjectIds, String filterString, List<Long> groupIds,
			String keywords, String metricType, String path, Integer rangeKey,
			Sort[] sorts)
		throws PortalException {

		try {
			Http.Options options = _getOptions(analyticsConfiguration);

			options.addHeader("Accept", "application/octet-stream, */*");

			options.setLocation(
				_getLocation(
					null, cmpProjectIds,
					analyticsConfiguration.liferayAnalyticsDataSourceId(), null,
					filterString, null, groupIds, keywords,
					analyticsConfiguration.liferayAnalyticsFaroBackendURL(),
					metricType, null, null, path, rangeKey, null, null, sorts,
					null, null));

			InputStream inputStream = _http.URLtoInputStream(options);

			Http.Response response = options.getResponse();

			if (response.getResponseCode() != HttpURLConnection.HTTP_OK) {
				if (inputStream != null) {
					inputStream.close();
				}

				if (_log.isDebugEnabled()) {
					_log.debug("Response code " + response.getResponseCode());
				}

				throw new PortalException("Unable to get input stream " + path);
			}

			return inputStream;
		}
		catch (Exception exception) {
			if (_log.isDebugEnabled()) {
				_log.debug(exception);
			}

			throw new PortalException(
				"Unable to get input stream " + path, exception);
		}
	}

	@Override
	public List<ObjectEntryAcquisitionChannel>
			getObjectEntryAcquisitionChannels(
				AnalyticsConfiguration analyticsConfiguration,
				String externalReferenceCode, Long groupId, Integer rangeKey)
		throws Exception {

		try {
			Http.Options options = _getOptions(analyticsConfiguration);

			List<Long> groupIds = new ArrayList<>();

			if (groupId != null) {
				groupIds.add(groupId);
			}

			options.setLocation(
				_getLocation(
					null, analyticsConfiguration.liferayAnalyticsDataSourceId(),
					externalReferenceCode, groupIds,
					analyticsConfiguration.liferayAnalyticsFaroBackendURL(),
					"/acquisition-channels", rangeKey, null));

			String content = _http.URLtoString(options);

			Http.Response response = options.getResponse();

			if (response.getResponseCode() != HttpURLConnection.HTTP_OK) {
				if (_log.isDebugEnabled()) {
					_log.debug("Response code " + response.getResponseCode());
				}

				throw new PortalException(
					"Unable to get object entry acquisition channels");
			}

			ObjectMapper objectMapper = ObjectMapperHolder._objectMapper;

			JsonNode jsonNode = objectMapper.readTree(content);

			if (jsonNode == null) {
				return null;
			}

			TypeFactory typeFactory = TypeFactory.defaultInstance();

			ObjectReader objectReader = objectMapper.readerFor(
				typeFactory.constructCollectionType(
					List.class, ObjectEntryAcquisitionChannel.class));

			return objectReader.readValue(jsonNode);
		}
		catch (Exception exception) {
			if (_log.isDebugEnabled()) {
				_log.debug(exception);
			}

			throw new PortalException(
				"Unable to get object entry acquisition channels", exception);
		}
	}

	@Override
	public ObjectEntryHistogramMetric getObjectEntryHistogramMetric(
			AnalyticsConfiguration analyticsConfiguration,
			String externalReferenceCode, Long groupId, Integer rangeKey,
			String[] selectedMetrics)
		throws Exception {

		try {
			Http.Options options = _getOptions(analyticsConfiguration);

			List<Long> groupIds = new ArrayList<>();

			if (groupId != null) {
				groupIds.add(groupId);
			}

			options.setLocation(
				_getLocation(
					null, analyticsConfiguration.liferayAnalyticsDataSourceId(),
					externalReferenceCode, groupIds,
					analyticsConfiguration.liferayAnalyticsFaroBackendURL(),
					"/overview/histogram", rangeKey, selectedMetrics));

			String content = _http.URLtoString(options);

			Http.Response response = options.getResponse();

			if (response.getResponseCode() == HttpURLConnection.HTTP_OK) {
				ObjectEntryHistogramMetric objectEntryHistogramMetric = null;

				JsonNode jsonNode = ObjectMapperHolder._objectMapper.readTree(
					content);

				if (jsonNode != null) {
					TypeFactory typeFactory = TypeFactory.defaultInstance();

					ObjectReader objectReader =
						ObjectMapperHolder._objectMapper.readerFor(
							typeFactory.constructType(
								ObjectEntryHistogramMetric.class));

					objectEntryHistogramMetric = objectReader.readValue(
						jsonNode);
				}

				return objectEntryHistogramMetric;
			}

			if (_log.isDebugEnabled()) {
				_log.debug("Response code " + response.getResponseCode());
			}

			throw new PortalException(
				"Unable to get object entry histogram metric");
		}
		catch (Exception exception) {
			if (_log.isDebugEnabled()) {
				_log.debug(exception);
			}

			throw new PortalException(
				"Unable to get object entry histogram metric", exception);
		}
	}

	@Override
	public ObjectEntryMetric getObjectEntryMetric(
			AnalyticsConfiguration analyticsConfiguration,
			String externalReferenceCode, Long groupId, Integer rangeKey,
			String[] selectedMetrics)
		throws Exception {

		try {
			Http.Options options = _getOptions(analyticsConfiguration);

			List<Long> groupIds = new ArrayList<>();

			if (groupId != null) {
				groupIds.add(groupId);
			}

			options.setLocation(
				_getLocation(
					null, analyticsConfiguration.liferayAnalyticsDataSourceId(),
					externalReferenceCode, groupIds,
					analyticsConfiguration.liferayAnalyticsFaroBackendURL(),
					"/overview", rangeKey, selectedMetrics));

			String content = _http.URLtoString(options);

			Http.Response response = options.getResponse();

			if (response.getResponseCode() == HttpURLConnection.HTTP_OK) {
				ObjectEntryMetric objectEntryMetric = null;

				JsonNode jsonNode = ObjectMapperHolder._objectMapper.readTree(
					content);

				if (jsonNode != null) {
					_renameKey(
						jsonNode, "classification", "trendClassification");

					TypeFactory typeFactory = TypeFactory.defaultInstance();

					ObjectReader objectReader =
						ObjectMapperHolder._objectMapper.readerFor(
							typeFactory.constructType(ObjectEntryMetric.class));

					objectEntryMetric = objectReader.readValue(jsonNode);
				}

				return objectEntryMetric;
			}

			if (_log.isDebugEnabled()) {
				_log.debug("Response code " + response.getResponseCode());
			}

			throw new PortalException("Unable to get object entry metric");
		}
		catch (Exception exception) {
			if (_log.isDebugEnabled()) {
				_log.debug(exception);
			}

			throw new PortalException(
				"Unable to get object entry metric", exception);
		}
	}

	@Override
	public ObjectEntryTopPages getObjectEntryTopPages(
			AnalyticsConfiguration analyticsConfiguration,
			String externalReferenceCode, Long groupId, Integer rangeKey)
		throws Exception {

		try {
			Http.Options options = _getOptions(analyticsConfiguration);

			List<Long> groupIds = new ArrayList<>();

			if (groupId != null) {
				groupIds.add(groupId);
			}

			options.setLocation(
				_getLocation(
					null, analyticsConfiguration.liferayAnalyticsDataSourceId(),
					externalReferenceCode, groupIds,
					analyticsConfiguration.liferayAnalyticsFaroBackendURL(),
					"/appears-on", rangeKey, null));

			String content = _http.URLtoString(options);

			Http.Response response = options.getResponse();

			if (response.getResponseCode() == HttpURLConnection.HTTP_OK) {
				ObjectEntryTopPages objectEntryTopPages = null;

				JsonNode jsonNode = ObjectMapperHolder._objectMapper.readTree(
					content);

				if (jsonNode != null) {
					_renameKey(jsonNode, "topPages", "pages");

					TypeFactory typeFactory = TypeFactory.defaultInstance();

					ObjectReader objectReader =
						ObjectMapperHolder._objectMapper.readerFor(
							typeFactory.constructType(
								ObjectEntryTopPages.class));

					objectEntryTopPages = objectReader.readValue(jsonNode);
				}

				return objectEntryTopPages;
			}

			if (_log.isDebugEnabled()) {
				_log.debug("Response code " + response.getResponseCode());
			}

			throw new PortalException("Unable to get object entry top pages");
		}
		catch (Exception exception) {
			if (_log.isDebugEnabled()) {
				_log.debug(exception);
			}

			throw new PortalException(
				"Unable to get object entry top pages", exception);
		}
	}

	@Override
	public PerformanceAssetConsumption getPerformanceAssetConsumption(
			AnalyticsConfiguration analyticsConfiguration, Long categoryId,
			List<Long> cmpProjectIds, String groupBy, List<Long> groupIds,
			Locale locale, String metricType, String objectType, int page,
			Integer rangeKey, int size, Long tagId, Long vocabularyId)
		throws PortalException {

		try {
			Http.Options options = _getOptions(analyticsConfiguration);

			options.setLocation(
				_getLocation(
					categoryId, cmpProjectIds,
					analyticsConfiguration.liferayAnalyticsDataSourceId(), null,
					null, groupBy, groupIds, null,
					analyticsConfiguration.liferayAnalyticsFaroBackendURL(),
					metricType, objectType, page, "/asset-consumption",
					rangeKey, null, size, null, tagId, vocabularyId));

			String content = _http.URLtoString(options);

			Http.Response response = options.getResponse();

			if (response.getResponseCode() == HttpURLConnection.HTTP_OK) {
				PerformanceAssetConsumption performanceAssetConsumption = null;

				JsonNode jsonNode = ObjectMapperHolder._objectMapper.readTree(
					content);

				if (jsonNode != null) {
					_renameKey(
						jsonNode, "performanceAssetConsumptionItems",
						"metrics");
					_renameKey(
						jsonNode, "performanceAssetConsumptionItemsCount",
						"total");

					ObjectReader objectReader =
						ObjectMapperHolder._objectMapper.readerFor(
							PerformanceAssetConsumption.class);

					performanceAssetConsumption = objectReader.readValue(
						jsonNode);

					if (StringUtil.equalsIgnoreCase(groupBy, "structure")) {
						_updatePerformanceAssetConsumptionFromObjectDefinition(
							locale, performanceAssetConsumption);
					}
				}

				return performanceAssetConsumption;
			}

			if (_log.isDebugEnabled()) {
				_log.debug("Response code " + response.getResponseCode());
			}

			throw new PortalException(
				"Unable to get performance asset consumption");
		}
		catch (Exception exception) {
			if (_log.isDebugEnabled()) {
				_log.debug(exception);
			}

			throw new PortalException(
				"Unable to get performance asset consumption", exception);
		}
	}

	@Override
	public PerformanceHistogramMetric getPerformanceHistogramMetric(
			AnalyticsConfiguration analyticsConfiguration,
			List<Long> cmpProjectIds, List<Long> groupIds, Integer rangeKey,
			String selectedMetric)
		throws Exception {

		try {
			Http.Options options = _getOptions(analyticsConfiguration);

			options.setLocation(
				_getLocation(
					cmpProjectIds,
					analyticsConfiguration.liferayAnalyticsDataSourceId(), null,
					groupIds,
					analyticsConfiguration.liferayAnalyticsFaroBackendURL(),
					"/performance-overview-metric/histogram", rangeKey,
					new String[] {selectedMetric}));

			String content = _http.URLtoString(options);

			Http.Response response = options.getResponse();

			if (response.getResponseCode() == HttpURLConnection.HTTP_OK) {
				PerformanceHistogramMetric performanceHistogramMetric = null;

				JsonNode jsonNode = ObjectMapperHolder._objectMapper.readTree(
					content);

				if (jsonNode != null) {
					TypeFactory typeFactory = TypeFactory.defaultInstance();

					ObjectReader objectReader =
						ObjectMapperHolder._objectMapper.readerFor(
							typeFactory.constructType(
								PerformanceHistogramMetric.class));

					performanceHistogramMetric = objectReader.readValue(
						jsonNode);
				}

				return performanceHistogramMetric;
			}

			if (_log.isDebugEnabled()) {
				_log.debug("Response code " + response.getResponseCode());
			}

			throw new PortalException(
				"Unable to get performance histogram metric");
		}
		catch (Exception exception) {
			if (_log.isDebugEnabled()) {
				_log.debug(exception);
			}

			throw new PortalException(
				"Unable to get performance histogram metric", exception);
		}
	}

	@Override
	public PerformanceMetric getPerformanceMetric(
			AnalyticsConfiguration analyticsConfiguration,
			List<Long> cmpProjectIds, List<Long> groupIds, String metricType,
			String path, Integer rangeKey)
		throws Exception {

		try {
			Http.Options options = _getOptions(analyticsConfiguration);

			options.setLocation(
				_getLocation(
					cmpProjectIds,
					analyticsConfiguration.liferayAnalyticsDataSourceId(),
					groupIds,
					analyticsConfiguration.liferayAnalyticsFaroBackendURL(),
					metricType, path, rangeKey));

			String content = _http.URLtoString(options);

			Http.Response response = options.getResponse();

			if (response.getResponseCode() == HttpURLConnection.HTTP_OK) {
				PerformanceMetric performanceMetric = null;

				JsonNode jsonNode = ObjectMapperHolder._objectMapper.readTree(
					content);

				if (jsonNode != null) {
					performanceMetric = new PerformanceMetric();

					performanceMetric.setMetricType(() -> metricType);

					Metric[] metrics;

					JsonNode metricsJsonNode = jsonNode.get("metrics");

					if ((metricsJsonNode == null) ||
						!metricsJsonNode.isArray()) {

						metrics = new Metric[0];
					}
					else {
						ObjectReader objectReader =
							ObjectMapperHolder._objectMapper.readerFor(
								Metric[].class);

						metrics = objectReader.readValue(metricsJsonNode);
					}

					performanceMetric.setMetrics(() -> metrics);
				}

				return performanceMetric;
			}

			if (_log.isDebugEnabled()) {
				_log.debug("Response code " + response.getResponseCode());
			}

			throw new PortalException("Unable to get performance metric");
		}
		catch (Exception exception) {
			if (_log.isDebugEnabled()) {
				_log.debug(exception);
			}

			throw new PortalException(
				"Unable to get performance metric", exception);
		}
	}

	@Override
	public PerformanceOverviewMetric getPerformanceOverviewMetric(
			AnalyticsConfiguration analyticsConfiguration,
			List<Long> cmpProjectIds, List<Long> groupIds, Integer rangeKey)
		throws Exception {

		try {
			Http.Options options = _getOptions(analyticsConfiguration);

			options.setLocation(
				_getLocation(
					cmpProjectIds,
					analyticsConfiguration.liferayAnalyticsDataSourceId(), null,
					groupIds,
					analyticsConfiguration.liferayAnalyticsFaroBackendURL(),
					"/performance-overview-metric", rangeKey, null));

			String content = _http.URLtoString(options);

			Http.Response response = options.getResponse();

			if (response.getResponseCode() == HttpURLConnection.HTTP_OK) {
				PerformanceOverviewMetric performanceOverviewMetric = null;

				JsonNode jsonNode = ObjectMapperHolder._objectMapper.readTree(
					content);

				if (jsonNode != null) {
					_renameKey(
						jsonNode, "classification", "trendClassification");

					TypeFactory typeFactory = TypeFactory.defaultInstance();

					ObjectReader objectReader =
						ObjectMapperHolder._objectMapper.readerFor(
							typeFactory.constructCollectionType(
								List.class, Metric.class));

					performanceOverviewMetric = _getPerformanceOverviewMetric(
						objectReader.readValue(jsonNode));
				}

				return performanceOverviewMetric;
			}

			if (_log.isDebugEnabled()) {
				_log.debug("Response code " + response.getResponseCode());
			}

			throw new PortalException(
				"Unable to get performance overview metric");
		}
		catch (Exception exception) {
			if (_log.isDebugEnabled()) {
				_log.debug(exception);
			}

			throw new PortalException(
				"Unable to get performance overview metric", exception);
		}
	}

	@Override
	public Page<PerformanceTopAsset> getPerformanceTopAssetsPage(
			AnalyticsConfiguration analyticsConfiguration, String filterString,
			List<Long> groupIds, String keywords, Pagination pagination,
			Integer rangeKey, Sort[] sorts)
		throws Exception {

		try {
			Http.Options options = _getOptions(analyticsConfiguration);

			options.setLocation(
				_getLocation(
					null, null,
					analyticsConfiguration.liferayAnalyticsDataSourceId(), null,
					filterString, null, groupIds, keywords,
					analyticsConfiguration.liferayAnalyticsFaroBackendURL(),
					null, null, pagination.getPage() - 1, "/summaries",
					rangeKey, null, pagination.getPageSize(), sorts, null,
					null));

			String content = _http.URLtoString(options);

			Http.Response response = options.getResponse();

			if (response.getResponseCode() == HttpURLConnection.HTTP_OK) {
				List<PerformanceTopAsset> performanceTopAssets =
					new ArrayList<>();
				long totalCount = 0;

				JsonNode jsonNode = ObjectMapperHolder._objectMapper.readTree(
					content);

				if (jsonNode != null) {
					JsonNode embeddedJsonNode = jsonNode.get("_embedded");

					if (embeddedJsonNode != null) {
						JsonNode assetSummaryMetricsJsonNode =
							embeddedJsonNode.get("assetSummaryMetrics");

						if (assetSummaryMetricsJsonNode != null) {
							for (JsonNode assetSummaryMetricJsonNode :
									assetSummaryMetricsJsonNode) {

								performanceTopAssets.add(
									_getPerformanceTopAsset(
										assetSummaryMetricJsonNode));
							}
						}
					}

					JsonNode pageJsonNode = jsonNode.get("page");

					if (pageJsonNode != null) {
						JsonNode totalElementsJsonNode = pageJsonNode.get(
							"totalElements");

						if (totalElementsJsonNode != null) {
							totalCount = totalElementsJsonNode.asLong();
						}
					}
				}

				return Page.of(performanceTopAssets, pagination, totalCount);
			}

			if (_log.isDebugEnabled()) {
				_log.debug("Response code " + response.getResponseCode());
			}

			throw new PortalException("Unable to get performance top assets");
		}
		catch (Exception exception) {
			if (_log.isDebugEnabled()) {
				_log.debug(exception);
			}

			throw new PortalException(
				"Unable to get performance top assets", exception);
		}
	}

	private String _getIndividualSegmentsFilterString(
		Long channelId, String[] segmentCategories, String[] segmentTypes) {

		List<String> filterStrings = new ArrayList<>();

		if (channelId != null) {
			filterStrings.add("channelId eq " + channelId);
		}

		if (ArrayUtil.isNotEmpty(segmentCategories)) {
			filterStrings.add(
				_getORFilterString("segmentCategory", segmentCategories));
		}

		if (ArrayUtil.isEmpty(segmentTypes)) {
			segmentTypes = _SEGMENT_TYPES;
		}

		filterStrings.add(_getORFilterString("type", segmentTypes));
		filterStrings.add("status eq 'ACTIVE'");

		return StringUtil.merge(filterStrings, " and ");
	}

	private String _getLocation(
		List<Long> cmpProjectIds, String dataSourceId, List<Long> groupIds,
		String liferayAnalyticsFaroBackendURL, String metricType, String path,
		Integer rangeKey) {

		return _getLocation(
			null, cmpProjectIds, dataSourceId, null, null, null, groupIds, null,
			liferayAnalyticsFaroBackendURL, metricType, null, null, path,
			rangeKey, null, null, null, null, null);
	}

	private String _getLocation(
		List<Long> cmpProjectIds, String dataSourceId,
		String externalReferenceCode, List<Long> groupIds,
		String liferayAnalyticsFaroBackendURL, String path, Integer rangeKey,
		String[] selectedMetrics) {

		return _getLocation(
			null, cmpProjectIds, dataSourceId, externalReferenceCode, null,
			null, groupIds, null, liferayAnalyticsFaroBackendURL, null, null,
			null, path, rangeKey, selectedMetrics, null, null, null, null);
	}

	private String _getLocation(
		Long categoryId, List<Long> cmpProjectIds, String dataSourceId,
		String externalReferenceCode, String filterString, String groupBy,
		List<Long> groupIds, String keywords,
		String liferayAnalyticsFaroBackendURL, String metricType,
		String objectType, Integer page, String path, Integer rangeKey,
		String[] selectedMetrics, Integer size, Sort[] sorts, Long tagId,
		Long vocabularyId) {

		String location = String.join(
			StringPool.BLANK, liferayAnalyticsFaroBackendURL,
			"/api/1.0/asset-metric/objectEntry", path);

		if (categoryId != null) {
			location = HttpComponentsUtil.addParameter(
				location, "categoryId", categoryId);
		}

		if (ListUtil.isNotEmpty(cmpProjectIds)) {
			location = HttpComponentsUtil.addParameter(
				location, "cmpProjectIds",
				StringUtil.merge(cmpProjectIds, StringPool.COMMA));
		}

		if (Validator.isNotNull(dataSourceId)) {
			location = HttpComponentsUtil.addParameter(
				location, "dataSourceId", dataSourceId);
		}

		if (Validator.isNotNull(externalReferenceCode)) {
			location = HttpComponentsUtil.addParameter(
				location, "externalReferenceCode", externalReferenceCode);
		}

		if (Validator.isNotNull(filterString)) {
			location = HttpComponentsUtil.addParameter(
				location, "filter", filterString);
		}

		if (Validator.isNotNull(groupBy)) {
			location = HttpComponentsUtil.addParameter(
				location, "groupBy", groupBy);
		}

		if (!groupIds.isEmpty()) {
			location = HttpComponentsUtil.addParameter(
				location, "groupIds",
				StringUtil.merge(groupIds, StringPool.COMMA));
		}

		if (Validator.isNotNull(keywords)) {
			location = HttpComponentsUtil.addParameter(
				location, "keywords", keywords);
		}

		if (Validator.isNotNull(metricType)) {
			location = HttpComponentsUtil.addParameter(
				location, "assetSummaryMetricType", metricType);
		}

		if (Validator.isNotNull(objectType)) {
			location = HttpComponentsUtil.addParameter(
				location, "objectType", objectType);
		}

		if (page != null) {
			location = HttpComponentsUtil.addParameter(location, "page", page);
		}

		if (rangeKey != null) {
			location = HttpComponentsUtil.addParameter(
				location, "rangeKey", rangeKey);
		}

		if (ArrayUtil.isNotEmpty(selectedMetrics)) {
			location = HttpComponentsUtil.addParameter(
				location, "selectedMetrics",
				StringUtil.merge(selectedMetrics, StringPool.COMMA));
		}

		if (size != null) {
			location = HttpComponentsUtil.addParameter(location, "size", size);
		}

		if (ArrayUtil.isNotEmpty(sorts)) {
			List<String> sortStrings = new ArrayList<>();

			for (Sort sort : sorts) {
				sortStrings.add(sort.getFieldName());
				sortStrings.add(sort.isReverse() ? "desc" : "asc");
			}

			location = HttpComponentsUtil.addParameter(
				location, "sort",
				StringUtil.merge(sortStrings, StringPool.COMMA));
		}

		if (tagId != null) {
			location = HttpComponentsUtil.addParameter(
				location, "tagId", tagId);
		}

		if (vocabularyId != null) {
			location = HttpComponentsUtil.addParameter(
				location, "vocabularyId", vocabularyId);
		}

		return location;
	}

	private Double _getMetricValue(JsonNode jsonNode, String metricName) {
		JsonNode metricJsonNode = jsonNode.get(metricName);

		if (metricJsonNode == null) {
			return null;
		}

		JsonNode valueJsonNode = metricJsonNode.get("value");

		if (valueJsonNode == null) {
			return null;
		}

		return valueJsonNode.asDouble();
	}

	private String _getORFilterString(String fieldName, String[] values) {
		return StringBundler.concat(
			StringPool.OPEN_PARENTHESIS,
			StringUtil.merge(
				TransformUtil.transformToList(
					values,
					value -> StringBundler.concat(
						fieldName, " eq ",
						StringUtil.quote(value, StringPool.APOSTROPHE))),
				" or "),
			StringPool.CLOSE_PARENTHESIS);
	}

	private Http.Options _getOptions(
			AnalyticsConfiguration analyticsConfiguration)
		throws Exception {

		Http.Options options = new Http.Options();

		long companyId = CompanyThreadLocal.getCompanyId();

		options.addHeader(
			"OSB-Asah-Faro-Backend-Security-Signature",
			SecretResolverUtil.resolve(
				companyId,
				SecretContextFactory.fromSettings(
					"liferayAnalyticsFaroBackendSecuritySignature",
					new CompanyServiceSettingsLocator(
						companyId, AnalyticsConfiguration.class.getName())),
				analyticsConfiguration.
					liferayAnalyticsFaroBackendSecuritySignature()));

		options.addHeader(
			"OSB-Asah-Project-ID",
			analyticsConfiguration.liferayAnalyticsProjectId());

		return options;
	}

	private PerformanceOverviewMetric _getPerformanceOverviewMetric(
		List<Metric> metrics) {

		PerformanceOverviewMetric performanceOverviewMetric =
			new PerformanceOverviewMetric();

		for (Metric metric : metrics) {
			String metricType = metric.getMetricType();

			if (StringUtil.equals(metricType, "downloadsMetric")) {
				performanceOverviewMetric.setDownloadsMetric(() -> metric);
			}
			else if (StringUtil.equals(metricType, "impressionsMetric")) {
				performanceOverviewMetric.setImpressionsMetric(() -> metric);
			}
			else if (StringUtil.equals(metricType, "readsMetric")) {
				performanceOverviewMetric.setReadsMetric(() -> metric);
			}
			else if (StringUtil.equals(metricType, "viewsMetric")) {
				performanceOverviewMetric.setViewsMetric(() -> metric);
			}
		}

		return performanceOverviewMetric;
	}

	private PerformanceTopAsset _getPerformanceTopAsset(JsonNode jsonNode) {
		PerformanceTopAsset performanceTopAsset = new PerformanceTopAsset();

		performanceTopAsset.setDownloads(
			() -> _getMetricValue(jsonNode, "downloadsMetric"));
		performanceTopAsset.setEngagement(
			() -> _getMetricValue(jsonNode, "engagementMetric"));

		JsonNode externalReferenceCodeJsonNode = jsonNode.get("assetId");

		if (externalReferenceCodeJsonNode != null) {
			performanceTopAsset.setExternalReferenceCode(
				externalReferenceCodeJsonNode::asText);
		}

		performanceTopAsset.setImpressions(
			() -> _getMetricValue(jsonNode, "impressionsMetric"));

		JsonNode titleJsonNode = jsonNode.get("assetTitle");

		if (titleJsonNode != null) {
			performanceTopAsset.setTitle(titleJsonNode::asText);
		}

		JsonNode engagementMetricJsonNode = jsonNode.get("engagementMetric");

		if (engagementMetricJsonNode != null) {
			JsonNode trendJsonNode = engagementMetricJsonNode.get("trend");

			if (trendJsonNode != null) {
				performanceTopAsset.setTrend(() -> _getTrend(trendJsonNode));
			}
		}

		JsonNode typeJsonNode = jsonNode.get("assetType");

		if (typeJsonNode != null) {
			performanceTopAsset.setType(typeJsonNode::asText);
		}

		performanceTopAsset.setViews(
			() -> _getMetricValue(jsonNode, "viewsMetric"));

		return performanceTopAsset;
	}

	private Trend _getTrend(JsonNode jsonNode) {
		Trend trend = new Trend();

		JsonNode trendClassificationJsonNode = jsonNode.get(
			"trendClassification");

		if (trendClassificationJsonNode != null) {
			trend.setClassification(
				() -> Trend.Classification.create(
					trendClassificationJsonNode.asText()));
		}

		JsonNode percentageJsonNode = jsonNode.get("percentage");

		if (percentageJsonNode != null) {
			trend.setPercentage(percentageJsonNode::asDouble);
		}

		return trend;
	}

	private void _renameKey(JsonNode jsonNode, String newKey, String oldKey) {
		if (jsonNode == null) {
			return;
		}

		if (jsonNode.isObject()) {
			ObjectNode objectNode = (ObjectNode)jsonNode;

			if (objectNode.has(oldKey)) {
				JsonNode objectJsonNode = objectNode.remove(oldKey);

				objectNode.set(newKey, objectJsonNode);
			}

			Iterator<Map.Entry<String, JsonNode>> iterator =
				objectNode.fields();

			iterator.forEachRemaining(
				entry -> _renameKey(entry.getValue(), newKey, oldKey));
		}
		else if (jsonNode.isArray()) {
			ArrayNode arrayNode = (ArrayNode)jsonNode;

			for (JsonNode arrayJsonNode : arrayNode) {
				_renameKey(arrayJsonNode, newKey, oldKey);
			}
		}
	}

	private void _updatePerformanceAssetConsumptionFromObjectDefinition(
		Locale locale,
		PerformanceAssetConsumption performanceAssetConsumption) {

		PerformanceAssetConsumptionItem[] performanceAssetConsumptionItems =
			performanceAssetConsumption.getPerformanceAssetConsumptionItems();

		if (ArrayUtil.isEmpty(performanceAssetConsumptionItems)) {
			return;
		}

		List<String> names = TransformUtil.transformToList(
			performanceAssetConsumptionItems,
			PerformanceAssetConsumptionItem::getTitle);

		Map<String, ObjectDefinition> objectDefinitionsMap = new HashMap<>();

		for (ObjectDefinition objectDefinition :
				(List<ObjectDefinition>)_objectDefinitionLocalService.dslQuery(
					DSLQueryFactoryUtil.select(
						ObjectDefinitionTable.INSTANCE
					).from(
						ObjectDefinitionTable.INSTANCE
					).where(
						ObjectDefinitionTable.INSTANCE.companyId.eq(
							CompanyThreadLocal.getCompanyId()
						).and(
							ObjectDefinitionTable.INSTANCE.name.in(
								names.toArray(new String[0]))
						)
					))) {

			objectDefinitionsMap.put(
				objectDefinition.getName(), objectDefinition);
		}

		for (PerformanceAssetConsumptionItem performanceAssetConsumptionItem :
				performanceAssetConsumptionItems) {

			ObjectDefinition objectDefinition = objectDefinitionsMap.get(
				performanceAssetConsumptionItem.getTitle());

			if (objectDefinition == null) {
				continue;
			}

			performanceAssetConsumptionItem.setKey(
				objectDefinition::getExternalReferenceCode);
			performanceAssetConsumptionItem.setTitle(
				() -> objectDefinition.getLabel(locale));
		}
	}

	private void _validateValues(
		String name, String[] validValues, String[] values) {

		if (values == null) {
			return;
		}

		for (String value : values) {
			if (!ArrayUtil.contains(validValues, value)) {
				throw new IllegalArgumentException(
					StringBundler.concat("Invalid ", name, ": ", value));
			}
		}
	}

	private static final String[] _SEGMENT_TYPES = {
		IndividualSegmentConstants.SEGMENT_TYPE_BATCH,
		IndividualSegmentConstants.SEGMENT_TYPE_REAL_TIME
	};

	private static final Log _log = LogFactoryUtil.getLog(
		AnalyticsCloudClientImpl.class);

	@Reference
	private Http _http;

	@Reference
	private ObjectDefinitionLocalService _objectDefinitionLocalService;

	private static class ObjectMapperHolder {

		private static final ObjectMapper _objectMapper = new ObjectMapper() {
			{
				configure(
					DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
				configure(SerializationFeature.FAIL_ON_EMPTY_BEANS, false);
			}
		};

	}

}