/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.object.web.internal.util;

import com.liferay.document.library.kernel.model.DLFileEntry;
import com.liferay.document.library.kernel.service.DLFileEntryLocalServiceUtil;
import com.liferay.headless.delivery.dto.v1_0.Creator;
import com.liferay.info.field.InfoField;
import com.liferay.info.field.InfoFieldValue;
import com.liferay.info.field.RelatedInfoFieldValue;
import com.liferay.info.field.type.DateInfoFieldType;
import com.liferay.info.field.type.DateTimeInfoFieldType;
import com.liferay.info.field.type.RelationshipInfoFieldType;
import com.liferay.info.item.InfoItemFieldValues;
import com.liferay.info.localized.InfoLocalizedValue;
import com.liferay.list.type.model.ListTypeEntry;
import com.liferay.list.type.service.ListTypeEntryLocalServiceUtil;
import com.liferay.object.constants.ObjectFieldConstants;
import com.liferay.object.constants.ObjectRelationshipConstants;
import com.liferay.object.exception.ObjectEntryValuesException;
import com.liferay.object.field.util.ObjectFieldUtil;
import com.liferay.object.model.ObjectDefinition;
import com.liferay.object.model.ObjectEntry;
import com.liferay.object.model.ObjectField;
import com.liferay.object.model.ObjectRelationship;
import com.liferay.object.related.models.ObjectRelatedModelsProvider;
import com.liferay.object.related.models.ObjectRelatedModelsProviderRegistry;
import com.liferay.object.relationship.util.ObjectRelationshipUtil;
import com.liferay.object.rest.dto.v1_0.FileEntry;
import com.liferay.object.rest.dto.v1_0.ListEntry;
import com.liferay.object.rest.dto.v1_0.Status;
import com.liferay.object.service.ObjectDefinitionLocalServiceUtil;
import com.liferay.object.service.ObjectEntryLocalServiceUtil;
import com.liferay.object.service.ObjectEntryServiceUtil;
import com.liferay.object.service.ObjectRelationshipLocalServiceUtil;
import com.liferay.object.system.SystemObjectDefinitionManager;
import com.liferay.object.system.SystemObjectDefinitionManagerRegistry;
import com.liferay.object.web.internal.model.ProxyObjectEntry;
import com.liferay.petra.function.UnsafeConsumer;
import com.liferay.petra.function.UnsafeFunction;
import com.liferay.petra.function.transform.TransformUtil;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.dao.orm.QueryUtil;
import com.liferay.portal.kernel.exception.NoSuchModelException;
import com.liferay.portal.kernel.security.auth.PrincipalException;
import com.liferay.portal.kernel.security.permission.ActionKeys;
import com.liferay.portal.kernel.security.permission.PermissionChecker;
import com.liferay.portal.kernel.security.permission.PermissionThreadLocal;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.util.DateUtil;
import com.liferay.portal.kernel.util.FastDateFormatFactoryUtil;
import com.liferay.portal.kernel.util.GetterUtil;
import com.liferay.portal.kernel.util.GroupThreadLocal;
import com.liferay.portal.kernel.util.KeyValuePair;
import com.liferay.portal.kernel.util.ListUtil;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.MapUtil;
import com.liferay.portal.kernel.util.StringUtil;

import java.io.Serializable;

import java.text.Format;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;

/**
 * @author Eudaldo Alonso
 */
public class ObjectEntryUtil {

