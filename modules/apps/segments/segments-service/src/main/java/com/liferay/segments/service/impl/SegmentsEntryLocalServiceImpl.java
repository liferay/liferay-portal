/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.segments.service.impl;

import com.liferay.exportimport.kernel.lar.ExportImportThreadLocal;
import com.liferay.portal.aop.AopService;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.feature.flag.FeatureFlagManagerUtil;
import com.liferay.portal.kernel.messaging.Message;
import com.liferay.portal.kernel.messaging.MessageBus;
import com.liferay.portal.kernel.model.CompanyConstants;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.ResourceConstants;
import com.liferay.portal.kernel.model.SystemEventConstants;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.search.BaseModelSearchResult;
import com.liferay.portal.kernel.search.BooleanClause;
import com.liferay.portal.kernel.search.BooleanClauseOccur;
import com.liferay.portal.kernel.search.BooleanQuery;
import com.liferay.portal.kernel.search.Document;
import com.liferay.portal.kernel.search.Field;
import com.liferay.portal.kernel.search.Hits;
import com.liferay.portal.kernel.search.Indexable;
import com.liferay.portal.kernel.search.IndexableType;
import com.liferay.portal.kernel.search.Indexer;
import com.liferay.portal.kernel.search.IndexerRegistryUtil;
import com.liferay.portal.kernel.search.ParseException;
import com.liferay.portal.kernel.search.QueryConfig;
import com.liferay.portal.kernel.search.SearchContext;
import com.liferay.portal.kernel.search.SearchException;
import com.liferay.portal.kernel.search.Sort;
import com.liferay.portal.kernel.service.GroupLocalService;
import com.liferay.portal.kernel.service.ResourceLocalService;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.service.UserLocalService;
import com.liferay.portal.kernel.systemevent.SystemEvent;
import com.liferay.portal.kernel.transaction.TransactionCallbackUtil;
import com.liferay.portal.kernel.util.GetterUtil;
import com.liferay.portal.kernel.util.GroupThreadLocal;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.OrderByComparator;
import com.liferay.portal.kernel.util.Portal;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.kernel.util.Validator;
import com.liferay.portal.odata.entity.EntityModel;
import com.liferay.portal.odata.filter.FilterParser;
import com.liferay.portal.odata.filter.FilterParserProvider;
import com.liferay.portal.odata.filter.expression.ExpressionVisitException;
import com.liferay.segments.constants.SegmentsEntryConstants;
import com.liferay.segments.constants.SegmentsExperimentConstants;
import com.liferay.segments.criteria.Criteria;
import com.liferay.segments.criteria.CriteriaSerializer;
import com.liferay.segments.criteria.contributor.SegmentsCriteriaContributor;
import com.liferay.segments.criteria.contributor.SegmentsCriteriaContributorRegistry;
import com.liferay.segments.exception.LockedSegmentsEntryException;
import com.liferay.segments.exception.RequiredSegmentsEntryException;
import com.liferay.segments.exception.SegmentsEntryCriteriaException;
import com.liferay.segments.exception.SegmentsEntryKeyException;
import com.liferay.segments.exception.SegmentsEntryNameException;
import com.liferay.segments.internal.constants.SegmentsDestinationNames;
import com.liferay.segments.internal.criteria.contributor.SegmentsEntrySegmentsCriteriaContributor;
import com.liferay.segments.internal.odata.entity.BaseExpandoEntityModel;
import com.liferay.segments.model.SegmentsEntry;
import com.liferay.segments.model.SegmentsExperiment;
import com.liferay.segments.service.SegmentsEntryRelLocalService;
import com.liferay.segments.service.SegmentsEntryRoleLocalService;
import com.liferay.segments.service.SegmentsExperienceLocalService;
import com.liferay.segments.service.SegmentsExperimentLocalService;
import com.liferay.segments.service.base.SegmentsEntryLocalServiceBaseImpl;
import com.liferay.segments.service.persistence.SegmentsExperiencePersistence;

import java.io.Serializable;

import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Eduardo García
 */
