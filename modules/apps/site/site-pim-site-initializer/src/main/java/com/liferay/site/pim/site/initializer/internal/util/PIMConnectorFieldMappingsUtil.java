/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.site.pim.site.initializer.internal.util;

import com.liferay.list.type.model.ListTypeEntry;
import com.liferay.list.type.service.ListTypeEntryLocalServiceUtil;
import com.liferay.object.constants.ObjectFieldConstants;
import com.liferay.object.constants.ObjectFolderConstants;
import com.liferay.object.constants.ObjectRelationshipConstants;
import com.liferay.object.model.ObjectDefinition;
import com.liferay.object.model.ObjectEntry;
import com.liferay.object.model.ObjectField;
import com.liferay.object.model.ObjectFolder;
import com.liferay.object.model.ObjectRelationship;
import com.liferay.object.service.ObjectDefinitionLocalServiceUtil;
import com.liferay.object.service.ObjectEntryLocalServiceUtil;
import com.liferay.object.service.ObjectFieldLocalServiceUtil;
import com.liferay.object.service.ObjectFolderLocalServiceUtil;
import com.liferay.object.service.ObjectRelationshipLocalServiceUtil;
import com.liferay.petra.function.UnsafeBiConsumer;
import com.liferay.petra.function.transform.TransformUtil;
import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.dao.orm.QueryUtil;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.json.JSONArray;
import com.liferay.portal.kernel.json.JSONUtil;
import com.liferay.portal.kernel.log.Log;
import com.liferay.portal.kernel.log.LogFactoryUtil;
import com.liferay.portal.kernel.util.GetterUtil;
import com.liferay.portal.kernel.util.ListUtil;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.MapUtil;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.kernel.util.Validator;
import com.liferay.portal.kernel.workflow.WorkflowConstants;
import com.liferay.site.pim.site.initializer.connector.PIMConnector;
import com.liferay.site.pim.site.initializer.connector.PIMConnectorChannelField;
import com.liferay.site.pim.site.initializer.constants.PIMObjectDefinitionConstants;

import java.io.Serializable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * @author Stefano Motta
 */
public class PIMConnectorFieldMappingsUtil {

	public static ListTypeEntry fetchListTypeEntry(
		ObjectDefinition objectDefinition, ObjectEntry objectEntry,
		Map<String, Serializable> values) {

		if (isFixedValue(objectEntry)) {
			return null;
		}

		return _fetchListTypeEntry(
			objectDefinition,
			MapUtil.getString(objectEntry.getValues(), "sourceFieldName"),
			values);
	}

	public static List<ObjectEntry> filterObjectEntries(
		ObjectDefinition objectDefinition,
		List<ObjectEntry> pimFieldMappingObjectEntries) {

		if (ListUtil.isEmpty(pimFieldMappingObjectEntries)) {
			return Collections.emptyList();
		}

		List<ObjectEntry> objectEntries = ListUtil.filter(
			pimFieldMappingObjectEntries,
			objectEntry -> Objects.equals(
				objectDefinition.getClassName(),
				MapUtil.getString(objectEntry.getValues(), "sourceClassName")));

		if (!objectEntries.isEmpty()) {
			return objectEntries;
		}

		return ListUtil.filter(
			pimFieldMappingObjectEntries,
			objectEntry -> Validator.isNull(
				MapUtil.getString(objectEntry.getValues(), "sourceClassName")));
	}

	public static String getAPIURL(long companyId) {
		ObjectDefinition objectDefinition =
			ObjectDefinitionLocalServiceUtil.
				fetchObjectDefinitionByExternalReferenceCode(
					PIMObjectDefinitionConstants.
						EXTERNAL_REFERENCE_CODE_CONNECTOR_FIELD_MAPPING,
					companyId);

		if (objectDefinition == null) {
			return StringPool.BLANK;
		}

		return "/o" + objectDefinition.getRESTContextPath();
	}