	public static UnsafeConsumer<ObjectEntry, Exception>
			getRelateObjectEntriesUnsafeConsumer(
				long companyId, long groupId,
				InfoItemFieldValues infoItemFieldValues,
				ObjectDefinition objectDefinition,
				ObjectRelatedModelsProviderRegistry
					objectRelatedModelsProviderRegistry,
				long primaryKey, ServiceContext serviceContext,
				SystemObjectDefinitionManagerRegistry
					systemObjectDefinitionManagerRegistry,
				long userId)
		throws Exception {

		if (!objectDefinition.isDefaultStorageType()) {
			return null;
		}

		List<UnsafeConsumer<ObjectEntry, Exception>>
			relateObjectEntriesUnsafeConsumers = new ArrayList<>();

		for (ObjectRelationship objectRelationship :
				ObjectRelationshipLocalServiceUtil.getObjectRelationships(
					objectDefinition.getObjectDefinitionId(),
					ObjectRelationshipConstants.DELETION_TYPE_DISASSOCIATE,
					false)) {

			if (!objectRelationship.compareType(
					ObjectRelationshipConstants.TYPE_MANY_TO_MANY)) {

				continue;
			}

			InfoFieldValue<Object> infoFieldValue =
				infoItemFieldValues.getInfoFieldValue(
					ObjectRelationshipConstants.
						OBJECT_RELATIONSHIP_FIELD_NAME_PREFIX +
							objectRelationship.getName());

			if (infoFieldValue == null) {
				continue;
			}

			Object value = infoFieldValue.getValue();

			if (!(value instanceof List)) {
				continue;
			}

			relateObjectEntriesUnsafeConsumers.add(
				_getRelateObjectEntriesUnsafeConsumer(
					objectDefinition, objectEntry -> objectEntry,
					objectRelatedModelsProviderRegistry, objectRelationship,
					primaryKey,
					new HashSet<>(
						TransformUtil.transform(
							(List<String>)value, GetterUtil::getLong)),
					serviceContext, systemObjectDefinitionManagerRegistry,
					userId));
		}

		Map<String, ObjectDefinition> relatedObjectDefinitionsMap =
			new HashMap<>();

		for (InfoFieldValue<Object> infoFieldValue :
				infoItemFieldValues.getInfoFieldValues()) {

			InfoField infoField = infoFieldValue.getInfoField();

			if (!StringUtil.startsWith(
					infoField.getUniqueId(),
					ObjectRelationship.class.getSimpleName()) ||
				!(infoField.getInfoFieldType() instanceof
					RelationshipInfoFieldType)) {

				continue;
			}

			InfoField<RelationshipInfoFieldType>
				relationshipInfoFieldTypeInfoField =
					(InfoField<RelationshipInfoFieldType>)infoField;

			if (!relationshipInfoFieldTypeInfoField.getAttribute(
					RelationshipInfoFieldType.MULTIPLE)) {

				continue;
			}

			String[] parts = StringUtil.split(
				infoField.getUniqueId(), StringPool.POUND);

			RelatedInfoFieldValue relatedInfoFieldValue =
				(RelatedInfoFieldValue)infoFieldValue.getValue();

			Map
				<RelatedInfoFieldValue.RelatedInfoFieldValueIdentifier,
				 InfoFieldValue<?>> relatedInfoFieldValues =
					relatedInfoFieldValue.getRelatedInfoFieldValues();

			for (Map.Entry
					<RelatedInfoFieldValue.RelatedInfoFieldValueIdentifier,
					 InfoFieldValue<?>> entry :
						relatedInfoFieldValues.entrySet()) {

				InfoFieldValue<?> entryInfoFieldValue = entry.getValue();

				if (entryInfoFieldValue == null) {
					continue;
				}

				Object value = entryInfoFieldValue.getValue();

				if (!(value instanceof List<?>) ||
					ListUtil.isEmpty((List<?>)value)) {

					continue;
				}

				ObjectDefinition relatedObjectDefinition =
					relatedObjectDefinitionsMap.computeIfAbsent(
						parts[1],
						objectDefinitionName ->
							ObjectDefinitionLocalServiceUtil.
								fetchObjectDefinition(
									companyId, objectDefinitionName));

				if ((relatedObjectDefinition == null) ||
					!relatedObjectDefinition.isDefaultStorageType()) {

					continue;
				}

				RelatedInfoFieldValue.RelatedInfoFieldValueIdentifier
					relatedInfoFieldValueIdentifier = entry.getKey();

				ObjectEntry relatedObjectEntry =
					ObjectEntryLocalServiceUtil.fetchObjectEntry(
						relatedInfoFieldValueIdentifier.
							getExternalReferenceCode(),
						groupId,
						relatedObjectDefinition.getObjectDefinitionId());

				relateObjectEntriesUnsafeConsumers.add(
					_getRelateObjectEntriesUnsafeConsumer(
						relatedObjectDefinition,
						objectEntry ->
							ObjectEntryLocalServiceUtil.getObjectEntry(
								relatedInfoFieldValueIdentifier.
									getExternalReferenceCode(),
								objectEntry.getGroupId(),
								relatedObjectDefinition.
									getObjectDefinitionId()),
						objectRelatedModelsProviderRegistry,
						ObjectRelationshipLocalServiceUtil.
							getObjectRelationship(
								relatedObjectDefinition.getObjectDefinitionId(),
								StringUtil.removeSubstring(
									infoField.getName(),
									ObjectRelationshipConstants.
										OBJECT_RELATIONSHIP_FIELD_NAME_PREFIX)),
						(relatedObjectEntry == null) ? 0 :
							relatedObjectEntry.getPrimaryKey(),
						new HashSet<>(
							TransformUtil.transform(
								(List<String>)value, GetterUtil::getLong)),
						serviceContext, systemObjectDefinitionManagerRegistry,
						userId));
			}
		}

		return objectEntry -> {
			for (UnsafeConsumer<ObjectEntry, Exception>
					relateObjectEntriesUnsafeConsumer :
						relateObjectEntriesUnsafeConsumers) {

				relateObjectEntriesUnsafeConsumer.accept(objectEntry);
			}
		};
	}

