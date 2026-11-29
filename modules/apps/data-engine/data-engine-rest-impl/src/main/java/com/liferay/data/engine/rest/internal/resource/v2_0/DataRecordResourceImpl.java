/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.data.engine.rest.internal.resource.v2_0;

import com.liferay.counter.kernel.service.CounterLocalService;
import com.liferay.data.engine.constants.DataActionKeys;
import com.liferay.data.engine.model.DEDataListView;
import com.liferay.data.engine.rest.dto.v2_0.DataDefinition;
import com.liferay.data.engine.rest.dto.v2_0.DataRecord;
import com.liferay.data.engine.rest.internal.dto.v2_0.util.DataDefinitionUtil;
import com.liferay.data.engine.rest.internal.odata.entity.v2_0.DataRecordEntityModel;
import com.liferay.data.engine.rest.internal.security.permission.resource.util.DataRecordCollectionPermissionUtil;
import com.liferay.data.engine.rest.internal.security.permission.resource.util.DataRecordPermissionUtil;
import com.liferay.data.engine.rest.internal.storage.DefaultDataStorage;
import com.liferay.data.engine.rest.internal.storage.JSONDataStorage;
import com.liferay.data.engine.rest.internal.storage.util.DataStorageUtil;
import com.liferay.data.engine.rest.resource.v2_0.DataRecordResource;
import com.liferay.data.engine.service.DEDataListViewLocalService;
import com.liferay.data.engine.storage.DataStorage;
import com.liferay.dynamic.data.lists.model.DDLRecord;
import com.liferay.dynamic.data.lists.model.DDLRecordSet;
import com.liferay.dynamic.data.lists.model.DDLRecordSetVersion;
import com.liferay.dynamic.data.lists.service.DDLRecordLocalService;
import com.liferay.dynamic.data.lists.service.DDLRecordSetLocalService;
import com.liferay.dynamic.data.mapping.form.field.type.DDMFormFieldTypeServicesRegistry;
import com.liferay.dynamic.data.mapping.model.DDMStructure;
import com.liferay.dynamic.data.mapping.model.DDMStructureVersion;
import com.liferay.dynamic.data.mapping.service.DDMFieldLocalService;
import com.liferay.dynamic.data.mapping.service.DDMStorageLinkLocalService;
import com.liferay.dynamic.data.mapping.service.DDMStructureLayoutLocalService;
import com.liferay.dynamic.data.mapping.service.DDMStructureLocalService;
import com.liferay.dynamic.data.mapping.spi.converter.SPIDDMFormRuleConverter;
import com.liferay.dynamic.data.mapping.util.DDMIndexer;
import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.change.tracking.CTAware;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.json.JSONArray;
import com.liferay.portal.kernel.json.JSONFactory;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.json.JSONUtil;
import com.liferay.portal.kernel.language.Language;
import com.liferay.portal.kernel.log.Log;
import com.liferay.portal.kernel.log.LogFactoryUtil;
import com.liferay.portal.kernel.search.BooleanClauseOccur;
import com.liferay.portal.kernel.search.BooleanQuery;
import com.liferay.portal.kernel.search.Field;
import com.liferay.portal.kernel.search.Sort;
import com.liferay.portal.kernel.search.filter.BooleanFilter;
import com.liferay.portal.kernel.search.filter.QueryFilter;
import com.liferay.portal.kernel.security.auth.PrincipalThreadLocal;
import com.liferay.portal.kernel.security.permission.PermissionThreadLocal;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.util.GetterUtil;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.ListUtil;
import com.liferay.portal.kernel.util.Portal;
import com.liferay.portal.kernel.util.Validator;
import com.liferay.portal.kernel.workflow.WorkflowConstants;
import com.liferay.portal.odata.entity.EntityModel;
import com.liferay.portal.odata.entity.StringEntityField;
import com.liferay.portal.search.legacy.searcher.SearchRequestBuilderFactory;
import com.liferay.portal.search.sort.FieldSort;
import com.liferay.portal.search.sort.SortOrder;
import com.liferay.portal.vulcan.pagination.Page;
import com.liferay.portal.vulcan.pagination.Pagination;
import com.liferay.portal.vulcan.util.SearchUtil;

import jakarta.validation.ValidationException;

import jakarta.ws.rs.core.MultivaluedMap;

import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;
import org.osgi.service.component.annotations.ServiceScope;

/**
 * @author Jeyvison Nascimento
 */
