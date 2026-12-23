/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.osb.faro.engine.client;

import com.liferay.osb.faro.engine.client.exception.FaroEngineClientException;
import com.liferay.osb.faro.engine.client.model.Account;
import com.liferay.osb.faro.engine.client.model.AccountDetails;
import com.liferay.osb.faro.engine.client.model.AccountLifecycle;
import com.liferay.osb.faro.engine.client.model.AccountLifecycleMetric;
import com.liferay.osb.faro.engine.client.model.AccountLifecycleMetricDefinition;
import com.liferay.osb.faro.engine.client.model.AccountLifecycleStageMetric;
import com.liferay.osb.faro.engine.client.model.AccountLifecycleStageTransition;
import com.liferay.osb.faro.engine.client.model.AccountLifecycleStatus;
import com.liferay.osb.faro.engine.client.model.AccountLifecycleTriggerResult;
import com.liferay.osb.faro.engine.client.model.AccountMetric;
import com.liferay.osb.faro.engine.client.model.AccountName;
import com.liferay.osb.faro.engine.client.model.AcquisitionParameter;
import com.liferay.osb.faro.engine.client.model.Activity;
import com.liferay.osb.faro.engine.client.model.ActivityAggregation;
import com.liferay.osb.faro.engine.client.model.ActivityAsset;
import com.liferay.osb.faro.engine.client.model.ApiUsageMetric;
import com.liferay.osb.faro.engine.client.model.Asset;
import com.liferay.osb.faro.engine.client.model.AssetSummary;
import com.liferay.osb.faro.engine.client.model.AssetSummaryCMPProject;
import com.liferay.osb.faro.engine.client.model.AssetSummaryCategory;
import com.liferay.osb.faro.engine.client.model.AssetSummaryMimeType;
import com.liferay.osb.faro.engine.client.model.AssetSummaryTag;
import com.liferay.osb.faro.engine.client.model.AssetSummaryType;
import com.liferay.osb.faro.engine.client.model.AssetSummaryVocabulary;
import com.liferay.osb.faro.engine.client.model.Author;
import com.liferay.osb.faro.engine.client.model.BigQueryPrice;
import com.liferay.osb.faro.engine.client.model.BlockedKeyword;
import com.liferay.osb.faro.engine.client.model.Campaign;
import com.liferay.osb.faro.engine.client.model.CampaignMetric;
import com.liferay.osb.faro.engine.client.model.CampaignName;
import com.liferay.osb.faro.engine.client.model.CatalogField;
import com.liferay.osb.faro.engine.client.model.Channel;
import com.liferay.osb.faro.engine.client.model.ChannelDataSource;
import com.liferay.osb.faro.engine.client.model.Credentials;
import com.liferay.osb.faro.engine.client.model.DataSource;
import com.liferay.osb.faro.engine.client.model.DataSourceEntity;
import com.liferay.osb.faro.engine.client.model.DataSourceEntityFilterValue;
import com.liferay.osb.faro.engine.client.model.DataSourceFieldCatalogEntry;
import com.liferay.osb.faro.engine.client.model.DataSourceProgress;
import com.liferay.osb.faro.engine.client.model.DataSourceUsageMetric;
import com.liferay.osb.faro.engine.client.model.Distribution;
import com.liferay.osb.faro.engine.client.model.Event;
import com.liferay.osb.faro.engine.client.model.Field;
import com.liferay.osb.faro.engine.client.model.FieldMapping;
import com.liferay.osb.faro.engine.client.model.FieldMappingMap;
import com.liferay.osb.faro.engine.client.model.Individual;
import com.liferay.osb.faro.engine.client.model.IndividualSegment;
import com.liferay.osb.faro.engine.client.model.IndividualSegmentMembership;
import com.liferay.osb.faro.engine.client.model.IndividualSegmentMembershipChange;
import com.liferay.osb.faro.engine.client.model.IndividualSegmentMembershipChangeAggregation;
import com.liferay.osb.faro.engine.client.model.IndividualTransformation;
import com.liferay.osb.faro.engine.client.model.Interest;
import com.liferay.osb.faro.engine.client.model.Metric;
import com.liferay.osb.faro.engine.client.model.PageExperience;
import com.liferay.osb.faro.engine.client.model.PageVisited;
import com.liferay.osb.faro.engine.client.model.ProjectMetric;
import com.liferay.osb.faro.engine.client.model.ProjectUsageMetric;
import com.liferay.osb.faro.engine.client.model.Provider;
import com.liferay.osb.faro.engine.client.model.Results;
import com.liferay.osb.faro.engine.client.model.SegmentActivation;
import com.liferay.osb.faro.engine.client.util.FilterBuilder;
import com.liferay.osb.faro.engine.client.util.OrderByField;
import com.liferay.osb.faro.model.FaroProject;
import com.liferay.osb.faro.model.FaroUser;