	public static Object getValue(
			Locale locale, ObjectField objectField, Map<String, Object> values)
		throws Exception {

		Object value = values.get(objectField.getName());

		if (value == null) {
			return null;
		}

		if (objectField.compareBusinessType(
				ObjectFieldConstants.BUSINESS_TYPE_ATTACHMENT)) {

			FileEntry fileEntry = (FileEntry)value;

			DLFileEntry dlFileEntry =
				DLFileEntryLocalServiceUtil.fetchDLFileEntry(
					GetterUtil.getLong(fileEntry.getId()));

			if (dlFileEntry == null) {
				return null;
			}

			return fileEntry;
		}
		else if (objectField.compareBusinessType(
					ObjectFieldConstants.BUSINESS_TYPE_DATE)) {

			return DateUtil.parseDate("yyyy-MM-dd", value.toString(), locale);
		}
		else if (objectField.compareBusinessType(
					ObjectFieldConstants.BUSINESS_TYPE_DATE_TIME)) {

			DateTimeFormatter dateTimeFormatter = DateTimeFormatter.ofPattern(
				ObjectFieldUtil.getDateTimePattern(value.toString()));

			return LocalDateTime.parse(value.toString(), dateTimeFormatter);
		}
		else if (objectField.compareBusinessType(
					ObjectFieldConstants.BUSINESS_TYPE_MULTISELECT_PICKLIST)) {

			List<ListTypeEntry> listTypeEntries = new ArrayList<>();

			for (ListEntry listEntry : (List<ListEntry>)value) {
				ListTypeEntry listTypeEntry =
					ListTypeEntryLocalServiceUtil.fetchListTypeEntry(
						objectField.getListTypeDefinitionId(),
						listEntry.getKey());

				if (listTypeEntry == null) {
					continue;
				}

				listTypeEntries.add(listTypeEntry);
			}

			return listTypeEntries;
		}
		else if (objectField.compareBusinessType(
					ObjectFieldConstants.BUSINESS_TYPE_PICKLIST)) {

			ListEntry listEntry = (ListEntry)value;

			return ListTypeEntryLocalServiceUtil.fetchListTypeEntry(
				objectField.getListTypeDefinitionId(), listEntry.getKey());
		}
		else if (objectField.compareBusinessType(
					ObjectFieldConstants.BUSINESS_TYPE_RELATIONSHIP)) {

			long primaryKey = GetterUtil.getLong(value);

			if (primaryKey == 0) {
				return null;
			}

			ObjectRelationship objectRelationship =
				ObjectRelationshipLocalServiceUtil.
					fetchObjectRelationshipByObjectFieldId2(
						objectField.getObjectFieldId());

			return new KeyValuePair(
				String.valueOf(primaryKey),
				ObjectEntryLocalServiceUtil.getTitleValue(
					objectRelationship.getObjectDefinitionId1(), primaryKey));
		}

		return value;
	}