@Component(
	properties = "OSGI-INF/liferay/rest/v2_0/data-record.properties",
	scope = ServiceScope.PROTOTYPE, service = DataRecordResource.class
)
@CTAware
public class DataRecordResourceImpl extends BaseDataRecordResourceImpl {

	@Override
	public void deleteDataRecord(Long dataRecordId) throws Exception {
		DataRecordPermissionUtil.check(
			PermissionThreadLocal.getPermissionChecker(),
			_ddlRecordLocalService.getDDLRecord(dataRecordId),
			DataActionKeys.DELETE_DATA_RECORD);

		DDLRecord ddlRecord = _ddlRecordLocalService.getDDLRecord(dataRecordId);

		DDLRecordSet ddlRecordSet = ddlRecord.getRecordSet();

		DDMStructure ddmStructure = ddlRecordSet.getDDMStructure();

		DataStorage dataStorage = _getDataStorage(
			ddmStructure.getStorageType());

		dataStorage.delete(ddlRecord.getDDMStorageId());

		_ddmStorageLinkLocalService.deleteClassStorageLink(
			ddlRecord.getDDMStorageId());

		_ddlRecordLocalService.deleteDDLRecord(dataRecordId);
	}

	@Override
	public Page<DataRecord> getDataDefinitionDataRecordsPage(
			Long dataDefinitionId, Long dataListViewId, String keywords,
			Pagination pagination, Sort[] sorts)
		throws Exception {

		return getDataRecordCollectionDataRecordsPage(
			_getDefaultDataRecordCollectionId(dataDefinitionId), dataListViewId,
			keywords, pagination, sorts);
	}

	@Override
	public DataRecord getDataRecord(Long dataRecordId) throws Exception {
		DataRecordPermissionUtil.check(
			PermissionThreadLocal.getPermissionChecker(),
			_ddlRecordLocalService.getDDLRecord(dataRecordId),
			DataActionKeys.VIEW_DATA_RECORD);

		return _toDataRecord(_ddlRecordLocalService.getDDLRecord(dataRecordId));
	}

	@Override
	public String getDataRecordCollectionDataRecordExport(
			Long dataRecordCollectionId, Pagination pagination)
		throws Exception {

		DataRecordCollectionPermissionUtil.check(
			PermissionThreadLocal.getPermissionChecker(),
			_ddlRecordSetLocalService.getDDLRecordSet(dataRecordCollectionId),
			DataActionKeys.EXPORT_DATA_RECORDS);

		return _export(
			transform(
				_ddlRecordLocalService.getRecords(
					dataRecordCollectionId, pagination.getStartPosition(),
					pagination.getEndPosition(), null),
				this::_toDataRecord));
	}

	@Override
	public Page<DataRecord> getDataRecordCollectionDataRecordsPage(
			Long dataRecordCollectionId, Long dataListViewId, String keywords,
			Pagination pagination, Sort[] sorts)
		throws Exception {

		DataRecordCollectionPermissionUtil.check(
			PermissionThreadLocal.getPermissionChecker(),
			_ddlRecordSetLocalService.getDDLRecordSet(dataRecordCollectionId),
			DataActionKeys.VIEW_DATA_RECORD);

		DDLRecordSet ddlRecordSet = _ddlRecordSetLocalService.getDDLRecordSet(
			dataRecordCollectionId);

		return SearchUtil.search(
			Collections.emptyMap(),
			booleanQuery -> {
				if (Validator.isNull(keywords)) {
					return;
				}

				BooleanQuery ddmContentBooleanQuery = new BooleanQuery();

				for (Locale locale :
						_language.getCompanyAvailableLocales(
							contextCompany.getCompanyId())) {

					ddmContentBooleanQuery.addTerm(
						Field.getLocalizedName(locale, "ddmContent"),
						StringBundler.concat("\"*", keywords, "*\""));
				}

				BooleanFilter booleanFilter =
					booleanQuery.getPreBooleanFilter();

				booleanFilter.add(
					new QueryFilter(ddmContentBooleanQuery),
					BooleanClauseOccur.MUST);
			},
			_getBooleanFilter(dataListViewId, ddlRecordSet),
			DDLRecord.class.getName(), null, pagination,
			queryConfig -> queryConfig.setSelectedFieldNames(
				Field.ENTRY_CLASS_PK),
			searchContext -> {
				if (sorts != null) {
					_searchRequestBuilderFactory.builder(
						searchContext
					).sorts(
						_getSearchSorts(ddlRecordSet.getDDMStructure(), sorts)
					);
				}

				searchContext.setAttribute(
					Field.STATUS, WorkflowConstants.STATUS_ANY);
				searchContext.setAttribute(
					"recordSetId", dataRecordCollectionId);
				searchContext.setAttribute(
					"recordSetScope", ddlRecordSet.getScope());
				searchContext.setCompanyId(contextCompany.getCompanyId());
				searchContext.setUserId(0);
			},
			null,
			document -> _toDataRecord(
				_ddlRecordLocalService.fetchRecord(
					GetterUtil.getLong(document.get(Field.ENTRY_CLASS_PK)))));
	}