import java.io.OutputStream;

import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * @author Shinn Lok
 */
public interface ContactsEngineClient {

	public AccountLifecycle addAccountLifecycle(
		FaroProject faroProject, AccountLifecycle accountLifecycle,
		String channelId, long userId);

	public AccountLifecycleMetricDefinition addAccountLifecycleMetricDefinition(
		FaroProject faroProject,
		AccountLifecycleMetricDefinition accountLifecycleMetricDefinition,
		String channelId, long userId);

	public Results<BlockedKeyword> addBlockedKeywords(
		FaroProject faroProject, List<String> keywords);

	public void addCSVIndividuals(
			FaroProject faroProject, List<Map<String, Object>> fieldsMaps,
			String dataSourceId, List<String> individualSegmentIds)
		throws Exception;

	public Channel addChannel(FaroProject faroProject, Channel channel);

	public void addData(
		FaroProject faroProject, String weDeployDataServiceName,
		String collectionName, List<Map<String, Object>> objects);

	public DataSource addDataSource(
		FaroProject faroProject, String authScheme, Credentials credentials,
		Author author, String name, String url, Provider provider,
		List<DataSourceEntity> entities, Event event,
		Map<String, String> inputs, String status);

	public DataSource addDataSource(
		FaroProject faroProject, String authScheme, Credentials credentials,
		long userId, String name, String url, Provider provider,
		List<DataSourceEntity> entities, Event event,
		Map<String, String> inputs, String status);

	public FieldMapping addFieldMapping(
		FaroProject faroProject, String context,
		Map<String, String> dataSourceFieldNames, String fieldName,
		String fieldType, String ownerType, Boolean repeatable);

	public List<FieldMapping> addFieldMappings(
		FaroProject faroProject, String dataSourceId, String context,
		String ownerType, List<FieldMappingMap> fieldMappingMaps);

	public IndividualSegment addIndividualSegment(
		FaroProject faroProject, long userId, String channelId,
		String externalReferenceCode, String filterString,
		boolean includeAnonymousUsers, String name, String segmentCategory,
		String segmentType, boolean sequential, String status);

	public IndividualSegmentMembership addMembership(
		FaroProject faroProject, String individualSegmentId,
		String individualId);

	public void addMemberships(
		FaroProject faroProject, String individualSegmentId,
		List<String> individualIds);

	public void addNanite(
		FaroProject faroProject, String className, Map<String, Object> context);

	public void addNanites(FaroProject faroProject, List<String> classNames);

	public String addProject(FaroProject faroProject) throws Exception;

	public void assignChannelToIndividualSegment(
		FaroProject faroProject, String individualSegmentId, String channelId);

	public void clearChannel(
		FaroProject faroProject, FaroUser faroUser, List<String> ids);

	public void deleteAccountLifecycle(FaroProject faroProject, String id)
		throws FaroEngineClientException;

	public void deleteAccountLifecycleMetricDefinition(
			FaroProject faroProject, String id,
			String replacementAccountLifecycleMetricId)
		throws FaroEngineClientException;

	public void deleteBlockedKeywords(FaroProject faroProject, List<String> ids)
		throws FaroEngineClientException;

	public void deleteChannels(
		FaroProject faroProject, FaroUser faroUser, List<String> ids);

	public void deleteData(
		FaroProject faroProject, String weDeployDataServiceName,
		String collectionName);

	public void deleteDataSource(FaroProject faroProject, String id)
		throws FaroEngineClientException;

