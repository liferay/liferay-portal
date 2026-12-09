/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.site.cms.site.initializer.util;

import com.liferay.depot.model.DepotEntry;
import com.liferay.list.type.model.ListTypeDefinition;
import com.liferay.list.type.model.ListTypeEntry;
import com.liferay.list.type.service.ListTypeDefinitionLocalServiceUtil;
import com.liferay.list.type.service.ListTypeEntryLocalServiceUtil;
import com.liferay.object.constants.ObjectEntryFolderConstants;
import com.liferay.object.constants.ObjectFieldConstants;
import com.liferay.object.constants.ObjectFieldSettingConstants;
import com.liferay.object.constants.ObjectFieldValidationConstants;
import com.liferay.object.field.setting.util.ObjectFieldSettingUtil;
import com.liferay.object.field.util.ObjectFieldUtil;
import com.liferay.object.model.ObjectDefinition;
import com.liferay.object.model.ObjectEntry;
import com.liferay.object.model.ObjectEntryFolder;
import com.liferay.object.model.ObjectField;
import com.liferay.object.petra.sql.dsl.DynamicObjectDefinitionTableUtil;
import com.liferay.object.rest.filter.factory.FilterFactory;
import com.liferay.object.service.ObjectDefinitionLocalServiceUtil;
import com.liferay.object.service.ObjectEntryFolderLocalServiceUtil;
import com.liferay.object.service.ObjectEntryLocalServiceUtil;
import com.liferay.petra.sql.dsl.expression.Predicate;
import com.liferay.petra.string.CharPool;
import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.dao.orm.QueryUtil;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.json.JSONArray;
import com.liferay.portal.kernel.json.JSONFactoryUtil;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.json.JSONUtil;
import com.liferay.portal.kernel.language.LanguageUtil;
import com.liferay.portal.kernel.log.Log;
import com.liferay.portal.kernel.log.LogFactoryUtil;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.service.GroupLocalServiceUtil;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.util.ArrayUtil;
import com.liferay.portal.kernel.util.DateUtil;
import com.liferay.portal.kernel.util.GetterUtil;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.ListUtil;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.MapUtil;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.kernel.util.Validator;

import java.io.Serializable;

import java.math.BigDecimal;
import java.math.RoundingMode;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * @author Stefano Motta
 */
public class CMSDefaultValueUtil {

	public static ObjectEntry addOrUpdateObjectEntry(
			JSONArray defaultValuesJSONArray, DepotEntry depotEntry,
			FilterFactory<Predicate> filterFactory, long userId)
		throws PortalException {

		Group group = depotEntry.getGroup();

		return _addOrUpdateObjectEntry(
			group.getExternalReferenceCode(), DepotEntry.class.getName(),
			group.getCompanyId(), defaultValuesJSONArray, filterFactory,
			group.getGroupId(), StringPool.BLANK, userId);
	}

	public static ObjectEntry addOrUpdateObjectEntry(
			JSONArray defaultValuesJSONArray,
			FilterFactory<Predicate> filterFactory,
			ObjectEntryFolder objectEntryFolder, long userId)
		throws PortalException {

		return _addOrUpdateObjectEntry(
			objectEntryFolder.getExternalReferenceCode(),
			ObjectEntryFolder.class.getName(), objectEntryFolder.getCompanyId(),
			defaultValuesJSONArray, filterFactory,
			objectEntryFolder.getGroupId(), objectEntryFolder.getTreePath(),
			userId);
	}

	public static ObjectEntry copyObjectEntry(
			FilterFactory<Predicate> filterFactory,
			ObjectEntryFolder sourceObjectEntryFolder,
			ObjectEntryFolder targetObjectEntryFolder, long userId)
		throws PortalException {

		ObjectEntry objectEntry = fetchObjectEntry(
			sourceObjectEntryFolder.getExternalReferenceCode(),
			ObjectEntryFolder.class.getName(),
			sourceObjectEntryFolder.getCompanyId(), filterFactory,
			sourceObjectEntryFolder.getGroupId());

		if (objectEntry == null) {
			return null;
		}

		return addOrUpdateObjectEntry(
			JSONFactoryUtil.createJSONArray(
				MapUtil.getString(
					objectEntry.getValues(), "defaultValues", "[]")),
			filterFactory, targetObjectEntryFolder, userId);
	}

