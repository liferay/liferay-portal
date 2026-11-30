/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.site.cms.site.initializer.internal.bulk.selection;

import com.liferay.bulk.selection.BulkSelection;
import com.liferay.bulk.selection.BulkSelectionAction;
import com.liferay.depot.model.DepotEntry;
import com.liferay.object.constants.ObjectDefinitionConstants;
import com.liferay.object.constants.ObjectEntryFolderConstants;
import com.liferay.object.constants.ObjectFieldConstants;
import com.liferay.object.field.util.ObjectFieldUtil;
import com.liferay.object.model.ObjectDefinition;
import com.liferay.object.model.ObjectEntry;
import com.liferay.object.model.ObjectEntryFolder;
import com.liferay.object.model.ObjectEntryTable;
import com.liferay.object.model.ObjectField;
import com.liferay.object.rest.filter.factory.FilterFactory;
import com.liferay.object.service.ObjectEntryService;
import com.liferay.object.service.ObjectFieldLocalService;
import com.liferay.petra.sql.dsl.DSLQueryFactoryUtil;
import com.liferay.petra.sql.dsl.expression.Predicate;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.feature.flag.FeatureFlagManagerUtil;
import com.liferay.portal.kernel.json.JSONFactory;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.log.Log;
import com.liferay.portal.kernel.log.LogFactoryUtil;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.security.permission.InlineSQLHelper;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.util.BigDecimalUtil;
import com.liferay.portal.kernel.util.DateUtil;
import com.liferay.portal.kernel.util.GetterUtil;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.Validator;
import com.liferay.portal.kernel.workflow.WorkflowConstants;
import com.liferay.site.cms.site.initializer.bulk.selection.BaseObjectBulkSelectionAction;
import com.liferay.site.cms.site.initializer.util.CMSDefaultValueUtil;

import java.io.Serializable;

import java.math.BigDecimal;

import java.text.ParseException;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Stefano Motta
 */