	public void deleteFieldMapping(FaroProject faroProject, String id)
		throws FaroEngineClientException;

	public void deleteFields(FaroProject faroProject, String id)
		throws FaroEngineClientException;

	public void deleteIndividualSegments(
			FaroProject faroProject, List<String> ids)
		throws Exception;

	public void deleteMembership(
		FaroProject faroProject, String individualSegmentId,
		String individualId);

	public void deleteProject(FaroProject faroProject, boolean deleteData)
		throws Exception;

	public void disconnectDataSource(FaroProject faroProject, String id)
		throws FaroEngineClientException;

	public void disconnectDataSources(FaroProject faroProject)
		throws FaroEngineClientException;

	public Map<String, List<DataSourceFieldCatalogEntry>>
		discoverDataSourceFieldCatalogEntries(
			FaroProject faroProject, DataSource dataSource);

	public long fetchSegmentNewMembersCount(
			FaroProject faroProject, String id, int rangeKey)
		throws Exception;

	public <T> T get(
			FaroProject faroProject, Map<String, String> headers, String path,
			Map<String, List<String>> queryParameters, Class<T> returnType)
		throws Exception;

	public Account getAccount(
			FaroProject faroProject, String id, Long channelId)
		throws FaroEngineClientException;

	public AccountDetails getAccountDetails(
			FaroProject faroProject, String id, Long channelId)
		throws FaroEngineClientException;

	public Results<Object> getAccountFieldValues(
		FaroProject faroProject, Long channelId, String fieldMappingFieldName,
		String query, int cur, int delta);

	public Results<Individual> getAccountIndividuals(
		FaroProject faroProject, String accountId, String channelId,
		String query, String rangeEnd, Integer rangeKey, String rangeStart,
		int cur, int delta, String sortString);

	public AccountLifecycle getAccountLifecycle(
			FaroProject faroProject, String id)
		throws FaroEngineClientException;

	public Results<Account> getAccountLifecycleAccounts(
			FaroProject faroProject, String filterString, String id,
			String query, int cur, int delta, String sortString)
		throws FaroEngineClientException;

	public List<AccountLifecycleMetricDefinition>
			getAccountLifecycleMetricDefinitions(
				FaroProject faroProject, Long channelId, String source)
		throws FaroEngineClientException;

	public List<AccountLifecycleMetric> getAccountLifecycleMetrics(
			FaroProject faroProject, String country, String id, String industry)
		throws FaroEngineClientException;

	public List<AccountLifecycleStageMetric> getAccountLifecycleStageMetrics(
			FaroProject faroProject, String country, String id, String industry,
			Long segmentId)
		throws FaroEngineClientException;

	public Results<AccountLifecycleStageTransition>
			getAccountLifecycleStageTransitions(
				FaroProject faroProject, String country,
				String fromAccountLifecycleStageId, String id, String industry,
				String rangeEnd, Integer rangeKey, String rangeStart,
				Long segmentId, String toAccountLifecycleStageId, int cur,
				int delta, List<OrderByField> orderByFields)
		throws FaroEngineClientException;

	public AccountLifecycleStatus getAccountLifecycleStatus(
			FaroProject faroProject, String accountLifecycleId, String id)
		throws FaroEngineClientException;

	public Results<AccountLifecycle> getAccountLifecycles(
			FaroProject faroProject, Long channelId,
			Boolean defaultAccountLifecycle, String externalReferenceCode,
			String query, int cur, int delta, String sortString)
		throws FaroEngineClientException;

	public List<AccountMetric> getAccountMetrics(
		FaroProject faroProject, String campaignId, Long channelId);

	public Results<AccountName> getAccountNames(
		FaroProject faroProject, String assetId, String assetTitle,
		String assetType, Boolean campaignTouched, Long channelId,
		String keywords, String rangeEnd, Integer rangeKey, String rangeStart,
		int page, int pageSize);

	public List<Metric> getAccountOverviewMetrics(
			FaroProject faroProject, Long channelId, String id)
		throws FaroEngineClientException;

	public Results<Account> getAccounts(
		FaroProject faroProject, String channelId, String filterString,
		String query, int cur, int delta, String sortString);