	@Override
	public EntityModel getEntityModel(MultivaluedMap multivaluedMap)
		throws PortalException {

		long dataDefinitionId = GetterUtil.getLong(
			(String)multivaluedMap.getFirst("dataDefinitionId"));

		if (dataDefinitionId <= 0) {
			long dataRecordCollectionId = GetterUtil.getLong(
				(String)multivaluedMap.getFirst("dataRecordCollectionId"));

			if (dataRecordCollectionId <= 0) {
				return new DataRecordEntityModel(Collections.emptyList());
			}

			DDLRecordSet ddlRecordSet =
				_ddlRecordSetLocalService.getDDLRecordSet(
					dataRecordCollectionId);

			DDMStructure ddmStructure = ddlRecordSet.getDDMStructure();

			dataDefinitionId = ddmStructure.getStructureId();
		}

		if (dataDefinitionId <= 0) {
			return new DataRecordEntityModel(Collections.emptyList());
		}

		DDMStructure ddmStructure = _ddmStructureLocalService.getDDMStructure(
			dataDefinitionId);

		return new DataRecordEntityModel(
			transform(
				ddmStructure.getFieldNames(),
				fieldName -> new StringEntityField(
					fieldName, locale -> fieldName)));
	}

	@Override
	public DataRecord postDataDefinitionDataRecord(
			Long dataDefinitionId, DataRecord dataRecord)
		throws Exception {

		return postDataRecordCollectionDataRecord(
			_getDefaultDataRecordCollectionId(dataDefinitionId), dataRecord);
	}

	@Override
	public DataRecord postDataRecordCollectionDataRecord(
			Long dataRecordCollectionId, DataRecord dataRecord)
		throws Exception {

		DataRecordCollectionPermissionUtil.check(
			PermissionThreadLocal.getPermissionChecker(),
			_ddlRecordSetLocalService.getDDLRecordSet(dataRecordCollectionId),
			DataActionKeys.ADD_DATA_RECORD);

		DDLRecordSet ddlRecordSet = _ddlRecordSetLocalService.getRecordSet(
			dataRecordCollectionId);

		dataRecord.setDataRecordCollectionId(() -> dataRecordCollectionId);

		DDMStructure ddmStructure = ddlRecordSet.getDDMStructure();

		DataStorage dataStorage = _getDataStorage(
			ddmStructure.getStorageType());

		long ddmStorageId = dataStorage.save(
			ddlRecordSet.getRecordSetId(), dataRecord.getDataRecordValues(),
			ddlRecordSet.getGroupId());

		DDLRecordSetVersion ddlRecordSetVersion =
			ddlRecordSet.getRecordSetVersion();

		DDMStructureVersion ddmStructureVersion =
			ddlRecordSetVersion.getDDMStructureVersion();

		_ddmStorageLinkLocalService.addStorageLink(
			_portal.getClassNameId(DataRecord.class.getName()), ddmStorageId,
			ddmStructureVersion.getStructureVersionId(), new ServiceContext());

		return _toDataRecord(
			_ddlRecordLocalService.addRecord(
				PrincipalThreadLocal.getUserId(), ddlRecordSet.getGroupId(),
				ddmStorageId, dataRecord.getDataRecordCollectionId(),
				StringPool.BLANK, 0, new ServiceContext()));
	}