	public static void deleteObjectEntries(long companyId, long groupId)
		throws PortalException {

		ObjectDefinition objectDefinition = fetchObjectDefinition(companyId);

		if (objectDefinition == null) {
			return;
		}

		for (ObjectEntry objectEntry :
				ObjectEntryLocalServiceUtil.getObjectEntries(
					groupId, objectDefinition.getObjectDefinitionId(),
					QueryUtil.ALL_POS, QueryUtil.ALL_POS)) {

			ObjectEntryLocalServiceUtil.deleteObjectEntry(objectEntry);
		}
	}

	public static ObjectEntry deleteObjectEntry(
			String classExternalReferenceCode, String className, long companyId,
			FilterFactory<Predicate> filterFactory, long groupId)
		throws PortalException {

		ObjectEntry objectEntry = fetchObjectEntry(
			classExternalReferenceCode, className, companyId, filterFactory,
			groupId);

		if (objectEntry == null) {
			return null;
		}

		return ObjectEntryLocalServiceUtil.deleteObjectEntry(objectEntry);
	}

	public static ObjectDefinition fetchObjectDefinition(long companyId) {
		return ObjectDefinitionLocalServiceUtil.
			fetchObjectDefinitionByExternalReferenceCode(
				"L_CMS_DEFAULT_VALUE", companyId);
	}

	public static ObjectEntry fetchObjectEntry(
			String classExternalReferenceCode, String className, long companyId,
			FilterFactory<Predicate> filterFactory, long groupId)
		throws PortalException {

		ObjectDefinition objectDefinition = fetchObjectDefinition(companyId);

		if (objectDefinition == null) {
			return null;
		}

		List<Long> primaryKeys = ObjectEntryLocalServiceUtil.getPrimaryKeys(
			new Long[] {groupId}, companyId, 0,
			objectDefinition.getObjectDefinitionId(),
			filterFactory.create(
				_getFilterString(
					List.of(classExternalReferenceCode), className),
				objectDefinition),
			false, null, QueryUtil.ALL_POS, QueryUtil.ALL_POS, null);

		if (ListUtil.isEmpty(primaryKeys)) {
			return null;
		}

		return ObjectEntryLocalServiceUtil.fetchObjectEntry(primaryKeys.get(0));
	}

	public static JSONObject getDefaultValue(
		Map<String, JSONObject> defaultValues, ObjectField objectField) {

		if (!isAvailableObjectField(objectField)) {
			return null;
		}

		return defaultValues.get(
			getObjectFieldKey(
				_getListTypeDefinitionExternalReferenceCode(objectField),
				objectField.getName(), objectField.getBusinessType()));
	}

	public static Map<String, JSONObject> getDefaultValues(
		JSONArray jsonArray) {

		Map<String, JSONObject> defaultValues = new LinkedHashMap<>();

		for (int i = 0; i < jsonArray.length(); i++) {
			JSONObject jsonObject = jsonArray.getJSONObject(i);

			if (!_hasValue(jsonObject, "value")) {
				continue;
			}

			defaultValues.put(
				getObjectFieldKey(
					jsonObject.getString("listTypeDefinitionERC"),
					jsonObject.getString("name"), jsonObject.getString("type")),
				jsonObject);
		}

		return defaultValues;
	}

	public static JSONArray getDefaultValuesJSONArray(
			String classExternalReferenceCode, String className, long companyId,
			FilterFactory<Predicate> filterFactory, long groupId)
		throws PortalException {

		ObjectEntry objectEntry = fetchObjectEntry(
			classExternalReferenceCode, className, companyId, filterFactory,
			groupId);

		if (objectEntry == null) {
			return JSONFactoryUtil.createJSONArray();
		}

		return JSONFactoryUtil.createJSONArray(
			MapUtil.getString(objectEntry.getValues(), "defaultValues", "[]"));
	}