@Component(
	property = "bulk.selection.action.key=apply.default.values.object",
	service = BulkSelectionAction.class
)
public class ApplyDefaultValuesObjectBulkSelectionAction
	extends BaseObjectBulkSelectionAction {

	@Override
	protected void doExecute(
			User user, Map<String, Serializable> inputMap, Object object)
		throws Exception {

		ObjectEntryDefaultValues objectEntryDefaultValues =
			(ObjectEntryDefaultValues)object;

		ObjectEntry objectEntry = objectEntryLocalService.getObjectEntry(
			objectEntryDefaultValues._objectEntryId);

		Map<String, Serializable> currentValues = objectEntry.getValues();

		boolean overrideAll = GetterUtil.getBoolean(
			inputMap.get("overrideAll"));
		Map<String, JSONObject> previousDefaultValues =
			CMSDefaultValueUtil.getDefaultValues(
				_jsonFactory.createJSONArray(
					GetterUtil.getString(
						inputMap.get("previousDefaultValues"), "[]")));
		Map<String, Serializable> values = new HashMap<>();

		for (ObjectField objectField :
				_objectFieldLocalService.getObjectFields(
					objectEntry.getObjectDefinitionId())) {

			JSONObject jsonObject = CMSDefaultValueUtil.getDefaultValue(
				objectEntryDefaultValues._defaultValues, objectField);

			if (jsonObject == null) {
				continue;
			}

			Map<String, Serializable> objectFieldValues = _getValues(
				jsonObject, objectEntry, objectField);

			String name = objectField.getName();

			if (objectField.isLocalized()) {
				name = objectField.getI18nObjectFieldName();
			}

			Object currentValue = _normalize(
				objectField, currentValues.get(name));

			if (Objects.equals(
					currentValue,
					_normalize(objectField, objectFieldValues.get(name)))) {

				continue;
			}

			if (!overrideAll) {
				Map<String, Serializable> previousObjectFieldValues =
					_getValues(
						CMSDefaultValueUtil.getDefaultValue(
							previousDefaultValues, objectField),
						objectEntry, objectField);

				if (!Objects.equals(
						currentValue,
						_normalize(
							objectField,
							previousObjectFieldValues.get(name)))) {

					continue;
				}
			}

			values.putAll(objectFieldValues);
		}

		if (values.isEmpty()) {
			return;
		}

		ServiceContext serviceContext = new ServiceContext();

		if (objectEntry.isDraft()) {
			serviceContext.setWorkflowAction(
				WorkflowConstants.ACTION_SAVE_DRAFT);
		}

		_objectEntryService.partialUpdateObjectEntry(
			objectEntry.getObjectEntryId(),
			objectEntry.getObjectEntryFolderId(), values, serviceContext);
	}

	@Override
	protected List<Object> getItems(
			User user, BulkSelection<Object> bulkSelection)
		throws PortalException {

		List<Object> items = new ArrayList<>();

		if (!FeatureFlagManagerUtil.isEnabled(
				user.getCompanyId(), "LPD-112761")) {

			return items;
		}

		bulkSelection.forEach(
			object -> {
				if (object instanceof DepotEntry) {
					DepotEntry depotEntry = (DepotEntry)object;

					Group group = depotEntry.getGroup();

					_addItems(
						DepotEntry.class.getName(), group.getCompanyId(),
						group.getExternalReferenceCode(), group.getGroupId(),
						items, StringPool.SLASH);

					return;
				}

				if (!(object instanceof ObjectEntryFolder)) {
					return;
				}

				ObjectEntryFolder objectEntryFolder = (ObjectEntryFolder)object;

				if (objectEntryFolder.getStatus() ==
						WorkflowConstants.STATUS_IN_TRASH) {

					return;
				}

				_addItems(
					ObjectEntryFolder.class.getName(),
					objectEntryFolder.getCompanyId(),
					objectEntryFolder.getExternalReferenceCode(),
					objectEntryFolder.getGroupId(), items,
					objectEntryFolder.getTreePath());
			});

		return items;
	}

	private void _addItems(
			String className, long companyId, String externalReferenceCode,
			long groupId, List<Object> items, String treePath)
		throws PortalException {

		Map<String, JSONObject> defaultValues =
			CMSDefaultValueUtil.getDefaultValues(
				CMSDefaultValueUtil.getDefaultValuesJSONArray(
					externalReferenceCode, className, companyId, _filterFactory,
					groupId));

		if (defaultValues.isEmpty()) {
			return;
		}

		Map<Long, Map<String, JSONObject>> defaultValuesMap = new HashMap<>();

		Predicate predicate = ObjectEntryTable.INSTANCE.groupId.eq(
			groupId
		).and(
			ObjectEntryTable.INSTANCE.objectEntryId.eq(
				ObjectEntryTable.INSTANCE.headObjectEntryId)
		).and(
			ObjectEntryTable.INSTANCE.objectEntryFolderId.neq(
				ObjectEntryFolderConstants.
					PARENT_OBJECT_ENTRY_FOLDER_ID_DEFAULT)
		).and(
			ObjectEntryTable.INSTANCE.status.neq(
				WorkflowConstants.STATUS_IN_TRASH)
		).and(
			ObjectEntryTable.INSTANCE.treePath.like(
				treePath + StringPool.PERCENT)
		);

		for (Object[] values :
				objectEntryLocalService.<List<Object[]>>dslQuery(
					DSLQueryFactoryUtil.select(
						ObjectEntryTable.INSTANCE.objectEntryId,
						ObjectEntryTable.INSTANCE.objectEntryFolderId
					).from(
						ObjectEntryTable.INSTANCE
					).where(
						predicate.and(
							_getPermissionWherePredicate(groupId, predicate))
					))) {

			long objectEntryFolderId = (Long)values[1];

			Map<String, JSONObject> objectEntryDefaultValues =
				defaultValuesMap.get(objectEntryFolderId);

			if (objectEntryDefaultValues == null) {
				objectEntryDefaultValues = _getDefaultValues(
					className, externalReferenceCode, groupId,
					objectEntryFolderId);

				defaultValuesMap.put(
					objectEntryFolderId, objectEntryDefaultValues);
			}

			items.add(
				new ObjectEntryDefaultValues(
					objectEntryDefaultValues, (Long)values[0]));
		}
	}

	private Map<String, JSONObject> _getDefaultValues(
			String className, String externalReferenceCode, long groupId,
			long objectEntryFolderId)
		throws PortalException {

		Map<String, JSONObject> inheritedDefaultValues =
			CMSDefaultValueUtil.getInheritedDefaultValues(
				_filterFactory, groupId, objectEntryFolderId);

		Collection<JSONObject> jsonObjects = inheritedDefaultValues.values();

		jsonObjects.removeIf(
			jsonObject -> {
				JSONObject sourceJSONObject = jsonObject.getJSONObject(
					"source");

				return !Objects.equals(
					sourceJSONObject.getString("className"), className) ||
					   !Objects.equals(
						   sourceJSONObject.getString("externalReferenceCode"),
						   externalReferenceCode);
			});

		return inheritedDefaultValues;
	}

	private Predicate _getPermissionWherePredicate(
			long groupId, Predicate predicate)
		throws PortalException {

		if (!_inlineSQLHelper.isEnabled(groupId)) {
			return null;
		}

		Predicate permissionWherePredicate = null;

		for (Long objectDefinitionId :
				objectEntryLocalService.<List<Long>>dslQuery(
					DSLQueryFactoryUtil.selectDistinct(
						ObjectEntryTable.INSTANCE.objectDefinitionId
					).from(
						ObjectEntryTable.INSTANCE
					).where(
						predicate
					))) {

			ObjectDefinition objectDefinition =
				objectDefinitionLocalService.getObjectDefinition(
					objectDefinitionId);

			permissionWherePredicate = Predicate.or(
				permissionWherePredicate,
				ObjectEntryTable.INSTANCE.objectDefinitionId.eq(
					objectDefinitionId
				).and(
					Predicate.withParentheses(
						_inlineSQLHelper.getPermissionWherePredicate(
							objectDefinition.getClassName(),
							ObjectEntryTable.INSTANCE.objectEntryId, groupId))
				));
		}

		return Predicate.withParentheses(permissionWherePredicate);
	}

	private Map<String, Serializable> _getValues(
		JSONObject jsonObject, ObjectEntry objectEntry,
		ObjectField objectField) {

		Map<String, Serializable> values = new HashMap<>();

		if (jsonObject == null) {
			return values;
		}

		CMSDefaultValueUtil.putValue(
			objectEntry.getDefaultLanguageId(), objectEntry.getGroupId(),
			objectField, jsonObject.get("value"), values);

		return values;
	}

	private Object _normalize(ObjectField objectField, Object value) {
		if (value == null) {
			return null;
		}

		if (value instanceof Date) {
			Date date = (Date)value;

			return date.getTime();
		}

		if (value instanceof Map) {
			Map<?, ?> map = (Map<?, ?>)value;

			Map<String, Object> normalizedValues = new HashMap<>();

			for (Map.Entry<?, ?> entry : map.entrySet()) {
				Object normalizedValue = _normalize(
					objectField, entry.getValue());

				if (normalizedValue == null) {
					continue;
				}

				normalizedValues.put(
					String.valueOf(entry.getKey()), normalizedValue);
			}

			return normalizedValues;
		}

		if (value instanceof Number) {
			return BigDecimalUtil.stripTrailingZeros(
				new BigDecimal(String.valueOf(value)));
		}

		if (value instanceof String) {
			String valueString = (String)value;

			if (Validator.isNull(valueString)) {
				return null;
			}

			if (!objectField.compareBusinessType(
					ObjectFieldConstants.BUSINESS_TYPE_DATE) &&
				!objectField.compareBusinessType(
					ObjectFieldConstants.BUSINESS_TYPE_DATE_TIME)) {

				return valueString;
			}

			try {
				Date date = DateUtil.parseDate(
					ObjectFieldUtil.getDateTimePattern(valueString),
					valueString, LocaleUtil.getSiteDefault());

				return date.getTime();
			}
			catch (ParseException parseException) {
				if (_log.isDebugEnabled()) {
					_log.debug(parseException);
				}

				return valueString;
			}
		}

		return value;
	}

	private static final Log _log = LogFactoryUtil.getLog(
		ApplyDefaultValuesObjectBulkSelectionAction.class);

	@Reference(
		target = "(filter.factory.key=" + ObjectDefinitionConstants.STORAGE_TYPE_DEFAULT + ")"
	)
	private FilterFactory<Predicate> _filterFactory;

	@Reference
	private InlineSQLHelper _inlineSQLHelper;

	@Reference
	private JSONFactory _jsonFactory;

	@Reference
	private ObjectEntryService _objectEntryService;

	@Reference
	private ObjectFieldLocalService _objectFieldLocalService;

	private static class ObjectEntryDefaultValues {

		private ObjectEntryDefaultValues(
			Map<String, JSONObject> defaultValues, long objectEntryId) {

			_defaultValues = defaultValues;
			_objectEntryId = objectEntryId;
		}

		private final Map<String, JSONObject> _defaultValues;
		private final long _objectEntryId;

	}

}