	public static Object getChannelFieldValue(
			ObjectDefinition objectDefinition,
			PIMConnectorChannelField pimConnectorChannelField,
			Map<String, List<ObjectEntry>> pimFieldMappingObjectEntriesMap,
			Map<String, ObjectEntry> pimFieldMappingRuleObjectEntriesMap,
			ObjectEntry pimProductObjectEntry, Map<String, Serializable> values)
		throws PortalException {

		List<String> pimConnectorChannelFieldValues = new ArrayList<>();
		ObjectEntry pimFieldMappingRuleObjectEntry =
			pimFieldMappingRuleObjectEntriesMap.get(
				pimConnectorChannelField.getName());

		for (ObjectEntry pimFieldMappingObjectEntry :
				filterObjectEntries(
					objectDefinition,
					pimFieldMappingObjectEntriesMap.get(
						pimConnectorChannelField.getName()))) {

			pimConnectorChannelFieldValues.addAll(
				TransformUtil.transform(
					getValues(
						objectDefinition, pimFieldMappingObjectEntry,
						pimProductObjectEntry, values),
					value -> {
						if (pimConnectorChannelField.isMultiple()) {
							value =
								PIMConnectorFieldMappingRulesUtil.applyRules(
									pimFieldMappingRuleObjectEntry, value);
						}

						if (Validator.isNotNull(value)) {
							return value;
						}

						if (pimConnectorChannelField.isMultiple() &&
							isRepeatableGroupPath(pimFieldMappingObjectEntry)) {

							return StringPool.BLANK;
						}

						return null;
					}));
		}

		if (pimConnectorChannelFieldValues.isEmpty()) {
			return null;
		}

		String type = pimConnectorChannelField.getType();

		if (pimConnectorChannelField.isMultiple()) {
			return JSONUtil.putAll(
				TransformUtil.transformToArray(
					pimConnectorChannelFieldValues,
					pimConnectorChannelFieldValue -> {
						if (Validator.isNull(pimConnectorChannelFieldValue)) {
							return StringPool.BLANK;
						}

						return _toObject(
							pimConnectorChannelField,
							pimConnectorChannelFieldValue);
					},
					Object.class));
		}

		if (Objects.equals(type, ObjectFieldConstants.BUSINESS_TYPE_TEXT)) {
			String pimConnectorChannelFieldValue =
				pimConnectorChannelFieldValues.get(0);

			if (!PIMConnectorFieldMappingRulesUtil.isUseFirstNonemptySource(
					pimFieldMappingRuleObjectEntry)) {

				pimConnectorChannelFieldValue = StringUtil.merge(
					pimConnectorChannelFieldValues, StringPool.SPACE);
			}

			pimConnectorChannelFieldValue =
				PIMConnectorFieldMappingRulesUtil.applyRules(
					pimFieldMappingRuleObjectEntry,
					pimConnectorChannelFieldValue);

			if (Validator.isNull(pimConnectorChannelFieldValue)) {
				return null;
			}

			return pimConnectorChannelFieldValue;
		}

		return _toObject(
			pimConnectorChannelField, pimConnectorChannelFieldValues.get(0));
	}

	public static JSONArray getChannelFieldValuesJSONArray(
			ObjectDefinition objectDefinition,
			PIMConnectorChannelField pimConnectorChannelField,
			Map<String, List<ObjectEntry>> pimFieldMappingObjectEntriesMap,
			ObjectEntry pimFieldMappingRuleObjectEntry,
			UnsafeBiConsumer<ObjectEntry, Map<String, Object>, Exception>
				unsafeBiConsumer)
		throws Exception {

		List<ObjectEntry> pimFieldMappingObjectEntries = filterObjectEntries(
			objectDefinition,
			pimFieldMappingObjectEntriesMap.get(
				pimConnectorChannelField.getName()));

		if (pimFieldMappingObjectEntries.isEmpty()) {
			return null;
		}

		Map<String, Object> pimConnectorChannelFieldValuesMap =
			new LinkedHashMap<>();

		for (ObjectEntry pimFieldMappingObjectEntry :
				pimFieldMappingObjectEntries) {

			if (!pimConnectorChannelFieldValuesMap.isEmpty() &&
				PIMConnectorFieldMappingRulesUtil.isUseFirstNonemptySource(
					pimFieldMappingRuleObjectEntry)) {

				break;
			}

			unsafeBiConsumer.accept(
				pimFieldMappingObjectEntry, pimConnectorChannelFieldValuesMap);
		}

		Collection<Object> pimConnectorChannelFieldValues =
			pimConnectorChannelFieldValuesMap.values();

		return JSONUtil.putAll(pimConnectorChannelFieldValues.toArray());
	}

