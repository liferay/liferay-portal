/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.object.field.util;

import com.liferay.document.library.helper.DLURLHelper;
import com.liferay.dynamic.data.mapping.expression.CreateExpressionRequest;
import com.liferay.dynamic.data.mapping.expression.DDMExpression;
import com.liferay.dynamic.data.mapping.expression.DDMExpressionException;
import com.liferay.dynamic.data.mapping.expression.DDMExpressionFactory;
import com.liferay.object.constants.ObjectFieldConstants;
import com.liferay.object.constants.ObjectFieldSettingConstants;
import com.liferay.object.dynamic.data.mapping.expression.ObjectEntryDDMExpressionFieldAccessor;
import com.liferay.object.entry.util.ObjectEntryThreadLocal;
import com.liferay.object.exception.ObjectFieldReadOnlyException;
import com.liferay.object.field.setting.util.ObjectFieldSettingUtil;
import com.liferay.object.model.ObjectEntry;
import com.liferay.object.model.ObjectField;
import com.liferay.object.model.ObjectFieldSetting;
import com.liferay.object.model.ObjectFieldTable;
import com.liferay.object.service.ObjectEntryLocalServiceUtil;
import com.liferay.object.service.ObjectEntryService;
import com.liferay.object.service.ObjectFieldLocalServiceUtil;
import com.liferay.petra.sql.dsl.DSLFunctionFactoryUtil;
import com.liferay.petra.sql.dsl.DSLQueryFactoryUtil;
import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.json.JSONArray;
import com.liferay.portal.kernel.json.JSONFactoryUtil;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.json.JSONUtil;
import com.liferay.portal.kernel.log.Log;
import com.liferay.portal.kernel.log.LogFactoryUtil;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.repository.model.FileEntry;
import com.liferay.portal.kernel.security.auth.PrincipalThreadLocal;
import com.liferay.portal.kernel.security.permission.ActionKeys;
import com.liferay.portal.kernel.security.permission.PermissionChecker;
import com.liferay.portal.kernel.service.GroupLocalServiceUtil;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.DateUtil;
import com.liferay.portal.kernel.util.GetterUtil;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.HttpComponentsUtil;
import com.liferay.portal.kernel.util.ListUtil;
import com.liferay.portal.kernel.util.MapUtil;
import com.liferay.portal.kernel.util.SetUtil;
import com.liferay.portal.kernel.util.Validator;
import com.liferay.portal.vulcan.util.LocalizedMapUtil;

import java.math.BigDecimal;

import java.sql.Timestamp;

import java.text.DateFormat;
import java.text.ParseException;
import java.text.SimpleDateFormat;

import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * @author Guilherme Camacho
 */
public class ObjectFieldUtil {

	public static ObjectField addCustomObjectField(ObjectField objectField)
		throws Exception {

		return ObjectFieldLocalServiceUtil.addCustomObjectField(
			objectField.getExternalReferenceCode(), objectField.getUserId(),
			objectField.getListTypeDefinitionId(),
			objectField.getObjectDefinitionId(), objectField.getBusinessType(),
			objectField.getDBType(), objectField.getDescriptionMap(),
			objectField.isIndexed(), objectField.isIndexedAsKeyword(),
			objectField.getIndexedLanguageId(), objectField.getLabelMap(),
			objectField.isLocalized(), objectField.getName(),
			objectField.getReadOnly(),
			objectField.getReadOnlyConditionExpression(),
			objectField.isRequired(), objectField.isState(),
			objectField.getObjectFieldSettings());
	}

	public static ObjectField createObjectField(
		long listTypeDefinitionId, String businessType, String dbColumnName,
		String dbType, boolean indexed, boolean indexedAsKeyword,
		String indexedLanguageId, String label, String name, boolean required,
		boolean system) {

		return createObjectField(
			businessType, dbColumnName, dbType, indexed, indexedAsKeyword,
			indexedLanguageId, label, listTypeDefinitionId, name,
			Collections.emptyList(), ObjectFieldConstants.READ_ONLY_FALSE, null,
			required, system);
	}