@Component(
	property = "model.class.name=com.liferay.segments.model.SegmentsEntry",
	service = AopService.class
)
public class SegmentsEntryLocalServiceImpl
	extends SegmentsEntryLocalServiceBaseImpl {

	@Indexable(type = IndexableType.REINDEX)
	@Override
	public SegmentsEntry addSegmentsEntry(SegmentsEntry segmentsEntry) {
		segmentsEntry.setActive(
			_isActive(segmentsEntry.isActive(), segmentsEntry.getSource()));

		return super.addSegmentsEntry(segmentsEntry);
	}

	@Indexable(type = IndexableType.REINDEX)
	@Override
	public SegmentsEntry addSegmentsEntry(
			String externalReferenceCode, String segmentsEntryKey,
			Map<Locale, String> nameMap, Map<Locale, String> descriptionMap,
			boolean active, String criteria, String source, int type,
			ServiceContext serviceContext)
		throws PortalException {

		// Segments entry

		User user = _userLocalService.getUser(serviceContext.getUserId());
		long groupId = serviceContext.getScopeGroupId();

		if (Validator.isNull(segmentsEntryKey)) {
			segmentsEntryKey = String.valueOf(counterLocalService.increment());
		}
		else {
			segmentsEntryKey = StringUtil.toUpperCase(segmentsEntryKey.trim());
		}

		_validateCriteria(criteria);
		_validateKey(0, groupId, segmentsEntryKey);
		_validateName(groupId, nameMap);

		long segmentsEntryId = counterLocalService.increment();

		SegmentsEntry segmentsEntry = segmentsEntryPersistence.create(
			segmentsEntryId);

		segmentsEntry.setUuid(serviceContext.getUuid());
		segmentsEntry.setExternalReferenceCode(externalReferenceCode);
		segmentsEntry.setGroupId(groupId);
		segmentsEntry.setCompanyId(user.getCompanyId());
		segmentsEntry.setUserId(user.getUserId());
		segmentsEntry.setUserName(user.getFullName());
		segmentsEntry.setCreateDate(serviceContext.getCreateDate(new Date()));
		segmentsEntry.setModifiedDate(
			serviceContext.getModifiedDate(new Date()));
		segmentsEntry.setSegmentsEntryKey(segmentsEntryKey);
		segmentsEntry.setNameMap(nameMap);
		segmentsEntry.setDescriptionMap(descriptionMap);

		segmentsEntry.setCriteria(criteria);

		source = _getSource(criteria, source);

		segmentsEntry.setActive(_isActive(active, source));
		segmentsEntry.setSource(source);

		segmentsEntry.setType(_getType(source, type));

		segmentsEntry = segmentsEntryPersistence.update(segmentsEntry);

		// Resources

		_resourceLocalService.addModelResources(segmentsEntry, serviceContext);

		// Indexer

		_reindexSegmentsEntryRels1(segmentsEntry);

		return segmentsEntry;
	}

	@Override
	public void addSegmentsEntryClassPKs(
			long segmentsEntryId, long[] classPKs,
			ServiceContext serviceContext)
		throws PortalException {

		SegmentsEntry segmentsEntry = getSegmentsEntry(segmentsEntryId);

		_segmentsEntryRelLocalService.addSegmentsEntryRels(
			segmentsEntryId, _portal.getClassNameId(User.class), classPKs,
			serviceContext);

		segmentsEntry.setModifiedDate(
			serviceContext.getModifiedDate(new Date()));

		segmentsEntry = segmentsEntryPersistence.update(segmentsEntry);

		_reindexSegmentsEntryRels1(segmentsEntry);
	}

	@Override
	public void deleteSegmentsEntries(long groupId) throws PortalException {
		List<SegmentsEntry> segmentsEntries =
			segmentsEntryPersistence.findByGroupId(groupId);

		for (SegmentsEntry segmentsEntry : segmentsEntries) {
			segmentsEntryLocalService.deleteSegmentsEntry(segmentsEntry);
		}
	}

	@Override
	public void deleteSegmentsEntries(String source) throws PortalException {
		List<SegmentsEntry> segmentsEntries =
			segmentsEntryPersistence.findBySource(source);

		for (SegmentsEntry segmentsEntry : segmentsEntries) {
			segmentsEntryLocalService.deleteSegmentsEntry(segmentsEntry);
		}
	}

	@Override
	public SegmentsEntry deleteSegmentsEntry(long segmentsEntryId)
		throws PortalException {

		SegmentsEntry segmentsEntry = segmentsEntryPersistence.findByPrimaryKey(
			segmentsEntryId);

		return segmentsEntryLocalService.deleteSegmentsEntry(segmentsEntry);
	}

	@Indexable(type = IndexableType.DELETE)
	@Override
	@SystemEvent(type = SystemEventConstants.TYPE_DELETE)
	public SegmentsEntry deleteSegmentsEntry(SegmentsEntry segmentsEntry)
		throws PortalException {

		// Segments entry

		if (!GroupThreadLocal.isDeleteInProcess()) {
			int count = _segmentsExperiencePersistence.countByG_SEERC_SESERC(
				segmentsEntry.getGroupId(),
				segmentsEntry.getExternalReferenceCode(), null);

			if (count == 0) {
				Group group = _groupLocalService.getGroup(
					segmentsEntry.getGroupId());

				count = _segmentsExperiencePersistence.countByC_SEERC_SESERC(
					segmentsEntry.getCompanyId(),
					segmentsEntry.getExternalReferenceCode(),
					group.getExternalReferenceCode());
			}

			if (count > 0) {
				throw new RequiredSegmentsEntryException.
					MustNotDeleteSegmentsEntryReferencedBySegmentsExperiences(
						segmentsEntry.getSegmentsEntryId());
			}
		}

		segmentsEntryPersistence.remove(segmentsEntry);

		// Resources

		_resourceLocalService.deleteResource(
			segmentsEntry, ResourceConstants.SCOPE_INDIVIDUAL);

		// Segments experiences

		Group group = _groupLocalService.fetchGroup(segmentsEntry.getGroupId());

		if ((group != null) &&
			Validator.isNotNull(group.getExternalReferenceCode())) {

			_segmentsExperienceLocalService.
				deleteCompanySegmentsEntrySegmentsExperiences(
					segmentsEntry.getCompanyId(),
					segmentsEntry.getExternalReferenceCode(),
					group.getExternalReferenceCode());
		}

		_segmentsExperienceLocalService.deleteSegmentsEntrySegmentsExperiences(
			segmentsEntry.getGroupId(),
			segmentsEntry.getExternalReferenceCode(), null);

		// Segments rels

		_segmentsEntryRelLocalService.deleteSegmentsEntryRels(
			segmentsEntry.getSegmentsEntryId());

		// Segments roles

		_segmentsEntryRoleLocalService.deleteSegmentsEntryRoles(
			segmentsEntry.getSegmentsEntryId());

		// Indexer

		_reindexSegmentsEntryRels1(segmentsEntry);

		return segmentsEntry;
	}

	@Override
	public void deleteSegmentsEntryClassPKs(
			long segmentsEntryId, long[] classPKs)
		throws PortalException {

		SegmentsEntry segmentsEntry = getSegmentsEntry(segmentsEntryId);

		_segmentsEntryRelLocalService.deleteSegmentsEntryRels(
			segmentsEntryId, _portal.getClassNameId(User.class), classPKs);

		segmentsEntry.setModifiedDate(new Date());

		segmentsEntry = segmentsEntryPersistence.update(segmentsEntry);

		_reindexSegmentsEntryRels1(segmentsEntry);
	}

	@Override
	public SegmentsEntry fetchSegmentsEntry(
		long groupId, String segmentsEntryKey) {

		if (Validator.isNotNull(segmentsEntryKey)) {
			segmentsEntryKey = StringUtil.toUpperCase(segmentsEntryKey.trim());
		}

		SegmentsEntry segmentsEntry = segmentsEntryPersistence.fetchByG_S(
			groupId, segmentsEntryKey);

		if (segmentsEntry != null) {
			return segmentsEntry;
		}

		for (long ancestorSiteGroupId :
				_portal.getAncestorSiteGroupIds(groupId)) {

			segmentsEntry = segmentsEntryPersistence.fetchByG_S(
				ancestorSiteGroupId, segmentsEntryKey);

			if (segmentsEntry != null) {
				return segmentsEntry;
			}
		}

		return null;
	}

	@Override
	public List<SegmentsEntry> getSegmentsEntries(
		long groupId, String[] sources, int[] types, int start, int end,
		OrderByComparator<SegmentsEntry> orderByComparator) {

		return segmentsEntryPersistence.findByG_SRC_T(
			_portal.getCurrentAndAncestorSiteGroupIds(groupId), sources, types,
			start, end, orderByComparator);
	}

	@Override
	public List<SegmentsEntry> getSegmentsEntries(
		long[] groupIds, boolean active, String[] sources) {

		return segmentsEntryPersistence.findByG_A_SRC(
			groupIds, active, sources);
	}

	@Override
	public List<SegmentsEntry> getSegmentsEntries(
		long[] segmentsEntryIds, int start, int end) {

		return segmentsEntryPersistence.findBySegmentsEntryId(
			segmentsEntryIds, start, end);
	}

	@Override
	public List<SegmentsEntry> getSegmentsEntriesBySource(
		long companyId, String source, int[] types, int start, int end,
		OrderByComparator<SegmentsEntry> orderByComparator) {

		return segmentsEntryPersistence.findByC_SRC_T(
			companyId, new String[] {source}, types, start, end,
			orderByComparator);
	}

	@Override
	public List<SegmentsEntry> getSegmentsEntriesBySource(
		String source, int[] types, int start, int end,
		OrderByComparator<SegmentsEntry> orderByComparator) {

		return segmentsEntryPersistence.findBySRC_T(
			new String[] {source}, types, start, end, orderByComparator);
	}

	@Override
	public int getSegmentsEntriesCount(long groupId) {
		return segmentsEntryPersistence.countByGroupId(
			_portal.getCurrentAndAncestorSiteGroupIds(groupId));
	}

	@Override
	public int getSegmentsEntriesCount(
		long groupId, String[] sources, int[] types) {

		return segmentsEntryPersistence.countByG_SRC_T(
			_portal.getCurrentAndAncestorSiteGroupIds(groupId), sources, types);
	}

	@Override
	public BaseModelSearchResult<SegmentsEntry> searchSegmentsEntries(
			long companyId, long groupId, String keywords,
			LinkedHashMap<String, Object> params, int start, int end, Sort sort)
		throws PortalException {

		SearchContext searchContext = _buildSearchContext(
			companyId, groupId, keywords, params, start, end, sort);

		return segmentsEntryLocalService.searchSegmentsEntries(searchContext);
	}

	@Override
	public BaseModelSearchResult<SegmentsEntry> searchSegmentsEntries(
			SearchContext searchContext)
		throws PortalException {

		Indexer<SegmentsEntry> indexer = IndexerRegistryUtil.nullSafeGetIndexer(
			SegmentsEntry.class);

		for (int i = 0; i < 10; i++) {
			Hits hits = indexer.search(searchContext);

			List<SegmentsEntry> segmentsEntries = _getSegmentsEntries(hits);

			if (segmentsEntries != null) {
				return new BaseModelSearchResult<>(
					segmentsEntries, hits.getLength());
			}
		}

		throw new SearchException(
			"Unable to fix the search index after 10 attempts");
	}

	@Indexable(type = IndexableType.REINDEX)
	@Override
	public SegmentsEntry updateSegmentsEntry(
			String externalReferenceCode, long segmentsEntryId,
			String segmentsEntryKey, Map<Locale, String> nameMap,
			Map<Locale, String> descriptionMap, boolean active, String criteria,
			int type, ServiceContext serviceContext)
		throws PortalException {

		// Segments entry

		SegmentsEntry segmentsEntry = segmentsEntryPersistence.findByPrimaryKey(
			segmentsEntryId);

		segmentsEntryKey = StringUtil.toUpperCase(segmentsEntryKey.trim());

		_validateCriteria(criteria);
		_validateKey(
			segmentsEntryId, segmentsEntry.getGroupId(), segmentsEntryKey);

		_validateName(segmentsEntry.getGroupId(), nameMap);
		_validateSegmentsExperiment(segmentsEntry);

		segmentsEntry.setExternalReferenceCode(externalReferenceCode);
		segmentsEntry.setModifiedDate(
			serviceContext.getModifiedDate(new Date()));
		segmentsEntry.setSegmentsEntryKey(segmentsEntryKey);
		segmentsEntry.setNameMap(nameMap);
		segmentsEntry.setDescriptionMap(descriptionMap);

		segmentsEntry.setCriteria(criteria);

		String source = _getSource(criteria, segmentsEntry.getSource());

		segmentsEntry.setActive(_isActive(active, source));
		segmentsEntry.setSource(source);

		segmentsEntry.setType(type);

		segmentsEntry = segmentsEntryPersistence.update(segmentsEntry);

		// Indexer

		_reindexSegmentsEntryRels1(segmentsEntry);

		return segmentsEntry;
	}

	private SearchContext _buildSearchContext(
			long companyId, long groupId, String keywords,
			LinkedHashMap<String, Object> params, int start, int end, Sort sort)
		throws ParseException {

		SearchContext searchContext = new SearchContext();

		QueryConfig queryConfig = searchContext.getQueryConfig();

		queryConfig.setHighlightEnabled(false);
		queryConfig.setScoreEnabled(false);

		Map<String, Serializable> attributes =
			HashMapBuilder.<String, Serializable>put(
				Field.NAME, keywords
			).build();

		params.put("keywords", keywords);

		params.putIfAbsent(
			"excludedTypes", new int[] {SegmentsEntryConstants.TYPE_REAL_TIME});

		attributes.put("params", params);

		searchContext.setAttributes(attributes);

		if (!FeatureFlagManagerUtil.isEnabled(
				CompanyConstants.SYSTEM, "LPD-78863")) {

			BooleanQuery booleanQuery = new BooleanQuery();

			booleanQuery.addTerm(
				"source",
				StringUtil.toLowerCase(
					SegmentsEntryConstants.SOURCE_ASAH_FARO_BACKEND));

			searchContext.setBooleanClauses(
				new BooleanClause[] {
					new BooleanClause<>(booleanQuery, BooleanClauseOccur.MUST)
				});
		}
		else {
			BooleanQuery booleanQuery = new BooleanQuery();

			booleanQuery.addTerm(
				"source",
				StringUtil.toLowerCase(SegmentsEntryConstants.SOURCE_AUDIENCE));

			searchContext.setBooleanClauses(
				new BooleanClause[] {
					new BooleanClause<>(
						booleanQuery, BooleanClauseOccur.MUST_NOT)
				});
		}

		searchContext.setCompanyId(companyId);
		searchContext.setEnd(end);
		searchContext.setGroupIds(
			_portal.getCurrentAndAncestorSiteGroupIds(groupId));

		if (Validator.isNotNull(keywords)) {
			searchContext.setKeywords(keywords);
		}

		if (sort != null) {
			searchContext.setSorts(sort);
		}

		searchContext.setStart(start);

		return searchContext;
	}

	private SegmentsCriteriaContributor _getSegmentsCriteriaContributor(
		String key) {

		for (SegmentsCriteriaContributor segmentsCriteriaContributor :
				_segmentsCriteriaContributorRegistry.
					getSegmentsCriteriaContributors()) {

			if (Objects.equals(key, segmentsCriteriaContributor.getKey())) {
				return segmentsCriteriaContributor;
			}
		}

		return null;
	}

	private List<SegmentsEntry> _getSegmentsEntries(Hits hits)
		throws PortalException {

		List<Document> documents = hits.toList();

		List<SegmentsEntry> segmentsEntries = new ArrayList<>(documents.size());

		for (Document document : documents) {
			long segmentsEntryId = GetterUtil.getLong(
				document.get(Field.ENTRY_CLASS_PK));

			SegmentsEntry segmentsEntry = fetchSegmentsEntry(segmentsEntryId);

			if (segmentsEntry == null) {
				segmentsEntries = null;

				Indexer<SegmentsEntry> indexer = IndexerRegistryUtil.getIndexer(
					SegmentsEntry.class);

				long companyId = GetterUtil.getLong(
					document.get(Field.COMPANY_ID));

				indexer.delete(companyId, document.getUID());
			}
			else if (segmentsEntries != null) {
				segmentsEntries.add(segmentsEntry);
			}
		}

		return segmentsEntries;
	}

	private String _getSource(String criteria, String source) {
		if (Validator.isNotNull(criteria)) {
			Criteria deserializedCriteria = CriteriaSerializer.deserialize(
				criteria);

			String referredFilterString = deserializedCriteria.getFilterString(
				Criteria.Type.REFERRED);

			if (Validator.isNotNull(referredFilterString)) {
				return SegmentsEntryConstants.SOURCE_REFERRED;
			}
			else if (SegmentsEntryConstants.SOURCE_REFERRED.equals(source) &&
					 Validator.isNull(referredFilterString)) {

				return SegmentsEntryConstants.SOURCE_DEFAULT;
			}
		}

		if (Validator.isNull(source)) {
			return SegmentsEntryConstants.SOURCE_DEFAULT;
		}

		return source;
	}

	private int _getType(String source, int type) {
		if ((type == SegmentsEntryConstants.TYPE_DEFAULT) &&
			SegmentsEntryConstants.SOURCE_ASAH_FARO_BACKEND.equals(source)) {

			return SegmentsEntryConstants.TYPE_BATCH;
		}

		return type;
	}

	private boolean _isActive(boolean active, String source) {
		if (!active ||
			SegmentsEntryConstants.SOURCE_ASAH_FARO_BACKEND.equals(source) ||
			SegmentsEntryConstants.SOURCE_AUDIENCE.equals(source) ||
			ExportImportThreadLocal.isImportInProcess() ||
			FeatureFlagManagerUtil.isEnabled(
				CompanyConstants.SYSTEM, "LPD-78863")) {

			return active;
		}

		return false;
	}

	private void _reindexReferredSegmentsEntryRels(SegmentsEntry segmentsEntry)
		throws PortalException {

		List<SegmentsEntry> referredSegmentsEntries =
			segmentsEntryPersistence.findBySource(
				SegmentsEntryConstants.SOURCE_REFERRED);

		for (SegmentsEntry referredSegmentsEntry : referredSegmentsEntries) {
			Criteria criteria = referredSegmentsEntry.getCriteriaObj();

			Criteria.Criterion criterion = criteria.getCriterion(
				SegmentsEntrySegmentsCriteriaContributor.KEY);

			if (criterion == null) {
				continue;
			}

			String filterString = criterion.getFilterString();

			if (Validator.isNull(filterString) ||
				!filterString.contains(
					String.valueOf(segmentsEntry.getSegmentsEntryId()))) {

				continue;
			}

			_reindexSegmentsEntryRels2(referredSegmentsEntry);
		}
	}

	private void _reindexSegmentsEntryRels1(SegmentsEntry segmentsEntry)
		throws PortalException {

		_reindexSegmentsEntryRels2(segmentsEntry);

		_reindexReferredSegmentsEntryRels(segmentsEntry);
	}

	private void _reindexSegmentsEntryRels2(SegmentsEntry segmentsEntry) {
		TransactionCallbackUtil.registerCommitCallback(
			() -> {
				Message message = new Message();

				message.put("companyId", segmentsEntry.getCompanyId());
				message.put(
					"segmentsEntryId", segmentsEntry.getSegmentsEntryId());

				_messageBus.sendMessage(
					SegmentsDestinationNames.SEGMENTS_ENTRY_REINDEX, message);

				return null;
			});
	}

	private void _validateCriteria(String criteria) throws PortalException {
		if (Validator.isNull(criteria)) {
			return;
		}

		Criteria deserializedCriteria = CriteriaSerializer.deserialize(
			criteria);

		Map<String, Criteria.Criterion> criteriaMap =
			deserializedCriteria.getCriteria();

		if (criteriaMap == null) {
			return;
		}

		for (Map.Entry<String, Criteria.Criterion> entry :
				criteriaMap.entrySet()) {

			Criteria.Criterion criterion = entry.getValue();

			if (!Objects.equals(
					Criteria.Type.MODEL.getValue(), criterion.getTypeValue())) {

				continue;
			}

			String filterString = criterion.getFilterString();

			if (Validator.isNull(filterString)) {
				continue;
			}

			SegmentsCriteriaContributor segmentsCriteriaContributor =
				_getSegmentsCriteriaContributor(entry.getKey());

			if (segmentsCriteriaContributor == null) {
				continue;
			}

			EntityModel entityModel =
				segmentsCriteriaContributor.getEntityModel();

			if (entityModel == null) {
				continue;
			}

			if (entityModel instanceof BaseExpandoEntityModel) {
				BaseExpandoEntityModel baseExpandoEntityModel =
					(BaseExpandoEntityModel)entityModel;

				entityModel = baseExpandoEntityModel.getEntityModel(false);
			}

			FilterParser filterParser = _filterParserProvider.provide(
				entityModel);

			try {
				filterParser.parse(filterString);
			}
			catch (ExpressionVisitException expressionVisitException) {
				throw new SegmentsEntryCriteriaException(
					expressionVisitException);
			}
		}
	}

	private void _validateKey(
			long segmentsEntryId, long groupId, String segmentsEntryKey)
		throws PortalException {

		SegmentsEntry segmentsEntry = fetchSegmentsEntry(
			groupId, segmentsEntryKey);

		if ((segmentsEntry != null) &&
			(segmentsEntry.getSegmentsEntryId() != segmentsEntryId)) {

			throw new SegmentsEntryKeyException();
		}
	}

	private void _validateName(long groupId, Map<Locale, String> nameMap)
		throws PortalException {

		Locale defaultLocale = _portal.getSiteDefaultLocale(groupId);

		if (nameMap.isEmpty() || Validator.isNull(nameMap.get(defaultLocale))) {
			throw new SegmentsEntryNameException(
				"Name is null for locale " + defaultLocale.getDisplayName());
		}
	}

	private void _validateSegmentsExperiment(SegmentsEntry segmentsEntry)
		throws PortalException {

		List<SegmentsExperiment> segmentsExperiments =
			_segmentsExperimentLocalService.getSegmentsEntrySegmentsExperiments(
				segmentsEntry.getExternalReferenceCode(),
				segmentsEntry.getGroupId());

		for (SegmentsExperiment segmentsExperiment : segmentsExperiments) {
			if (segmentsExperiment.getStatus() ==
					SegmentsExperimentConstants.STATUS_RUNNING) {

				throw new LockedSegmentsEntryException();
			}
		}
	}

	@Reference
	private FilterParserProvider _filterParserProvider;

	@Reference
	private GroupLocalService _groupLocalService;

	@Reference
	private MessageBus _messageBus;

	@Reference
	private Portal _portal;

	@Reference
	private ResourceLocalService _resourceLocalService;

	@Reference
	private SegmentsCriteriaContributorRegistry
		_segmentsCriteriaContributorRegistry;

	@Reference
	private SegmentsEntryRelLocalService _segmentsEntryRelLocalService;

	@Reference
	private SegmentsEntryRoleLocalService _segmentsEntryRoleLocalService;

	@Reference
	private SegmentsExperienceLocalService _segmentsExperienceLocalService;

	@Reference
	private SegmentsExperiencePersistence _segmentsExperiencePersistence;

	@Reference
	private SegmentsExperimentLocalService _segmentsExperimentLocalService;

	@Reference
	private UserLocalService _userLocalService;

}