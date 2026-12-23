/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.osb.faro.engine.client.internal;

import com.fasterxml.jackson.core.type.TypeReference;

import com.liferay.osb.faro.engine.client.BaseEngineClient;
import com.liferay.osb.faro.engine.client.ContactsEngineClient;
import com.liferay.osb.faro.engine.client.constants.ActivityConstants;
import com.liferay.osb.faro.engine.client.constants.AssetConstants;
import com.liferay.osb.faro.engine.client.constants.FieldMappingConstants;
import com.liferay.osb.faro.engine.client.constants.FilterConstants;
import com.liferay.osb.faro.engine.client.exception.FaroEngineClientException;
import com.liferay.osb.faro.engine.client.model.Account;
import com.liferay.osb.faro.engine.client.model.AccountDetails;
import com.liferay.osb.faro.engine.client.model.AccountLifecycle;
import com.liferay.osb.faro.engine.client.model.AccountLifecycleMetric;
import com.liferay.osb.faro.engine.client.model.AccountLifecycleMetricDefinition;
import com.liferay.osb.faro.engine.client.model.AccountLifecycleStageMetric;
import com.liferay.osb.faro.engine.client.model.AccountLifecycleStageRule;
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
import com.liferay.osb.faro.engine.client.model.AsahProject;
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
import com.liferay.osb.faro.engine.client.model.EntityModelPagedModel;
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
import com.liferay.osb.faro.engine.client.model.PagedModel;
import com.liferay.osb.faro.engine.client.model.ProjectMetric;
import com.liferay.osb.faro.engine.client.model.ProjectUsageMetric;
import com.liferay.osb.faro.engine.client.model.Provider;
import com.liferay.osb.faro.engine.client.model.Rels;
import com.liferay.osb.faro.engine.client.model.Results;
import com.liferay.osb.faro.engine.client.model.SegmentActivation;
import com.liferay.osb.faro.engine.client.model.StringPagedModel;
import com.liferay.osb.faro.engine.client.model.credentials.TokenCredentials;
import com.liferay.osb.faro.engine.client.util.FilterBuilder;
import com.liferay.osb.faro.engine.client.util.FilterUtil;
import com.liferay.osb.faro.engine.client.util.OrderByField;
import com.liferay.osb.faro.model.FaroProject;
import com.liferay.osb.faro.model.FaroUser;
import com.liferay.osb.faro.util.EmailUtil;
import com.liferay.osb.faro.util.FaroPropsValues;
import com.liferay.petra.function.transform.TransformUtil;
import com.liferay.petra.string.CharPool;
import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.service.GroupLocalService;
import com.liferay.portal.kernel.service.UserLocalService;
import com.liferay.portal.kernel.util.GetterUtil;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.ListUtil;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.kernel.util.Validator;

import java.io.OutputStream;

import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneOffset;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.util.StreamUtils;
import org.springframework.web.client.RequestCallback;
import org.springframework.web.client.ResponseExtractor;
import org.springframework.web.client.RestTemplate;

/**
 * @author Shinn Lok
 */