	public static Map<String, JSONObject> getInheritedDefaultValues(
			FilterFactory<Predicate> filterFactory, long groupId,
			long objectEntryFolderId)
		throws PortalException {

		Map<String, JSONObject> defaultValues = new LinkedHashMap<>();

		if (groupId == 0) {
			return defaultValues;
		}

		Group group = GroupLocalServiceUtil.getGroup(groupId);

		ObjectDefinition objectDefinition = fetchObjectDefinition(
			group.getCompanyId());

		if (objectDefinition == null) {
			return defaultValues;
		}

		String filterString = _getFilterString(
			List.of(group.getExternalReferenceCode()),
			DepotEntry.class.getName());

		List<String> objectEntryFolderExternalReferenceCodes =
			new ArrayList<>();

		while (objectEntryFolderId !=
					ObjectEntryFolderConstants.
						PARENT_OBJECT_ENTRY_FOLDER_ID_DEFAULT) {

			ObjectEntryFolder objectEntryFolder =
				ObjectEntryFolderLocalServiceUtil.getObjectEntryFolder(
					objectEntryFolderId);

			objectEntryFolderExternalReferenceCodes.add(
				objectEntryFolder.getExternalReferenceCode());

			objectEntryFolderId =
				objectEntryFolder.getParentObjectEntryFolderId();
		}

		if (!objectEntryFolderExternalReferenceCodes.isEmpty()) {
			filterString = StringBundler.concat(
				"(", filterString, ") or (",
				_getFilterString(
					objectEntryFolderExternalReferenceCodes,
					ObjectEntryFolder.class.getName()),
				")");
		}

		List<String> classKeys = ListUtil.toList(
			objectEntryFolderExternalReferenceCodes,
			objectEntryFolderExternalReferenceCode -> _getClassKey(
				objectEntryFolderExternalReferenceCode,
				ObjectEntryFolder.class.getName()));

		classKeys.add(
			_getClassKey(
				group.getExternalReferenceCode(), DepotEntry.class.getName()));

		for (Map<String, Serializable> values :
				ListUtil.sort(
					ObjectEntryLocalServiceUtil.getValuesList(
						groupId, group.getCompanyId(), 0,
						objectDefinition.getObjectDefinitionId(),
						filterFactory.create(filterString, objectDefinition),
						null, QueryUtil.ALL_POS, QueryUtil.ALL_POS, null),
					Comparator.comparingInt(
						values -> classKeys.indexOf(
							_getClassKey(
								MapUtil.getString(
									values, "classExternalReferenceCode"),
								MapUtil.getString(values, "className")))))) {

			Map<String, JSONObject> objectEntryDefaultValues = getDefaultValues(
				JSONFactoryUtil.createJSONArray(
					MapUtil.getString(values, "defaultValues", "[]")));

			for (Map.Entry<String, JSONObject> entry :
					objectEntryDefaultValues.entrySet()) {

				if (defaultValues.containsKey(entry.getKey())) {
					continue;
				}

				JSONObject jsonObject = entry.getValue();

				Object value = jsonObject.get("value");

				if (value instanceof JSONObject) {
					JSONObject valueJSONObject = (JSONObject)value;

					for (String valueKey :
							new ArrayList<>(valueJSONObject.keySet())) {

						if (_hasValue(valueJSONObject, valueKey)) {
							continue;
						}

						valueJSONObject.remove(valueKey);
					}
				}

				defaultValues.put(
					entry.getKey(),
					jsonObject.put(
						"source",
						JSONUtil.put(
							"className", MapUtil.getString(values, "className")
						).put(
							"externalReferenceCode",
							MapUtil.getString(
								values, "classExternalReferenceCode")
						)));
			}
		}

		return defaultValues;
	}

	public static int getMaxLength(ObjectField objectField) {
		return GetterUtil.getInteger(
			ObjectFieldSettingUtil.getValue(
				ObjectFieldSettingConstants.NAME_MAX_LENGTH, objectField),
			DynamicObjectDefinitionTableUtil.getMaxLength(
				objectField.getBusinessType()));
	}

	public static String getObjectFieldKey(
		String listTypeDefinitionExternalReferenceCode, String name,
		String type) {

		return StringBundler.concat(
			GetterUtil.getString(listTypeDefinitionExternalReferenceCode),
			StringPool.POUND, name, StringPool.POUND, type);
	}

	public static boolean isAvailableObjectField(ObjectField objectField) {
		if (objectField.isMetadata() ||
			!isSupportedBusinessType(objectField.getBusinessType()) ||
			Objects.equals(
				objectField.getReadOnly(),
				ObjectFieldConstants.READ_ONLY_TRUE) ||
			GetterUtil.getBoolean(
				ObjectFieldSettingUtil.getValue(
					ObjectFieldSettingConstants.NAME_UNIQUE_VALUES,
					objectField))) {

			return false;
		}

		return true;
	}