	public static ObjectField createObjectField(
		String businessType, String dbType, boolean indexed,
		boolean indexedAsKeyword, String indexedLanguageId, String label,
		String name, boolean required) {

		return createObjectField(
			0, businessType, null, dbType, indexed, indexedAsKeyword,
			indexedLanguageId, label, name, required, false);
	}

	public static ObjectField createObjectField(
		String businessType, String dbType, boolean indexed,
		boolean indexedAsKeyword, String indexedLanguageId, String label,
		String name, List<ObjectFieldSetting> objectFieldSettings,
		boolean required) {

		return createObjectField(
			businessType, null, dbType, indexed, indexedAsKeyword,
			indexedLanguageId, label, 0, name, objectFieldSettings,
			ObjectFieldConstants.READ_ONLY_FALSE, null, required, false);
	}

	public static ObjectField createObjectField(
		String businessType, String dbType, String name) {

		return createObjectField(businessType, dbType, name, name, false);
	}

	public static ObjectField createObjectField(
		String businessType, String dbColumnName, String dbType,
		boolean indexed, boolean indexedAsKeyword, String indexedLanguageId,
		String label, long listTypeDefinitionId, String name,
		List<ObjectFieldSetting> objectFieldSettings, String readOnly,
		String readOnlyConditionExpression, boolean required, boolean system) {

		ObjectField objectField = ObjectFieldLocalServiceUtil.createObjectField(
			0);

		objectField.setListTypeDefinitionId(listTypeDefinitionId);
		objectField.setBusinessType(businessType);
		objectField.setDBColumnName(dbColumnName);
		objectField.setDBType(dbType);
		objectField.setIndexed(indexed);
		objectField.setIndexedAsKeyword(indexedAsKeyword);
		objectField.setIndexedLanguageId(indexedLanguageId);
		objectField.setLabelMap(LocalizedMapUtil.getLocalizedMap(label));
		objectField.setName(name);
		objectField.setReadOnly(readOnly);
		objectField.setReadOnlyConditionExpression(readOnlyConditionExpression);
		objectField.setRequired(required);
		objectField.setSystem(system);
		objectField.setObjectFieldSettings(objectFieldSettings);

		return objectField;
	}

	public static ObjectField createObjectField(
		String businessType, String dbType, String name,
		List<ObjectFieldSetting> objectFieldSettings) {

		return createObjectField(
			businessType, null, dbType, false, false, null, name, 0, name,
			objectFieldSettings, ObjectFieldConstants.READ_ONLY_FALSE, null,
			false, false);
	}

	public static ObjectField createObjectField(
		String businessType, String dbType, String label, String name) {

		return createObjectField(businessType, dbType, label, name, false);
	}

	public static ObjectField createObjectField(
		String businessType, String dbType, String label, String name,
		boolean required) {

		return createObjectField(
			0, businessType, null, dbType, false, false, null, label, name,
			required, false);
	}

	public static ObjectField createObjectField(
		String businessType, String dbType, String label, String name,
		List<ObjectFieldSetting> objectFieldSettings) {

		return createObjectField(
			businessType, null, dbType, false, false, null, label, 0, name,
			objectFieldSettings, ObjectFieldConstants.READ_ONLY_FALSE, null,
			false, false);
	}