	public static ObjectEntry toObjectEntry(
		ObjectDefinition objectDefinition,
		com.liferay.object.rest.dto.v1_0.ObjectEntry objectEntry) {

		ObjectEntry serviceBuilderObjectEntry =
			ObjectEntryLocalServiceUtil.createObjectEntry(0L);

		serviceBuilderObjectEntry.setExternalReferenceCode(
			objectEntry.getExternalReferenceCode());
		serviceBuilderObjectEntry.setObjectEntryId(
			GetterUtil.getLong(objectEntry.getId()));
		serviceBuilderObjectEntry.setGroupId(
			GetterUtil.getLong(objectEntry.getScopeId()));

		Creator creator = objectEntry.getCreator();

		if (creator != null) {
			serviceBuilderObjectEntry.setUserId(creator.getId());
			serviceBuilderObjectEntry.setUserName(creator.getName());
		}

		serviceBuilderObjectEntry.setCreateDate(objectEntry.getDateCreated());
		serviceBuilderObjectEntry.setModifiedDate(
			objectEntry.getDateModified());
		serviceBuilderObjectEntry.setObjectDefinitionId(
			objectDefinition.getObjectDefinitionId());
		serviceBuilderObjectEntry.setDefaultLanguageId(
			objectEntry.getDefaultLanguageId());
		serviceBuilderObjectEntry.setDisplayDate(objectEntry.getDisplayDate());

		Status status = objectEntry.getStatus();

		if (status != null) {
			serviceBuilderObjectEntry.setStatus(
				GetterUtil.getInteger(status.getCode()));
		}

		return new ProxyObjectEntry(serviceBuilderObjectEntry, objectEntry);
	}

	public static Map<String, Object> toProperties(
		InfoItemFieldValues infoItemFieldValues,
		ObjectDefinition objectDefinition,
		Map<String, Serializable> originalValues) {

		Map<String, Map<String, Object>> fieldsMap = new HashMap<>();

		for (InfoFieldValue<Object> infoFieldValue :
				infoItemFieldValues.getInfoFieldValues()) {

			InfoField<?> infoField = infoFieldValue.getInfoField();

			if (!StringUtil.startsWith(
					infoField.getUniqueId(),
					ObjectRelationship.class.getSimpleName() +
						StringPool.POUND)) {

				Map<String, Object> objectDefinitionProperties =
					fieldsMap.computeIfAbsent(
						objectDefinition.getName(), key -> new HashMap<>());

				_addPropertyValue(
					infoField, infoFieldValue, originalValues,
					objectDefinitionProperties);

				continue;
			}

			String[] parts = StringUtil.split(
				StringUtil.removeLast(
					infoField.getUniqueId(),
					StringPool.UNDERLINE + infoField.getName()),
				StringPool.POUND);

			String objectRelationshipName = parts[2];

			Map<String, Object> relatedProperties = fieldsMap.computeIfAbsent(
				objectRelationshipName, key -> new HashMap<>());

			_addRelatedPropertyValue(
				infoField, infoFieldValue, relatedProperties);
		}

		Map<String, Object> properties = fieldsMap.computeIfAbsent(
			objectDefinition.getName(),
			objectDefinitionName -> new HashMap<>());

		_addRelatedProperties(fieldsMap, objectDefinition, null, properties);

		return properties;
	}

	public static Map<String, Object> toProperties(
		long companyId, InfoItemFieldValues infoItemFieldValues,
		Map<String, Serializable> originalValues) {

		Map<String, Object> properties = new HashMap<>();

		for (InfoFieldValue<Object> infoFieldValue :
				infoItemFieldValues.getInfoFieldValues()) {

			InfoField<?> infoField = infoFieldValue.getInfoField();

			if (!StringUtil.startsWith(
					infoField.getUniqueId(),
					ObjectRelationship.class.getSimpleName() +
						StringPool.POUND)) {

				_addPropertyValue(
					infoField, infoFieldValue, originalValues, properties);

				continue;
			}

			String[] parts = StringUtil.split(
				StringUtil.removeLast(
					infoField.getUniqueId(),
					StringPool.UNDERLINE + infoField.getName()),
				StringPool.POUND);

			String objectRelationshipName = parts[2];

			Map<String, Object> relatedProperties =
				(Map<String, Object>)properties.computeIfAbsent(
					objectRelationshipName, key -> new HashMap<>());

			_addPropertyValue(
				infoField, infoFieldValue, null, relatedProperties);

			if (relatedProperties.containsKey("externalReferenceCode")) {
				continue;
			}

			ObjectDefinition relatedObjectDefinition =
				ObjectDefinitionLocalServiceUtil.fetchObjectDefinition(
					companyId, parts[1]);

			InfoFieldValue<Object> relatedInfoFieldValue =
				infoItemFieldValues.getInfoFieldValue(
					ObjectRelationshipUtil.getObjectRelationshipFieldName(
						relatedObjectDefinition, objectRelationshipName));

			if (relatedInfoFieldValue == null) {
				continue;
			}

			ObjectEntry relatedObjectEntry =
				ObjectEntryLocalServiceUtil.fetchObjectEntry(
					GetterUtil.getLong(relatedInfoFieldValue.getValue()));

			if (relatedObjectEntry == null) {
				continue;
			}

			relatedProperties.put(
				"externalReferenceCode",
				relatedObjectEntry.getExternalReferenceCode());
		}

		return properties;
	}