	public static boolean isSupportedBusinessType(String businessType) {
		return ArrayUtil.contains(_BUSINESS_TYPES, businessType);
	}

	public static boolean isValid(String businessType, Object value) {
		if (Objects.equals(
				businessType, ObjectFieldConstants.BUSINESS_TYPE_BOOLEAN)) {

			return value instanceof Boolean;
		}

		if (Objects.equals(
				businessType, ObjectFieldConstants.BUSINESS_TYPE_PICKLIST)) {

			if (value instanceof JSONObject) {
				JSONObject jsonObject = (JSONObject)value;

				return Validator.isNotNull(jsonObject.getString("key"));
			}

			if ((value instanceof String) &&
				Validator.isNotNull((String)value)) {

				return true;
			}

			return false;
		}

		if (Objects.equals(
				businessType, ObjectFieldConstants.BUSINESS_TYPE_LONG_TEXT) ||
			Objects.equals(
				businessType, ObjectFieldConstants.BUSINESS_TYPE_RICH_TEXT) ||
			Objects.equals(
				businessType, ObjectFieldConstants.BUSINESS_TYPE_TEXT)) {

			return value instanceof String;
		}

		if (value instanceof Boolean || value instanceof JSONArray ||
			value instanceof JSONObject) {

			return false;
		}

		try {
			String valueString = String.valueOf(value);

			if (Objects.equals(
					businessType, ObjectFieldConstants.BUSINESS_TYPE_DATE) ||
				Objects.equals(
					businessType,
					ObjectFieldConstants.BUSINESS_TYPE_DATE_TIME)) {

				DateUtil.parseDate(
					ObjectFieldUtil.getDateTimePattern(valueString),
					valueString, LocaleUtil.getSiteDefault());
			}
			else if (Objects.equals(
						businessType,
						ObjectFieldConstants.BUSINESS_TYPE_DECIMAL)) {

				new BigDecimal(valueString);
			}
			else if (Objects.equals(
						businessType,
						ObjectFieldConstants.BUSINESS_TYPE_PRECISION_DECIMAL)) {

				BigDecimal bigDecimal = new BigDecimal(valueString);

				bigDecimal = bigDecimal.setScale(16, RoundingMode.HALF_UP);

				BigDecimal maxBigDecimal = new BigDecimal(
					ObjectFieldValidationConstants.
						BUSINESS_TYPE_PRECISION_DECIMAL_VALUE_MAX);
				BigDecimal minBigDecimal = new BigDecimal(
					ObjectFieldValidationConstants.
						BUSINESS_TYPE_PRECISION_DECIMAL_VALUE_MIN);

				if ((bigDecimal.compareTo(maxBigDecimal) > 0) ||
					(bigDecimal.compareTo(minBigDecimal) < 0)) {

					return false;
				}
			}
			else if (Objects.equals(
						businessType,
						ObjectFieldConstants.BUSINESS_TYPE_INTEGER)) {

				Integer.parseInt(valueString);
			}
			else if (Objects.equals(
						businessType,
						ObjectFieldConstants.BUSINESS_TYPE_LONG_INTEGER)) {

				long valueLong = Long.parseLong(valueString);

				if ((valueLong > ObjectFieldValidationConstants.
						BUSINESS_TYPE_LONG_VALUE_MAX) ||
					(valueLong < ObjectFieldValidationConstants.
						BUSINESS_TYPE_LONG_VALUE_MIN)) {

					return false;
				}
			}

			return true;
		}
		catch (Exception exception) {
			if (_log.isDebugEnabled()) {
				_log.debug(exception);
			}

			return false;
		}
	}