	public static String getLabel(
		Locale locale, ObjectDefinition objectDefinition,
		String sourceFieldName) {

		List<String> sourceFieldPathParts = getSourceFieldPathParts(
			sourceFieldName);

		List<ObjectRelationship> objectRelationships = _getObjectRelationships(
			objectDefinition, sourceFieldPathParts);

		if (objectRelationships == null) {
			return StringPool.BLANK;
		}

		List<String> labels = new ArrayList<>();
		long parentObjectFieldId = 0;
		ObjectDefinition relatedObjectDefinition = objectDefinition;

		for (ObjectRelationship objectRelationship : objectRelationships) {
			relatedObjectDefinition =
				ObjectDefinitionLocalServiceUtil.fetchObjectDefinition(
					objectRelationship.getObjectDefinitionId2());

			labels.add(relatedObjectDefinition.getLabel(locale));

			parentObjectFieldId = objectRelationship.getObjectFieldId2();
		}

		ObjectField objectField = ObjectFieldLocalServiceUtil.fetchObjectField(
			relatedObjectDefinition.getObjectDefinitionId(),
			sourceFieldPathParts.getLast());

		if ((objectField == null) ||
			(!objectRelationships.isEmpty() &&
			 (objectField.getObjectFieldId() == parentObjectFieldId))) {

			return StringPool.BLANK;
		}

		labels.add(objectField.getLabel(locale));

		return StringUtil.merge(labels, " › ");
	}

	public static String getLabel(
		ObjectDefinition objectDefinition, ObjectEntry objectEntry) {

		return getLabel(
			LocaleUtil.US, objectDefinition,
			MapUtil.getString(objectEntry.getValues(), "sourceFieldName"));
	}

	public static List<ObjectEntry> getLeafObjectEntries(
			ObjectDefinition objectDefinition,
			ObjectEntry pimFieldMappingObjectEntry,
			ObjectEntry pimProductObjectEntry)
		throws PortalException {

		if (pimProductObjectEntry == null) {
			return Collections.emptyList();
		}

		if (!isRepeatableGroupPath(pimFieldMappingObjectEntry)) {
			return Collections.singletonList(pimProductObjectEntry);
		}

		List<ObjectRelationship> objectRelationships = _getObjectRelationships(
			objectDefinition,
			getSourceFieldPathParts(
				MapUtil.getString(
					pimFieldMappingObjectEntry.getValues(),
					"sourceFieldName")));

		if (objectRelationships == null) {
			return Collections.emptyList();
		}

		return _getLeafObjectEntries(
			objectRelationships, pimProductObjectEntry);
	}

	public static List<ObjectEntry> getObjectEntries(ObjectEntry objectEntry)
		throws PortalException {

		ObjectRelationship objectRelationship =
			ObjectRelationshipLocalServiceUtil.
				fetchObjectRelationshipByExternalReferenceCode(
					"L_PIM_CONNECTOR_TO_PIM_CONNECTOR_FIELD_MAPPINGS",
					objectEntry.getObjectDefinitionId());

		if (objectRelationship == null) {
			return Collections.emptyList();
		}

		return ListUtil.sort(
			ObjectEntryLocalServiceUtil.getRelatedObjectEntries(
				objectEntry.getGroupId(),
				objectRelationship.getObjectRelationshipId(), null, false,
				objectEntry.getObjectEntryId(), true, null, QueryUtil.ALL_POS,
				QueryUtil.ALL_POS, null),
			Comparator.comparingInt(
				curObjectEntry -> MapUtil.getInteger(
					curObjectEntry.getValues(), "priority")));
	}

	public static Map<String, Serializable> getObjectEntryValues(
			ObjectEntry objectEntry)
		throws PortalException {

		Map<String, Serializable> values = new HashMap<>(
			ObjectEntryLocalServiceUtil.getValues(objectEntry));

		Map<String, Object> modelAttributes = objectEntry.getModelAttributes();

		for (ObjectField objectField :
				ObjectFieldLocalServiceUtil.getObjectFields(
					objectEntry.getObjectDefinitionId())) {

			if (!objectField.isSystem()) {
				continue;
			}

			Object value = modelAttributes.get(objectField.getDBColumnName());

			if (value == null) {
				continue;
			}

			if (Objects.equals(objectField.getName(), "status")) {
				value = WorkflowConstants.getStatusLabel(
					GetterUtil.getInteger(value));
			}

			values.put(objectField.getName(), (Serializable)value);
		}

		return values;
	}