	@Override
	public DataRecord putDataRecord(Long dataRecordId, DataRecord dataRecord)
		throws Exception {

		DataRecordPermissionUtil.check(
			PermissionThreadLocal.getPermissionChecker(),
			_ddlRecordLocalService.getDDLRecord(dataRecordId),
			DataActionKeys.UPDATE_DATA_RECORD);

		DDLRecord ddlRecord = _ddlRecordLocalService.getRecord(dataRecordId);

		DDLRecordSet ddlRecordSet = ddlRecord.getRecordSet();

		dataRecord.setDataRecordCollectionId(ddlRecordSet::getRecordSetId);

		dataRecord.setId(() -> dataRecordId);

		DDMStructure ddmStructure = ddlRecordSet.getDDMStructure();

		DataStorage dataStorage = _getDataStorage(
			ddmStructure.getStorageType());

		long ddmStorageId = dataStorage.save(
			ddlRecordSet.getRecordSetId(), dataRecord.getDataRecordValues(),
			ddlRecord.getGroupId());

		DDLRecordSetVersion ddlRecordSetVersion =
			ddlRecordSet.getRecordSetVersion();

		DDMStructureVersion ddmStructureVersion =
			ddlRecordSetVersion.getDDMStructureVersion();

		_ddmStorageLinkLocalService.addStorageLink(
			_portal.getClassNameId(DataRecord.class.getName()), ddmStorageId,
			ddmStructureVersion.getStructureVersionId(), new ServiceContext());

		_ddlRecordLocalService.updateRecord(
			PrincipalThreadLocal.getUserId(), dataRecordId, ddmStorageId,
			new ServiceContext() {
				{
					setAttribute("status", ddlRecord.getStatus());
				}
			});

		return dataRecord;
	}

	@Activate
	protected void activate() {
		DataStorage dataStorage = new DefaultDataStorage(
			_counterLocalService, _ddlRecordSetLocalService,
			_ddmFieldLocalService, _ddmStructureLocalService);

		_dataStorages = HashMapBuilder.<String, DataStorage>put(
			"default", dataStorage
		).put(
			"json", new JSONDataStorage(dataStorage)
		).build();
	}

	@Override
	protected void preparePatch(
		DataRecord dataRecord, DataRecord existingDataRecord) {

		if (dataRecord.getDataRecordValues() == null) {
			return;
		}

		existingDataRecord.setDataRecordValues(
			() -> {
				DataRecord getDataRecord = getDataRecord(
					existingDataRecord.getId());

				Map<String, Object> dataRecordValues =
					getDataRecord.getDataRecordValues();

				dataRecordValues.putAll(dataRecord.getDataRecordValues());

				return dataRecordValues;
			});
	}

	private String _export(List<DataRecord> dataRecords) throws Exception {
		if (ListUtil.isEmpty(dataRecords)) {
			return StringPool.BLANK;
		}

		DataRecord dataRecord = dataRecords.get(0);

		DDLRecordSet ddlRecordSet = _ddlRecordSetLocalService.getRecordSet(
			dataRecord.getDataRecordCollectionId());

		DataDefinition dataDefinition = DataDefinitionUtil.toDataDefinition(
			_ddmFormFieldTypeServicesRegistry, ddlRecordSet.getDDMStructure(),
			_ddmStructureLayoutLocalService, _ddmStructureLocalService, null,
			_spiDDMFormRuleConverter);

		JSONArray jsonArray = _jsonFactory.createJSONArray();

		for (DataRecord record : dataRecords) {
			jsonArray.put(_toJSON(dataDefinition, record));
		}

		return jsonArray.toString();
	}

	private BooleanFilter _getBooleanFilter(
			Long dataListViewId, DDLRecordSet ddlRecordSet)
		throws Exception {

		BooleanFilter booleanFilter = new BooleanFilter();

		if (Validator.isNull(dataListViewId)) {
			return booleanFilter;
		}

		DEDataListView deDataListView =
			_deDataListViewLocalService.getDEDataListView(dataListViewId);

		JSONObject jsonObject = _jsonFactory.createJSONObject(
			deDataListView.getAppliedFilters());

		String[] fieldNames = JSONUtil.toStringArray(
			_jsonFactory.createJSONArray(deDataListView.getFieldNames()));

		for (String fieldName : fieldNames) {
			JSONArray jsonArray = (JSONArray)jsonObject.get(fieldName);

			if (jsonArray == null) {
				continue;
			}

			BooleanFilter fieldBooleanFilter = new BooleanFilter();

			for (String value : JSONUtil.toStringArray(jsonArray)) {
				DDMStructure ddmStructure = ddlRecordSet.getDDMStructure();

				String fieldType = ddmStructure.getFieldType(fieldName);

				if (fieldType.equals("select")) {
					value = StringBundler.concat(
						StringPool.OPEN_BRACKET, value,
						StringPool.CLOSE_BRACKET);
				}

				fieldBooleanFilter.add(
					_ddmIndexer.createFieldValueQueryFilter(
						ddmStructure,
						ddmStructure.getFieldProperty(
							fieldName, "fieldReference"),
						contextAcceptLanguage.getPreferredLocale(), value),
					BooleanClauseOccur.SHOULD);
			}

			booleanFilter.add(fieldBooleanFilter, BooleanClauseOccur.MUST);
		}

		return booleanFilter;
	}