	public static String getAttachmentDownloadURL(
			DLURLHelper dlURLHelper, FileEntry fileEntry, long groupId,
			String objectDefinitionExternalReferenceCode,
			ObjectEntry objectEntry, ObjectEntryService objectEntryService,
			ObjectField objectField, PermissionChecker permissionChecker,
			ThemeDisplay themeDisplay)
		throws PortalException {

		String downloadURL = dlURLHelper.getDownloadURL(
			fileEntry, fileEntry.getFileVersion(), themeDisplay,
			StringPool.BLANK);

		String groupExternalReferenceCode = StringPool.BLANK;

		if (groupId > 0) {
			Group group = GroupLocalServiceUtil.fetchGroup(groupId);

			if (group != null) {
				groupExternalReferenceCode = group.getExternalReferenceCode();
			}
		}

		downloadURL = HttpComponentsUtil.addParameter(
			downloadURL, "groupExternalReferenceCode",
			groupExternalReferenceCode);

		downloadURL = HttpComponentsUtil.addParameter(
			downloadURL, "objectDefinitionExternalReferenceCode",
			objectDefinitionExternalReferenceCode);

		if (objectEntry == null) {
			return downloadURL;
		}

		downloadURL = HttpComponentsUtil.addParameter(
			downloadURL, "objectEntryExternalReferenceCode",
			objectEntry.getExternalReferenceCode());

		if (objectField == null) {
			return downloadURL;
		}

		if (!fileEntry.containsPermission(
				permissionChecker, ActionKeys.DOWNLOAD) ||
			!objectEntryService.hasModelResourcePermission(
				objectEntry, objectField.getAttachmentDownloadActionKey())) {

			return StringPool.BLANK;
		}

		return HttpComponentsUtil.addParameter(
			downloadURL, "objectFieldExternalReferenceCode",
			objectField.getExternalReferenceCode());
	}

	public static String getCounterName(ObjectField objectField) {
		return StringBundler.concat(
			"object.field.auto.increment#", objectField.getCompanyId(),
			StringPool.POUND, objectField.getObjectFieldId());
	}

	public static String getDateTimePattern(String value) {
		if (value.length() == 10) {
			return "yyyy-MM-dd";
		}
		else if (value.length() == 16) {
			return "yyyy-MM-dd HH:mm";
		}
		else if ((value.length() == 19) && (value.charAt(10) == 'T')) {
			return "yyyy-MM-dd'T'HH:mm:ss";
		}
		else if (value.length() == 20) {
			return "yyyy-MM-dd'T'HH:mm:ss'Z'";
		}
		else if (value.length() == 21) {
			return "yyyy-MM-dd HH:mm:ss.S";
		}
		else if ((value.length() == 22) && (value.charAt(10) != 'T')) {
			return "yyyy-MM-dd HH:mm:ss.SS";
		}
		else if (value.length() == 23) {
			if (value.charAt(10) == 'T') {
				return "yyyy-MM-dd'T'HH:mm:ss.SSS";
			}

			return "yyyy-MM-dd HH:mm:ss.SSS";
		}
		else if ((value.length() == 24) && (value.charAt(10) == 'T')) {
			return "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'";
		}
		else if ((value.length() == 27) && (value.charAt(26) == 'M')) {
			return "dd-MMM-yyyy hh:mm:ss.SSS a";
		}
		else if ((value.length() == 28) &&
				 ((value.charAt(23) == '+') || (value.charAt(23) == '-'))) {

			return "yyyy-MM-dd'T'HH:mm:ss.SSSZ";
		}
		else if (value.length() == 28) {
			return "EEE MMM dd HH:mm:ss zzz yyyy";
		}

		return DateUtil.ISO_8601_PATTERN;
	}

	public static int getMaxPriority(long objectDefinitionId) {
		List<Integer> priorities = ObjectFieldLocalServiceUtil.dslQuery(
			DSLQueryFactoryUtil.select(
				DSLFunctionFactoryUtil.max(
					ObjectFieldTable.INSTANCE.priority
				).as(
					"maxPriority"
				)
			).from(
				ObjectFieldTable.INSTANCE
			).where(
				ObjectFieldTable.INSTANCE.objectDefinitionId.eq(
					objectDefinitionId)
			));

		return GetterUtil.getInteger(priorities.get(0));
	}

	public static JSONArray getMetadataObjectFieldNamesJSONArray() {
		return JSONUtil.putAll(_metadataObjectFieldNames.toArray());
	}

	public static boolean isImmutable(ObjectField objectField) {
		if (objectField.hasInsertValues() && objectField.isRequired() &&
			Objects.equals(
				objectField.getReadOnly(),
				ObjectFieldConstants.READ_ONLY_TRUE)) {

			return true;
		}

		return false;
	}

	public static boolean isMetadata(String objectFieldName) {
		return _metadataObjectFieldNames.contains(objectFieldName);
	}