	private static void _addChildProperties(
		Map<String, Object> childPropertiesMap,
		Map<String, Map<String, Object>> fieldsMap,
		ObjectDefinition relatedObjectDefinition,
		List<Map<String, Object>> relatedProperties) {

		for (Map.Entry<String, Object> entry : childPropertiesMap.entrySet()) {
			Map<String, Object> childProperties =
				(Map<String, Object>)entry.getValue();
			String externalReferenceCode = GetterUtil.getString(entry.getKey());

			childProperties.putIfAbsent(
				"externalReferenceCode", externalReferenceCode);

			_addRelatedProperties(
				fieldsMap, relatedObjectDefinition, externalReferenceCode,
				childProperties);

			relatedProperties.add(childProperties);
		}
	}

	private static void _addPropertyValue(
		InfoField<?> infoField, InfoFieldValue<Object> infoFieldValue,
		Map<String, Serializable> originalValues,
		Map<String, Object> properties) {

		Object value = infoFieldValue.getValue();

		if (infoField.isLocalizable() &&
			(value instanceof InfoLocalizedValue)) {

			InfoLocalizedValue<Object> infoLocalizedValue =
				(InfoLocalizedValue<Object>)value;

			Map<Locale, Object> values = infoLocalizedValue.getValues();

			Map<String, Object> languageIdMap = new HashMap<>();

			values.forEach(
				(locale, localizedValue) -> languageIdMap.put(
					LocaleUtil.toLanguageId(locale),
					_parseValue(infoField, localizedValue)));

			if (MapUtil.isNotEmpty(originalValues)) {
				MapUtil.isNotEmptyForEach(
					(Map<String, Object>)originalValues.get(
						infoField.getName() + "_i18n"),
					(languageId, localizedValue) -> languageIdMap.putIfAbsent(
						languageId, _parseValue(infoField, localizedValue)));
			}

			properties.put(infoField.getName() + "_i18n", languageIdMap);
		}
		else {
			properties.put(infoField.getName(), _parseValue(infoField, value));
		}
	}

	private static void _addRelatedProperties(
		Map<String, Map<String, Object>> fieldsMap,
		ObjectDefinition objectDefinition, String parentExternalReferenceCode,
		Map<String, Object> properties) {

		List<ObjectRelationship> objectRelationships =
			ObjectRelationshipLocalServiceUtil.getObjectRelationships(
				objectDefinition.getObjectDefinitionId());

		for (ObjectRelationship objectRelationship : objectRelationships) {
			Map<String, Object> objectRelationshipValues = fieldsMap.get(
				objectRelationship.getName());

			if (objectRelationshipValues == null) {
				continue;
			}

			long objectDefinitionId =
				objectRelationship.getObjectDefinitionId2();

			ObjectDefinition relatedObjectDefinition =
				ObjectDefinitionLocalServiceUtil.fetchObjectDefinition(
					objectDefinitionId);

			if (relatedObjectDefinition == null) {
				continue;
			}

			List<Map<String, Object>> relatedProperties =
				(List<Map<String, Object>>)properties.computeIfAbsent(
					objectRelationship.getName(), key -> new ArrayList<>());

			if (parentExternalReferenceCode == null) {
				for (Map.Entry<String, Object> entry :
						objectRelationshipValues.entrySet()) {

					_addChildProperties(
						(Map<String, Object>)entry.getValue(), fieldsMap,
						relatedObjectDefinition, relatedProperties);
				}
			}
			else {
				Map<String, Object> propertiesByParentExternalReferenceCode =
					(Map<String, Object>)objectRelationshipValues.get(
						parentExternalReferenceCode);

				if (propertiesByParentExternalReferenceCode == null) {
					continue;
				}

				_addChildProperties(
					propertiesByParentExternalReferenceCode, fieldsMap,
					relatedObjectDefinition, relatedProperties);
			}
		}
	}