	public Results<Account> getAccounts(
		FaroProject faroProject, String accountLifecycleId, String campaignId,
		String channelId, String filterString, boolean includeAnonymousUsers,
		String query, String rangeEnd, Integer rangeKey, String rangeStart,
		String segmentId, int cur, int delta, String sortString);

	public List<AcquisitionParameter> getAcquisitionParameters(
		FaroProject faroProject, String channelId);

	public Results<Activity> getActivities(
		FaroProject faroProject, String ownerId, String ownerType,
		String groupId, String query, Date startDate, Date endDate, int action,
		int cur, int delta, List<OrderByField> orderByFields);

	public List<List<Activity>> getActivitiesList(
		FaroProject faroProject, List<String> groupIds, String query,
		int action, int cur, int delta, List<OrderByField> orderByFields);

	public Activity getActivity(FaroProject faroProject, String id)
		throws FaroEngineClientException;

	public Results<ActivityAggregation> getActivityAggregations(
		FaroProject faroProject, String channelId, String ownerId,
		String ownerType, String rangeEnd, String rangeStart, String interval,
		int delta);

	public Results<ActivityAsset> getActivityAssets(
		FaroProject faroProject, String query, String applicationId,
		String channelId, String eventId, String objectDefinitionName, int cur,
		int delta, List<OrderByField> orderByFields);

	public Results<ApiUsageMetric> getApiUsageMetrics(
		FaroProject faroProject, String endDateString, String startDateString);

	public Asset getAsset(FaroProject faroProject, String id)
		throws FaroEngineClientException;

	public Results<AssetSummary> getAssetSummaries(
		FaroProject faroProject, String accountId, long channelId,
		String filterString, String individualId, String keywords,
		String objectType, String rangeEnd, int rangeKey, String rangeStart,
		String segmentId, String selectedMetric, int cur, int delta,
		String sortString);

	public Results<AssetSummaryCMPProject> getAssetSummaryCMPProjects(
		FaroProject faroProject, String accountId, long channelId,
		String individualId, String keywords, String rangeEnd, int rangeKey,
		String rangeStart, String sort, int cur, int delta);

	public Results<AssetSummaryCategory> getAssetSummaryCategories(
		FaroProject faroProject, String accountId, long channelId,
		String individualId, String keywords, String rangeEnd, int rangeKey,
		String rangeStart, String selectedMetric, String sort,
		String vocabularyId, int cur, int delta);

	public Results<AssetSummaryMimeType> getAssetSummaryMimeTypes(
		FaroProject faroProject, String accountId, long channelId,
		String individualId, String rangeEnd, int rangeKey, String rangeStart,
		int cur, int delta);

	public Results<AssetSummaryTag> getAssetSummaryTags(
		FaroProject faroProject, String accountId, long channelId,
		String individualId, String keywords, String rangeEnd, int rangeKey,
		String rangeStart, String selectedMetric, String sort, int cur,
		int delta);

	public Results<AssetSummaryType> getAssetSummaryTypes(
		FaroProject faroProject, String accountId, long channelId,
		String individualId, String rangeEnd, int rangeKey, String rangeStart,
		int cur, int delta);

	public Results<AssetSummaryVocabulary> getAssetSummaryVocabularies(
		FaroProject faroProject, String accountId, long channelId,
		String individualId, String keywords, String rangeEnd, int rangeKey,
		String rangeStart, String sort, int cur, int delta);

	public Results<Asset> getAssets(
		FaroProject faroProject, String dataSourceId, String query, int action,
		String assetType, int cur, int delta, List<OrderByField> orderByFields);

	public DataSource getAvailableTokenDataSource(FaroProject faroProject);

	public BigQueryPrice getBigQueryPrice(FaroProject faroProject);

	public BlockedKeyword getBlockedKeyword(FaroProject faroProject, String id);

	public Results<BlockedKeyword> getBlockedKeywords(
		FaroProject faroProject, String query, int cur, int delta,
		List<OrderByField> orderByFields);

	public Campaign getCampaign(
			FaroProject faroProject, String accountIds, long channelId,
			String id)
		throws FaroEngineClientException;