	public static List<ObjectRelationship>
		getRepeatableGroupObjectRelationships(
			ObjectDefinition objectDefinition) {

		ObjectFolder objectFolder = _fetchRepeatableGroupsObjectFolder(
			objectDefinition.getCompanyId());

		return ListUtil.filter(
			ObjectRelationshipLocalServiceUtil.getObjectRelationships(
				objectDefinition.getObjectDefinitionId(), true),
			objectRelationship -> _isRepeatableGroupObjectRelationship(
				objectFolder, objectRelationship));
	}

	public static List<String> getSourceFieldPathParts(String sourceFieldName) {
		if (Validator.isNull(sourceFieldName)) {
			return Collections.emptyList();
		}

		List<String> sourceFieldPathParts = ListUtil.filter(
			ListUtil.fromArray(
				StringUtil.split(sourceFieldName, StringPool.SLASH)),
			Validator::isNotNull);

		if ((sourceFieldPathParts.size() == 1) &&
			!Objects.equals(sourceFieldPathParts.get(0), sourceFieldName)) {

			return Collections.emptyList();
		}

		return sourceFieldPathParts;
	}

	public static String getValue(
			ObjectDefinition objectDefinition,
			ObjectEntry pimFieldMappingObjectEntry,
			ObjectEntry pimProductObjectEntry, Map<String, Serializable> values)
		throws PortalException {

		return StringUtil.merge(
			ListUtil.filter(
				getValues(
					objectDefinition, pimFieldMappingObjectEntry,
					pimProductObjectEntry, values),
				Validator::isNotNull),
			StringPool.SPACE);
	}

	public static List<String> getValues(
			ObjectDefinition objectDefinition,
			ObjectEntry pimFieldMappingObjectEntry,
			ObjectEntry pimProductObjectEntry, Map<String, Serializable> values)
		throws PortalException {

		if (!isRepeatableGroupPath(pimFieldMappingObjectEntry)) {
			return Collections.singletonList(
				_getValue(
					objectDefinition, pimFieldMappingObjectEntry, values));
		}

		List<String> sourceFieldPathParts = getSourceFieldPathParts(
			MapUtil.getString(
				pimFieldMappingObjectEntry.getValues(), "sourceFieldName"));

		List<ObjectRelationship> objectRelationships = _getObjectRelationships(
			objectDefinition, sourceFieldPathParts);

		if ((objectRelationships == null) || (pimProductObjectEntry == null)) {
			return Collections.emptyList();
		}

		ObjectRelationship objectRelationship = objectRelationships.getLast();

		ObjectDefinition relatedObjectDefinition =
			ObjectDefinitionLocalServiceUtil.fetchObjectDefinition(
				objectRelationship.getObjectDefinitionId2());

		String objectFieldName = sourceFieldPathParts.getLast();

		ObjectField objectField = ObjectFieldLocalServiceUtil.fetchObjectField(
			relatedObjectDefinition.getObjectDefinitionId(), objectFieldName);

		if (objectField == null) {
			return Collections.emptyList();
		}

		return TransformUtil.transform(
			_getLeafObjectEntries(objectRelationships, pimProductObjectEntry),
			objectEntry -> _getValue(
				relatedObjectDefinition, objectFieldName,
				getObjectEntryValues(objectEntry)));
	}

	public static boolean isCategories(ObjectEntry objectEntry) {
		return Objects.equals(
			MapUtil.getString(objectEntry.getValues(), "type"), "categories");
	}

	public static boolean isFixedValue(ObjectEntry objectEntry) {
		return Objects.equals(
			MapUtil.getString(objectEntry.getValues(), "type"), "fixedValue");
	}