	public static void putValue(
		String defaultLanguageId, long groupId, ObjectField objectField,
		Object value, Map<String, Serializable> values) {

		if (Validator.isNull(defaultLanguageId)) {
			defaultLanguageId = LocaleUtil.toLanguageId(
				LocaleUtil.getSiteDefault());
		}

		if (!objectField.isLocalized() && (value instanceof JSONObject)) {
			JSONObject jsonObject = (JSONObject)value;

			if (jsonObject.has(defaultLanguageId)) {
				value = jsonObject.get(defaultLanguageId);
			}
		}

		if (!objectField.isLocalized() || !(value instanceof JSONObject)) {
			Serializable serializable = _getValue(objectField, value);

			if (serializable != null) {
				values.put(objectField.getName(), serializable);
			}

			return;
		}

		JSONObject jsonObject = (JSONObject)value;

		Map<String, Serializable> localizedValues = new HashMap<>();

		for (String languageId : jsonObject.keySet()) {
			if (!LanguageUtil.isAvailableLocale(groupId, languageId)) {
				continue;
			}

			Serializable serializable = _getValue(
				objectField, jsonObject.get(languageId));

			if (serializable == null) {
				continue;
			}

			localizedValues.put(languageId, serializable);
		}

		if (localizedValues.isEmpty()) {
			return;
		}

		Serializable defaultValue = localizedValues.get(defaultLanguageId);

		if (defaultValue != null) {
			values.put(objectField.getName(), defaultValue);
		}

		values.put(
			objectField.getI18nObjectFieldName(),
			(Serializable)localizedValues);
	}

	public static ObjectEntry updateClassExternalReferenceCode(
			String classExternalReferenceCode, String className, long companyId,
			FilterFactory<Predicate> filterFactory, long groupId,
			String originalClassExternalReferenceCode, long userId)
		throws PortalException {

		ObjectEntry objectEntry = fetchObjectEntry(
			originalClassExternalReferenceCode, className, companyId,
			filterFactory, groupId);

		if (objectEntry == null) {
			return null;
		}

		return _partialUpdateObjectEntry(
			"classExternalReferenceCode", objectEntry, userId,
			classExternalReferenceCode);
	}

	public static ObjectEntry updateTreePath(
			FilterFactory<Predicate> filterFactory,
			ObjectEntryFolder objectEntryFolder, long userId)
		throws PortalException {

		ObjectEntry objectEntry = fetchObjectEntry(
			objectEntryFolder.getExternalReferenceCode(),
			ObjectEntryFolder.class.getName(), objectEntryFolder.getCompanyId(),
			filterFactory, objectEntryFolder.getGroupId());

		if (objectEntry == null) {
			return null;
		}

		return _partialUpdateObjectEntry(
			"treePath", objectEntry, userId, objectEntryFolder.getTreePath());
	}

	private static ObjectEntry _addOrUpdateObjectEntry(
			String classExternalReferenceCode, String className, long companyId,
			JSONArray defaultValuesJSONArray,
			FilterFactory<Predicate> filterFactory, long groupId,
			String treePath, long userId)
		throws PortalException {

		ObjectEntry objectEntry = fetchObjectEntry(
			classExternalReferenceCode, className, companyId, filterFactory,
			groupId);

		Map<String, Serializable> values =
			HashMapBuilder.<String, Serializable>put(
				"classExternalReferenceCode", classExternalReferenceCode
			).put(
				"className", className
			).put(
				"defaultValues", defaultValuesJSONArray.toString()
			).put(
				"treePath", treePath
			).build();

		if (objectEntry != null) {
			return ObjectEntryLocalServiceUtil.updateObjectEntry(
				userId, objectEntry.getObjectEntryId(),
				objectEntry.getObjectEntryFolderId(), values,
				new ServiceContext());
		}

		ObjectDefinition objectDefinition =
			ObjectDefinitionLocalServiceUtil.
				getObjectDefinitionByExternalReferenceCode(
					"L_CMS_DEFAULT_VALUE", companyId);

		return ObjectEntryLocalServiceUtil.addObjectEntry(
			groupId, userId, objectDefinition.getObjectDefinitionId(),
			ObjectEntryFolderConstants.PARENT_OBJECT_ENTRY_FOLDER_ID_DEFAULT,
			null, values, new ServiceContext());
	}

	private static String _getClassKey(
		String classExternalReferenceCode, String className) {

		return classExternalReferenceCode + StringPool.POUND + className;
	}

	private static String _getFilterString(
		List<String> classExternalReferenceCodes, String className) {

		return StringBundler.concat(
			"(className eq '",
			StringUtil.replace(
				className, CharPool.APOSTROPHE, StringPool.DOUBLE_APOSTROPHE),
			"') and (classExternalReferenceCode in (",
			StringUtil.merge(
				ListUtil.toList(
					classExternalReferenceCodes,
					classExternalReferenceCode -> StringUtil.quote(
						StringUtil.replace(
							classExternalReferenceCode, CharPool.APOSTROPHE,
							StringPool.DOUBLE_APOSTROPHE),
						StringPool.APOSTROPHE)),
				StringPool.COMMA),
			"))");
	}