	public Results<Account> getCampaignAccounts(
			FaroProject faroProject, String accountIds,
			String accountLifecycleId, long channelId, String filterString,
			String id, String query, String rangeEnd, Integer rangeKey,
			String rangeStart, String sortString, int cur, int delta)
		throws FaroEngineClientException;

	public List<AcquisitionParameter> getCampaignAcquisitionParameters(
			FaroProject faroProject, long channelId, String id, String rangeEnd,
			Integer rangeKey, String rangeStart)
		throws FaroEngineClientException;

	public Results<Individual> getCampaignIndividuals(
			FaroProject faroProject, String accountIds, long channelId,
			String id, String query, String rangeEnd, Integer rangeKey,
			String rangeStart, String sortString, int cur, int delta)
		throws FaroEngineClientException;

	public List<CampaignMetric> getCampaignMetrics(
			FaroProject faroProject, String accountIds, long channelId,
			String rangeEnd, Integer rangeKey, String rangeStart,
			String selectedMetrics)
		throws FaroEngineClientException;

	public Results<CampaignName> getCampaignNames(
		FaroProject faroProject, Long channelId, String query, int cur,
		int delta);

	public Results<Campaign> getCampaigns(
		FaroProject faroProject, long channelId, String filterString,
		String query, String rangeEnd, Integer rangeKey, String rangeStart,
		String sortString, int cur, int delta);

	public Results<CatalogField> getCatalogFields(
			FaroProject faroProject, String capability, String query,
			String tableName, int cur, int delta, String sortString)
		throws FaroEngineClientException;

	public Channel getChannel(FaroProject faroProject, String id)
		throws FaroEngineClientException;

	public Results<ChannelDataSource> getChannelDataSources(
		FaroProject faroProject, Long dataSourceId, Boolean enabled,
		String name, int cur, int delta, List<OrderByField> orderByFields);

	public Results<Channel> getChannels(
		FaroProject faroProject, int cur, int delta, List<String> ids,
		List<OrderByField> orderByFields);

	public Map<String, Object> getConnector(
		FaroProject faroProject, String providerType);

	public List<Map<String, Object>> getConnectorInputOptions(
		FaroProject faroProject, String dataSourceId, String inputKey,
		Map<String, String> inputs, String providerType);

	public List<Map<String, Object>> getConnectors(FaroProject faroProject);

	public long getDXPUsersCount(FaroProject faroProject, String id);

	public DataSource getDataSource(FaroProject faroProject, String id)
		throws FaroEngineClientException;

	public Map<String, Object> getDataSourceAuthorizationURL(
		FaroProject faroProject, String id, String redirectURI, String state);

	public List<DataSourceEntity> getDataSourceEntities(
		FaroProject faroProject, String id);

	public List<DataSourceEntityFilterValue> getDataSourceEntityFilterValues(
		FaroProject faroProject, String id, String entityType);

	public Map<String, List<DataSourceFieldCatalogEntry>>
		getDataSourceFieldCatalogEntries(
			FaroProject faroProject, String id, boolean refresh);

	public Results<DataSourceFieldCatalogEntry>
			getDataSourceFieldCatalogEntries(
				FaroProject faroProject, String entityType, String filterString,
				String id, String search, int cur, int delta, String sortString)
		throws FaroEngineClientException;

	public Map<String, Object> getDataSourceInputs(
		FaroProject faroProject, String id);

	public long getDataSourceMetricsAccountsCount(
		FaroProject faroProject, String dataSourceId);

	public long getDataSourceMetricsCampaignsCount(
		FaroProject faroProject, String dataSourceId);

	public long getDataSourceMetricsEventsCount(
		FaroProject faroProject, String dataSourceId);

	public Map<String, Object> getDataSourceMetricsImportedAccountsCounts(
		FaroProject faroProject, String dataSourceId);

	public long getDataSourceMetricsUsersCount(
		FaroProject faroProject, String dataSourceId);

	public Map<String, DataSourceProgress> getDataSourceProgressMap(
		FaroProject faroProject, String id);

	public Results<DataSourceUsageMetric> getDataSourceUsageMetrics(
		FaroProject faroProject, Date date);