@Component(service = ContactsEngineClient.class)
public class ContactsEngineClientImpl
	extends BaseEngineClient implements ContactsEngineClient {

	@Override
	public AccountLifecycle addAccountLifecycle(
		FaroProject faroProject, AccountLifecycle accountLifecycle,
		String channelId, long userId) {

		_setAuthor(accountLifecycle, userId);

		Map<String, Object> uriVariables = getUriVariables(faroProject);

		uriVariables.put("channelId", channelId);

		return post(
			faroProject, Rels.ACCOUNT_LIFECYCLES, accountLifecycle,
			AccountLifecycle.class, uriVariables);
	}

	@Override
	public AccountLifecycleMetricDefinition addAccountLifecycleMetricDefinition(
		FaroProject faroProject,
		AccountLifecycleMetricDefinition accountLifecycleMetricDefinition,
		String channelId, long userId) {

		_setAuthor(accountLifecycleMetricDefinition, userId);

		Map<String, Object> uriVariables = getUriVariables(faroProject);

		uriVariables.put("channelId", channelId);

		return post(
			faroProject, Rels.ACCOUNT_LIFECYCLE_METRICS,
			accountLifecycleMetricDefinition,
			AccountLifecycleMetricDefinition.class, uriVariables);
	}

	@Override
	public Results<BlockedKeyword> addBlockedKeywords(
		FaroProject faroProject, List<String> keywords) {

		Map<String, Object> response = post(
			faroProject, Rels.BLOCKED_KEYWORDS,
			HashMapBuilder.<String, Object>put("keywords", keywords),
			Map.class);

		List<Object> blockedKeywords = (List<Object>)response.get(
			"blocked-keywords");

		return new Results<>(
			TransformUtil.transform(
				blockedKeywords,
				blockedKeywordObject -> objectMapper.convertValue(
					blockedKeywordObject, BlockedKeyword.class)),
			blockedKeywords.size());
	}

	@Override
	public void addCSVIndividuals(
			FaroProject faroProject, List<Map<String, Object>> fieldsMaps,
			String dataSourceId, List<String> individualSegmentIds)
		throws Exception {

		List<Map<String, Object>> individualMaps = new ArrayList<>();

		int byteSize = 0;

		for (Map<String, Object> fieldsMap : fieldsMaps) {
			Map<String, Object> individualMap =
				HashMapBuilder.<String, Object>put(
					"dataSourceId", dataSourceId
				).put(
					"dataSourceIndividualPK", UUID.randomUUID()
				).put(
					"faroProject", faroProject.getWeDeployKey()
				).put(
					"fields", fieldsMap
				).put(
					"individualSegmentIds", individualSegmentIds
				).build();

			byte[] bytes = objectMapper.writeValueAsBytes(individualMap);

			if ((byteSize + bytes.length) > _PAYLOAD_MAX_BYTE_SIZE) {
				post(
					faroProject, Rels.CSV_INDIVIDUALS, individualMaps,
					Void.class);

				individualMaps.clear();

				byteSize = 0;
			}

			individualMaps.add(individualMap);

			byteSize += bytes.length;
		}

		if (!individualMaps.isEmpty()) {
			post(faroProject, Rels.CSV_INDIVIDUALS, individualMaps, Void.class);
		}
	}

	@Override
	public Channel addChannel(FaroProject faroProject, Channel channel) {
		return post(
			faroProject, Rels.CHANNELS, channel, Channel.class,
			getUriVariables(faroProject));
	}

	@Override
	public void addData(
		FaroProject faroProject, String weDeployDataServiceName,
		String collectionName, List<Map<String, Object>> objects) {

		Map<String, Object> uriVariables = getUriVariables(faroProject);

		uriVariables.put("collectionName", collectionName);
		uriVariables.put("weDeployDataServiceName", weDeployDataServiceName);

		post(faroProject, Rels.ADMIN_DATA, objects, Void.class, uriVariables);
	}

	@Override
	public DataSource addDataSource(
		FaroProject faroProject, String authScheme, Credentials credentials,
		Author author, String name, String url, Provider provider,
		List<DataSourceEntity> entities, Event event,
		Map<String, String> inputs, String status) {

		DataSource dataSource = new DataSource();

		dataSource.setAuthScheme(authScheme);
		dataSource.setAuthor(author);
		dataSource.setCredentials(credentials);
		dataSource.setEntities(entities);
		dataSource.setInputs(inputs);
		dataSource.setName(name);
		dataSource.setProvider(provider);
		dataSource.setStatus(status);
		dataSource.setSubjectOf(event);
		dataSource.setUrl(url);
		dataSource.setWorkspaceURL(getWorkspaceURL(faroProject.getGroupId()));

		return post(
			faroProject, Rels.DATA_SOURCES, dataSource, DataSource.class);
	}

	@Override
	public DataSource addDataSource(
		FaroProject faroProject, String authScheme, Credentials credentials,
		long userId, String name, String url, Provider provider,
		List<DataSourceEntity> entities, Event event,
		Map<String, String> inputs, String status) {

		return addDataSource(
			faroProject, authScheme, credentials, getAuthor(userId), name, url,
			provider, entities, event, inputs, status);
	}

	@Override
	public FieldMapping addFieldMapping(
		FaroProject faroProject, String context,
		Map<String, String> dataSourceFieldNames, String fieldName,
		String fieldType, String ownerType, Boolean repeatable) {

		FieldMapping fieldMapping = new FieldMapping();

		fieldMapping.setContext(context);
		fieldMapping.setDataSourceFieldNames(dataSourceFieldNames);
		fieldMapping.setDisplayName(fieldName);
		fieldMapping.setFieldName(fieldName);
		fieldMapping.setFieldType(fieldType);
		fieldMapping.setOwnerType(ownerType);
		fieldMapping.setRepeatable(repeatable);

		return post(
			faroProject, Rels.FIELD_MAPPINGS, fieldMapping, FieldMapping.class);
	}

	@Override
	public List<FieldMapping> addFieldMappings(
		FaroProject faroProject, String dataSourceId, String context,
		String ownerType, List<FieldMappingMap> fieldMappingMaps) {

		List<Object> fieldMappings = new ArrayList<>();
		List<Map<String, Object>> uriVariablesList = new ArrayList<>();

		for (FieldMappingMap fieldMappingMap : fieldMappingMaps) {
			FieldMapping fieldMapping = new FieldMapping();

			fieldMapping.setContext(context);
			fieldMapping.setDisplayName(fieldMappingMap.getName());

			Map<String, String> dataSourceFieldNames = new HashMap<>();

			if (Validator.isNotNull(dataSourceId)) {
				dataSourceFieldNames.put(
					dataSourceId, fieldMappingMap.getDataSourceFieldName());
			}

			fieldMapping.setDataSourceFieldNames(dataSourceFieldNames);

			fieldMapping.setFieldName(fieldMappingMap.getName());
			fieldMapping.setFieldType(fieldMappingMap.getType());
			fieldMapping.setOwnerType(ownerType);
			fieldMapping.setRepeatable(fieldMappingMap.getRepeatable());

			fieldMappings.add(fieldMapping);

			uriVariablesList.add(getUriVariables(faroProject));
		}

		return bulk(
			faroProject, Rels.FIELD_MAPPINGS, HttpMethod.POST, fieldMappings,
			new TypeReference<FieldMapping>() {
			},
			uriVariablesList);
	}

	@Override
	public IndividualSegment addIndividualSegment(
		FaroProject faroProject, long userId, String channelId,
		String externalReferenceCode, String filterString,
		boolean includeAnonymousUsers, String name, String segmentCategory,
		String segmentType, boolean sequential, String status) {

		IndividualSegment individualSegment = new IndividualSegment();

		individualSegment.setAuthor(getAuthor(userId));
		individualSegment.setChannelId(channelId);
		individualSegment.setDateModified(new Date());
		individualSegment.setExternalReferenceCode(externalReferenceCode);
		individualSegment.setFilterString(filterString);
		individualSegment.setIncludeAnonymousUsers(includeAnonymousUsers);
		individualSegment.setName(name);
		individualSegment.setSegmentCategory(segmentCategory);
		individualSegment.setSegmentType(segmentType);
		individualSegment.setSequential(sequential);
		individualSegment.setStatus(status);

		return post(
			faroProject, Rels.INDIVIDUAL_SEGMENTS, individualSegment,
			IndividualSegment.class);
	}

	@Override
	public IndividualSegmentMembership addMembership(
		FaroProject faroProject, String individualSegmentId,
		String individualId) {

		IndividualSegmentMembership individualSegmentMembership =
			new IndividualSegmentMembership();

		individualSegmentMembership.setIndividualId(individualId);

		Map<String, Object> uriVariables = getUriVariables(
			faroProject, individualSegmentId);

		return post(
			faroProject, Rels.INDIVIDUAL_SEGMENT_MEMBERSHIPS,
			individualSegmentMembership, IndividualSegmentMembership.class,
			uriVariables);
	}

	@Override
	public void addMemberships(
		FaroProject faroProject, String individualSegmentId,
		List<String> individualIds) {

		Map<String, Object> uriVariables = getUriVariables(
			faroProject, individualSegmentId);

		post(
			faroProject, Rels.INDIVIDUAL_SEGMENT_MEMBERSHIPS,
			TransformUtil.transform(
				individualIds,
				individualId -> {
					IndividualSegmentMembership individualSegmentMembership =
						new IndividualSegmentMembership();

					individualSegmentMembership.setIndividualId(individualId);

					return individualSegmentMembership;
				}),
			Void.class, uriVariables);
	}

	@Override
	public void addNanite(
		FaroProject faroProject, String className,
		Map<String, Object> context) {

		Map<String, Object> uriVariables = getUriVariables(faroProject);

		uriVariables.put("className", className);

		post(faroProject, Rels.ADMIN_NANITE, context, Void.class, uriVariables);
	}

	@Override
	public void addNanites(FaroProject faroProject, List<String> classNames) {
		Map<String, Object> uriVariables = getUriVariables(faroProject);

		post(
			faroProject, Rels.ADMIN_NANITES, classNames, Void.class,
			uriVariables);
	}

	@Override
	public String addProject(FaroProject faroProject) throws Exception {
		String projectId = faroProject.getProjectId();

		if (Validator.isNull(projectId)) {
			String uuid = StringUtil.replace(
				String.valueOf(UUID.randomUUID()), CharPool.DASH,
				StringPool.BLANK);

			String osbFaroProjectIdPrefix = GetterUtil.get(
				FaroPropsValues.FARO_PROJECT_ID_PREFIX, "asah");

			projectId = osbFaroProjectIdPrefix + uuid;
		}

		faroProject.setWeDeployKey(projectId);

		post(
			faroProject, Collections.emptyMap(), "/projects",
			Collections.emptyMap(),
			new AsahProject(
				projectId, faroProject.getLastAnniversaryDate(),
				faroProject.getSubscription()),
			Void.class);

		return projectId;
	}

	@Override
	public void assignChannelToIndividualSegment(
		FaroProject faroProject, String individualSegmentId, String channelId) {

		Map<String, Object> uriVariables = getUriVariables(
			faroProject, individualSegmentId);

		uriVariables.put("channelId", channelId);

		put(
			faroProject, Rels.INDIVIDUAL_SEGMENT_ASSIGN_CHANNEL,
			individualSegmentId, Void.class, uriVariables);
	}

	@Override
	public void clearChannel(
			FaroProject faroProject, FaroUser faroUser, List<String> ids)
		throws FaroEngineClientException {

		post(
			faroProject, Rels.CHANNEL_CLEAR,
			HashMapBuilder.<String, Object>put(
				"channelIds", ids
			).put(
				"userId", faroUser.getUserId()
			).put(
				"userName", faroUser.getUserName()
			).build(),
			Void.class, getUriVariables(faroProject));
	}

	@Override
	public void deleteAccountLifecycle(FaroProject faroProject, String id)
		throws FaroEngineClientException {

		delete(faroProject, Rels.ACCOUNT_LIFECYCLE, id);
	}

	@Override
	public void deleteAccountLifecycleMetricDefinition(
			FaroProject faroProject, String id,
			String replacementAccountLifecycleMetricId)
		throws FaroEngineClientException {

		Map<String, Object> uriVariables = getUriVariables(faroProject, id);

		uriVariables.put(
			"replacementAccountLifecycleMetricId",
			replacementAccountLifecycleMetricId);

		delete(faroProject, Rels.ACCOUNT_LIFECYCLE_METRIC, uriVariables);
	}

	@Override
	public void deleteBlockedKeywords(FaroProject faroProject, List<String> ids)
		throws FaroEngineClientException {

		delete(faroProject, Rels.BLOCKED_KEYWORD, ids);
	}

	@Override
	public void deleteChannels(
		FaroProject faroProject, FaroUser faroUser, List<String> ids) {

		delete(
			faroProject, Rels.CHANNELS,
			HashMapBuilder.<String, Object>put(
				"channelIds", ids
			).put(
				"userId", faroUser.getUserId()
			).put(
				"userName", faroUser.getUserName()
			).build(),
			getUriVariables(faroProject));
	}

	@Override
	public void deleteData(
		FaroProject faroProject, String weDeployDataServiceName,
		String collectionName) {

		Map<String, Object> uriVariables = getUriVariables(faroProject);

		uriVariables.put("collectionName", collectionName);
		uriVariables.put("weDeployDataServiceName", weDeployDataServiceName);

		delete(faroProject, Rels.ADMIN_DATA, uriVariables);
	}

	@Override
	public void deleteDataSource(FaroProject faroProject, String id)
		throws FaroEngineClientException {

		delete(faroProject, Rels.DATA_SOURCE, id);
	}

	@Override
	public void deleteFieldMapping(FaroProject faroProject, String id)
		throws FaroEngineClientException {

		delete(faroProject, Rels.FIELD_MAPPING, id);
	}

	@Override
	public void deleteFields(FaroProject faroProject, String id)
		throws FaroEngineClientException {

		delete(faroProject, Rels.FIELD, id);
	}

	@Override
	public void deleteIndividualSegments(
		FaroProject faroProject, List<String> ids) {

		delete(faroProject, Rels.INDIVIDUAL_SEGMENTS, ids);
	}

	@Override
	public void deleteMembership(
		FaroProject faroProject, String individualSegmentId,
		String individualId) {

		Map<String, Object> uriVariables = getUriVariables(
			faroProject, individualSegmentId);

		uriVariables.put("individualId", individualId);

		delete(faroProject, Rels.INDIVIDUAL_SEGMENT_MEMBERSHIP, uriVariables);
	}

	@Override
	public void deleteProject(FaroProject faroProject, boolean deleteData)
		throws Exception {

		delete(
			faroProject,
			HashMapBuilder.<String, List<String>>put(
				"deleteData",
				Collections.singletonList(String.valueOf(deleteData))
			).build());
	}

	@Override
	public void disconnectDataSource(FaroProject faroProject, String id)
		throws FaroEngineClientException {

		post(faroProject, Rels.DATA_SOURCE_DISCONNECT, id, Void.class);
	}

	@Override
	public void disconnectDataSources(FaroProject faroProject)
		throws FaroEngineClientException {

		post(
			faroProject, Rels.DATA_SOURCE_DISCONNECT_ALL, null, Void.class,
			getUriVariables(faroProject));
	}

	@Override
	public Map<String, List<DataSourceFieldCatalogEntry>>
		discoverDataSourceFieldCatalogEntries(
			FaroProject faroProject, DataSource dataSource) {

		dataSource.setWorkspaceURL(getWorkspaceURL(faroProject.getGroupId()));

		return post(
			faroProject, Rels.DATA_SOURCES_FIELDS, dataSource,
			new ParameterizedTypeReference
				<Map<String, List<DataSourceFieldCatalogEntry>>>() {
			},
			getUriVariables(faroProject));
	}

	@Override
	public long fetchSegmentNewMembersCount(
		FaroProject faroProject, String id, int rangeKey) {

		RestTemplate restTemplate = getRestTemplate(faroProject);

		Map<String, Object> uriVariables = getUriVariables(faroProject, id);

		uriVariables.put("rangeKey", rangeKey);

		ResponseEntity<Long> responseEntity = restTemplate.exchange(
			getTemplatedURL(faroProject, Rels.SEGMENT_NEW_MEMBERS_COUNT),
			HttpMethod.GET, HttpEntity.EMPTY, Long.class, uriVariables);

		if (responseEntity.getBody() == null) {
			return 0L;
		}

		return responseEntity.getBody();
	}

	@Override
	public <T> T get(
			FaroProject faroProject, Map<String, String> headers, String path,
			Map<String, List<String>> queryParameters, Class<T> responseType)
		throws Exception {

		return get(
			faroProject, headers, path, queryParameters, responseType,
			getUriVariables(faroProject));
	}

	@Override
	public Account getAccount(
			FaroProject faroProject, String id, Long channelId)
		throws FaroEngineClientException {

		Map<String, Object> uriVariables = getUriVariables(faroProject, id);

		if (Validator.isNotNull(channelId)) {
			uriVariables.put("channelId", channelId);
		}

		return get(faroProject, Rels.ACCOUNT, id, Account.class, uriVariables);
	}

	@Override
	public AccountDetails getAccountDetails(
			FaroProject faroProject, String id, Long channelId)
		throws FaroEngineClientException {

		Map<String, Object> uriVariables = getUriVariables(faroProject, id);

		if (Validator.isNotNull(channelId)) {
			uriVariables.put("channelId", channelId);
		}

		return get(
			faroProject, Rels.ACCOUNT, id, AccountDetails.class, uriVariables);
	}

	@Override
	public Results<Object> getAccountFieldValues(
		FaroProject faroProject, Long channelId, String fieldMappingFieldName,
		String query, int cur, int delta) {

		Map<String, Object> uriVariables = getUriVariables(
			faroProject, cur, delta, null);

		for (FieldMappingMap fieldMappingMap :
				FieldMappingConstants.getAccountFieldMappingMaps()) {

			if (fieldMappingFieldName.equals(fieldMappingMap.getName())) {
				FieldMapping fieldMapping = new FieldMapping();

				fieldMapping.setContext(FieldMappingConstants.CONTEXT_ACCOUNT);
				fieldMapping.setFieldName(fieldMappingMap.getName());

				uriVariables.put("apply", getGroupBy(fieldMapping));

				uriVariables.put("channelId", channelId);
				uriVariables.put("query", query);

				PagedModel<?, IndividualTransformation> pagedModel = get(
					faroProject, Rels.ACCOUNTS,
					new ParameterizedTypeReference
						<EntityModelPagedModel<IndividualTransformation>>() {
					},
					uriVariables);

				Results<IndividualTransformation> results =
					pagedModel.getResults();

				List<IndividualTransformation> individualTransformations =
					results.getItems();

				return new Results<>(
					TransformUtil.transform(
						individualTransformations,
						individualTransformation -> {
							Map<String, Object> terms =
								individualTransformation.getTerms();

							List<Object> objects = new ArrayList<>(
								terms.values());

							objects.get(0);

							return objects.get(0);
						}),
					results.getTotal());
			}
		}

		return null;
	}

	@Override
	public Results<Individual> getAccountIndividuals(
		FaroProject faroProject, String accountId, String channelId,
		String query, String rangeEnd, Integer rangeKey, String rangeStart,
		int cur, int delta, String sortString) {

		Map<String, Object> uriVariables = getUriVariables(
			faroProject, cur, delta, null);

		if (Validator.isNotNull(channelId)) {
			uriVariables.put("channelId", channelId);
		}

		uriVariables.put("id", accountId);

		if (Validator.isNotNull(query)) {
			uriVariables.put("query", query);
		}

		if (Validator.isNotNull(rangeEnd)) {
			uriVariables.put("rangeEnd", rangeEnd);
		}

		if (rangeKey != null) {
			uriVariables.put("rangeKey", rangeKey);
		}

		if (Validator.isNotNull(rangeStart)) {
			uriVariables.put("rangeStart", rangeStart);
		}

		if (Validator.isNotNull(sortString)) {
			uriVariables.put(
				"sort",
				Arrays.asList(
					StringUtil.replace(
						sortString, CharPool.COLON, CharPool.COMMA)));
		}

		PagedModel<?, Individual> pagedModel = get(
			faroProject, Rels.ACCOUNT_INDIVIDUALS,
			new ParameterizedTypeReference
				<EntityModelPagedModel<Individual>>() {
			},
			uriVariables);

		return pagedModel.getResults();
	}

	@Override
	public AccountLifecycle getAccountLifecycle(
			FaroProject faroProject, String id)
		throws FaroEngineClientException {

		return get(
			faroProject, Rels.ACCOUNT_LIFECYCLE, id, AccountLifecycle.class);
	}

	@Override
	public Results<Account> getAccountLifecycleAccounts(
			FaroProject faroProject, String filterString, String id,
			String query, int cur, int delta, String sortString)
		throws FaroEngineClientException {

		Map<String, Object> uriVariables = getUriVariables(
			faroProject, cur, delta, null);

		if (Validator.isNotNull(filterString)) {
			uriVariables.put("filter", filterString);
		}

		uriVariables.put("id", id);

		if (Validator.isNotNull(query)) {
			uriVariables.put("query", query);
		}

		if (Validator.isNotNull(sortString)) {
			uriVariables.put(
				"sort",
				Arrays.asList(
					StringUtil.replace(
						sortString, CharPool.COLON, CharPool.COMMA)));
		}

		PagedModel<?, Account> pagedModel = get(
			faroProject, Rels.ACCOUNT_LIFECYCLE_ACCOUNTS,
			new ParameterizedTypeReference<EntityModelPagedModel<Account>>() {
			},
			uriVariables);

		return pagedModel.getResults();
	}

	@Override
	public List<AccountLifecycleMetricDefinition>
			getAccountLifecycleMetricDefinitions(
				FaroProject faroProject, Long channelId, String source)
		throws FaroEngineClientException {

		Map<String, Object> uriVariables = getUriVariables(faroProject);

		if (Validator.isNotNull(channelId)) {
			uriVariables.put("channelId", channelId);
		}

		if (Validator.isNotNull(source)) {
			uriVariables.put("source", StringUtil.toUpperCase(source));
		}

		return get(
			faroProject, Rels.ACCOUNT_LIFECYCLE_METRICS,
			new ParameterizedTypeReference
				<List<AccountLifecycleMetricDefinition>>() {
			},
			uriVariables);
	}

	@Override
	public List<AccountLifecycleMetric> getAccountLifecycleMetrics(
			FaroProject faroProject, String country, String id, String industry)
		throws FaroEngineClientException {

		Map<String, Object> uriVariables = getUriVariables(faroProject, id);

		if (Validator.isNotNull(country)) {
			uriVariables.put("country", country);
		}

		if (Validator.isNotNull(industry)) {
			uriVariables.put("industry", industry);
		}

		return get(
			faroProject, Rels.ACCOUNT_LIFECYCLE_OVERVIEW,
			new ParameterizedTypeReference<List<AccountLifecycleMetric>>() {
			},
			uriVariables);
	}

	@Override
	public List<AccountLifecycleStageMetric> getAccountLifecycleStageMetrics(
			FaroProject faroProject, String country, String id, String industry,
			Long segmentId)
		throws FaroEngineClientException {

		Map<String, Object> uriVariables = getUriVariables(faroProject, id);

		if (Validator.isNotNull(country)) {
			uriVariables.put("country", country);
		}

		if (Validator.isNotNull(industry)) {
			uriVariables.put("industry", industry);
		}

		if (Validator.isNotNull(segmentId)) {
			uriVariables.put("segmentId", segmentId);
		}

		return get(
			faroProject, Rels.ACCOUNT_LIFECYCLE_STAGES,
			new ParameterizedTypeReference
				<List<AccountLifecycleStageMetric>>() {
			},
			uriVariables);
	}

	@Override
	public Results<AccountLifecycleStageTransition>
			getAccountLifecycleStageTransitions(
				FaroProject faroProject, String country,
				String fromAccountLifecycleStageId, String id, String industry,
				String rangeEnd, Integer rangeKey, String rangeStart,
				Long segmentId, String toAccountLifecycleStageId, int cur,
				int delta, List<OrderByField> orderByFields)
		throws FaroEngineClientException {

		Map<String, Object> uriVariables = getUriVariables(
			faroProject, cur, delta, orderByFields);

		if (Validator.isNotNull(country)) {
			uriVariables.put("country", country);
		}

		if (Validator.isNotNull(fromAccountLifecycleStageId)) {
			uriVariables.put("fromLifecycleStage", fromAccountLifecycleStageId);
		}

		uriVariables.put("id", id);

		if (Validator.isNotNull(industry)) {
			uriVariables.put("industry", industry);
		}

		if (Validator.isNotNull(rangeEnd)) {
			uriVariables.put("rangeEnd", rangeEnd);
		}

		if (rangeKey != null) {
			uriVariables.put("rangeKey", rangeKey);
		}

		if (Validator.isNotNull(rangeStart)) {
			uriVariables.put("rangeStart", rangeStart);
		}

		if (Validator.isNotNull(segmentId)) {
			uriVariables.put("segmentId", segmentId);
		}

		if (Validator.isNotNull(toAccountLifecycleStageId)) {
			uriVariables.put("toLifecycleStage", toAccountLifecycleStageId);
		}

		PagedModel<?, AccountLifecycleStageTransition> pagedModel = get(
			faroProject, Rels.ACCOUNT_LIFECYCLE_STAGE_TRANSITIONS,
			new ParameterizedTypeReference
				<EntityModelPagedModel<AccountLifecycleStageTransition>>() {
			},
			uriVariables);

		return pagedModel.getResults();
	}

	@Override
	public AccountLifecycleStatus getAccountLifecycleStatus(
			FaroProject faroProject, String accountLifecycleId, String id)
		throws FaroEngineClientException {

		Map<String, Object> uriVariables = getUriVariables(faroProject, id);

		uriVariables.put("accountLifecycleId", accountLifecycleId);

		return get(
			faroProject, Rels.ACCOUNT_LIFECYCLE_STATUS, id,
			AccountLifecycleStatus.class, uriVariables);
	}

	@Override
	public Results<AccountLifecycle> getAccountLifecycles(
			FaroProject faroProject, Long channelId,
			Boolean defaultAccountLifecycle, String externalReferenceCode,
			String query, int cur, int delta, String sortString)
		throws FaroEngineClientException {

		Map<String, Object> uriVariables = getUriVariables(
			faroProject, cur, delta, null);

		if (Validator.isNotNull(channelId)) {
			uriVariables.put("channelId", channelId);
		}

		if (defaultAccountLifecycle != null) {
			uriVariables.put(
				"defaultAccountLifecycle", defaultAccountLifecycle);
		}

		if (Validator.isNotNull(externalReferenceCode)) {
			uriVariables.put("externalReferenceCode", externalReferenceCode);
		}

		if (Validator.isNotNull(query)) {
			uriVariables.put("query", query);
		}

		if (Validator.isNotNull(sortString)) {
			uriVariables.put(
				"sort",
				Arrays.asList(
					StringUtil.replace(
						sortString, CharPool.COLON, CharPool.COMMA)));
		}

		PagedModel<?, AccountLifecycle> pagedModel = get(
			faroProject, Rels.ACCOUNT_LIFECYCLES,
			new ParameterizedTypeReference
				<EntityModelPagedModel<AccountLifecycle>>() {
			},
			uriVariables);

		return pagedModel.getResults();
	}

	@Override
	public List<AccountMetric> getAccountMetrics(
		FaroProject faroProject, String campaignId, Long channelId) {

		Map<String, Object> uriVariables = getUriVariables(faroProject);

		if (Validator.isNotNull(campaignId)) {
			uriVariables.put("campaignId", campaignId);
		}

		if (Validator.isNotNull(channelId)) {
			uriVariables.put("channelId", channelId);
		}

		return get(
			faroProject, Rels.ACCOUNTS_METRICS,
			new ParameterizedTypeReference<List<AccountMetric>>() {
			},
			uriVariables);
	}

	@Override
	public Results<AccountName> getAccountNames(
		FaroProject faroProject, String assetId, String assetTitle,
		String assetType, Boolean campaignTouched, Long channelId,
		String keywords, String rangeEnd, Integer rangeKey, String rangeStart,
		int page, int pageSize) {

		Map<String, Object> uriVariables = getUriVariables(faroProject);

		uriVariables.put("assetId", assetId);

		if (Validator.isNotNull(assetTitle)) {
			uriVariables.put("assetTitle", assetTitle);
		}

		uriVariables.put("assetType", assetType);

		if (campaignTouched != null) {
			uriVariables.put("campaignTouched", campaignTouched);
		}

		uriVariables.put("channelId", channelId);

		if (Validator.isNotNull(keywords)) {
			uriVariables.put("keywords", keywords);
		}

		uriVariables.put("page", page);
		uriVariables.put("pageSize", pageSize);

		if (Validator.isNotNull(rangeEnd)) {
			uriVariables.put("rangeEnd", rangeEnd);
		}

		if (rangeKey != null) {
			uriVariables.put("rangeKey", rangeKey);
		}

		if (Validator.isNotNull(rangeStart)) {
			uriVariables.put("rangeStart", rangeStart);
		}

		PagedModel<?, AccountName> pagedModel = get(
			faroProject, Rels.ACCOUNT_NAMES,
			new ParameterizedTypeReference
				<EntityModelPagedModel<AccountName>>() {
			},
			uriVariables);

		return pagedModel.getResults();
	}

	@Override
	public List<Metric> getAccountOverviewMetrics(
			FaroProject faroProject, Long channelId, String id)
		throws FaroEngineClientException {

		Map<String, Object> uriVariables = getUriVariables(faroProject, id);

		if (Validator.isNotNull(channelId)) {
			uriVariables.put("channelId", channelId);
		}

		return get(
			faroProject, Rels.ACCOUNT_OVERVIEW,
			new ParameterizedTypeReference<List<Metric>>() {
			},
			uriVariables);
	}

	@Override
	public Results<Account> getAccounts(
		FaroProject faroProject, String channelId, String filterString,
		String query, int cur, int delta, String sortString) {

		return getAccounts(
			faroProject, null, null, channelId, filterString, true, query, null,
			null, null, null, cur, delta, sortString);
	}

	@Override
	public Results<Account> getAccounts(
		FaroProject faroProject, String accountLifecycleId, String campaignId,
		String channelId, String filterString, boolean includeAnonymousUsers,
		String query, String rangeEnd, Integer rangeKey, String rangeStart,
		String segmentId, int cur, int delta, String sortString) {

		Map<String, Object> uriVariables = getUriVariables(
			faroProject, cur, delta, null);

		if (Validator.isNotNull(accountLifecycleId)) {
			uriVariables.put("accountLifecycleId", accountLifecycleId);
		}

		if (Validator.isNotNull(campaignId)) {
			uriVariables.put("campaignId", campaignId);
		}

		if (Validator.isNotNull(channelId)) {
			uriVariables.put("channelId", channelId);
		}

		if (Validator.isNotNull(filterString)) {
			uriVariables.put("filter", filterString);
		}

		uriVariables.put("includeAnonymousUsers", includeAnonymousUsers);

		if (Validator.isNotNull(query)) {
			uriVariables.put("query", query);
		}

		if (Validator.isNotNull(rangeEnd)) {
			uriVariables.put("rangeEnd", rangeEnd);
		}

		if (rangeKey != null) {
			uriVariables.put("rangeKey", rangeKey);
		}

		if (Validator.isNotNull(rangeStart)) {
			uriVariables.put("rangeStart", rangeStart);
		}

		if (Validator.isNotNull(segmentId)) {
			uriVariables.put("segmentId", segmentId);
		}

		if (Validator.isNotNull(sortString)) {
			uriVariables.put(
				"sort",
				Arrays.asList(
					StringUtil.replace(
						sortString, CharPool.COLON, CharPool.COMMA)));
		}

		PagedModel<?, Account> pagedModel = get(
			faroProject, Rels.ACCOUNTS,
			new ParameterizedTypeReference<EntityModelPagedModel<Account>>() {
			},
			uriVariables);

		return pagedModel.getResults();
	}

	@Override
	public List<AcquisitionParameter> getAcquisitionParameters(
		FaroProject faroProject, String channelId) {

		Map<String, Object> uriVariables = getUriVariables(faroProject);

		uriVariables.put("channelId", channelId);

		PagedModel<?, AcquisitionParameter> pagedModel = get(
			faroProject, Rels.SESSION_ACQUISITION_PROPERTIES,
			new ParameterizedTypeReference
				<EntityModelPagedModel<AcquisitionParameter>>() {
			},
			uriVariables);

		Results<AcquisitionParameter> results = pagedModel.getResults();

		return results.getItems();
	}

	@Override
	public Results<Activity> getActivities(
		FaroProject faroProject, String ownerId, String ownerType,
		String groupId, String query, Date startDate, Date endDate, int action,
		int cur, int delta, List<OrderByField> orderByFields) {

		Map<String, Object> uriVariables = getUriVariables(
			faroProject, cur, delta, orderByFields);

		FilterBuilder filterBuilder = new FilterBuilder();

		addActionFilter(filterBuilder, ActivityConstants.getActionKeys(action));

		filterBuilder.addFilter(
			"day", FilterConstants.COMPARISON_OPERATOR_GREATER_THAN_OR_EQUAL,
			getDate(startDate, false));
		filterBuilder.addFilter(
			"day", FilterConstants.COMPARISON_OPERATOR_LESS_THAN,
			getDate(endDate, true));
		filterBuilder.addFilter(
			"groupId", FilterConstants.COMPARISON_OPERATOR_EQUALS, groupId);

		addOwnerIdFilter(filterBuilder, ownerId, ownerType);

		filterBuilder.addSearchFilter(query, "object/name");

		uriVariables.put("filter", filterBuilder.build());

		PagedModel<?, Activity> pagedModel = get(
			faroProject, Rels.ACTIVITIES,
			new ParameterizedTypeReference<EntityModelPagedModel<Activity>>() {
			},
			uriVariables);

		return pagedModel.getResults();
	}

	@Override
	public List<List<Activity>> getActivitiesList(
		FaroProject faroProject, List<String> groupIds, String query,
		int action, int cur, int delta, List<OrderByField> orderByFields) {

		return bulk(
			faroProject, Rels.ACTIVITIES, HttpMethod.GET,
			new TypeReference<List<Activity>>() {
			},
			TransformUtil.transform(
				groupIds,
				groupId -> {
					Map<String, Object> uriVariables = getUriVariables(
						faroProject, cur, delta, orderByFields);

					FilterBuilder filterBuilder = new FilterBuilder();

					addActionFilter(
						filterBuilder, ActivityConstants.getActionKeys(action));

					filterBuilder.addFilter(
						"groupId", FilterConstants.COMPARISON_OPERATOR_EQUALS,
						groupId);
					filterBuilder.addSearchFilter(query, "object/name");

					uriVariables.put("filter", filterBuilder.build());

					return uriVariables;
				}));
	}

	@Override
	public Activity getActivity(FaroProject faroProject, String id)
		throws FaroEngineClientException {

		return get(faroProject, Rels.ACTIVITY, id, Activity.class);
	}

	@Override
	public Results<ActivityAggregation> getActivityAggregations(
		FaroProject faroProject, String channelId, String ownerId,
		String ownerType, String rangeEnd, String rangeStart, String interval,
		int delta) {

		Map<String, Object> uriVariables = getUriVariables(
			faroProject, 1, delta, null);

		uriVariables.put("apply", getGroupBy("day", interval));

		FilterBuilder filterBuilder = new FilterBuilder();

		filterBuilder.addFilter(
			"channelId", FilterConstants.COMPARISON_OPERATOR_EQUALS,
			Long.valueOf(channelId));

		addActionFilter(
			filterBuilder,
			ActivityConstants.getActionKeys(ActivityConstants.ACTION_ANY));

		addOwnerIdFilter(filterBuilder, ownerId, ownerType);

		uriVariables.put("filter", filterBuilder.build());

		if (delta > 0) {
			uriVariables.put("includeToday", false);
		}

		if ((rangeEnd != null) && (rangeStart != null)) {
			uriVariables.put("rangeEnd", rangeEnd);
			uriVariables.put("rangeStart", rangeStart);
		}

		PagedModel<?, ActivityAggregation> pagedModel = get(
			faroProject, Rels.ACTIVITIES,
			new ParameterizedTypeReference
				<EntityModelPagedModel<ActivityAggregation>>() {
			},
			uriVariables);

		return pagedModel.getResults();
	}

	@Override
	public Results<ActivityAsset> getActivityAssets(
		FaroProject faroProject, String query, String applicationId,
		String channelId, String eventId, String objectDefinitionName, int cur,
		int delta, List<OrderByField> orderByFields) {

		Map<String, Object> uriVariables = getUriVariables(
			faroProject, cur, delta, orderByFields);

		FilterBuilder filterBuilder = new FilterBuilder();

		filterBuilder.addFilter(
			"applicationId", FilterConstants.COMPARISON_OPERATOR_EQUALS,
			applicationId);
		filterBuilder.addFilter(
			"channelId", FilterConstants.COMPARISON_OPERATOR_EQUALS,
			Long.valueOf(channelId));
		filterBuilder.addFilter(
			"eventId", FilterConstants.COMPARISON_OPERATOR_EQUALS, eventId);
		filterBuilder.addFilter(
			"objectDefinitionName", FilterConstants.COMPARISON_OPERATOR_EQUALS,
			objectDefinitionName);
		filterBuilder.addSearchFilter(query, "assetTitle");

		uriVariables.put("filter", filterBuilder.build());

		PagedModel<?, ActivityAsset> pagedModel = get(
			faroProject, Rels.ACTIVITY_ASSETS,
			new ParameterizedTypeReference
				<EntityModelPagedModel<ActivityAsset>>() {
			},
			uriVariables);

		return pagedModel.getResults();
	}

	@Override
	public Results<ApiUsageMetric> getApiUsageMetrics(
		FaroProject faroProject, String endDateString, String startDateString) {

		PagedModel<?, ApiUsageMetric> pagedModel = get(
			faroProject, Rels.API_USAGE_METRICS,
			new ParameterizedTypeReference
				<EntityModelPagedModel<ApiUsageMetric>>() {
			},
			HashMapBuilder.<String, Object>put(
				"endDate", endDateString
			).put(
				"startDate", startDateString
			).build());

		return pagedModel.getResults();
	}

	@Override
	public Asset getAsset(FaroProject faroProject, String id)
		throws FaroEngineClientException {

		return get(faroProject, Rels.ASSET, id, Asset.class);
	}

	@Override
	public Results<AssetSummary> getAssetSummaries(
		FaroProject faroProject, String accountId, long channelId,
		String filterString, String individualId, String keywords,
		String objectType, String rangeEnd, int rangeKey, String rangeStart,
		String segmentId, String selectedMetric, int cur, int delta,
		String sortString) {

		Map<String, Object> uriVariables = getUriVariables(
			faroProject, cur, delta, null);

		if (Validator.isNotNull(accountId)) {
			uriVariables.put("accountIds", Arrays.asList(accountId));
		}

		uriVariables.put("channelId", channelId);

		if (Validator.isNotNull(filterString)) {
			uriVariables.put("filter", filterString);
		}

		if (Validator.isNotNull(individualId)) {
			uriVariables.put("individualIds", Arrays.asList(individualId));
		}

		uriVariables.put("keywords", keywords);

		if (Validator.isNotNull(objectType)) {
			uriVariables.put("objectType", objectType);
		}

		if ((rangeEnd != null) && (rangeStart != null)) {
			uriVariables.put("rangeEnd", rangeEnd);
			uriVariables.put("rangeStart", rangeStart);
		}
		else {
			uriVariables.put("rangeKey", rangeKey);
		}

		if (Validator.isNotNull(segmentId)) {
			uriVariables.put("segmentIds", Arrays.asList(segmentId));
		}

		if (Validator.isNotNull(selectedMetric)) {
			uriVariables.put("selectedMetric", selectedMetric);
		}

		uriVariables.put(
			"sort",
			Arrays.asList(
				StringUtil.replace(
					sortString, CharPool.COLON, CharPool.COMMA)));

		PagedModel<?, AssetSummary> pagedModel = get(
			faroProject, Rels.ASSET_SUMMARIES,
			new ParameterizedTypeReference
				<EntityModelPagedModel<AssetSummary>>() {
			},
			uriVariables);

		return pagedModel.getResults();
	}

	@Override
	public Results<AssetSummaryCMPProject> getAssetSummaryCMPProjects(
		FaroProject faroProject, String accountId, long channelId,
		String individualId, String keywords, String rangeEnd, int rangeKey,
		String rangeStart, String sort, int cur, int delta) {

		Map<String, Object> uriVariables = getUriVariables(
			faroProject, cur, delta, null);

		if (Validator.isNotNull(accountId)) {
			uriVariables.put("accountIds", Arrays.asList(accountId));
		}

		uriVariables.put("channelId", channelId);

		if (Validator.isNotNull(individualId)) {
			uriVariables.put("individualIds", Arrays.asList(individualId));
		}

		if (Validator.isNotNull(keywords)) {
			uriVariables.put("keywords", keywords);
		}

		if ((rangeEnd != null) && (rangeStart != null)) {
			uriVariables.put("rangeEnd", rangeEnd);
			uriVariables.put("rangeStart", rangeStart);
		}
		else {
			uriVariables.put("rangeKey", rangeKey);
		}

		if (Validator.isNotNull(sort)) {
			uriVariables.put(
				"sort",
				Arrays.asList(
					StringUtil.replace(sort, CharPool.COLON, CharPool.COMMA)));
		}

		PagedModel<?, AssetSummaryCMPProject> pagedModel = get(
			faroProject, Rels.ASSET_SUMMARY_CMP_PROJECTS,
			new ParameterizedTypeReference
				<EntityModelPagedModel<AssetSummaryCMPProject>>() {
			},
			uriVariables);

		return pagedModel.getResults();
	}

	@Override
	public Results<AssetSummaryCategory> getAssetSummaryCategories(
		FaroProject faroProject, String accountId, long channelId,
		String individualId, String keywords, String rangeEnd, int rangeKey,
		String rangeStart, String selectedMetric, String sort,
		String vocabularyId, int cur, int delta) {

		Map<String, Object> uriVariables = getUriVariables(
			faroProject, cur, delta, null);

		if (Validator.isNotNull(accountId)) {
			uriVariables.put("accountIds", Arrays.asList(accountId));
		}

		uriVariables.put("channelId", channelId);

		if (Validator.isNotNull(individualId)) {
			uriVariables.put("individualIds", Arrays.asList(individualId));
		}

		if (Validator.isNotNull(keywords)) {
			uriVariables.put("keywords", keywords);
		}

		if ((rangeEnd != null) && (rangeStart != null)) {
			uriVariables.put("rangeEnd", rangeEnd);
			uriVariables.put("rangeStart", rangeStart);
		}
		else {
			uriVariables.put("rangeKey", rangeKey);
		}

		if (Validator.isNotNull(selectedMetric)) {
			uriVariables.put("selectedMetric", selectedMetric);
		}

		if (Validator.isNotNull(sort)) {
			uriVariables.put(
				"sort",
				Arrays.asList(
					StringUtil.replace(sort, CharPool.COLON, CharPool.COMMA)));
		}

		if (Validator.isNotNull(vocabularyId)) {
			uriVariables.put("vocabularyId", vocabularyId);
		}

		PagedModel<?, AssetSummaryCategory> pagedModel = get(
			faroProject, Rels.ASSET_SUMMARY_CATEGORIES,
			new ParameterizedTypeReference
				<EntityModelPagedModel<AssetSummaryCategory>>() {
			},
			uriVariables);

		return pagedModel.getResults();
	}

	@Override
	public Results<AssetSummaryMimeType> getAssetSummaryMimeTypes(
		FaroProject faroProject, String accountId, long channelId,
		String individualId, String rangeEnd, int rangeKey, String rangeStart,
		int cur, int delta) {

		Map<String, Object> uriVariables = getUriVariables(
			faroProject, cur, delta, null);

		if (Validator.isNotNull(accountId)) {
			uriVariables.put("accountIds", Arrays.asList(accountId));
		}

		uriVariables.put("channelId", channelId);

		if (Validator.isNotNull(individualId)) {
			uriVariables.put("individualIds", Arrays.asList(individualId));
		}

		if ((rangeEnd != null) && (rangeStart != null)) {
			uriVariables.put("rangeEnd", rangeEnd);
			uriVariables.put("rangeStart", rangeStart);
		}
		else {
			uriVariables.put("rangeKey", rangeKey);
		}

		PagedModel<?, AssetSummaryMimeType> pagedModel = get(
			faroProject, Rels.ASSET_SUMMARY_MIME_TYPES,
			new ParameterizedTypeReference
				<EntityModelPagedModel<AssetSummaryMimeType>>() {
			},
			uriVariables);

		return pagedModel.getResults();
	}

	@Override
	public Results<AssetSummaryTag> getAssetSummaryTags(
		FaroProject faroProject, String accountId, long channelId,
		String individualId, String keywords, String rangeEnd, int rangeKey,
		String rangeStart, String selectedMetric, String sort, int cur,
		int delta) {

		Map<String, Object> uriVariables = getUriVariables(
			faroProject, cur, delta, null);

		if (Validator.isNotNull(accountId)) {
			uriVariables.put("accountIds", Arrays.asList(accountId));
		}

		uriVariables.put("channelId", channelId);

		if (Validator.isNotNull(individualId)) {
			uriVariables.put("individualIds", Arrays.asList(individualId));
		}

		if (Validator.isNotNull(keywords)) {
			uriVariables.put("keywords", keywords);
		}

		if ((rangeEnd != null) && (rangeStart != null)) {
			uriVariables.put("rangeEnd", rangeEnd);
			uriVariables.put("rangeStart", rangeStart);
		}
		else {
			uriVariables.put("rangeKey", rangeKey);
		}

		if (Validator.isNotNull(selectedMetric)) {
			uriVariables.put("selectedMetric", selectedMetric);
		}

		if (Validator.isNotNull(sort)) {
			uriVariables.put(
				"sort",
				Arrays.asList(
					StringUtil.replace(sort, CharPool.COLON, CharPool.COMMA)));
		}

		PagedModel<?, AssetSummaryTag> pagedModel = get(
			faroProject, Rels.ASSET_SUMMARY_TAGS,
			new ParameterizedTypeReference
				<EntityModelPagedModel<AssetSummaryTag>>() {
			},
			uriVariables);

		return pagedModel.getResults();
	}

	@Override
	public Results<AssetSummaryType> getAssetSummaryTypes(
		FaroProject faroProject, String accountId, long channelId,
		String individualId, String rangeEnd, int rangeKey, String rangeStart,
		int cur, int delta) {

		Map<String, Object> uriVariables = getUriVariables(
			faroProject, cur, delta, null);

		if (Validator.isNotNull(accountId)) {
			uriVariables.put("accountIds", Arrays.asList(accountId));
		}

		uriVariables.put("channelId", channelId);

		if (Validator.isNotNull(individualId)) {
			uriVariables.put("individualIds", Arrays.asList(individualId));
		}

		if ((rangeEnd != null) && (rangeStart != null)) {
			uriVariables.put("rangeEnd", rangeEnd);
			uriVariables.put("rangeStart", rangeStart);
		}
		else {
			uriVariables.put("rangeKey", rangeKey);
		}

		PagedModel<?, AssetSummaryType> pagedModel = get(
			faroProject, Rels.ASSET_SUMMARY_TYPES,
			new ParameterizedTypeReference
				<EntityModelPagedModel<AssetSummaryType>>() {
			},
			uriVariables);

		return pagedModel.getResults();
	}

	@Override
	public Results<AssetSummaryVocabulary> getAssetSummaryVocabularies(
		FaroProject faroProject, String accountId, long channelId,
		String individualId, String keywords, String rangeEnd, int rangeKey,
		String rangeStart, String sort, int cur, int delta) {

		Map<String, Object> uriVariables = getUriVariables(
			faroProject, cur, delta, null);

		if (Validator.isNotNull(accountId)) {
			uriVariables.put("accountIds", Arrays.asList(accountId));
		}

		uriVariables.put("channelId", channelId);

		if (Validator.isNotNull(individualId)) {
			uriVariables.put("individualIds", Arrays.asList(individualId));
		}

		if (Validator.isNotNull(keywords)) {
			uriVariables.put("keywords", keywords);
		}

		if ((rangeEnd != null) && (rangeStart != null)) {
			uriVariables.put("rangeEnd", rangeEnd);
			uriVariables.put("rangeStart", rangeStart);
		}
		else {
			uriVariables.put("rangeKey", rangeKey);
		}

		if (Validator.isNotNull(sort)) {
			uriVariables.put(
				"sort",
				Arrays.asList(
					StringUtil.replace(sort, CharPool.COLON, CharPool.COMMA)));
		}

		PagedModel<?, AssetSummaryVocabulary> pagedModel = get(
			faroProject, Rels.ASSET_SUMMARY_VOCABULARIES,
			new ParameterizedTypeReference
				<EntityModelPagedModel<AssetSummaryVocabulary>>() {
			},
			uriVariables);

		return pagedModel.getResults();
	}

	@Override
	public Results<Asset> getAssets(
		FaroProject faroProject, String dataSourceId, String query, int action,
		String assetType, int cur, int delta,
		List<OrderByField> orderByFields) {

		Map<String, Object> uriVariables = getUriVariables(
			faroProject, cur, delta, orderByFields);

		FilterBuilder filterBuilder = new FilterBuilder();

		for (String actionAssetType : AssetConstants.getTypes(action)) {
			filterBuilder.addFilter(
				"assetType", FilterConstants.COMPARISON_OPERATOR_EQUALS,
				actionAssetType, false);
		}

		if (StringUtil.equals(assetType, AssetConstants.TYPE_ASSET)) {
			filterBuilder.addFilter(
				"assetType", FilterConstants.COMPARISON_OPERATOR_NOT_EQUALS,
				Asset.AssetType.Page.name());
		}
		else {
			filterBuilder.addFilter(
				"assetType", FilterConstants.COMPARISON_OPERATOR_EQUALS,
				assetType);
		}

		filterBuilder.addFilter(
			"dataSourceId", FilterConstants.COMPARISON_OPERATOR_EQUALS,
			dataSourceId);
		filterBuilder.addSearchFilter(query, "name");

		uriVariables.put("filter", filterBuilder.build());

		PagedModel<?, Asset> pagedModel = get(
			faroProject, Rels.ASSETS,
			new ParameterizedTypeReference<EntityModelPagedModel<Asset>>() {
			},
			uriVariables);

		return pagedModel.getResults();
	}

	@Override
	public DataSource getAvailableTokenDataSource(FaroProject faroProject)
		throws FaroEngineClientException {

		Map<String, Object> uriVariables = getUriVariables(faroProject);

		FilterBuilder filterBuilder = new FilterBuilder();

		filterBuilder.addFilter(
			"credentials/type", FilterConstants.COMPARISON_OPERATOR_EQUALS,
			TokenCredentials.TYPE);
		filterBuilder.addBlankFilter(
			"url", FilterConstants.COMPARISON_OPERATOR_EQUALS, null);

		uriVariables.put("filter", filterBuilder.build());

		PagedModel<?, DataSource> pagedModel = get(
			faroProject, Rels.DATA_SOURCES,
			new ParameterizedTypeReference
				<EntityModelPagedModel<DataSource>>() {
			},
			uriVariables);

		Results<DataSource> results = pagedModel.getResults();

		List<DataSource> dataSources = results.getItems();

		if (dataSources.isEmpty()) {
			return null;
		}

		return dataSources.get(0);
	}

	@Override
	public BigQueryPrice getBigQueryPrice(FaroProject faroProject) {
		return get(
			faroProject, Rels.BIGQUERY_PRICES,
			new ParameterizedTypeReference<BigQueryPrice>() {
			},
			getUriVariables(faroProject));
	}

	@Override
	public BlockedKeyword getBlockedKeyword(
		FaroProject faroProject, String id) {

		return get(faroProject, Rels.BLOCKED_KEYWORD, id, BlockedKeyword.class);
	}

	@Override
	public Results<BlockedKeyword> getBlockedKeywords(
		FaroProject faroProject, String query, int cur, int delta,
		List<OrderByField> orderByFields) {

		Map<String, Object> uriVariables = getUriVariables(
			faroProject, cur, delta, orderByFields);

		uriVariables.put("keyword", query);

		PagedModel<?, BlockedKeyword> pagedModel = get(
			faroProject, Rels.BLOCKED_KEYWORDS,
			new ParameterizedTypeReference
				<EntityModelPagedModel<BlockedKeyword>>() {
			},
			uriVariables);

		return pagedModel.getResults();
	}

	@Override
	public Campaign getCampaign(
			FaroProject faroProject, String accountIds, long channelId,
			String id)
		throws FaroEngineClientException {

		Map<String, Object> uriVariables = getUriVariables(faroProject, id);

		if (Validator.isNotNull(accountIds)) {
			uriVariables.put("accountIds", accountIds);
		}

		uriVariables.put("channelId", channelId);

		return get(
			faroProject, Rels.CAMPAIGN, id, Campaign.class, uriVariables);
	}

	@Override
	public Results<Account> getCampaignAccounts(
			FaroProject faroProject, String accountIds,
			String accountLifecycleId, long channelId, String filterString,
			String id, String query, String rangeEnd, Integer rangeKey,
			String rangeStart, String sortString, int cur, int delta)
		throws FaroEngineClientException {

		Map<String, Object> uriVariables = getUriVariables(
			faroProject, cur, delta, null);

		if (Validator.isNotNull(accountIds)) {
			uriVariables.put("accountIds", accountIds);
		}

		if (Validator.isNotNull(accountLifecycleId)) {
			uriVariables.put("accountLifecycleId", accountLifecycleId);
		}

		uriVariables.put("channelId", channelId);

		if (Validator.isNotNull(filterString)) {
			uriVariables.put("filter", filterString);
		}

		uriVariables.put("id", id);

		if (Validator.isNotNull(query)) {
			uriVariables.put("query", query);
		}

		if (Validator.isNotNull(rangeEnd)) {
			uriVariables.put("rangeEnd", rangeEnd);
		}

		if (rangeKey != null) {
			uriVariables.put("rangeKey", rangeKey);
		}

		if (Validator.isNotNull(rangeStart)) {
			uriVariables.put("rangeStart", rangeStart);
		}

		if (Validator.isNotNull(sortString)) {
			uriVariables.put(
				"sort",
				Arrays.asList(
					StringUtil.replace(
						sortString, CharPool.COLON, CharPool.COMMA)));
		}

		PagedModel<?, Account> pagedModel = get(
			faroProject, Rels.CAMPAIGN_ACCOUNTS,
			new ParameterizedTypeReference<EntityModelPagedModel<Account>>() {
			},
			uriVariables);

		return pagedModel.getResults();
	}

	@Override
	public List<AcquisitionParameter> getCampaignAcquisitionParameters(
			FaroProject faroProject, long channelId, String id, String rangeEnd,
			Integer rangeKey, String rangeStart)
		throws FaroEngineClientException {

		Map<String, Object> uriVariables = getUriVariables(faroProject, id);

		uriVariables.put("channelId", channelId);

		if (Validator.isNotNull(rangeEnd)) {
			uriVariables.put("rangeEnd", rangeEnd);
		}

		if (rangeKey != null) {
			uriVariables.put("rangeKey", rangeKey);
		}

		if (Validator.isNotNull(rangeStart)) {
			uriVariables.put("rangeStart", rangeStart);
		}

		return get(
			faroProject, Rels.CAMPAIGN_ACQUISITION_PROPERTIES,
			new ParameterizedTypeReference<List<AcquisitionParameter>>() {
			},
			uriVariables);
	}

	@Override
	public Results<Individual> getCampaignIndividuals(
			FaroProject faroProject, String accountIds, long channelId,
			String id, String query, String rangeEnd, Integer rangeKey,
			String rangeStart, String sortString, int cur, int delta)
		throws FaroEngineClientException {

		Map<String, Object> uriVariables = getUriVariables(
			faroProject, cur, delta, null);

		if (Validator.isNotNull(accountIds)) {
			uriVariables.put("accountIds", accountIds);
		}

		uriVariables.put("channelId", channelId);
		uriVariables.put("id", id);

		if (Validator.isNotNull(query)) {
			uriVariables.put("query", query);
		}

		if (Validator.isNotNull(rangeEnd)) {
			uriVariables.put("rangeEnd", rangeEnd);
		}

		if (rangeKey != null) {
			uriVariables.put("rangeKey", rangeKey);
		}

		if (Validator.isNotNull(rangeStart)) {
			uriVariables.put("rangeStart", rangeStart);
		}

		if (Validator.isNotNull(sortString)) {
			uriVariables.put(
				"sort",
				Arrays.asList(
					StringUtil.replace(
						sortString, CharPool.COLON, CharPool.COMMA)));
		}

		PagedModel<?, Individual> pagedModel = get(
			faroProject, Rels.CAMPAIGN_INDIVIDUALS,
			new ParameterizedTypeReference
				<EntityModelPagedModel<Individual>>() {
			},
			uriVariables);

		return pagedModel.getResults();
	}

	@Override
	public List<CampaignMetric> getCampaignMetrics(
			FaroProject faroProject, String accountIds, long channelId,
			String rangeEnd, Integer rangeKey, String rangeStart,
			String selectedMetrics)
		throws FaroEngineClientException {

		Map<String, Object> uriVariables = getUriVariables(faroProject);

		if (Validator.isNotNull(accountIds)) {
			uriVariables.put("accountIds", accountIds);
		}

		uriVariables.put("channelId", channelId);

		if (Validator.isNotNull(rangeEnd)) {
			uriVariables.put("rangeEnd", rangeEnd);
		}

		if (rangeKey != null) {
			uriVariables.put("rangeKey", rangeKey);
		}

		if (Validator.isNotNull(rangeStart)) {
			uriVariables.put("rangeStart", rangeStart);
		}

		if (Validator.isNotNull(selectedMetrics)) {
			uriVariables.put("selectedMetrics", selectedMetrics);
		}

		return get(
			faroProject, Rels.CAMPAIGNS_METRICS,
			new ParameterizedTypeReference<List<CampaignMetric>>() {
			},
			uriVariables);
	}

	@Override
	public Results<CampaignName> getCampaignNames(
		FaroProject faroProject, Long channelId, String query, int cur,
		int delta) {

		Map<String, Object> uriVariables = getUriVariables(
			faroProject, cur, delta, null);

		uriVariables.put("channelId", channelId);

		if (Validator.isNotNull(query)) {
			uriVariables.put("keywords", query);
		}

		PagedModel<?, CampaignName> pagedModel = get(
			faroProject, Rels.CAMPAIGN_NAMES,
			new ParameterizedTypeReference
				<EntityModelPagedModel<CampaignName>>() {
			},
			uriVariables);

		return pagedModel.getResults();
	}

	@Override
	public Results<Campaign> getCampaigns(
		FaroProject faroProject, long channelId, String filterString,
		String query, String rangeEnd, Integer rangeKey, String rangeStart,
		String sortString, int cur, int delta) {

		Map<String, Object> uriVariables = getUriVariables(
			faroProject, cur, delta, null);

		uriVariables.put("channelId", channelId);

		if (Validator.isNotNull(filterString)) {
			uriVariables.put("filter", filterString);
		}

		if (Validator.isNotNull(query)) {
			uriVariables.put("query", query);
		}

		if (Validator.isNotNull(rangeEnd)) {
			uriVariables.put("rangeEnd", rangeEnd);
		}

		if (rangeKey != null) {
			uriVariables.put("rangeKey", rangeKey);
		}

		if (Validator.isNotNull(rangeStart)) {
			uriVariables.put("rangeStart", rangeStart);
		}

		if (Validator.isNotNull(sortString)) {
			uriVariables.put(
				"sort",
				Arrays.asList(
					StringUtil.replace(
						sortString, CharPool.COLON, CharPool.COMMA)));
		}

		PagedModel<?, Campaign> pagedModel = get(
			faroProject, Rels.CAMPAIGNS,
			new ParameterizedTypeReference<EntityModelPagedModel<Campaign>>() {
			},
			uriVariables);

		return pagedModel.getResults();
	}

	@Override
	public Results<CatalogField> getCatalogFields(
			FaroProject faroProject, String capability, String query,
			String tableName, int cur, int delta, String sortString)
		throws FaroEngineClientException {

		Map<String, Object> uriVariables = getUriVariables(
			faroProject, cur, delta, null);

		if (Validator.isNotNull(capability)) {
			uriVariables.put("capability", capability);
		}

		if (Validator.isNotNull(query)) {
			uriVariables.put("query", query);
		}

		uriVariables.put("tableName", tableName);

		if (Validator.isNotNull(sortString)) {
			uriVariables.put(
				"sort",
				Arrays.asList(
					StringUtil.replace(
						sortString, CharPool.COLON, CharPool.COMMA)));
		}

		PagedModel<?, CatalogField> pagedModel = get(
			faroProject, Rels.CATALOG_FIELDS,
			new ParameterizedTypeReference
				<EntityModelPagedModel<CatalogField>>() {
			},
			uriVariables);

		return pagedModel.getResults();
	}

	@Override
	public Channel getChannel(FaroProject faroProject, String id)
		throws FaroEngineClientException {

		Map<String, Object> uriVariables = getUriVariables(faroProject, id);

		uriVariables.put("expand", "data-sources");

		return get(faroProject, Rels.CHANNEL, id, Channel.class, uriVariables);
	}

	public Results<ChannelDataSource> getChannelDataSources(
		FaroProject faroProject, Long dataSourceId, Boolean enabled,
		String name, int cur, int delta, List<OrderByField> orderByFields) {

		Map<String, Object> uriVariables = getUriVariables(
			faroProject, cur, delta, orderByFields);

		uriVariables.put("enabled", enabled);
		uriVariables.put("id", dataSourceId);
		uriVariables.put("name", name);

		PagedModel<?, ChannelDataSource> pagedModel = get(
			faroProject, Rels.CHANNEL_DATA_SOURCES,
			new ParameterizedTypeReference
				<EntityModelPagedModel<ChannelDataSource>>() {
			},
			uriVariables);

		return pagedModel.getResults();
	}

	@Override
	public Results<Channel> getChannels(
		FaroProject faroProject, int cur, int delta, List<String> ids,
		List<OrderByField> orderByFields) {

		PagedModel<?, Channel> pagedModel = get(
			faroProject, Rels.CHANNELS,
			new ParameterizedTypeReference<EntityModelPagedModel<Channel>>() {
			},
			getUriVariables(faroProject, cur, delta, ids, orderByFields));

		return pagedModel.getResults();
	}

	@Override
	public Map<String, Object> getConnector(
		FaroProject faroProject, String providerType) {

		Map<String, Object> uriVariables = getUriVariables(faroProject);

		uriVariables.put("providerType", providerType);

		return get(
			faroProject, Rels.CONNECTOR,
			new ParameterizedTypeReference<Map<String, Object>>() {
			},
			uriVariables);
	}

	@Override
	public List<Map<String, Object>> getConnectorInputOptions(
		FaroProject faroProject, String dataSourceId, String inputKey,
		Map<String, String> inputs, String providerType) {

		Map<String, Object> uriVariables = getUriVariables(faroProject);

		uriVariables.put("inputKey", inputKey);
		uriVariables.put("providerType", providerType);

		Map<String, List<Map<String, Object>>> connectorInputOptionsMap = post(
			faroProject, Rels.CONNECTOR_INPUT_OPTIONS,
			HashMapBuilder.<String, Object>put(
				"dataSourceId",
				() -> {
					if (Validator.isNull(dataSourceId)) {
						return null;
					}

					return GetterUtil.getLong(dataSourceId);
				}
			).put(
				"inputValues", inputs
			).build(),
			new ParameterizedTypeReference
				<Map<String, List<Map<String, Object>>>>() {
			},
			uriVariables);

		return connectorInputOptionsMap.get("connectorInputOptions");
	}

	@Override
	public List<Map<String, Object>> getConnectors(FaroProject faroProject) {
		return get(
			faroProject, Rels.CONNECTORS,
			new ParameterizedTypeReference<List<Map<String, Object>>>() {
			},
			getUriVariables(faroProject));
	}

	@Override
	public long getDXPUsersCount(FaroProject faroProject, String id) {
		RestTemplate restTemplate = getRestTemplate(faroProject);

		Map<String, Object> uriVariables = getUriVariables(faroProject);

		if (!Validator.isBlank(id)) {
			uriVariables.put("dataSourceId", id);
		}

		ResponseEntity<Long> responseEntity = restTemplate.exchange(
			getTemplatedURL(faroProject, Rels.DXP_ENTITIES_USERS_COUNT),
			HttpMethod.GET, HttpEntity.EMPTY, Long.class, uriVariables);

		if (responseEntity.getBody() == null) {
			return 0L;
		}

		return responseEntity.getBody();
	}

	@Override
	public DataSource getDataSource(FaroProject faroProject, String id)
		throws FaroEngineClientException {

		return get(faroProject, Rels.DATA_SOURCE, id, DataSource.class);
	}

	@Override
	public Map<String, Object> getDataSourceAuthorizationURL(
		FaroProject faroProject, String id, String redirectURI, String state) {

		Map<String, Object> uriVariables = getUriVariables(faroProject, id);

		uriVariables.put("redirectURI", redirectURI);
		uriVariables.put("state", state);

		return get(
			faroProject, Rels.DATA_SOURCE_AUTHORIZATION_URL,
			new ParameterizedTypeReference<Map<String, Object>>() {
			},
			uriVariables);
	}

	@Override
	public List<DataSourceEntity> getDataSourceEntities(
		FaroProject faroProject, String id) {

		return get(
			faroProject, Rels.DATA_SOURCE_ENTITIES,
			new ParameterizedTypeReference<List<DataSourceEntity>>() {
			},
			getUriVariables(faroProject, id));
	}

	@Override
	public List<DataSourceEntityFilterValue> getDataSourceEntityFilterValues(
		FaroProject faroProject, String id, String entityType) {

		Map<String, Object> uriVariables = getUriVariables(faroProject, id);

		uriVariables.put("entityType", entityType);

		return get(
			faroProject, Rels.DATA_SOURCE_ENTITY_FILTER_VALUES,
			new ParameterizedTypeReference
				<List<DataSourceEntityFilterValue>>() {
			},
			uriVariables);
	}

	@Override
	public Map<String, List<DataSourceFieldCatalogEntry>>
		getDataSourceFieldCatalogEntries(
			FaroProject faroProject, String id, boolean refresh) {

		Map<String, Object> uriVariables = getUriVariables(faroProject, id);

		uriVariables.put("refresh", refresh);

		return get(
			faroProject, Rels.DATA_SOURCE_FIELDS,
			new ParameterizedTypeReference
				<Map<String, List<DataSourceFieldCatalogEntry>>>() {
			},
			uriVariables);
	}

	@Override
	public Results<DataSourceFieldCatalogEntry>
			getDataSourceFieldCatalogEntries(
				FaroProject faroProject, String entityType, String filterString,
				String id, String search, int cur, int delta, String sortString)
		throws FaroEngineClientException {

		Map<String, Object> uriVariables = getUriVariables(
			faroProject, cur, delta, null);

		uriVariables.put("entityType", entityType);

		if (Validator.isNotNull(filterString)) {
			uriVariables.put("filter", filterString);
		}

		uriVariables.put("id", id);

		if (Validator.isNotNull(search)) {
			uriVariables.put("search", search);
		}

		if (Validator.isNotNull(sortString)) {
			uriVariables.put(
				"sort",
				Arrays.asList(
					StringUtil.replace(
						sortString, CharPool.COLON, CharPool.COMMA)));
		}

		PagedModel<?, DataSourceFieldCatalogEntry> pagedModel = get(
			faroProject, Rels.DATA_SOURCE_FIELDS,
			new ParameterizedTypeReference
				<EntityModelPagedModel<DataSourceFieldCatalogEntry>>() {
			},
			uriVariables);

		return pagedModel.getResults();
	}

	@Override
	public Map<String, Object> getDataSourceInputs(
		FaroProject faroProject, String id) {

		return get(
			faroProject, Rels.DATA_SOURCE_INPUTS,
			new ParameterizedTypeReference<Map<String, Object>>() {
			},
			getUriVariables(faroProject, id));
	}

	@Override
	public long getDataSourceMetricsAccountsCount(
		FaroProject faroProject, String dataSourceId) {

		RestTemplate restTemplate = getRestTemplate(faroProject);

		Map<String, Object> uriVariables = getUriVariables(faroProject);

		uriVariables.put("dataSourceId", dataSourceId);

		ResponseEntity<Long> responseEntity = restTemplate.exchange(
			getTemplatedURL(
				faroProject, Rels.DATA_SOURCE_METRICS_ACCOUNTS_COUNT),
			HttpMethod.GET, HttpEntity.EMPTY, Long.class, uriVariables);

		if (responseEntity.getBody() == null) {
			return 0L;
		}

		return responseEntity.getBody();
	}

	@Override
	public long getDataSourceMetricsCampaignsCount(
		FaroProject faroProject, String dataSourceId) {

		RestTemplate restTemplate = getRestTemplate(faroProject);

		Map<String, Object> uriVariables = getUriVariables(faroProject);

		uriVariables.put("dataSourceId", dataSourceId);

		ResponseEntity<Long> responseEntity = restTemplate.exchange(
			getTemplatedURL(
				faroProject, Rels.DATA_SOURCE_METRICS_CAMPAIGNS_COUNT),
			HttpMethod.GET, HttpEntity.EMPTY, Long.class, uriVariables);

		if (responseEntity.getBody() == null) {
			return 0L;
		}

		return responseEntity.getBody();
	}

	@Override
	public long getDataSourceMetricsEventsCount(
		FaroProject faroProject, String dataSourceId) {

		RestTemplate restTemplate = getRestTemplate(faroProject);

		Map<String, Object> uriVariables = getUriVariables(faroProject);

		uriVariables.put("dataSourceId", dataSourceId);

		ResponseEntity<Long> responseEntity = restTemplate.exchange(
			getTemplatedURL(faroProject, Rels.DATA_SOURCE_METRICS_EVENTS_COUNT),
			HttpMethod.GET, HttpEntity.EMPTY, Long.class, uriVariables);

		if (responseEntity.getBody() == null) {
			return 0L;
		}

		return responseEntity.getBody();
	}

	@Override
	public Map<String, Object> getDataSourceMetricsImportedAccountsCounts(
		FaroProject faroProject, String dataSourceId) {

		Map<String, Object> uriVariables = getUriVariables(faroProject);

		uriVariables.put("dataSourceId", dataSourceId);

		return get(
			faroProject, Rels.DATA_SOURCE_METRICS_IMPORTED_ACCOUNTS_COUNTS,
			new ParameterizedTypeReference<Map<String, Object>>() {
			},
			uriVariables);
	}

	@Override
	public long getDataSourceMetricsUsersCount(
		FaroProject faroProject, String dataSourceId) {

		RestTemplate restTemplate = getRestTemplate(faroProject);

		Map<String, Object> uriVariables = getUriVariables(faroProject);

		uriVariables.put("dataSourceId", dataSourceId);

		ResponseEntity<Long> responseEntity = restTemplate.exchange(
			getTemplatedURL(faroProject, Rels.DATA_SOURCE_METRICS_USERS_COUNT),
			HttpMethod.GET, HttpEntity.EMPTY, Long.class, uriVariables);

		if (responseEntity.getBody() == null) {
			return 0L;
		}

		return responseEntity.getBody();
	}

	@Override
	public Map<String, DataSourceProgress> getDataSourceProgressMap(
		FaroProject faroProject, String id) {

		return get(
			faroProject, Rels.DATA_SOURCE_PROGRESS,
			new ParameterizedTypeReference<Map<String, DataSourceProgress>>() {
			},
			getUriVariables(faroProject, id));
	}

	@Override
	public Results<DataSourceUsageMetric> getDataSourceUsageMetrics(
		FaroProject faroProject, Date date) {

		PagedModel<?, DataSourceUsageMetric> pagedModel = get(
			faroProject, Rels.DATA_SOURCE_USAGE_METRICS,
			new ParameterizedTypeReference
				<EntityModelPagedModel<DataSourceUsageMetric>>() {
			},
			Collections.singletonMap("date", date));

		return pagedModel.getResults();
	}

	@Override
	public Results<DataSource> getDataSources(
		FaroProject faroProject, List<String> channelIds) {

		Map<String, Object> uriVariables = getUriVariables(faroProject);

		FilterBuilder filterBuilder = new FilterBuilder();

		if (ListUtil.isNotNull(channelIds)) {
			FilterBuilder channelIdsFilterBuilder = new FilterBuilder();

			for (String channelId : channelIds) {
				channelIdsFilterBuilder.addFilter(
					"channelId", FilterConstants.COMPARISON_OPERATOR_EQUALS,
					GetterUtil.getLong(channelId), false);
			}

			filterBuilder.addFilter(channelIdsFilterBuilder, true);
		}

		uriVariables.put("filter", filterBuilder.build());

		PagedModel<?, DataSource> pagedModel = get(
			faroProject, Rels.DATA_SOURCES,
			new ParameterizedTypeReference
				<EntityModelPagedModel<DataSource>>() {
			},
			uriVariables);

		return pagedModel.getResults();
	}

	@Override
	public List<DataSource> getDataSources(
		FaroProject faroProject, long channelId, String provideTypeExclude) {

		Map<String, Object> uriVariables = getUriVariables(faroProject);

		uriVariables.put("channelId", channelId);
		uriVariables.put("provideTypeExclude", provideTypeExclude);

		return get(
			faroProject, Rels.DATA_SOURCE_CHANNEL_CONNECTED,
			new ParameterizedTypeReference<>() {
			},
			uriVariables);
	}

	@Override
	public Results<DataSource> getDataSources(
		FaroProject faroProject, String faroEntityId, String query, String name,
		String providerType, List<String> states, int cur, int delta,
		List<OrderByField> orderByFields) {

		Map<String, Object> uriVariables = getUriVariables(
			faroProject, cur, delta, orderByFields);

		uriVariables.put("faroEntityId", faroEntityId);

		FilterBuilder filterBuilder = new FilterBuilder();

		filterBuilder.addSearchFilter(query, "name");
		filterBuilder.addFilter(
			"name", FilterConstants.COMPARISON_OPERATOR_EQUALS, name);
		filterBuilder.addFilter(
			"provider/type", FilterConstants.COMPARISON_OPERATOR_EQUALS,
			providerType);

		if (ListUtil.isNotNull(states)) {
			FilterBuilder statesFilterBuilder = new FilterBuilder();

			for (String state : states) {
				statesFilterBuilder.addFilter(
					"state", FilterConstants.COMPARISON_OPERATOR_EQUALS, state,
					false);
			}

			filterBuilder.addFilter(statesFilterBuilder, true);
		}

		uriVariables.put("filter", filterBuilder.build());

		PagedModel<?, DataSource> pagedModel = get(
			faroProject, Rels.DATA_SOURCES,
			new ParameterizedTypeReference
				<EntityModelPagedModel<DataSource>>() {
			},
			uriVariables);

		return pagedModel.getResults();
	}

	@Override
	public Long getEnrichedProfilesCount(
		FaroProject faroProject, Long channelId) {

		Map<String, Object> uriVariables = getUriVariables(faroProject);

		uriVariables.put("channelId", channelId);

		RestTemplate restTemplate = getRestTemplate(faroProject);

		ResponseEntity<Long> responseEntity = restTemplate.exchange(
			getTemplatedURL(
				faroProject, Rels.INDIVIDUALS_ENRICHED_PROFILES_COUNT),
			HttpMethod.GET, HttpEntity.EMPTY, Long.class, uriVariables);

		if (responseEntity.getBody() == null) {
			return 0L;
		}

		return responseEntity.getBody();
	}

	@Override
	public Field getField(FaroProject faroProject, String id)
		throws FaroEngineClientException {

		return get(faroProject, Rels.FIELD, id, Field.class);
	}

	@Override
	public FieldMapping getFieldMapping(
			FaroProject faroProject, String fieldName)
		throws FaroEngineClientException {

		return get(
			faroProject, Rels.FIELD_MAPPING, fieldName, FieldMapping.class);
	}

	@Override
	public FieldMapping getFieldMapping(
		FaroProject faroProject, String context, String fieldName) {

		Results<FieldMapping> results = getFieldMappings(
			faroProject, context, Collections.singletonList(fieldName), 1, 1,
			null);

		List<FieldMapping> fieldMappings = results.getItems();

		if (fieldMappings.isEmpty()) {
			return null;
		}

		return fieldMappings.get(0);
	}

	@Override
	public Results<FieldMapping> getFieldMappings(
			FaroProject faroProject, String context, List<String> fieldNames,
			int cur, int delta, List<OrderByField> orderByFields)
		throws FaroEngineClientException {

		Map<String, Object> uriVariables = getUriVariables(
			faroProject, cur, delta, orderByFields);

		FilterBuilder filterBuilder = new FilterBuilder();

		filterBuilder.addFilter(
			"context", FilterConstants.COMPARISON_OPERATOR_EQUALS, context);

		FilterBuilder fieldNameFilterBuilder = new FilterBuilder();

		for (String fieldName : fieldNames) {
			fieldNameFilterBuilder.addFilter(
				"fieldName", FilterConstants.COMPARISON_OPERATOR_EQUALS,
				fieldName, false);
		}

		filterBuilder.addFilter(fieldNameFilterBuilder, true);

		uriVariables.put("filter", filterBuilder.build());

		PagedModel<?, FieldMapping> pagedModel = get(
			faroProject, Rels.FIELD_MAPPINGS,
			new ParameterizedTypeReference
				<EntityModelPagedModel<FieldMapping>>() {
			},
			uriVariables);

		return pagedModel.getResults();
	}

	@Override
	public Results<FieldMapping> getFieldMappings(
		FaroProject faroProject, String context, String dataSourceId,
		String dataSourceFieldName) {

		Map<String, Object> uriVariables = getUriVariables(
			faroProject, 1, 10000, null);

		FilterBuilder filterBuilder = new FilterBuilder();

		filterBuilder.addFilter(
			"context", FilterConstants.COMPARISON_OPERATOR_EQUALS, context);

		if (Validator.isNull(dataSourceFieldName)) {
			filterBuilder.addNullFilter(
				"dataSourceFieldNames/" + dataSourceId,
				FilterConstants.COMPARISON_OPERATOR_NOT_EQUALS);
		}
		else {
			filterBuilder.addFilter(
				"dataSourceFieldNames/" + dataSourceId,
				FilterConstants.COMPARISON_OPERATOR_EQUALS,
				dataSourceFieldName);
		}

		uriVariables.put("filter", filterBuilder.build());

		PagedModel<?, FieldMapping> pagedModel = get(
			faroProject, Rels.FIELD_MAPPINGS,
			new ParameterizedTypeReference
				<EntityModelPagedModel<FieldMapping>>() {
			},
			uriVariables);

		return pagedModel.getResults();
	}

	@Override
	public Results<FieldMapping> getFieldMappings(
		FaroProject faroProject, String context, String displayName,
		String ownerType, String query, int cur, int delta,
		List<OrderByField> orderByFields) {

		Map<String, Object> uriVariables = getUriVariables(
			faroProject, cur, delta, orderByFields);

		FilterBuilder filterBuilder = new FilterBuilder();

		filterBuilder.addFilter(
			"context", FilterConstants.COMPARISON_OPERATOR_EQUALS, context);
		filterBuilder.addFilter(
			"displayName", FilterConstants.COMPARISON_OPERATOR_EQUALS,
			displayName);
		filterBuilder.addFilter(
			"displayName", FilterConstants.STRING_FUNCTION_CONTAINS, query);
		filterBuilder.addFilter(
			"ownerType", FilterConstants.COMPARISON_OPERATOR_EQUALS, ownerType);

		uriVariables.put("filter", filterBuilder.build());

		PagedModel<?, FieldMapping> pagedModel = get(
			faroProject, Rels.FIELD_MAPPINGS,
			new ParameterizedTypeReference
				<EntityModelPagedModel<FieldMapping>>() {
			},
			uriVariables);

		return pagedModel.getResults();
	}

	@Override
	public List<String> getFieldNames(
		FaroProject faroProject, String label, String ownerType,
		Object values) {

		Map<String, Object> uriVariables = getUriVariables(faroProject);

		uriVariables.put("label", label);
		uriVariables.put("ownerType", ownerType);
		uriVariables.put("values", values);

		return get(
			faroProject, Rels.FIELD_NAMES,
			new ParameterizedTypeReference<List<String>>() {
			},
			uriVariables);
	}

	@Override
	public List<List<String>> getFieldNamesList(
		FaroProject faroProject, List<String> labels, String ownerType,
		List<Object> valuesList) {

		List<Map<String, Object>> uriVariablesList = new ArrayList<>();

		for (int i = 0; i < labels.size(); i++) {
			Map<String, Object> uriVariables = getUriVariables(faroProject);

			uriVariables.put("label", labels.get(i));
			uriVariables.put("ownerType", ownerType);
			uriVariables.put("values", valuesList.get(i));

			uriVariablesList.add(uriVariables);
		}

		List<List<String>> fieldNamesList = bulk(
			faroProject, Rels.FIELD_NAMES, HttpMethod.GET,
			new TypeReference<List<String>>() {
			},
			uriVariablesList);

		Map<String, String> liferayFieldNames =
			FieldMappingConstants.getLiferayFieldNames();

		for (int i = 0; i < fieldNamesList.size(); i++) {
			List<String> fieldNames = fieldNamesList.get(i);

			String fieldName = liferayFieldNames.get(labels.get(i));

			if ((fieldName == null) || fieldNames.contains(fieldName)) {
				continue;
			}

			fieldNames.add(0, fieldName);
		}

		return fieldNamesList;
	}

	@Override
	public Results<Object> getFieldValues(
		FaroProject faroProject, Long channelId, String query,
		String fieldMappingFieldName, int cur, int delta) {

		Map<String, Object> uriVariables = getUriVariables(
			faroProject, cur, delta, null);

		FieldMapping fieldMapping = getFieldMapping(
			faroProject, fieldMappingFieldName);

		String type = null;

		if (StringUtil.equals(
				fieldMapping.getOwnerType(),
				FieldMappingConstants.OWNER_TYPE_INDIVIDUAL)) {

			type = Rels.INDIVIDUALS;
		}
		else if (StringUtil.equals(
					fieldMapping.getOwnerType(),
					FieldMappingConstants.OWNER_TYPE_ORGANIZATION)) {

			type = Rels.ORGANIZATIONS;
		}
		else {
			return new Results<>();
		}

		uriVariables.put("apply", getGroupBy(fieldMapping));

		FilterBuilder filterBuilder = new FilterBuilder();

		filterBuilder.addSearchFilter(
			query, fieldMapping.getFieldName(),
			fieldMapping.getContext() + "/?/value");

		uriVariables.put("channelId", channelId);
		uriVariables.put("filter", filterBuilder.build());

		PagedModel<?, IndividualTransformation> pagedModel = get(
			faroProject, type,
			new ParameterizedTypeReference
				<EntityModelPagedModel<IndividualTransformation>>() {
			},
			uriVariables);

		Results<IndividualTransformation> results = pagedModel.getResults();

		List<IndividualTransformation> individualTransformations =
			results.getItems();

		return new Results<>(
			TransformUtil.transform(
				individualTransformations,
				individualTransformation -> {
					Map<String, Object> terms =
						individualTransformation.getTerms();

					List<Object> objects = new ArrayList<>(terms.values());

					objects.get(0);

					return objects.get(0);
				}),
			results.getTotal());
	}

	@Override
	public Results<Field> getFields(
		FaroProject faroProject, int cur, int delta,
		List<OrderByField> orderByFields) {

		PagedModel<?, Field> pagedModel = get(
			faroProject, Rels.FIELDS,
			new ParameterizedTypeReference<EntityModelPagedModel<Field>>() {
			},
			getUriVariables(faroProject, cur, delta, orderByFields));

		return pagedModel.getResults();
	}

	@Override
	public Results<Field> getFields(
		FaroProject faroProject, String context, String name, int cur,
		int delta, List<OrderByField> orderByFields) {

		Map<String, Object> uriVariables = getUriVariables(
			faroProject, cur, delta, orderByFields);

		FilterBuilder filterBuilder = new FilterBuilder();

		filterBuilder.addFilter(
			"context", FilterConstants.COMPARISON_OPERATOR_EQUALS, context);
		filterBuilder.addFilter(
			"name", FilterConstants.COMPARISON_OPERATOR_EQUALS, name);

		uriVariables.put("filter", filterBuilder.build());

		PagedModel<?, Field> pagedModel = get(
			faroProject, Rels.FIELDS,
			new ParameterizedTypeReference<EntityModelPagedModel<Field>>() {
			},
			uriVariables);

		return pagedModel.getResults();
	}

	@Override
	public Results<Field> getFields(
		FaroProject faroProject, String context, String name, String ownerId,
		String ownerType, Date startDate, Date endDate, int interval,
		List<OrderByField> orderByFields) {

		Map<String, Object> uriVariables = getUriVariables(
			faroProject, 1, 10000, orderByFields);

		FilterBuilder filterBuilder = new FilterBuilder();

		filterBuilder.addFilter(
			"context", FilterConstants.COMPARISON_OPERATOR_EQUALS, context);
		filterBuilder.addFilter(
			"dateModified",
			FilterConstants.COMPARISON_OPERATOR_GREATER_THAN_OR_EQUAL,
			getDate(startDate, false));
		filterBuilder.addFilter(
			"dateModified",
			FilterConstants.COMPARISON_OPERATOR_LESS_THAN_OR_EQUAL,
			getDate(endDate, true));
		filterBuilder.addFilter(
			"name", FilterConstants.COMPARISON_OPERATOR_EQUALS, name);
		filterBuilder.addFilter(
			"ownerId", FilterConstants.COMPARISON_OPERATOR_EQUALS, ownerId);
		filterBuilder.addFilter(
			"ownerType", FilterConstants.COMPARISON_OPERATOR_EQUALS, ownerType);

		uriVariables.put("filter", filterBuilder.build());

		PagedModel<?, Field> pagedModel = get(
			faroProject, Rels.FIELDS,
			new ParameterizedTypeReference<EntityModelPagedModel<Field>>() {
			},
			uriVariables);

		return pagedModel.getResults();
	}

	@Override
	public List<List<Field>> getFieldsList(
		FaroProject faroProject, String context, List<String> names, int cur,
		int delta, List<OrderByField> orderByFields) {

		List<Map<String, Object>> uriVariablesList = new ArrayList<>();

		for (String name : names) {
			Map<String, Object> uriVariables = getUriVariables(
				faroProject, cur, delta, orderByFields);

			FilterBuilder filterBuilder = new FilterBuilder();

			filterBuilder.addFilter(
				"context", FilterConstants.COMPARISON_OPERATOR_EQUALS, context);
			filterBuilder.addFilter(
				"name", FilterConstants.COMPARISON_OPERATOR_EQUALS, name);

			uriVariables.put("filter", filterBuilder.build());

			uriVariablesList.add(uriVariables);
		}

		return bulk(
			faroProject, Rels.FIELDS, HttpMethod.GET,
			new TypeReference<List<Field>>() {
			},
			uriVariablesList);
	}

	@Override
	public long getIdentitiesCount(FaroProject faroProject) {
		RestTemplate restTemplate = getRestTemplate(faroProject);

		ResponseEntity<Long> responseEntity = restTemplate.exchange(
			getTemplatedURL(faroProject, Rels.IDENTITIES_COUNT), HttpMethod.GET,
			HttpEntity.EMPTY, Long.class, getUriVariables(faroProject));

		if (Validator.isNotNull(responseEntity.getBody())) {
			return responseEntity.getBody();
		}

		return 0L;
	}

	@Override
	public Map<String, Object> getImportedAccountsRequest(
		FaroProject faroProject, String dataSourceId, String requestId) {

		Map<String, Object> uriVariables = getUriVariables(faroProject);

		uriVariables.put("dataSourceId", dataSourceId);
		uriVariables.put("requestId", requestId);

		return get(
			faroProject, Rels.IMPORTED_ACCOUNTS_REQUEST,
			new ParameterizedTypeReference<Map<String, Object>>() {
			},
			uriVariables);
	}

	@Override
	public Individual getIndividual(
			FaroProject faroProject, String id, String channelId)
		throws FaroEngineClientException {

		Map<String, Object> uriVariables = getUriVariables(faroProject, id);

		if (Validator.isNotNull(channelId)) {
			uriVariables.put("channelId", channelId);
		}

		return get(
			faroProject, Rels.INDIVIDUAL, id, Individual.class, uriVariables);
	}

	@Override
	public List<FieldMapping> getIndividualAttributes(
		FaroProject faroProject, String displayName) {

		Map<String, Object> uriVariables = getUriVariables(faroProject);

		if (Validator.isNotNull(displayName)) {
			uriVariables.put("displayName", displayName);
		}

		PagedModel<?, FieldMapping> pagedModel = get(
			faroProject, Rels.DEFINITIONS_INDIVIDUAL_ATTRIBUTES,
			new ParameterizedTypeReference
				<EntityModelPagedModel<FieldMapping>>() {
			},
			uriVariables);

		Results<FieldMapping> results = pagedModel.getResults();

		return results.getItems();
	}

	@Override
	public Results<IndividualSegment> getIndividualIndividualSegments(
		FaroProject faroProject, String channelId,
		List<String> excludedChannelIds, String individualId, String query,
		String status, int cur, int delta, List<OrderByField> orderByFields) {

		Map<String, Object> uriVariables = getUriVariables(
			faroProject, cur, delta, orderByFields,
			FilterConstants.FIELD_NAME_CONTEXT_INDIVIDUAL_SEGMENT);

		uriVariables.put("expand", "active-membership");

		FilterBuilder filterBuilder = new FilterBuilder();

		if (Validator.isNotNull(channelId)) {
			filterBuilder.addFilter(
				"channelId", FilterConstants.COMPARISON_OPERATOR_EQUALS,
				Long.valueOf(channelId));
		}

		for (String excludedChannelId : excludedChannelIds) {
			filterBuilder.addFilter(
				"channelId", FilterConstants.COMPARISON_OPERATOR_NOT_EQUALS,
				GetterUtil.getLong(excludedChannelId));
		}

		filterBuilder.addFilter(
			"name", FilterConstants.STRING_FUNCTION_CONTAINS, query);
		filterBuilder.addFilter(
			"status", FilterConstants.COMPARISON_OPERATOR_EQUALS, status);

		uriVariables.put("filter", filterBuilder.build());

		uriVariables.put("id", individualId);

		PagedModel<?, IndividualSegment> pagedModel = get(
			faroProject, Rels.INDIVIDUAL_INDIVIDUAL_SEGMENTS,
			new ParameterizedTypeReference
				<EntityModelPagedModel<IndividualSegment>>() {
			},
			uriVariables);

		return pagedModel.getResults();
	}

	@Override
	public Results<IndividualSegment> getIndividualIndividualSegments(
		FaroProject faroProject, String channelId, String individualId,
		String query, String status, int cur, int delta,
		List<OrderByField> orderByFields) {

		return getIndividualIndividualSegments(
			faroProject, channelId, Collections.emptyList(), individualId,
			query, status, cur, delta, orderByFields);
	}

	@Override
	public IndividualSegment getIndividualSegment(
			FaroProject faroProject, String id,
			boolean includeReferencedObjects)
		throws FaroEngineClientException {

		Map<String, Object> uriVariables = getUriVariables(faroProject, id);

		if (includeReferencedObjects) {
			uriVariables.put("expand", "referenced-objects");
		}

		return get(
			faroProject, Rels.INDIVIDUAL_SEGMENT, id, IndividualSegment.class,
			uriVariables);
	}

	@Override
	public IndividualSegmentMembership getIndividualSegmentMembership(
		FaroProject faroProject, String individualSegmentId,
		String individualId) {

		Map<String, Object> uriVariables = getUriVariables(
			faroProject, individualSegmentId);

		uriVariables.put("individualId", individualId);

		return get(
			faroProject, Rels.INDIVIDUAL_SEGMENT_MEMBERSHIP,
			new ParameterizedTypeReference<IndividualSegmentMembership>() {
			},
			uriVariables);
	}

	@Override
	public Results<IndividualSegmentMembershipChangeAggregation>
		getIndividualSegmentMembershipChangeAggregations(
			FaroProject faroProject, String individualSegmentId,
			String interval, int delta) {

		Map<String, Object> uriVariables = getUriVariables(
			faroProject, 1, delta + 1, null);

		uriVariables.put("apply", getGroupBy("dateChanged", interval));
		uriVariables.put("id", individualSegmentId);

		PagedModel<?, IndividualSegmentMembershipChangeAggregation> pagedModel =
			get(
				faroProject, Rels.INDIVIDUAL_SEGMENT_MEMBERSHIP_CHANGES,
				new ParameterizedTypeReference
					<EntityModelPagedModel
						<IndividualSegmentMembershipChangeAggregation>>() {
				},
				uriVariables);

		return pagedModel.getResults();
	}

	@Override
	public Results<IndividualSegmentMembershipChange>
		getIndividualSegmentMembershipChanges(
			FaroProject faroProject, String individualSegmentId, String query,
			Date startDate, Date endDate, int cur, int delta,
			List<OrderByField> orderByFields) {

		Map<String, Object> uriVariables = getUriVariables(
			faroProject, cur, delta, orderByFields,
			FilterConstants.FIELD_NAME_CONTEXT_INDIVIDUAL);

		uriVariables.put("expand", "account-names");

		FilterBuilder filterBuilder = new FilterBuilder();

		filterBuilder.addFilter(
			"dateChanged",
			FilterConstants.COMPARISON_OPERATOR_GREATER_THAN_OR_EQUAL,
			getDate(startDate, false));
		filterBuilder.addFilter(
			"dateChanged", FilterConstants.COMPARISON_OPERATOR_LESS_THAN,
			getDate(endDate, true));
		filterBuilder.addSearchFilter(
			query, Arrays.asList("individualEmail", "individualName"), null);

		uriVariables.put("filter", filterBuilder.build());

		uriVariables.put("id", individualSegmentId);

		PagedModel<?, IndividualSegmentMembershipChange> pagedModel = get(
			faroProject, Rels.INDIVIDUAL_SEGMENT_MEMBERSHIP_CHANGES,
			new ParameterizedTypeReference
				<EntityModelPagedModel<IndividualSegmentMembershipChange>>() {
			},
			uriVariables);

		return pagedModel.getResults();
	}

	@Override
	public Results<IndividualSegmentMembership> getIndividualSegmentMemberships(
		FaroProject faroProject, String individualSegmentId, int cur, int delta,
		List<OrderByField> orderByFields) {

		Map<String, Object> uriVariables = getUriVariables(
			faroProject, cur, delta, orderByFields,
			FilterConstants.FIELD_NAME_CONTEXT_INDIVIDUAL);

		uriVariables.put("id", individualSegmentId);

		PagedModel<?, IndividualSegmentMembership> pagedModel = get(
			faroProject, Rels.INDIVIDUAL_SEGMENT_MEMBERSHIPS,
			new ParameterizedTypeReference
				<EntityModelPagedModel<IndividualSegmentMembership>>() {
			},
			uriVariables);

		return pagedModel.getResults();
	}

	@Override
	public Results<IndividualSegment> getIndividualSegments(
		FaroProject faroProject, String channelId, String dataSourceId,
		String query, List<String> fields, String name,
		List<String> segmentCategories, List<String> segmentTypes, String state,
		String status, int cur, int delta, List<OrderByField> orderByFields) {

		PagedModel<?, IndividualSegment> pagedModel = null;

		Map<String, Object> uriVariables = getUriVariables(
			faroProject, cur, delta, orderByFields,
			FilterConstants.FIELD_NAME_CONTEXT_INDIVIDUAL_SEGMENT);

		FilterBuilder filterBuilder = new FilterBuilder();

		filterBuilder.addFilter(
			"name", FilterConstants.COMPARISON_OPERATOR_EQUALS, name);

		if (channelId == null) {
			filterBuilder.addNullFilter(
				"channelId", FilterConstants.COMPARISON_OPERATOR_EQUALS);
		}
		else {
			filterBuilder.addFilter(
				"channelId", FilterConstants.COMPARISON_OPERATOR_EQUALS,
				Long.valueOf(channelId));
		}

		filterBuilder.addFilter(
			"state", FilterConstants.COMPARISON_OPERATOR_EQUALS, state);
		filterBuilder.addFilter(
			"status", FilterConstants.COMPARISON_OPERATOR_EQUALS, status);

		if (segmentCategories != null) {
			FilterBuilder segmentCategoryFilterBuilder = new FilterBuilder();

			for (String segmentCategory : segmentCategories) {
				segmentCategoryFilterBuilder.addFilter(
					"segmentCategory",
					FilterConstants.COMPARISON_OPERATOR_EQUALS, segmentCategory,
					false);
			}

			filterBuilder.addFilter(segmentCategoryFilterBuilder.build());
		}

		if (segmentTypes != null) {
			FilterBuilder segmentTypeFilterBuilder = new FilterBuilder();

			for (String segmentType : segmentTypes) {
				segmentTypeFilterBuilder.addFilter(
					"type", FilterConstants.COMPARISON_OPERATOR_EQUALS,
					segmentType, false);
			}

			filterBuilder.addFilter(segmentTypeFilterBuilder.build());
		}

		filterBuilder.addSearchFilter(query, fields, null, true);

		uriVariables.put("filter", filterBuilder.build());

		if (Validator.isNotNull(dataSourceId)) {
			uriVariables.put("dataSourceId", dataSourceId);

			pagedModel = get(
				faroProject, Rels.PREVIEW_DISABLED_SEGMENTS,
				new ParameterizedTypeReference
					<EntityModelPagedModel<IndividualSegment>>() {
				},
				uriVariables);
		}
		else {
			pagedModel = get(
				faroProject, Rels.INDIVIDUAL_SEGMENTS,
				new ParameterizedTypeReference
					<EntityModelPagedModel<IndividualSegment>>() {
				},
				uriVariables);
		}

		return pagedModel.getResults();
	}

	@Override
	public Results<IndividualTransformation> getIndividualTransformations(
		FaroProject faroProject, String individualSegmentId, String query,
		List<String> fields, String fieldMappingFieldName, int cur, int delta,
		List<OrderByField> orderByFields) {

		Map<String, Object> uriVariables = getUriVariables(
			faroProject, cur, delta, orderByFields);

		FieldMapping fieldMapping = getFieldMapping(
			faroProject, fieldMappingFieldName);

		uriVariables.put("apply", getGroupBy(fieldMapping));

		FilterBuilder filterBuilder = new FilterBuilder();

		if (Objects.equals(
				fieldMapping.getFieldType(), FieldMappingConstants.TYPE_TEXT)) {

			filterBuilder.addBlankFilter(
				fieldMapping.getFieldName(),
				FilterConstants.COMPARISON_OPERATOR_NOT_EQUALS,
				FilterConstants.FIELD_NAME_CONTEXT_INDIVIDUAL);
		}

		filterBuilder.addSearchFilter(
			query, fields, FilterConstants.FIELD_NAME_CONTEXT_INDIVIDUAL);

		uriVariables.put("filter", filterBuilder.build());

		uriVariables.put("id", individualSegmentId);

		PagedModel<?, IndividualTransformation> pagedModel = get(
			faroProject, Rels.INDIVIDUAL_SEGMENT_INDIVIDUALS,
			new ParameterizedTypeReference
				<EntityModelPagedModel<IndividualTransformation>>() {
			},
			uriVariables);

		return pagedModel.getResults();
	}

	@Override
	public Results<Individual> getIndividuals(
		FaroProject faroProject, FilterBuilder filterBuilder,
		boolean includeAnonymousUsers, int cur, int delta,
		List<OrderByField> orderByFields) {

		Map<String, Object> uriVariables = getUriVariables(
			faroProject, cur, delta, orderByFields,
			FilterConstants.FIELD_NAME_CONTEXT_INDIVIDUAL);

		uriVariables.put("filter", filterBuilder.build());
		uriVariables.put("includeAnonymousUsers", includeAnonymousUsers);

		PagedModel<?, Individual> pagedModel = get(
			faroProject, Rels.INDIVIDUALS,
			new ParameterizedTypeReference
				<EntityModelPagedModel<Individual>>() {
			},
			uriVariables);

		return pagedModel.getResults();
	}

	@Override
	public Results<Individual> getIndividuals(
		FaroProject faroProject, String dataSourceId,
		boolean includeAnonymousUsers, int cur, int delta,
		List<OrderByField> orderByFields) {

		Map<String, Object> uriVariables = getUriVariables(
			faroProject, cur, delta, orderByFields,
			FilterConstants.FIELD_NAME_CONTEXT_INDIVIDUAL);

		uriVariables.put(
			"filter",
			FilterUtil.getFilter(
				"dataSourceId", FilterConstants.COMPARISON_OPERATOR_EQUALS,
				dataSourceId));
		uriVariables.put("includeAnonymousUsers", includeAnonymousUsers);

		PagedModel<?, Individual> pagedModel = get(
			faroProject, Rels.INDIVIDUALS,
			new ParameterizedTypeReference
				<EntityModelPagedModel<Individual>>() {
			},
			uriVariables);

		return pagedModel.getResults();
	}

	@Override
	public Results<Individual> getIndividuals(
		FaroProject faroProject, String accountId, List<String> accountTypes,
		String activityStatus, String campaignId, String channelId,
		List<String> countries, String dataSourceId, List<String> fields,
		String filterString, boolean includeAnonymousUsers,
		String individualSegmentId, List<String> individualTypes,
		String interestName, String notIndividualSegmentId, String query,
		String rangeEnd, Integer rangeKey, String rangeStart, int cur,
		int delta, List<OrderByField> orderByFields) {

		Map<String, Object> uriVariables = getUriVariables(
			faroProject, cur, delta, orderByFields,
			FilterConstants.FIELD_NAME_CONTEXT_INDIVIDUAL);

		if (Validator.isNotNull(accountId)) {
			uriVariables.put("accountId", accountId);
		}

		if (accountTypes != null) {
			uriVariables.put(
				"accountTypes", String.join(StringPool.COMMA, accountTypes));
		}

		if (Validator.isNotNull(activityStatus)) {
			uriVariables.put("activityStatus", activityStatus);
		}

		if (Validator.isNotNull(campaignId)) {
			uriVariables.put("campaignId", campaignId);
		}

		if (Validator.isNotNull(channelId)) {
			uriVariables.put("channelId", channelId);
		}

		if (ListUtil.isNotEmpty(countries)) {
			uriVariables.put("countries", countries);
		}

		if (Validator.isNotNull(dataSourceId)) {
			uriVariables.put("dataSourceId", dataSourceId);
		}

		if (Validator.isNotNull(filterString)) {
			uriVariables.put("filter", filterString);
		}

		uriVariables.put("includeAnonymousUsers", includeAnonymousUsers);

		if (Validator.isNotNull(individualSegmentId)) {
			uriVariables.put("segmentId", individualSegmentId);
		}

		if (individualTypes != null) {
			uriVariables.put(
				"individualTypes",
				String.join(StringPool.COMMA, individualTypes));
		}

		if (Validator.isNotNull(interestName)) {
			uriVariables.put("interestName", interestName);
		}

		if (Validator.isNotNull(notIndividualSegmentId)) {
			uriVariables.put("notSegmentId", notIndividualSegmentId);
		}

		if (Validator.isNotNull(query)) {
			uriVariables.put("query", query);
		}

		if (Validator.isNotNull(rangeEnd)) {
			uriVariables.put("rangeEnd", rangeEnd);
		}

		if (rangeKey != null) {
			uriVariables.put("rangeKey", rangeKey);
		}

		if (Validator.isNotNull(rangeStart)) {
			uriVariables.put("rangeStart", rangeStart);
		}

		PagedModel<?, Individual> pagedModel = get(
			faroProject, Rels.INDIVIDUALS,
			new ParameterizedTypeReference
				<EntityModelPagedModel<Individual>>() {
			},
			uriVariables);

		return pagedModel.getResults();
	}

	@Override
	public Results<Individual> getIndividualsByIndividualSegment(
		FaroProject faroProject, String individualSegmentId, String query,
		List<String> fields, FilterBuilder filterBuilder,
		boolean includeAnonymousUsers, int cur, int delta,
		List<OrderByField> orderByFields) {

		Map<String, Object> uriVariables = getUriVariables(
			faroProject, cur, delta, orderByFields,
			FilterConstants.FIELD_NAME_CONTEXT_INDIVIDUAL);

		if (filterBuilder == null) {
			filterBuilder = new FilterBuilder();
		}

		filterBuilder.addSearchFilter(
			query, fields, FilterConstants.FIELD_NAME_CONTEXT_INDIVIDUAL);

		uriVariables.put("filter", filterBuilder.build());

		uriVariables.put("id", individualSegmentId);
		uriVariables.put("includeAnonymousUsers", includeAnonymousUsers);

		PagedModel<?, Individual> pagedModel = get(
			faroProject, Rels.INDIVIDUAL_SEGMENT_INDIVIDUALS,
			new ParameterizedTypeReference
				<EntityModelPagedModel<Individual>>() {
			},
			uriVariables);

		return pagedModel.getResults();
	}

	@Override
	public Results<Individual> getIndividualsByIndividualSegment(
		FaroProject faroProject, String individualSegmentId,
		String filterString, String query, List<String> fields,
		boolean includeAnonymousUsers, int cur, int delta,
		List<OrderByField> orderByFields) {

		Map<String, Object> uriVariables = getUriVariables(
			faroProject, cur, delta, orderByFields,
			FilterConstants.FIELD_NAME_CONTEXT_INDIVIDUAL);

		FilterBuilder filterBuilder = new FilterBuilder();

		filterBuilder.addFilter(filterString);
		filterBuilder.addSearchFilter(
			query, fields, FilterConstants.FIELD_NAME_CONTEXT_INDIVIDUAL);

		uriVariables.put("filter", filterBuilder.build());

		uriVariables.put("id", individualSegmentId);
		uriVariables.put("includeAnonymousUsers", includeAnonymousUsers);

		PagedModel<?, Individual> pagedModel = get(
			faroProject, Rels.INDIVIDUAL_SEGMENT_INDIVIDUALS,
			new ParameterizedTypeReference
				<EntityModelPagedModel<Individual>>() {
			},
			uriVariables);

		return pagedModel.getResults();
	}

	@Override
	public long getIndividualsCreatedBetweenCount(
		FaroProject faroProject, Date endDate, Date startDate) {

		Map<String, Object> uriVariables = getUriVariables(faroProject);

		uriVariables.put("endDate", endDate);
		uriVariables.put("startDate", startDate);

		RestTemplate restTemplate = getRestTemplate(faroProject);

		ResponseEntity<Long> responseEntity = restTemplate.exchange(
			getTemplatedURL(
				faroProject, Rels.INDIVIDUALS_CREATED_BETWEEN_COUNT),
			HttpMethod.GET, HttpEntity.EMPTY, Long.class, uriVariables);

		if (responseEntity.getBody() == null) {
			return 0L;
		}

		return responseEntity.getBody();
	}

	@Override
	public long getIndividualsCreatedSinceCount(
		FaroProject faroProject, Date startDate) {

		Map<String, Object> uriVariables = getUriVariables(faroProject);

		uriVariables.put("startDate", startDate);

		RestTemplate restTemplate = getRestTemplate(faroProject);

		ResponseEntity<Long> responseEntity = restTemplate.exchange(
			getTemplatedURL(faroProject, Rels.INDIVIDUALS_CREATED_SINCE_COUNT),
			HttpMethod.GET, HttpEntity.EMPTY, Long.class, uriVariables);

		if (responseEntity.getBody() == null) {
			return 0L;
		}

		return responseEntity.getBody();
	}

	@Override
	public Results<Distribution> getIndividualsDistribution(
		FaroProject faroProject, String channelId, String fieldMappingFieldName,
		String individualSegmentId, int count, int numberOfBins,
		List<OrderByField> orderByFields) {

		Map<String, Object> uriVariables = getUriVariables(
			faroProject, 0, count, orderByFields);

		uriVariables.put("channelId", channelId);
		uriVariables.put("fieldMappingFieldName", fieldMappingFieldName);
		uriVariables.put("individualSegmentId", individualSegmentId);
		uriVariables.put("numberOfBins", numberOfBins);

		PagedModel<?, Distribution> pagedModel = get(
			faroProject, Rels.INDIVIDUALS_DISTRIBUTION,
			new ParameterizedTypeReference
				<EntityModelPagedModel<Distribution>>() {
			},
			uriVariables);

		return pagedModel.getResults();
	}

	@Override
	public Results<String> getInterestKeywords(
		String channelId, FaroProject faroProject, String query, int cur,
		int delta) {

		Map<String, Object> uriVariables = getUriVariables(
			faroProject, cur, delta, null);

		uriVariables.put("channelId", channelId);
		uriVariables.put("name", query);

		PagedModel<?, String> pagedModel = get(
			faroProject, Rels.INTEREST_KEYWORDS,
			new ParameterizedTypeReference<StringPagedModel>() {
			},
			uriVariables);

		return pagedModel.getResults();
	}

	@Override
	public Results<Interest> getInterests(
		FaroProject faroProject, String channelId, String ownerId,
		String ownerType, String name, String query, String expand, int cur,
		int delta, List<OrderByField> orderByFields) {

		Map<String, Object> uriVariables = getUriVariables(
			faroProject, cur, delta, orderByFields);

		if (Validator.isNotNull(channelId)) {
			uriVariables.put("channelId", Long.valueOf(channelId));
		}

		uriVariables.put("expand", expand);
		uriVariables.put("name", name);
		uriVariables.put("ownerId", ownerId);
		uriVariables.put("query", query);

		PagedModel<?, Interest> pagedModel = get(
			faroProject, Rels.INTERESTS,
			new ParameterizedTypeReference<EntityModelPagedModel<Interest>>() {
			},
			uriVariables);

		return pagedModel.getResults();
	}

	@Override
	public Date getLastSeenDate(FaroProject faroProject) {
		return get(
			faroProject, Rels.PROJECTS_LAST_SEEN_DATE,
			faroProject.getProjectId(), Date.class);
	}

	@Override
	public AccountLifecycleTriggerResult
			getNewAccountsAccountLifecycleTriggerResult(
				FaroProject faroProject, String id, int rangeKey)
		throws Exception {

		Map<String, Object> uriVariables = getUriVariables(faroProject, id);

		uriVariables.put("rangeKey", rangeKey);

		return get(
			faroProject, Rels.ACCOUNT_LIFECYCLE_NEW_ACCOUNTS, id,
			AccountLifecycleTriggerResult.class, uriVariables);
	}

	@Override
	public List<PageExperience> getPageExperiences(
			FaroProject faroProject, String canonicalUrl, String channelId,
			String pageTitle)
		throws Exception {

		Map<String, Object> uriVariables = getUriVariables(faroProject);

		uriVariables.put("canonicalUrl", canonicalUrl);
		uriVariables.put("channelId", channelId);
		uriVariables.put("pageTitle", pageTitle);

		return get(
			faroProject, Rels.PAGE_EXPERIENCES,
			new ParameterizedTypeReference<List<PageExperience>>() {
			},
			uriVariables);
	}

	@Override
	public PageVisited getPageVisited(FaroProject faroProject, String id) {
		return get(faroProject, Rels.PAGE_VISITED, id, PageVisited.class);
	}

	@Override
	public Results<PageVisited> getPagesVisited(
		FaroProject faroProject, String channelId, String ownerId,
		String ownerType, String query, String interestName, Date startDate,
		Date endDate, boolean visitedPages, int cur, int delta,
		List<OrderByField> orderByFields) {

		Map<String, Object> uriVariables = getUriVariables(
			faroProject, cur, delta, orderByFields);

		uriVariables.put("channelId", channelId);

		FilterBuilder filterBuilder = new FilterBuilder();

		filterBuilder.addFilter(
			"interestName", FilterConstants.COMPARISON_OPERATOR_EQUALS,
			interestName);
		filterBuilder.addSearchFilter(query, "title");

		uriVariables.put("filter", filterBuilder.build());

		uriVariables.put("ownerId", ownerId);
		uriVariables.put("ownerType", ownerType);
		uriVariables.put("visitedPages", visitedPages);

		PagedModel<?, PageVisited> pagedModel = get(
			faroProject, Rels.PAGES_VISITED,
			new ParameterizedTypeReference
				<EntityModelPagedModel<PageVisited>>() {
			},
			uriVariables);

		return pagedModel.getResults();
	}

	@Override
	public Results<ProjectMetric> getProjectMetrics(FaroProject faroProject) {
		PagedModel<?, ProjectMetric> pagedModel = get(
			faroProject, Rels.PROJECTS_METRICS,
			new ParameterizedTypeReference
				<EntityModelPagedModel<ProjectMetric>>() {
			},
			getUriVariables(faroProject));

		return pagedModel.getResults();
	}

	@Override
	public Results<ProjectUsageMetric> getProjectUsageMetrics(
		FaroProject faroProject, Date sinceDate) {

		PagedModel<?, ProjectUsageMetric> pagedModel = get(
			faroProject, Rels.PROJECT_USAGE_METRICS,
			new ParameterizedTypeReference
				<EntityModelPagedModel<ProjectUsageMetric>>() {
			},
			HashMapBuilder.<String, Object>put(
				"createDate", sinceDate
			).build());

		return pagedModel.getResults();
	}

	@Override
	public List<String> getProviderTypes(FaroProject faroProject) {
		return get(
			faroProject, Rels.DATA_SOURCES_PROVIDER_TYPES,
			new ParameterizedTypeReference<List<String>>() {
			},
			getUriVariables(faroProject));
	}

	@Override
	public long getReportsExportCSVCount(
			FaroProject faroProject, String path,
			Map<String, List<String>> queryParameters)
		throws Exception {

		return get(
			faroProject, Collections.emptyMap(), path, queryParameters,
			Long.class);
	}

	@Override
	public Results<String> getSessionValues(
		FaroProject faroProject, String channelId, String fieldName,
		String filterString, String query, int cur, int delta) {

		Map<String, Object> uriVariables = getUriVariables(
			faroProject, cur, delta, null);

		uriVariables.put("fieldName", fieldName);

		FilterBuilder filterBuilder = new FilterBuilder();

		filterBuilder.addFilter(filterString);
		filterBuilder.addFilter(
			"channelId", FilterConstants.COMPARISON_OPERATOR_EQUALS,
			Long.valueOf(channelId));

		uriVariables.put("filter", filterBuilder.build());

		uriVariables.put("value", query);

		PagedModel<?, String> pagedModel = get(
			faroProject, Rels.SESSION_VALUES,
			new ParameterizedTypeReference<StringPagedModel>() {
			},
			uriVariables);

		return pagedModel.getResults();
	}

	@Override
	public AccountLifecycleTriggerResult
			getStalledAccountsAccountLifecycleTriggerResult(
				FaroProject faroProject, String id, int rangeKey)
		throws Exception {

		Map<String, Object> uriVariables = getUriVariables(faroProject, id);

		uriVariables.put("rangeKey", rangeKey);

		return get(
			faroProject, Rels.ACCOUNT_LIFECYCLE_STALLED_ACCOUNTS, id,
			AccountLifecycleTriggerResult.class, uriVariables);
	}

	@Override
	public long getSyncedIndividualsCount(FaroProject faroProject) {
		RestTemplate restTemplate = getRestTemplate(faroProject);

		Map<String, Object> uriVariables = getUriVariables(faroProject);

		uriVariables.put("includeSuppressed", true);

		ResponseEntity<Long> responseEntity = restTemplate.exchange(
			getTemplatedURL(faroProject, Rels.INDIVIDUALS_COUNT),
			HttpMethod.GET, HttpEntity.EMPTY, Long.class, uriVariables);

		if (responseEntity.getBody() == null) {
			return 0L;
		}

		return responseEntity.getBody();
	}

	@Override
	public void getToOutputStream(
			FaroProject faroProject, Map<String, String> headers, String path,
			Map<String, List<String>> queryParameters,
			OutputStream outputStream)
		throws Exception {

		RestTemplate restTemplate = getBackgroundRestTemplate(faroProject);

		RequestCallback requestCallback = clientHttpRequest -> {
			HttpHeaders httpHeaders = clientHttpRequest.getHeaders();

			for (Map.Entry<String, String> entry : headers.entrySet()) {
				httpHeaders.set(entry.getKey(), entry.getValue());
			}
		};

		ResponseExtractor<Void> responseExtractor = clientHttpResponse -> {
			StreamUtils.copy(clientHttpResponse.getBody(), outputStream);

			return null;
		};

		restTemplate.execute(
			getUriString(faroProject, path, queryParameters), HttpMethod.GET,
			requestCallback, responseExtractor, getUriVariables(faroProject));
	}

	@Override
	public List<Campaign> getTopCampaigns(
			FaroProject faroProject, long channelId, String filterString,
			String rangeEnd, Integer rangeKey, String rangeStart, int size)
		throws FaroEngineClientException {

		Map<String, Object> uriVariables = getUriVariables(faroProject);

		uriVariables.put("channelId", channelId);

		if (Validator.isNotNull(filterString)) {
			uriVariables.put("filter", filterString);
		}

		if (Validator.isNotNull(rangeEnd)) {
			uriVariables.put("rangeEnd", rangeEnd);
		}

		if (rangeKey != null) {
			uriVariables.put("rangeKey", rangeKey);
		}

		if (Validator.isNotNull(rangeStart)) {
			uriVariables.put("rangeStart", rangeStart);
		}

		uriVariables.put("size", size);

		return get(
			faroProject, Rels.CAMPAIGNS_TOP,
			new ParameterizedTypeReference<List<Campaign>>() {
			},
			uriVariables);
	}

	@Override
	public Results<IndividualSegment> getUnassignedIndividualSegments(
		FaroProject faroProject, int cur, int delta,
		List<OrderByField> orderByFields) {

		Map<String, Object> uriVariables = getUriVariables(
			faroProject, cur, delta, orderByFields,
			FilterConstants.FIELD_NAME_CONTEXT_INDIVIDUAL_SEGMENT);

		FilterBuilder filterBuilder = new FilterBuilder();

		filterBuilder.addNullFilter(
			"channelId", FilterConstants.COMPARISON_OPERATOR_EQUALS);
		filterBuilder.addFilter(
			"status", FilterConstants.COMPARISON_OPERATOR_EQUALS,
			IndividualSegment.Status.ACTIVE.name());

		uriVariables.put("filter", filterBuilder.build());

		PagedModel<?, IndividualSegment> pagedModel = get(
			faroProject, Rels.INDIVIDUAL_SEGMENTS,
			new ParameterizedTypeReference
				<EntityModelPagedModel<IndividualSegment>>() {
			},
			uriVariables);

		return pagedModel.getResults();
	}

	@Override
	public void insertBQProjects(List<FaroProject> faroProjects)
		throws Exception {

		List<AsahProject> asahProjects = new ArrayList<>();

		for (FaroProject faroProject : faroProjects) {
			asahProjects.add(
				new AsahProject(
					faroProject.getProjectId(), faroProject.getStartDate()));
		}

		post(
			faroProjects.get(0), Collections.emptyMap(), "/bq-projects",
			Collections.emptyMap(), new AsahProject(asahProjects), Void.class,
			Collections.emptyMap());
	}

	@Override
	public AccountLifecycle patchAccountLifecycle(
		FaroProject faroProject, String id,
		List<AccountLifecycleMetricDefinition>
			accountLifecycleMetricDefinitions,
		Boolean defaultAccountLifecycle, long userId) {

		AccountLifecycle accountLifecycle = new AccountLifecycle();

		accountLifecycle.setAccountLifecycleMetricDefinitions(
			accountLifecycleMetricDefinitions);
		accountLifecycle.setDefaultAccountLifecycle(defaultAccountLifecycle);

		_setAuthor(accountLifecycle, userId);

		return patch(
			faroProject, Rels.ACCOUNT_LIFECYCLE, id, accountLifecycle,
			AccountLifecycle.class);
	}

	@Override
	public Channel patchChannel(
		FaroProject faroProject, String id, String name) {

		Map<String, Object> channelPatch = new HashMap<>();

		if (Validator.isNotNull(name)) {
			channelPatch.put("name", name);
		}

		Map<String, Object> patchChannelObject = patch(
			faroProject, Rels.CHANNEL, id, channelPatch, Map.class);

		return objectMapper.convertValue(
			patchChannelObject.get("channel"), Channel.class);
	}

	@Override
	public Channel patchChannel(
		FaroProject faroProject, String id, String dataSourceId,
		List<Map<String, String>> groups) {

		Map<String, Object> patchChannelObject = patch(
			faroProject, Rels.CHANNEL, id,
			HashMapBuilder.<String, Object>put(
				"dataSourceId", dataSourceId
			).put(
				"groups", groups
			).build(),
			Map.class);

		return objectMapper.convertValue(
			patchChannelObject.get("channel"), Channel.class);
	}

	@Override
	public DataSource patchDataSource(
		FaroProject faroProject, String id, String authScheme,
		Credentials credentials, List<DataSourceEntity> entities, Event event,
		Map<String, String> inputs, String name, Provider provider,
		String status, String url, long userId) {

		return _patchDataSource(
			faroProject, id, authScheme, credentials, entities, event, inputs,
			name, provider, status, Rels.DATA_SOURCE, url, userId);
	}

	@Override
	public FieldMapping patchFieldMapping(
		FaroProject faroProject, String id, String dataSourceId,
		String fieldName) {

		return patch(
			faroProject, Rels.FIELD_MAPPING, id,
			HashMapBuilder.<String, Object>put(
				"dataSourceId", dataSourceId
			).put(
				"fieldName", fieldName
			).build(),
			FieldMapping.class);
	}

	@Override
	public void patchFieldMappings(
		FaroProject faroProject, String dataSourceId, String context,
		String ownerType, List<FieldMappingMap> fieldMappingMaps) {

		if (ListUtil.isEmpty(fieldMappingMaps)) {
			return;
		}

		Map<String, String> fieldMappings = new HashMap<>();

		for (FieldMappingMap fieldMappingMap : fieldMappingMaps) {
			fieldMappings.put(
				fieldMappingMap.getName(),
				fieldMappingMap.getDataSourceFieldName());
		}

		Map<String, Object> uriVariables = getUriVariables(faroProject);

		uriVariables.put("context", context);
		uriVariables.put("dataSourceId", dataSourceId);
		uriVariables.put("ownerType", ownerType);

		patch(
			faroProject, Rels.FIELD_MAPPINGS, fieldMappings, Object.class,
			uriVariables);
	}

	@Override
	public <T> T post(
			FaroProject faroProject, Map<String, String> headers, String path,
			Map<String, List<String>> queryParameters, Object requestBody,
			Class<T> responseType)
		throws Exception {

		return post(
			faroProject, headers, path, queryParameters, requestBody,
			responseType, getUriVariables(faroProject));
	}

	@Override
	public DataSource reconnectDataSource(
		FaroProject faroProject, String id, String authScheme,
		Credentials credentials, Event event, Map<String, String> inputs,
		String name, Provider provider, String status, String url,
		long userId) {

		return _patchDataSource(
			faroProject, id, authScheme, credentials, null, event, inputs, name,
			provider, status, Rels.DATA_SOURCE_RECONNECT, url, userId);
	}

	@Override
	public void retryDataSourceMarketoActivitiesImport(
		FaroProject faroProject, String id) {

		post(
			faroProject, Rels.DATA_SOURCE_MARKETO_ACTIVITIES_IMPORT_RETRY, null,
			Void.class, getUriVariables(faroProject, id));
	}

	@Override
	public Map<String, Object> testDataSourceConnection(
		FaroProject faroProject, String id) {

		return post(
			faroProject, Rels.DATA_SOURCE_CONNECTION_TESTS, null,
			new ParameterizedTypeReference<Map<String, Object>>() {
			},
			getUriVariables(faroProject, id));
	}

	@Override
	public AccountLifecycle updateAccountLifecycle(
		FaroProject faroProject, AccountLifecycle accountLifecycle,
		long userId) {

		_setAuthor(accountLifecycle, userId);

		return put(
			faroProject, Rels.ACCOUNT_LIFECYCLE, accountLifecycle,
			AccountLifecycle.class,
			getUriVariables(faroProject, accountLifecycle.getId()));
	}

	@Override
	public AccountLifecycleMetricDefinition
		updateAccountLifecycleMetricDefinition(
			FaroProject faroProject,
			AccountLifecycleMetricDefinition accountLifecycleMetricDefinition,
			long userId) {

		_setAuthor(accountLifecycleMetricDefinition, userId);

		return put(
			faroProject, Rels.ACCOUNT_LIFECYCLE_METRIC,
			accountLifecycleMetricDefinition,
			AccountLifecycleMetricDefinition.class,
			getUriVariables(
				faroProject, accountLifecycleMetricDefinition.getId()));
	}

	@Override
	public AccountLifecycle updateAccountLifecycleStageRule(
		FaroProject faroProject, String filterMetadata, String filterString,
		String id, String name, String stageId) {

		AccountLifecycleStageRule accountLifecycleStageRule =
			new AccountLifecycleStageRule();

		accountLifecycleStageRule.setFilterMetadata(filterMetadata);
		accountLifecycleStageRule.setFilterString(filterString);
		accountLifecycleStageRule.setName(name);

		Map<String, Object> uriVariables = getUriVariables(faroProject, id);

		uriVariables.put("stageId", stageId);

		return put(
			faroProject, Rels.ACCOUNT_LIFECYCLE_STAGE_RULES,
			accountLifecycleStageRule, AccountLifecycle.class, uriVariables);
	}

	@Override
	public void updateBQProject(FaroProject faroProject, Date startDate)
		throws Exception {

		patch(
			faroProject, Collections.emptyMap(), "/bq-projects",
			Collections.emptyMap(),
			new AsahProject(faroProject.getProjectId(), startDate), Void.class,
			Collections.emptyMap());
	}

	@Override
	public DataSource updateDataSource(
		FaroProject faroProject, String id, String authScheme,
		Credentials credentials, List<DataSourceEntity> entities, Event event,
		Map<String, String> inputs, String name, Provider provider,
		String status, String url, long userId) {

		DataSource dataSource = new DataSource();

		dataSource.setId(id);
		dataSource.setAuthScheme(authScheme);
		dataSource.setAuthor(getAuthor(userId));
		dataSource.setCredentials(credentials);
		dataSource.setEntities(entities);
		dataSource.setInputs(inputs);
		dataSource.setName(name);
		dataSource.setProvider(provider);
		dataSource.setStatus(status);
		dataSource.setSubjectOf(event);
		dataSource.setUrl(url);
		dataSource.setWorkspaceURL(getWorkspaceURL(faroProject.getGroupId()));

		return put(
			faroProject, Rels.DATA_SOURCE, dataSource, DataSource.class,
			getUriVariables(faroProject, id));
	}

	@Override
	public Map<String, Object> updateDataSourceAuthorizationCode(
		FaroProject faroProject, String id, String code, String redirectURI) {

		return post(
			faroProject, Rels.DATA_SOURCE_AUTHORIZATION_CODE,
			HashMapBuilder.put(
				"code", code
			).put(
				"redirectURI", redirectURI
			).build(),
			new ParameterizedTypeReference<Map<String, Object>>() {
			},
			getUriVariables(faroProject, id));
	}

	@Override
	public void updateDataSourceEntities(
		FaroProject faroProject, String id, List<DataSourceEntity> entities) {

		patch(faroProject, Rels.DATA_SOURCE_ENTITIES, id, entities, Void.class);
	}

	@Override
	public void updateDataSourceFieldSelection(
		FaroProject faroProject, String id,
		Map<String, Set<String>> selectedFieldNames) {

		patch(
			faroProject, Rels.DATA_SOURCE_FIELDS, id, selectedFieldNames,
			Void.class);
	}

	@Override
	public FieldMapping updateFieldMapping(
		FaroProject faroProject, String context,
		Map<String, String> dataSourceFieldNames, String fieldName,
		String fieldType, String ownerType) {

		FieldMapping fieldMapping = new FieldMapping();

		fieldMapping.setContext(context);
		fieldMapping.setDataSourceFieldNames(dataSourceFieldNames);
		fieldMapping.setFieldName(fieldName);
		fieldMapping.setFieldType(fieldType);
		fieldMapping.setOwnerType(ownerType);

		return put(
			faroProject, Rels.FIELD_MAPPING, fieldMapping, FieldMapping.class,
			getUriVariables(faroProject, fieldName));
	}

	@Override
	public IndividualSegment updateIndividualSegment(
		FaroProject faroProject, String id, long userId, String channelId,
		String externalReferenceCode, String filterString,
		boolean includeAnonymousUsers, String name, String segmentType,
		boolean sequential) {

		IndividualSegment individualSegment = new IndividualSegment();

		individualSegment.setId(id);
		individualSegment.setAuthor(getAuthor(userId));
		individualSegment.setChannelId(channelId);
		individualSegment.setExternalReferenceCode(externalReferenceCode);
		individualSegment.setFilterString(filterString);
		individualSegment.setIncludeAnonymousUsers(includeAnonymousUsers);
		individualSegment.setName(name);
		individualSegment.setSegmentType(segmentType);
		individualSegment.setSequential(sequential);
		individualSegment.setStatus(IndividualSegment.Status.ACTIVE.name());

		return put(
			faroProject, Rels.INDIVIDUAL_SEGMENT, individualSegment,
			IndividualSegment.class, getUriVariables(faroProject, id));
	}

	@Override
	public SegmentActivation updateSegmentActivation(
		FaroProject faroProject, String cronExpression, String frequencyType,
		Date scheduleEndDate, Date scheduleStartDate, String scheduleType,
		Long segmentId) {

		SegmentActivation segmentActivation = new SegmentActivation();

		segmentActivation.setCronExpression(cronExpression);
		segmentActivation.setFrequencyType(
			SegmentActivation.FrequencyType.valueOf(frequencyType));

		if (scheduleEndDate != null) {
			segmentActivation.setScheduleEndDate(scheduleEndDate);
		}

		if (scheduleStartDate != null) {
			segmentActivation.setScheduleStartDate(scheduleStartDate);
		}

		segmentActivation.setScheduleType(
			SegmentActivation.ScheduleType.valueOf(scheduleType));
		segmentActivation.setSegmentId(String.valueOf(segmentId));

		return put(
			faroProject, Rels.INDIVIDUAL_SEGMENT_ACTIVATION, segmentActivation,
			SegmentActivation.class,
			getUriVariables(faroProject, String.valueOf(segmentId)));
	}

	@Override
	public void validateConnection(FaroProject faroProject) throws Exception {
		get(
			faroProject, Collections.emptyMap(), "/", Collections.emptyMap(),
			Void.class, getUriVariables(faroProject));
	}

	protected void addActionFilter(
		FilterBuilder filterBuilder, List<String> actionKeys) {

		for (String actionKey : actionKeys) {
			FilterBuilder actionFilterBuilder = new FilterBuilder();

			int index = actionKey.indexOf(StringPool.POUND);

			actionFilterBuilder.addFilter(
				"applicationId", FilterConstants.COMPARISON_OPERATOR_EQUALS,
				actionKey.substring(0, index));
			actionFilterBuilder.addFilter(
				"eventId", FilterConstants.COMPARISON_OPERATOR_EQUALS,
				actionKey.substring(index + 1));

			filterBuilder.addFilter(actionFilterBuilder, false);
		}
	}

	protected void addOwnerIdFilter(
		FilterBuilder filterBuilder, String ownerId, String ownerType) {

		if (Validator.isNull(ownerType)) {
			return;
		}

		if (ownerType.equals(FieldMappingConstants.OWNER_TYPE_ACCOUNT)) {
			filterBuilder.addFilter(
				"accountId", FilterConstants.COMPARISON_OPERATOR_EQUALS,
				ownerId);
		}
		else {
			filterBuilder.addFilter(
				"ownerId", FilterConstants.COMPARISON_OPERATOR_EQUALS, ownerId);
		}
	}

	protected Author getAuthor(long userId) {
		User user = _userLocalService.fetchUser(userId);

		if ((user != null) && user.isDefaultUser()) {
			return null;
		}

		Author author = new Author();

		author.setId(String.valueOf(userId));

		if (user != null) {
			author.setName(user.getFullName());
		}

		return author;
	}

	protected String getDate(Date date, boolean end) {
		if (date == null) {
			return null;
		}

		LocalDateTime localDateTime = LocalDateTime.ofInstant(
			date.toInstant(), ZoneOffset.UTC);

		LocalTime localTime = LocalTime.MIN;

		if (end) {
			localTime = LocalTime.MAX;
		}

		localDateTime = localDateTime.with(localTime);

		return String.valueOf(localDateTime.toInstant(ZoneOffset.UTC));
	}

	protected String getGroupBy(FieldMapping fieldMapping) {
		StringBundler sb = new StringBundler(5);

		sb.append("groupby((");
		sb.append(fieldMapping.getContext());
		sb.append(StringPool.SLASH);
		sb.append(fieldMapping.getFieldName());
		sb.append("/value))");

		return sb.toString();
	}

	protected String getGroupBy(String fieldName, String interval) {
		StringBundler sb = new StringBundler(9);

		sb.append("compute(");
		sb.append(interval);
		sb.append(StringPool.OPEN_PARENTHESIS);
		sb.append(fieldName);
		sb.append(") as ");
		sb.append(_FARO_TEMP_FIELD);
		sb.append(")/groupby((");
		sb.append(_FARO_TEMP_FIELD);
		sb.append("))");

		return sb.toString();
	}

	protected String getName(String name) {
		if (Validator.isNull(name)) {
			return name;
		}

		return StringUtil.quote(name, StringPool.PERCENT);
	}

	protected String getWorkspaceURL(long groupId) {
		return EmailUtil.getWorkspaceURL(
			_groupLocalService.fetchGroup(groupId));
	}

	private DataSource _patchDataSource(
		FaroProject faroProject, String id, String authScheme,
		Credentials credentials, List<DataSourceEntity> entities, Event event,
		Map<String, String> inputs, String name, Provider provider,
		String status, String rel, String url, long userId) {

		Map<String, Object> dataSourcePatch = new HashMap<>();

		Author author = getAuthor(userId);

		if (author != null) {
			dataSourcePatch.put("author", author);
		}

		if (Validator.isNotNull(authScheme)) {
			dataSourcePatch.put("authScheme", authScheme);
		}

		if (credentials != null) {
			dataSourcePatch.put("credentials", credentials);
		}

		if (entities != null) {
			dataSourcePatch.put("entities", entities);
		}

		if (event != null) {
			dataSourcePatch.put("event", event);
		}

		if (inputs != null) {
			dataSourcePatch.put("inputs", inputs);
		}

		if (Validator.isNotNull(name)) {
			dataSourcePatch.put("name", name);
		}

		if (provider != null) {
			dataSourcePatch.put("provider", provider);
		}

		if (Validator.isNotNull(status)) {
			dataSourcePatch.put("status", status);
		}

		if (Validator.isNotNull(url)) {
			dataSourcePatch.put("url", url);
		}

		return patch(faroProject, rel, id, dataSourcePatch, DataSource.class);
	}

	private void _setAuthor(AccountLifecycle accountLifecycle, long userId) {
		Author author = getAuthor(userId);

		if (author == null) {
			return;
		}

		accountLifecycle.setAuthorId(author.getId());
		accountLifecycle.setAuthorName(author.getName());
	}

	private void _setAuthor(
		AccountLifecycleMetricDefinition accountLifecycleMetricDefinition,
		long userId) {

		Author author = getAuthor(userId);

		if (author == null) {
			return;
		}

		accountLifecycleMetricDefinition.setAuthorId(author.getId());
		accountLifecycleMetricDefinition.setAuthorName(author.getName());
	}

	private static final String _FARO_TEMP_FIELD = "faro_temp_field";

	private static final int _PAYLOAD_MAX_BYTE_SIZE = 200000;

	@Reference
	private GroupLocalService _groupLocalService;

	@Reference
	private UserLocalService _userLocalService;

}