	private static String _getListTypeDefinitionExternalReferenceCode(
		ObjectField objectField) {

		if (objectField.getListTypeDefinitionId() == 0) {
			return null;
		}

		ListTypeDefinition listTypeDefinition =
			ListTypeDefinitionLocalServiceUtil.fetchListTypeDefinition(
				objectField.getListTypeDefinitionId());

		if (listTypeDefinition == null) {
			return null;
		}

		return listTypeDefinition.getExternalReferenceCode();
	}

	private static Serializable _getValue(
		ObjectField objectField, Object value) {

		if (objectField.compareBusinessType(
				ObjectFieldConstants.BUSINESS_TYPE_PICKLIST)) {

			String key = String.valueOf(value);

			if (value instanceof JSONObject) {
				JSONObject jsonObject = (JSONObject)value;

				key = jsonObject.getString("key");
			}

			if (Validator.isNull(key)) {
				return null;
			}

			ListTypeEntry listTypeEntry =
				ListTypeEntryLocalServiceUtil.fetchListTypeEntry(
					objectField.getListTypeDefinitionId(), key);

			if (listTypeEntry == null) {
				return null;
			}

			return key;
		}

		if (value instanceof JSONArray || value instanceof JSONObject ||
			!(value instanceof Serializable) ||
			!isValid(objectField.getBusinessType(), value)) {

			return null;
		}

		if (objectField.compareBusinessType(
				ObjectFieldConstants.BUSINESS_TYPE_LONG_TEXT) ||
			objectField.compareBusinessType(
				ObjectFieldConstants.BUSINESS_TYPE_TEXT)) {

			String valueString = (String)value;

			int maxLength = getMaxLength(objectField);

			if (valueString.length() <= maxLength) {
				return valueString;
			}

			if (Character.isHighSurrogate(valueString.charAt(maxLength - 1))) {
				maxLength--;
			}

			return valueString.substring(0, maxLength);
		}

		return (Serializable)value;
	}

	private static boolean _hasValue(JSONObject jsonObject, String key) {
		if (jsonObject.isNull(key)) {
			return false;
		}

		Object value = jsonObject.get(key);

		if (value instanceof String) {
			return Validator.isNotNull((String)value);
		}

		if (value instanceof JSONArray) {
			JSONArray jsonArray = (JSONArray)value;

			if (jsonArray.length() > 0) {
				return true;
			}

			return false;
		}

		if (value instanceof JSONObject) {
			JSONObject valueJSONObject = (JSONObject)value;

			for (String valueKey : valueJSONObject.keySet()) {
				if (_hasValue(valueJSONObject, valueKey)) {
					return true;
				}
			}

			return false;
		}

		return true;
	}

	private static ObjectEntry _partialUpdateObjectEntry(
			String name, ObjectEntry objectEntry, long userId,
			Serializable value)
		throws PortalException {

		return ObjectEntryLocalServiceUtil.partialUpdateObjectEntry(
			userId, objectEntry.getObjectEntryId(),
			objectEntry.getObjectEntryFolderId(),
			HashMapBuilder.<String, Serializable>put(
				name, value
			).build(),
			new ServiceContext());
	}

	private static final String[] _BUSINESS_TYPES = {
		ObjectFieldConstants.BUSINESS_TYPE_BOOLEAN,
		ObjectFieldConstants.BUSINESS_TYPE_DATE,
		ObjectFieldConstants.BUSINESS_TYPE_DATE_TIME,
		ObjectFieldConstants.BUSINESS_TYPE_DECIMAL,
		ObjectFieldConstants.BUSINESS_TYPE_INTEGER,
		ObjectFieldConstants.BUSINESS_TYPE_LONG_INTEGER,
		ObjectFieldConstants.BUSINESS_TYPE_LONG_TEXT,
		ObjectFieldConstants.BUSINESS_TYPE_PICKLIST,
		ObjectFieldConstants.BUSINESS_TYPE_PRECISION_DECIMAL,
		ObjectFieldConstants.BUSINESS_TYPE_RICH_TEXT,
		ObjectFieldConstants.BUSINESS_TYPE_TEXT
	};

	private static final Log _log = LogFactoryUtil.getLog(
		CMSDefaultValueUtil.class);

}