	public Results<DataSource> getDataSources(
		FaroProject faroProject, List<String> channelIds);

	public List<DataSource> getDataSources(
		FaroProject faroProject, long channelId, String provideTypeExclude);

	public Results<DataSource> getDataSources(
		FaroProject faroProject, String faroEntityId, String query, String name,
		String providerType, List<String> states, int cur, int delta,
		List<OrderByField> orderByFields);

	public Long getEnrichedProfilesCount(
		FaroProject faroProject, Long channelId);

	public Field getField(FaroProject faroProject, String id)
		throws FaroEngineClientException;

	public FieldMapping getFieldMapping(FaroProject faroProject, String id);

	public FieldMapping getFieldMapping(
		FaroProject faroProject, String context, String fieldName);

	public Results<FieldMapping> getFieldMappings(
		FaroProject faroProject, String context, List<String> fieldNames,
		int cur, int delta, List<OrderByField> orderByFields);

	public Results<FieldMapping> getFieldMappings(
		FaroProject faroProject, String context, String dataSourceId,
		String dataSourceFieldName);

	public Results<FieldMapping> getFieldMappings(
		FaroProject faroProject, String context, String displayName,
		String ownerType, String query, int cur, int delta,
		List<OrderByField> orderByFields);

	public List<String> getFieldNames(
		FaroProject faroProject, String label, String ownerType, Object values);

	public List<List<String>> getFieldNamesList(
		FaroProject faroProject, List<String> labels, String ownerType,
		List<Object> valuesList);

	public Results<Object> getFieldValues(
		FaroProject faroProject, Long channelId, String query,
		String fieldMappingFieldName, int cur, int delta);

	public Results<Field> getFields(
		FaroProject faroProject, int cur, int delta,
		List<OrderByField> orderByFields);

	public Results<Field> getFields(
		FaroProject faroProject, String context, String name, int cur,
		int delta, List<OrderByField> orderByFields);

	public Results<Field> getFields(
		FaroProject faroProject, String context, String name, String ownerId,
		String ownerType, Date startDate, Date endDate, int interval,
		List<OrderByField> orderByFields);

	public List<List<Field>> getFieldsList(
		FaroProject faroProject, String context, List<String> names, int cur,
		int delta, List<OrderByField> orderByFields);

	public long getIdentitiesCount(FaroProject faroProject);

	public Map<String, Object> getImportedAccountsRequest(
		FaroProject faroProject, String dataSourceId, String requestId);

	public Individual getIndividual(
			FaroProject faroProject, String id, String channelId)
		throws FaroEngineClientException;

	public List<FieldMapping> getIndividualAttributes(
		FaroProject faroProject, String displayName);

	public Results<IndividualSegment> getIndividualIndividualSegments(
		FaroProject faroProject, String channelId,
		List<String> excludedChannelIds, String individualId, String query,
		String status, int cur, int delta, List<OrderByField> orderByFields);

	public Results<IndividualSegment> getIndividualIndividualSegments(
		FaroProject faroProject, String channelId, String individualId,
		String query, String status, int cur, int delta,
		List<OrderByField> orderByFields);

	public IndividualSegment getIndividualSegment(
		FaroProject faroProject, String id, boolean includeReferencedObjects);

	public IndividualSegmentMembership getIndividualSegmentMembership(
		FaroProject faroProject, String individualSegmentId,
		String individualId);

	public Results<IndividualSegmentMembershipChangeAggregation>
		getIndividualSegmentMembershipChangeAggregations(
			FaroProject faroProject, String individualSegmentId,
			String interval, int delta);

	public Results<IndividualSegmentMembershipChange>
		getIndividualSegmentMembershipChanges(
			FaroProject faroProject, String individualSegmentId, String query,
			Date startDate, Date endDate, int cur, int delta,
			List<OrderByField> orderByFields);

	public Results<IndividualSegmentMembership> getIndividualSegmentMemberships(
		FaroProject faroProject, String individualSegmentId, int cur, int delta,
		List<OrderByField> orderByFields);

	public Results<IndividualSegment> getIndividualSegments(
		FaroProject faroProject, String channelId, String dataSourceId,
		String query, List<String> fields, String name,
		List<String> segmentCategories, List<String> segmentTypes, String state,
		String status, int cur, int delta, List<OrderByField> orderByFields);