	private static void _addRelatedPropertyValue(
		InfoField<?> infoField, InfoFieldValue<Object> infoFieldValue,
		Map<String, Object> properties) {

		Object value = infoFieldValue.getValue();

		if (!(value instanceof RelatedInfoFieldValue<?>)) {
			return;
		}

		RelatedInfoFieldValue<?> relatedInfoFieldValue =
			(RelatedInfoFieldValue<?>)value;

		Map
			<RelatedInfoFieldValue.RelatedInfoFieldValueIdentifier,
			 ? extends InfoFieldValue<?>> relatedInfoFieldValues =
				relatedInfoFieldValue.getRelatedInfoFieldValues();

		for (Map.Entry
				<RelatedInfoFieldValue.RelatedInfoFieldValueIdentifier,
				 ? extends InfoFieldValue<?>>
					relatedInfoFieldValueIdentifierEntry :
						relatedInfoFieldValues.entrySet()) {

			RelatedInfoFieldValue.RelatedInfoFieldValueIdentifier
				relatedInfoFieldValueIdentifier =
					relatedInfoFieldValueIdentifierEntry.getKey();

			Map<String, Map<String, Object>> parentRelatedProperties =
				(Map<String, Map<String, Object>>)properties.computeIfAbsent(
					relatedInfoFieldValueIdentifier.
						getParentExternalReferenceCode(),
					key -> new TreeMap<>());

			Map<String, Object> childRelatedProperties =
				parentRelatedProperties.computeIfAbsent(
					relatedInfoFieldValueIdentifier.getExternalReferenceCode(),
					key -> new TreeMap<>());

			_addPropertyValue(
				infoField,
				(InfoFieldValue<Object>)
					relatedInfoFieldValueIdentifierEntry.getValue(),
				null, childRelatedProperties);
		}
	}

	private static void _checkModelResourcePermission(
			String actionId, ObjectDefinition objectDefinition, long primaryKey,
			SystemObjectDefinitionManagerRegistry
				systemObjectDefinitionManagerRegistry)
		throws Exception {

		if (!objectDefinition.isUnmodifiableSystemObject()) {
			ObjectEntryServiceUtil.checkModelResourcePermission(
				objectDefinition.getObjectDefinitionId(), primaryKey, actionId);

			return;
		}

		PermissionChecker permissionChecker =
			PermissionThreadLocal.getPermissionChecker();

		SystemObjectDefinitionManager systemObjectDefinitionManager =
			systemObjectDefinitionManagerRegistry.
				getSystemObjectDefinitionManager(objectDefinition.getName());

		if (!systemObjectDefinitionManager.hasModelResourcePermission(
				objectDefinition.getObjectDefinitionId(), permissionChecker,
				primaryKey, actionId)) {

			throw new PrincipalException.MustHavePermission(
				permissionChecker, objectDefinition.getClassName(), primaryKey,
				actionId);
		}
	}