	public static boolean isReadOnly(
			DDMExpressionFactory ddmExpressionFactory, ObjectEntry objectEntry,
			ObjectField objectField, long userId)
		throws PortalException {

		if ((objectEntry == null) && isImmutable(objectField)) {
			return false;
		}

		if (!Objects.equals(
				objectField.getReadOnly(),
				ObjectFieldConstants.READ_ONLY_CONDITIONAL)) {

			return isReadOnly(null, objectField, null);
		}

		if (objectEntry == null) {
			return isReadOnly(
				ddmExpressionFactory, objectField,
				ObjectFieldSettingUtil.getDefaultValues(
					ddmExpressionFactory, objectField.getObjectDefinitionId()));
		}

		return isReadOnly(
			ddmExpressionFactory, objectField,
			HashMapBuilder.<String, Object>putAll(
				ObjectEntryLocalServiceUtil.getSystemValues(objectEntry)
			).putAll(
				ObjectEntryLocalServiceUtil.getValues(objectEntry)
			).put(
				"currentUserId", userId
			).build());
	}

	public static boolean isReadOnly(
		DDMExpressionFactory ddmExpressionFactory, ObjectField objectField,
		Map<String, Object> values) {

		if (Objects.equals(
				objectField.getReadOnly(),
				ObjectFieldConstants.READ_ONLY_CONDITIONAL)) {

			try {
				DDMExpression<Boolean> ddmExpression =
					ddmExpressionFactory.createExpression(
						CreateExpressionRequest.Builder.newBuilder(
							objectField.getReadOnlyConditionExpression()
						).withDDMExpressionFieldAccessor(
							new ObjectEntryDDMExpressionFieldAccessor(values)
						).build());

				ddmExpression.setVariables(values);

				return ddmExpression.evaluate();
			}
			catch (DDMExpressionException ddmExpressionException) {
				_log.error(ddmExpressionException);
			}
		}
		else if (Objects.equals(
					objectField.getReadOnly(),
					ObjectFieldConstants.READ_ONLY_TRUE)) {

			return true;
		}

		return false;
	}

	public static Map<String, ObjectField> toObjectFieldsMap(
		List<ObjectField> objectFields) {

		Map<String, ObjectField> objectFieldsMap = new LinkedHashMap<>();

		for (ObjectField objectField : objectFields) {
			objectFieldsMap.put(objectField.getName(), objectField);
		}

		return objectFieldsMap;
	}

	public static void validateImmutableObjectFields(
			Map<String, ? extends Object> existingValues,
			List<ObjectField> objectFields,
			Map<String, ? extends Object> values)
		throws PortalException {

		for (ObjectField objectField : objectFields) {
			if (!isImmutable(objectField) ||
				(ObjectEntryThreadLocal.isDisassociateRelatedModels() &&
				 objectField.compareBusinessType(
					 ObjectFieldConstants.BUSINESS_TYPE_RELATIONSHIP))) {

				continue;
			}

			Object existingValue = existingValues.get(objectField.getName());
			Object value = values.get(objectField.getName());

			if (Validator.isNotNull(existingValue) &&
				Validator.isNotNull(value)) {

				_validateNewValue(existingValue, objectField, value);
			}

			if (!objectField.isLocalized()) {
				continue;
			}

			_validateImmutableLocalizedValues(
				(Map<String, ?>)existingValues.get(
					objectField.getI18nObjectFieldName()),
				(Map<String, ?>)values.get(
					objectField.getI18nObjectFieldName()),
				objectField);
		}
	}

	public static void validateReadOnlyObjectFields(
			DDMExpressionFactory ddmExpressionFactory,
			List<ObjectField> objectFields, Map<String, Object> values)
		throws PortalException {

		validateReadOnlyObjectFields(
			ddmExpressionFactory, new HashMap<>(),
			ListUtil.filter(
				objectFields, objectField -> !isImmutable(objectField)),
			values);
	}