	public Results<IndividualTransformation> getIndividualTransformations(
		FaroProject faroProject, String individualSegmentId, String query,
		List<String> fields, String fieldMappingFieldName, int cur, int delta,
		List<OrderByField> orderByFields);

	public Results<Individual> getIndividuals(
		FaroProject faroProject, FilterBuilder filterBuilder,
		boolean includeAnonymousUsers, int cur, int delta,
		List<OrderByField> orderByFields);

	public Results<Individual> getIndividuals(
		FaroProject faroProject, String dataSourceId,
		boolean includeAnonymousUsers, int cur, int delta,
		List<OrderByField> orderByFields);

	public Results<Individual> getIndividuals(
		FaroProject faroProject, String accountId, List<String> accountTypes,
		String activityStatus, String campaignId, String channelId,
		List<String> countries, String dataSourceId, List<String> fields,
		String filterString, boolean includeAnonymousUsers,
		String individualSegmentId, List<String> individualTypes,
		String interestName, String notIndividualSegmentId, String query,
		String rangeEnd, Integer rangeKey, String rangeStart, int cur,
		int delta, List<OrderByField> orderByFields);

	public Results<Individual> getIndividualsByIndividualSegment(
		FaroProject faroProject, String individualSegmentsId, String query,
		List<String> fields, FilterBuilder filterBuilder,
		boolean includeAnonymousUsers, int cur, int delta,
		List<OrderByField> orderByFields);

	public Results<Individual> getIndividualsByIndividualSegment(
		FaroProject faroProject, String individualSegmentId,
		String filterString, String query, List<String> fields,
		boolean includeAnonymousUsers, int cur, int delta,
		List<OrderByField> orderByFields);

	public long getIndividualsCreatedBetweenCount(
		FaroProject faroProject, Date endDate, Date startDate);

	public long getIndividualsCreatedSinceCount(
		FaroProject faroProject, Date startDate);

	public Results<Distribution> getIndividualsDistribution(
		FaroProject faroProject, String channelId, String fieldMappingFieldName,
		String individualSegmentId, int count, int numberOfBins,
		List<OrderByField> orderByFields);

	public Results<String> getInterestKeywords(
		String channelId, FaroProject faroProject, String query, int cur,
		int delta);

	public Results<Interest> getInterests(
		FaroProject faroProject, String channelId, String ownerId,
		String ownerType, String name, String query, String expand, int cur,
		int delta, List<OrderByField> orderByFields);

	public Date getLastSeenDate(FaroProject faroProject);

	public AccountLifecycleTriggerResult
			getNewAccountsAccountLifecycleTriggerResult(
				FaroProject faroProject, String id, int rangeKey)
		throws Exception;

	public List<PageExperience> getPageExperiences(
			FaroProject faroProject, String canonicalUrl, String channelId,
			String pageTitle)
		throws Exception;

	public PageVisited getPageVisited(FaroProject faroProject, String id);

	public Results<PageVisited> getPagesVisited(
		FaroProject faroProject, String channelId, String ownerId,
		String ownerType, String query, String interestName, Date startDate,
		Date endDate, boolean visitedPages, int cur, int delta,
		List<OrderByField> orderByFields);

	public Results<ProjectMetric> getProjectMetrics(FaroProject faroProject);

	public Results<ProjectUsageMetric> getProjectUsageMetrics(
		FaroProject faroProject, Date sinceDate);

	public List<String> getProviderTypes(FaroProject faroProject);

	public long getReportsExportCSVCount(
			FaroProject faroProject, String path,
			Map<String, List<String>> queryParameters)
		throws Exception;

	public Results<String> getSessionValues(
		FaroProject faroProject, String channelId, String fieldName,
		String filterString, String query, int cur, int delta);

	public AccountLifecycleTriggerResult
			getStalledAccountsAccountLifecycleTriggerResult(
				FaroProject faroProject, String id, int rangeKey)
		throws Exception;

	public long getSyncedIndividualsCount(FaroProject faroProject);

