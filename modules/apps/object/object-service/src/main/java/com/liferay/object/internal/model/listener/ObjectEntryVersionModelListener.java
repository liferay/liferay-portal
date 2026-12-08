/**
 * SPDX-FileCopyrightText: (c) 2025 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.object.internal.model.listener;

import com.liferay.object.model.ObjectDefinition;
import com.liferay.object.model.ObjectEntry;
import com.liferay.object.model.ObjectEntryVersion;
import com.liferay.object.model.ObjectRelationship;
import com.liferay.object.rest.manager.v1_0.ObjectRelationshipElementsParser;
import com.liferay.object.rest.manager.v1_0.ObjectRelationshipElementsParserRegistry;
import com.liferay.object.service.ObjectDefinitionLocalService;
import com.liferay.object.service.ObjectEntryLocalService;
import com.liferay.object.service.ObjectEntryVersionLocalService;
import com.liferay.object.service.ObjectRelationshipLocalService;
import com.liferay.object.util.comparator.ObjectEntryVersionVersionComparator;
import com.liferay.petra.function.UnsafeBiConsumer;
import com.liferay.portal.kernel.audit.AuditMessage;
import com.liferay.portal.kernel.audit.AuditRouter;
import com.liferay.portal.kernel.exception.ModelListenerException;
import com.liferay.portal.kernel.feature.flag.FeatureFlagManagerUtil;
import com.liferay.portal.kernel.json.JSONFactory;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.model.BaseModelListener;
import com.liferay.portal.kernel.model.ModelListener;
import com.liferay.portal.kernel.util.GetterUtil;
import com.liferay.portal.kernel.workflow.WorkflowConstants;
import com.liferay.portal.security.audit.event.generators.constants.EventTypes;
import com.liferay.portal.security.audit.event.generators.util.AuditMessageBuilder;

import java.io.Serializable;

import java.util.Map;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Yuri Monteiro
 */