	public static void validateReadOnlyObjectFields(
			DDMExpressionFactory ddmExpressionFactory,
			Map<String, Object> existingValues, List<ObjectField> objectFields,
			Map<String, Object> values)
		throws PortalException {

		if (ObjectEntryThreadLocal.isSkipReadOnlyObjectFieldsValidation()) {
			return;
		}

		existingValues.put("currentUserId", PrincipalThreadLocal.getUserId());

		Map<String, ObjectField> objectFieldsMap = toObjectFieldsMap(
			objectFields);

		for (ObjectField objectField : objectFields) {
			if (existingValues.get(objectField.getName()) == null) {
				existingValues.put(
					objectField.getName(),
					ObjectFieldSettingUtil.getDefaultValue(
						ddmExpressionFactory, objectField, values));
			}

			if (objectField.isLocalized()) {
				objectFieldsMap.put(
					objectField.getI18nObjectFieldName(), objectField);

				objectFieldsMap.remove(objectField.getName());
			}
			else if (objectField.compareBusinessType(
						ObjectFieldConstants.BUSINESS_TYPE_RELATIONSHIP)) {

				String objectRelationshipERCObjectFieldName =
					ObjectFieldSettingUtil.getValue(
						ObjectFieldSettingConstants.
							NAME_OBJECT_RELATIONSHIP_ERC_OBJECT_FIELD_NAME,
						objectField);

				objectFieldsMap.put(
					objectRelationshipERCObjectFieldName, objectField);
			}
		}

		for (Map.Entry<String, Object> entry : values.entrySet()) {
			ObjectField objectField = objectFieldsMap.get(entry.getKey());

			if ((objectField == null) || objectField.isMetadata() ||
				!objectField.hasUpdateValues() ||
				Objects.equals(
					objectField.getReadOnly(),
					ObjectFieldConstants.READ_ONLY_FALSE)) {

				continue;
			}

			if (Objects.equals(
					objectField.getReadOnly(),
					ObjectFieldConstants.READ_ONLY_TRUE)) {

				_validateNewValue(
					existingValues.get(entry.getKey()), objectField,
					entry.getValue());

				continue;
			}

			try {
				DDMExpression<Boolean> ddmExpression =
					ddmExpressionFactory.createExpression(
						CreateExpressionRequest.Builder.newBuilder(
							objectField.getReadOnlyConditionExpression()
						).withDDMExpressionFieldAccessor(
							new ObjectEntryDDMExpressionFieldAccessor(
								existingValues)
						).build());

				ddmExpression.setVariables(existingValues);

				if (ddmExpression.evaluate()) {
					_validateNewValue(
						existingValues.get(entry.getKey()), objectField,
						entry.getValue());
				}
			}
			catch (DDMExpressionException ddmExpressionException) {
				_log.error(ddmExpressionException);
			}
		}
	}

	private static long _getFileEntryId(Object value) throws PortalException {
		if (value instanceof Map) {
			Map<?, ?> map = (Map<?, ?>)value;

			return GetterUtil.getLong(map.get("id"));
		}

		if (value instanceof Number || value instanceof String) {
			return GetterUtil.getLong(value);
		}

		JSONObject jsonObject = JSONFactoryUtil.createJSONObject(
			JSONFactoryUtil.looseSerialize(value));

		return GetterUtil.getLong(jsonObject.get("id"));
	}

	private static Date _getValueDate(Object value) {
		if (value instanceof Date) {
			return (Date)value;
		}

		DateFormat dateFormat = new SimpleDateFormat(
			getDateTimePattern((String)value));

		try {
			return dateFormat.parse((String)value);
		}
		catch (ParseException parseException) {
			throw new RuntimeException(parseException);
		}
	}

	private static void _validateImmutableLocalizedValues(
			Map<String, ?> existingLocalizedValues,
			Map<String, ?> localizedValues, ObjectField objectField)
		throws PortalException {

		if (MapUtil.isEmpty(existingLocalizedValues) ||
			(localizedValues == null)) {

			return;
		}

		Set<String> languageIds = new HashSet<>(
			existingLocalizedValues.keySet());

		languageIds.addAll(localizedValues.keySet());

		for (String languageId : languageIds) {
			Object existingValue = existingLocalizedValues.get(languageId);
			Object value = localizedValues.get(languageId);

			if (Validator.isNull(existingValue) != Validator.isNull(value)) {
				throw new ObjectFieldReadOnlyException(
					"Object field " + objectField.getName() + " is read only");
			}

			_validateNewValue(existingValue, objectField, value);
		}
	}