	public void getToOutputStream(
			FaroProject faroProject, Map<String, String> headers, String path,
			Map<String, List<String>> queryParameters,
			OutputStream outputStream)
		throws Exception;

	public List<Campaign> getTopCampaigns(
			FaroProject faroProject, long channelId, String filterString,
			String rangeEnd, Integer rangeKey, String rangeStart, int size)
		throws FaroEngineClientException;

	public Results<IndividualSegment> getUnassignedIndividualSegments(
		FaroProject faroProject, int cur, int delta,
		List<OrderByField> orderByFields);

	public void insertBQProjects(List<FaroProject> faroProjects)
		throws Exception;

	public AccountLifecycle patchAccountLifecycle(
		FaroProject faroProject, String id,
		List<AccountLifecycleMetricDefinition>
			accountLifecycleMetricDefinitions,
		Boolean defaultAccountLifecycle, long userId);

	public Channel patchChannel(
		FaroProject faroProject, String id, String name);

	public Channel patchChannel(
		FaroProject faroProject, String id, String dataSourceId,
		List<Map<String, String>> groups);

	public DataSource patchDataSource(
		FaroProject faroProject, String id, String authScheme,
		Credentials credentials, List<DataSourceEntity> entities, Event event,
		Map<String, String> inputs, String name, Provider provider,
		String status, String url, long userId);

	public FieldMapping patchFieldMapping(
		FaroProject faroProject, String id, String dataSourceId,
		String fieldName);

	public void patchFieldMappings(
		FaroProject faroProject, String dataSourceId, String context,
		String ownerType, List<FieldMappingMap> fieldMappingMaps);

	public <T> T post(
			FaroProject faroProject, Map<String, String> headers, String path,
			Map<String, List<String>> queryParameters, Object requestBody,
			Class<T> returnType)
		throws Exception;

	public DataSource reconnectDataSource(
		FaroProject faroProject, String id, String authScheme,
		Credentials credentials, Event event, Map<String, String> inputs,
		String name, Provider provider, String status, String url, long userId);

	public void retryDataSourceMarketoActivitiesImport(
		FaroProject faroProject, String id);

	public void setEngineURL(String engineURL);

	public Map<String, Object> testDataSourceConnection(
		FaroProject faroProject, String id);

	public AccountLifecycle updateAccountLifecycle(
		FaroProject faroProject, AccountLifecycle accountLifecycle,
		long userId);

	public AccountLifecycleMetricDefinition
		updateAccountLifecycleMetricDefinition(
			FaroProject faroProject,
			AccountLifecycleMetricDefinition accountLifecycleMetricDefinition,
			long userId);

	public AccountLifecycle updateAccountLifecycleStageRule(
		FaroProject faroProject, String filterMetadata, String filterString,
		String id, String name, String stageId);

	public void updateBQProject(FaroProject faroProject, Date startDate)
		throws Exception;

	public DataSource updateDataSource(
		FaroProject faroProject, String id, String authScheme,
		Credentials credentials, List<DataSourceEntity> entities, Event event,
		Map<String, String> inputs, String name, Provider provider,
		String status, String url, long userId);

	public Map<String, Object> updateDataSourceAuthorizationCode(
		FaroProject faroProject, String id, String code, String redirectURI);

	public void updateDataSourceEntities(
		FaroProject faroProject, String id, List<DataSourceEntity> entities);

	public void updateDataSourceFieldSelection(
		FaroProject faroProject, String id,
		Map<String, Set<String>> selectedFieldNames);

	public FieldMapping updateFieldMapping(
		FaroProject faroProject, String context,
		Map<String, String> dataSourceFieldNames, String fieldName,
		String fieldType, String ownerType);

	public IndividualSegment updateIndividualSegment(
		FaroProject faroProject, String id, long userId, String channelId,
		String externalReferenceCode, String filterString,
		boolean includeAnonymousUsers, String name, String segmentType,
		boolean sequential);

	public SegmentActivation updateSegmentActivation(
		FaroProject faroProject, String cronExpression, String frequencyType,
		Date scheduleEndDate, Date scheduleStartDate, String scheduleType,
		Long segmentId);

	public void validateConnection(FaroProject faroProject) throws Exception;

}