@Component(service = ModelListener.class)
public class ObjectEntryVersionModelListener
	extends BaseModelListener<ObjectEntryVersion> {

	@Override
	public void onAfterCreate(ObjectEntryVersion objectEntryVersion)
		throws ModelListenerException {

		try {
			_addOrUpdateLatestApprovedObjectEntry(objectEntryVersion);
		}
		catch (Exception exception) {
			throw new ModelListenerException(exception);
		}
	}

	@Override
	public void onAfterRemove(ObjectEntryVersion objectEntryVersion)
		throws ModelListenerException {

		try {
			_onAfterRemove(objectEntryVersion);
		}
		catch (Exception exception) {
			throw new ModelListenerException(exception);
		}
	}

	@Override
	public void onAfterUpdate(
			ObjectEntryVersion originalObjectEntryVersion,
			ObjectEntryVersion objectEntryVersion)
		throws ModelListenerException {

		if (objectEntryVersion.getStatus() ==
				WorkflowConstants.STATUS_IN_TRASH) {

			return;
		}

		try {
			_addOrUpdateLatestApprovedObjectEntry(objectEntryVersion);
		}
		catch (Exception exception) {
			throw new ModelListenerException(exception);
		}
	}

	private void _addLatestApprovedObjectEntry(
			String defaultLanguageId, long headObjectEntryId,
			ObjectDefinition objectDefinition, long objectEntryFolderId,
			ObjectEntry rootObjectEntry, Map<String, ?> values, int version)
		throws Exception {

		if ((headObjectEntryId == 0) || (values == null)) {
			return;
		}

		ObjectEntry headObjectEntry = _objectEntryLocalService.fetchObjectEntry(
			headObjectEntryId);
		ObjectEntry latestApprovedObjectEntry =
			_objectEntryLocalService.fetchObjectEntryByHeadObjectEntryId(
				headObjectEntryId);

		if (((headObjectEntry == null) || !headObjectEntry.isApproved()) &&
			(latestApprovedObjectEntry == null)) {

			_objectEntryLocalService.addLatestApprovedObjectEntry(
				null, rootObjectEntry.getGroupId(), rootObjectEntry.getUserId(),
				headObjectEntryId, objectDefinition, objectEntryFolderId,
				defaultLanguageId, version, (Map<String, Serializable>)values);
		}
	}

	private void _addOrUpdateLatestApprovedObjectEntry(
			ObjectEntryVersion objectEntryVersion)
		throws Exception {

		ObjectEntry objectEntry = _objectEntryLocalService.fetchObjectEntry(
			objectEntryVersion.getObjectEntryId());

		if (objectEntry == null) {
			if (FeatureFlagManagerUtil.isEnabled(
					objectEntryVersion.getCompanyId(), "LPD-116183")) {

				_deleteLatestApprovedObjectEntry(objectEntryVersion);
			}

			return;
		}

		if (FeatureFlagManagerUtil.isEnabled(
				objectEntry.getCompanyId(), "LPD-116183") &&
			objectEntry.isRootDescendantNode()) {

			return;
		}

		if (objectEntry.isApproved()) {
			_deleteLatestApprovedObjectEntry(objectEntryVersion);

			return;
		}

		ObjectEntryVersion latestApprovedObjectEntryVersion =
			_objectEntryVersionLocalService.
				fetchLatestApprovedObjectEntryVersion(
					objectEntry.getObjectEntryId(),
					ObjectEntryVersionVersionComparator.getInstance(false));

		if (latestApprovedObjectEntryVersion == null) {
			_deleteLatestApprovedObjectEntry(objectEntryVersion);

			return;
		}

		ObjectEntry latestApprovedObjectEntry =
			_objectEntryLocalService.fetchObjectEntryByHeadObjectEntryId(
				objectEntryVersion.getObjectEntryId());

		if ((latestApprovedObjectEntry != null) &&
			(latestApprovedObjectEntry.getVersion() !=
				latestApprovedObjectEntryVersion.getVersion())) {

			_deleteLatestApprovedObjectEntry(objectEntryVersion);
		}

		ObjectDefinition objectDefinition =
			_objectDefinitionLocalService.getObjectDefinition(
				objectEntryVersion.getObjectDefinitionId());
		Map<String, ?> values = _getValues(latestApprovedObjectEntryVersion);

		_addLatestApprovedObjectEntry(
			objectEntry.getDefaultLanguageId(), objectEntry.getObjectEntryId(),
			objectDefinition, objectEntry.getObjectEntryFolderId(), objectEntry,
			values, latestApprovedObjectEntryVersion.getVersion());

		if (!FeatureFlagManagerUtil.isEnabled(
				objectEntry.getCompanyId(), "LPD-116183")) {

			return;
		}

		_forEachRootDescendantNodeObjectEntry(
			objectDefinition,
			(relatedObjectDefinition, dtoObjectEntry) -> {
				Map<String, Object> properties = dtoObjectEntry.getProperties();

				_addLatestApprovedObjectEntry(
					dtoObjectEntry.getDefaultLanguageId(),
					GetterUtil.getLong(dtoObjectEntry.getId()),
					relatedObjectDefinition,
					GetterUtil.getLong(dtoObjectEntry.getObjectEntryFolderId()),
					objectEntry, (Map<String, ?>)properties.get("properties"),
					latestApprovedObjectEntryVersion.getVersion());
			},
			values);
	}

	private void _deleteLatestApprovedObjectEntry(
			ObjectEntryVersion objectEntryVersion)
		throws Exception {

		ObjectEntry latestApprovedObjectEntry =
			_objectEntryLocalService.fetchObjectEntryByHeadObjectEntryId(
				objectEntryVersion.getObjectEntryId());

		if (latestApprovedObjectEntry == null) {
			return;
		}

		ObjectDefinition objectDefinition =
			_objectDefinitionLocalService.getObjectDefinition(
				latestApprovedObjectEntry.getObjectDefinitionId());

		if (FeatureFlagManagerUtil.isEnabled(
				latestApprovedObjectEntry.getCompanyId(), "LPD-116183") &&
			objectDefinition.isRootNode()) {

			if (latestApprovedObjectEntry.getVersion() !=
					objectEntryVersion.getVersion()) {

				objectEntryVersion =
					_objectEntryVersionLocalService.fetchObjectEntryVersion(
						objectEntryVersion.getObjectEntryId(),
						latestApprovedObjectEntry.getVersion());
			}

			if (objectEntryVersion != null) {
				_forEachRootDescendantNodeObjectEntry(
					objectDefinition,
					(relatedObjectDefinition, dtoObjectEntry) -> {
						ObjectEntry
							rootDescendantNodeLatestApprovedObjectEntry =
								_objectEntryLocalService.
									fetchObjectEntryByHeadObjectEntryId(
										GetterUtil.getLong(
											dtoObjectEntry.getId()));

						if (rootDescendantNodeLatestApprovedObjectEntry ==
								null) {

							return;
						}

						_objectEntryLocalService.deleteObjectEntry(
							rootDescendantNodeLatestApprovedObjectEntry);
					},
					_getValues(objectEntryVersion));
			}
		}

		_objectEntryLocalService.deleteObjectEntry(latestApprovedObjectEntry);
	}

	private void _forEachRootDescendantNodeObjectEntry(
			ObjectDefinition objectDefinition,
			UnsafeBiConsumer
				<ObjectDefinition, com.liferay.object.rest.dto.v1_0.ObjectEntry,
				 Exception> unsafeBiConsumer,
			Map<String, ?> values)
		throws Exception {

		if (values == null) {
			return;
		}

		for (ObjectRelationship objectRelationship :
				_objectRelationshipLocalService.getObjectRelationships(
					objectDefinition.getObjectDefinitionId(), true)) {

			ObjectDefinition relatedObjectDefinition =
				_objectDefinitionLocalService.getObjectDefinition(
					objectRelationship.getObjectDefinitionId2());

			ObjectRelationshipElementsParser
				<com.liferay.object.rest.dto.v1_0.ObjectEntry>
					objectRelationshipElementsParser =
						_objectRelationshipElementsParserRegistry.
							getObjectRelationshipElementsParser(
								relatedObjectDefinition.getClassName(),
								relatedObjectDefinition.getCompanyId(),
								objectRelationship.getType());

			for (com.liferay.object.rest.dto.v1_0.ObjectEntry dtoObjectEntry :
					objectRelationshipElementsParser.parse(
						objectRelationship,
						values.get(objectRelationship.getName()))) {

				unsafeBiConsumer.accept(
					relatedObjectDefinition, dtoObjectEntry);

				Map<String, Object> properties = dtoObjectEntry.getProperties();

				_forEachRootDescendantNodeObjectEntry(
					relatedObjectDefinition, unsafeBiConsumer,
					(Map<String, ?>)properties.get("properties"));
			}
		}
	}

	private Map<String, ?> _getValues(ObjectEntryVersion objectEntryVersion) {
		com.liferay.object.rest.dto.v1_0.ObjectEntry dtoObjectEntry =
			com.liferay.object.rest.dto.v1_0.ObjectEntry.unsafeToDTO(
				objectEntryVersion.getContent());

		Map<String, Object> properties = dtoObjectEntry.getProperties();

		return (Map<String, ?>)properties.get("properties");
	}

	private void _onAfterRemove(ObjectEntryVersion objectEntryVersion)
		throws Exception {

		_addOrUpdateLatestApprovedObjectEntry(objectEntryVersion);

		ObjectDefinition objectDefinition =
			_objectDefinitionLocalService.getObjectDefinition(
				objectEntryVersion.getObjectDefinitionId());

		if (!objectDefinition.isEnableObjectEntryHistory()) {
			return;
		}

		AuditMessage auditMessage = AuditMessageBuilder.buildAuditMessage(
			objectEntryVersion, EventTypes.DELETE, null);

		JSONObject additionalInfoJSONObject = auditMessage.getAdditionalInfo();

		JSONObject contentJSONObject = _jsonFactory.createJSONObject(
			objectEntryVersion.getContent());

		JSONObject propertiesJSONObject = contentJSONObject.getJSONObject(
			"properties");

		for (String key : propertiesJSONObject.keySet()) {
			additionalInfoJSONObject.put(key, propertiesJSONObject.get(key));
		}

		_auditRouter.route(auditMessage);
	}

	@Reference
	private AuditRouter _auditRouter;

	@Reference
	private JSONFactory _jsonFactory;

	@Reference
	private ObjectDefinitionLocalService _objectDefinitionLocalService;

	@Reference
	private ObjectEntryLocalService _objectEntryLocalService;

	@Reference
	private ObjectEntryVersionLocalService _objectEntryVersionLocalService;

	@Reference
	private ObjectRelationshipElementsParserRegistry
		_objectRelationshipElementsParserRegistry;

	@Reference
	private ObjectRelationshipLocalService _objectRelationshipLocalService;

}