	private static void _validateNewValue(
			Object existingValue, ObjectField objectField, Object value)
		throws PortalException {

		if (Validator.isNull(existingValue) && Validator.isNull(value)) {
			return;
		}

		if (objectField.compareBusinessType(
				ObjectFieldConstants.BUSINESS_TYPE_ATTACHMENT) &&
			Objects.equals(
				_getFileEntryId(value), GetterUtil.getLong(existingValue))) {

			return;
		}

		if (Objects.equals(
				objectField.getDBType(),
				ObjectFieldConstants.DB_TYPE_BIG_DECIMAL) ||
			Objects.equals(
				objectField.getDBType(), ObjectFieldConstants.DB_TYPE_DOUBLE) ||
			Objects.equals(
				objectField.getDBType(),
				ObjectFieldConstants.DB_TYPE_INTEGER) ||
			Objects.equals(
				objectField.getDBType(), ObjectFieldConstants.DB_TYPE_LONG)) {

			if (objectField.compareBusinessType(
					ObjectFieldConstants.BUSINESS_TYPE_RELATIONSHIP)) {

				if (Objects.equals(existingValue, value) ||
					((existingValue != null) && (value != null) &&
					 Objects.equals(
						 existingValue.toString(), value.toString()))) {

					return;
				}
			}
			else {
				BigDecimal bigDecimal1 = new BigDecimal(
					existingValue.toString());
				BigDecimal bigDecimal2 = new BigDecimal(value.toString());

				if (bigDecimal1.compareTo(bigDecimal2) == 0) {
					return;
				}
			}
		}
		else if (Objects.equals(
					objectField.getDBType(),
					ObjectFieldConstants.DB_TYPE_BLOB) ||
				 Objects.equals(
					 objectField.getDBType(),
					 ObjectFieldConstants.DB_TYPE_CLOB) ||
				 Objects.equals(
					 objectField.getDBType(),
					 ObjectFieldConstants.DB_TYPE_STRING)) {

			if (objectField.compareBusinessType(
					ObjectFieldConstants.BUSINESS_TYPE_PICKLIST) &&
				!(value instanceof String)) {

				JSONObject jsonObject = JSONFactoryUtil.createJSONObject(
					JSONFactoryUtil.looseSerializeDeep(value));

				value = jsonObject.get("key");
			}

			if (Objects.equals(existingValue, value)) {
				return;
			}
		}
		else if (Objects.equals(
					objectField.getDBType(),
					ObjectFieldConstants.DB_TYPE_BOOLEAN)) {

			if (Objects.equals(
					GetterUtil.getBoolean(value),
					GetterUtil.getBoolean(existingValue))) {

				return;
			}
		}
		else if (Objects.equals(
					objectField.getDBType(),
					ObjectFieldConstants.DB_TYPE_DATE) ||
				 Objects.equals(
					 objectField.getDBType(),
					 ObjectFieldConstants.DB_TYPE_DATE_TIME)) {

			Timestamp timestamp = (Timestamp)existingValue;

			Date existingValueDate = new Date(timestamp.getTime());

			if (DateUtil.equals(existingValueDate, _getValueDate(value))) {
				return;
			}
		}
		else {
			if (Objects.equals(existingValue, value)) {
				return;
			}
		}

		throw new ObjectFieldReadOnlyException(
			"Object field " + objectField.getName() + " is read only");
	}

	private static final Log _log = LogFactoryUtil.getLog(
		ObjectFieldUtil.class);

	private static final Set<String> _metadataObjectFieldNames =
		Collections.unmodifiableSet(
			SetUtil.fromArray(
				"createDate", "creator", "displayDate", "expirationDate",
				"externalReferenceCode", "id", "modifiedDate", "reviewDate",
				"status"));

}