	public static boolean isMappingComplete(
		List<ObjectEntry> objectEntries, PIMConnector pimConnector) {

		if (pimConnector == null) {
			return false;
		}

		Set<String> mappedChannelFieldNames = new HashSet<>();

		for (ObjectEntry objectEntry : objectEntries) {
			if (!_isMapped(objectEntry)) {
				continue;
			}

			mappedChannelFieldNames.add(
				MapUtil.getString(objectEntry.getValues(), "channelFieldName"));
		}

		for (PIMConnectorChannelField pimConnectorChannelField :
				pimConnector.getPIMConnectorChannelFields()) {

			if (pimConnectorChannelField.isRequired() &&
				!mappedChannelFieldNames.contains(
					pimConnectorChannelField.getName())) {

				return false;
			}
		}

		return true;
	}

	public static boolean isMappingComplete(
			ObjectEntry objectEntry, PIMConnector pimConnector)
		throws PortalException {

		if (pimConnector == null) {
			return false;
		}

		if (!ListUtil.exists(
				pimConnector.getPIMConnectorChannelFields(),
				PIMConnectorChannelField::isRequired)) {

			return true;
		}

		return isMappingComplete(getObjectEntries(objectEntry), pimConnector);
	}

	public static boolean isRepeatableGroupPath(ObjectEntry objectEntry) {
		if (isFixedValue(objectEntry)) {
			return false;
		}

		List<String> sourceFieldPathParts = getSourceFieldPathParts(
			MapUtil.getString(objectEntry.getValues(), "sourceFieldName"));

		if (sourceFieldPathParts.size() > 1) {
			return true;
		}

		return false;
	}

	public static boolean isTags(ObjectEntry objectEntry) {
		return Objects.equals(
			MapUtil.getString(objectEntry.getValues(), "type"), "tags");
	}

	private static ListTypeEntry _fetchListTypeEntry(
		ObjectDefinition objectDefinition, String objectFieldName,
		Map<String, Serializable> values) {

		String value = MapUtil.getString(values, objectFieldName);

		if (Validator.isNull(value)) {
			return null;
		}

		ObjectField objectField = ObjectFieldLocalServiceUtil.fetchObjectField(
			objectDefinition.getObjectDefinitionId(), objectFieldName);

		if ((objectField == null) ||
			!objectField.compareBusinessType(
				ObjectFieldConstants.BUSINESS_TYPE_PICKLIST)) {

			return null;
		}

		return ListTypeEntryLocalServiceUtil.fetchListTypeEntry(
			objectField.getListTypeDefinitionId(), value);
	}

	private static ObjectFolder _fetchRepeatableGroupsObjectFolder(
		long companyId) {

		return ObjectFolderLocalServiceUtil.
			fetchObjectFolderByExternalReferenceCode(
				ObjectFolderConstants.
					EXTERNAL_REFERENCE_CODE_STRUCTURE_REPEATABLE_GROUPS,
				companyId);
	}

	private static List<ObjectEntry> _getLeafObjectEntries(
			List<ObjectRelationship> objectRelationships,
			ObjectEntry pimProductObjectEntry)
		throws PortalException {

		List<ObjectEntry> objectEntries = Collections.singletonList(
			pimProductObjectEntry);

		for (ObjectRelationship objectRelationship : objectRelationships) {
			List<ObjectEntry> repeatableGroupObjectEntries = new ArrayList<>();

			for (ObjectEntry objectEntry : objectEntries) {
				List<ObjectEntry> childObjectEntries = new ArrayList<>(
					ObjectEntryLocalServiceUtil.getRelatedObjectEntries(
						objectEntry.getGroupId(),
						objectRelationship.getObjectRelationshipId(), null,
						false, objectEntry.getObjectEntryId(), true, null,
						QueryUtil.ALL_POS, QueryUtil.ALL_POS, null));

				childObjectEntries.sort(
					Comparator.comparingLong(ObjectEntry::getObjectEntryId));

				repeatableGroupObjectEntries.addAll(childObjectEntries);
			}

			objectEntries = repeatableGroupObjectEntries;
		}

		return objectEntries;
	}