	private static UnsafeConsumer<ObjectEntry, Exception>
			_getRelateObjectEntriesUnsafeConsumer(
				ObjectDefinition objectDefinition,
				UnsafeFunction<ObjectEntry, ObjectEntry, Exception>
					objectEntryUnsafeFunction,
				ObjectRelatedModelsProviderRegistry
					objectRelatedModelsProviderRegistry,
				ObjectRelationship objectRelationship, long primaryKey,
				Set<Long> relatedObjectEntryIds, ServiceContext serviceContext,
				SystemObjectDefinitionManagerRegistry
					systemObjectDefinitionManagerRegistry,
				long userId)
		throws Exception {

		try {
			ObjectDefinition relatedObjectDefinition =
				ObjectRelationshipUtil.getRelatedObjectDefinition(
					objectDefinition, objectRelationship);

			for (long relatedObjectEntryId : relatedObjectEntryIds) {
				_checkModelResourcePermission(
					ActionKeys.VIEW, relatedObjectDefinition,
					relatedObjectEntryId,
					systemObjectDefinitionManagerRegistry);
			}

			List<Long> missingPrimaryKeys = new ArrayList<>();

			ObjectRelatedModelsProvider<?> objectRelatedModelsProvider =
				objectRelatedModelsProviderRegistry.
					getObjectRelatedModelsProvider(
						relatedObjectDefinition.getClassName(),
						relatedObjectDefinition.getCompanyId(),
						objectRelationship.getType());

			if (primaryKey > 0) {
				missingPrimaryKeys.addAll(
					TransformUtil.transform(
						objectRelatedModelsProvider.getRelatedModels(
							GroupThreadLocal.getGroupId(),
							objectRelationship.getObjectRelationshipId(), null,
							false, primaryKey, null, QueryUtil.ALL_POS,
							QueryUtil.ALL_POS, null),
						baseModel -> {
							long relatedPrimaryKey =
								(Long)baseModel.getPrimaryKeyObj();

							if (relatedObjectEntryIds.contains(
									relatedPrimaryKey)) {

								return null;
							}

							return relatedPrimaryKey;
						}));
			}

			if (ListUtil.isNotEmpty(missingPrimaryKeys)) {
				_checkModelResourcePermission(
					ActionKeys.UPDATE, objectDefinition, primaryKey,
					systemObjectDefinitionManagerRegistry);

				for (long missingPrimaryKey : missingPrimaryKeys) {
					_checkModelResourcePermission(
						ActionKeys.UPDATE, relatedObjectDefinition,
						missingPrimaryKey,
						systemObjectDefinitionManagerRegistry);
				}
			}

			return objectEntry -> {
				ObjectEntry curObjectEntry = objectEntryUnsafeFunction.apply(
					objectEntry);

				for (long missingPrimaryKey : missingPrimaryKeys) {
					objectRelatedModelsProvider.disassociateRelatedModels(
						userId, objectRelationship.getObjectRelationshipId(),
						curObjectEntry.getPrimaryKey(), missingPrimaryKey);
				}

				for (long relatedObjectEntryId : relatedObjectEntryIds) {
					try {
						ObjectRelationshipLocalServiceUtil.
							addObjectRelationshipMappingTableValues(
								userId,
								objectRelationship.getObjectRelationshipId(),
								curObjectEntry.getPrimaryKey(),
								relatedObjectEntryId, serviceContext);
					}
					catch (NoSuchModelException noSuchModelException) {
						throw new ObjectEntryValuesException.InvalidValue(
							noSuchModelException.getMessage(),
							ObjectRelationshipConstants.
								OBJECT_RELATIONSHIP_FIELD_NAME_PREFIX +
									objectRelationship.getName());
					}
				}
			};
		}
		catch (NoSuchModelException | PrincipalException exception) {
			throw new ObjectEntryValuesException.InvalidValue(
				exception.getMessage(),
				ObjectRelationshipConstants.
					OBJECT_RELATIONSHIP_FIELD_NAME_PREFIX +
						objectRelationship.getName());
		}
	}

	private static Object _parseValue(InfoField<?> infoField, Object value) {
		if (Objects.equals(
				DateInfoFieldType.INSTANCE, infoField.getInfoFieldType()) &&
			(value instanceof Date)) {

			Format format = FastDateFormatFactoryUtil.getSimpleDateFormat(
				"yyyy-MM-dd");

			return format.format(value);
		}
		else if (Objects.equals(
					DateTimeInfoFieldType.INSTANCE,
					infoField.getInfoFieldType()) &&
				 (value instanceof LocalDateTime)) {

			DateTimeFormatter dateTimeFormatter = DateTimeFormatter.ofPattern(
				"yyyy-MM-dd HH:mm");

			return dateTimeFormatter.format((LocalDateTime)value);
		}

		return value;
	}

}