	private DataStorage _getDataStorage(String dataStorageType) {
		if (Validator.isNull(dataStorageType)) {
			throw new ValidationException("Data storage type is null");
		}

		DataStorage dataStorage = _dataStorages.get(dataStorageType);

		if (dataStorage == null) {
			throw new ValidationException(
				"Unsupported data storage type: " + dataStorageType);
		}

		return dataStorage;
	}

	private long _getDefaultDataRecordCollectionId(Long dataDefinitionId)
		throws Exception {

		DDMStructure ddmStructure = _ddmStructureLocalService.getStructure(
			dataDefinitionId);

		DDLRecordSet ddlRecordSet = _ddlRecordSetLocalService.getRecordSet(
			ddmStructure.getGroupId(), ddmStructure.getStructureKey());

		return ddlRecordSet.getRecordSetId();
	}

	private com.liferay.portal.search.sort.Sort[] _getSearchSorts(
			DDMStructure ddmStructure, Sort[] sorts)
		throws PortalException {

		return transform(
			sorts,
			sort -> {
				SortOrder sortOrder = SortOrder.ASC;

				if (sort.isReverse()) {
					sortOrder = SortOrder.DESC;
				}

				return _ddmIndexer.createDDMStructureFieldSort(
					ddmStructure, sort.getFieldName(),
					contextAcceptLanguage.getPreferredLocale(), sortOrder);
			},
			FieldSort.class);
	}

	private DataRecord _toDataRecord(DDLRecord ddlRecord) throws Exception {
		if (ddlRecord == null) {
			return null;
		}

		DDLRecordSet ddlRecordSet = ddlRecord.getRecordSet();

		DDMStructure ddmStructure = ddlRecordSet.getDDMStructure();

		DataStorage dataStorage = _getDataStorage(
			ddmStructure.getStorageType());

		return new DataRecord() {
			{
				setDataRecordCollectionId(ddlRecordSet::getRecordSetId);
				setDataRecordValues(
					() -> dataStorage.get(
						ddmStructure.getStructureId(),
						ddlRecord.getDDMStorageId()));
				setId(ddlRecord::getRecordId);
				setStatus(ddlRecord::getStatus);
			}
		};
	}

	private String _toJSON(
		DataDefinition dataDefinition, DataRecord dataRecord) {

		try {
			return DataStorageUtil.toJSON(
				dataDefinition, dataRecord.getDataRecordValues());
		}
		catch (Exception exception) {
			if (_log.isDebugEnabled()) {
				_log.debug(exception);
			}

			return StringPool.BLANK;
		}
	}

	private static final Log _log = LogFactoryUtil.getLog(
		DataRecordResourceImpl.class);

	@Reference
	private CounterLocalService _counterLocalService;

	private Map<String, DataStorage> _dataStorages;

	@Reference
	private DDLRecordLocalService _ddlRecordLocalService;

	@Reference
	private DDLRecordSetLocalService _ddlRecordSetLocalService;

	@Reference
	private DDMFieldLocalService _ddmFieldLocalService;

	@Reference
	private DDMFormFieldTypeServicesRegistry _ddmFormFieldTypeServicesRegistry;

	@Reference
	private DDMIndexer _ddmIndexer;

	@Reference
	private DDMStorageLinkLocalService _ddmStorageLinkLocalService;

	@Reference
	private DDMStructureLayoutLocalService _ddmStructureLayoutLocalService;

	@Reference
	private DDMStructureLocalService _ddmStructureLocalService;

	@Reference
	private DEDataListViewLocalService _deDataListViewLocalService;

	@Reference
	private JSONFactory _jsonFactory;

	@Reference
	private Language _language;

	@Reference
	private Portal _portal;

	@Reference
	private SearchRequestBuilderFactory _searchRequestBuilderFactory;

	@Reference
	private SPIDDMFormRuleConverter _spiDDMFormRuleConverter;

}