	private static List<ObjectRelationship> _getObjectRelationships(
		ObjectDefinition objectDefinition, List<String> sourceFieldPathParts) {

		if (sourceFieldPathParts.isEmpty()) {
			return null;
		}

		List<ObjectRelationship> objectRelationships = new ArrayList<>();

		long objectDefinitionId = objectDefinition.getObjectDefinitionId();
		ObjectFolder objectFolder = _fetchRepeatableGroupsObjectFolder(
			objectDefinition.getCompanyId());

		for (String name :
				sourceFieldPathParts.subList(
					0, sourceFieldPathParts.size() - 1)) {

			ObjectRelationship objectRelationship =
				ObjectRelationshipLocalServiceUtil.
					fetchObjectRelationshipByObjectDefinitionId1(
						objectDefinitionId, name);

			if ((objectRelationship == null) ||
				!_isRepeatableGroupObjectRelationship(
					objectFolder, objectRelationship)) {

				return null;
			}

			objectRelationships.add(objectRelationship);

			objectDefinitionId = objectRelationship.getObjectDefinitionId2();
		}

		return objectRelationships;
	}

	private static String _getValue(
		ObjectDefinition objectDefinition, ObjectEntry objectEntry,
		Map<String, Serializable> values) {

		if (isFixedValue(objectEntry)) {
			return MapUtil.getString(objectEntry.getValues(), "value");
		}

		ListTypeEntry listTypeEntry = fetchListTypeEntry(
			objectDefinition, objectEntry, values);

		if (listTypeEntry != null) {
			return listTypeEntry.getName(LocaleUtil.US);
		}

		return MapUtil.getString(
			values,
			MapUtil.getString(objectEntry.getValues(), "sourceFieldName"));
	}

	private static String _getValue(
		ObjectDefinition objectDefinition, String objectFieldName,
		Map<String, Serializable> values) {

		ListTypeEntry listTypeEntry = _fetchListTypeEntry(
			objectDefinition, objectFieldName, values);

		if (listTypeEntry != null) {
			return listTypeEntry.getName(LocaleUtil.US);
		}

		return MapUtil.getString(values, objectFieldName);
	}

	private static boolean _isMapped(ObjectEntry objectEntry) {
		if (isCategories(objectEntry) || isTags(objectEntry)) {
			return true;
		}

		if (isFixedValue(objectEntry)) {
			return Validator.isNotNull(
				MapUtil.getString(objectEntry.getValues(), "value"));
		}

		return Validator.isNotNull(
			MapUtil.getString(objectEntry.getValues(), "sourceFieldName"));
	}

	private static boolean _isRepeatableGroupObjectRelationship(
		ObjectFolder objectFolder, ObjectRelationship objectRelationship) {

		if (!objectRelationship.isEdge() ||
			!Objects.equals(
				objectRelationship.getType(),
				ObjectRelationshipConstants.TYPE_ONE_TO_MANY) ||
			(objectFolder == null)) {

			return false;
		}

		ObjectDefinition objectDefinition =
			ObjectDefinitionLocalServiceUtil.fetchObjectDefinition(
				objectRelationship.getObjectDefinitionId2());

		if ((objectDefinition != null) &&
			(objectDefinition.getObjectFolderId() ==
				objectFolder.getObjectFolderId())) {

			return true;
		}

		return false;
	}

	private static Object _toObject(
		PIMConnectorChannelField pimConnectorChannelField, String value) {

		String type = pimConnectorChannelField.getType();

		if (Objects.equals(type, ObjectFieldConstants.BUSINESS_TYPE_BOOLEAN)) {
			return Boolean.valueOf(value);
		}

		try {
			if (Objects.equals(
					type, ObjectFieldConstants.BUSINESS_TYPE_DECIMAL)) {

				return Double.valueOf(value);
			}

			if (Objects.equals(
					type, ObjectFieldConstants.BUSINESS_TYPE_INTEGER) ||
				Objects.equals(
					type, ObjectFieldConstants.BUSINESS_TYPE_LONG_INTEGER)) {

				return Long.valueOf(value);
			}
		}
		catch (NumberFormatException numberFormatException) {
			if (_log.isWarnEnabled()) {
				_log.warn(
					StringBundler.concat(
						"Unable to convert ",
						pimConnectorChannelField.getName(), " to ", type),
					numberFormatException);
			}
		}

		return value;
	}

	private static final Log _log = LogFactoryUtil.getLog(
		PIMConnectorFieldMappingsUtil.class);

}