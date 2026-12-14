/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.site.cms.site.initializer.internal.service;

import com.liferay.object.exception.ObjectEntryValuesException;
import com.liferay.object.model.ObjectDefinition;
import com.liferay.object.model.ObjectEntry;
import com.liferay.object.service.ObjectDefinitionLocalService;
import com.liferay.object.service.ObjectEntryLocalService;
import com.liferay.object.service.ObjectEntryServiceWrapper;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.service.ServiceWrapper;

import java.io.Serializable;

import java.util.Map;
import java.util.Objects;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Jürgen Kappler
 */
@Component(service = ServiceWrapper.class)
public class CMSDefaultPermissionObjectEntryServiceWrapper
	extends ObjectEntryServiceWrapper {

	@Override
	public ObjectEntry addOrUpdateObjectEntry(
			String externalReferenceCode, long groupId, long objectDefinitionId,
			long objectEntryFolderId, Map<String, Serializable> values,
			ServiceContext serviceContext)
		throws PortalException {

		_validateValues(
			_objectEntryLocalService.fetchObjectEntry(
				externalReferenceCode, groupId, objectDefinitionId),
			values);

		return super.addOrUpdateObjectEntry(
			externalReferenceCode, groupId, objectDefinitionId,
			objectEntryFolderId, values, serviceContext);
	}

	@Override
	public ObjectEntry partialUpdateObjectEntry(
			long objectEntryId, long objectEntryFolderId,
			Map<String, Serializable> values, ServiceContext serviceContext)
		throws PortalException {

		_validateValues(
			_objectEntryLocalService.fetchObjectEntry(objectEntryId), values);

		return super.partialUpdateObjectEntry(
			objectEntryId, objectEntryFolderId, values, serviceContext);
	}

	@Override
	public ObjectEntry updateObjectEntry(
			long objectEntryId, long objectEntryFolderId,
			Map<String, Serializable> values, ServiceContext serviceContext)
		throws PortalException {

		_validateValues(
			_objectEntryLocalService.fetchObjectEntry(objectEntryId), values);

		return super.updateObjectEntry(
			objectEntryId, objectEntryFolderId, values, serviceContext);
	}

	private void _validateValue(
			String name, Map<String, Serializable> objectEntryValues,
			Map<String, Serializable> values)
		throws PortalException {

		if (values.containsKey(name) &&
			!Objects.equals(
				String.valueOf(values.get(name)),
				String.valueOf(objectEntryValues.get(name)))) {

			throw new ObjectEntryValuesException.InvalidValue(name);
		}
	}

	private void _validateValues(
			ObjectEntry objectEntry, Map<String, Serializable> values)
		throws PortalException {

		if (objectEntry == null) {
			return;
		}

		ObjectDefinition objectDefinition =
			_objectDefinitionLocalService.
				fetchObjectDefinitionByExternalReferenceCode(
					"L_CMS_DEFAULT_PERMISSION", objectEntry.getCompanyId());

		if ((objectDefinition == null) ||
			(objectDefinition.getObjectDefinitionId() !=
				objectEntry.getObjectDefinitionId())) {

			return;
		}

		Map<String, Serializable> objectEntryValues = objectEntry.getValues();

		_validateValue("classExternalReferenceCode", objectEntryValues, values);
		_validateValue("className", objectEntryValues, values);
		_validateValue("depotGroupId", objectEntryValues, values);
	}

	@Reference
	private ObjectDefinitionLocalService _objectDefinitionLocalService;

	@Reference
	private ObjectEntryLocalService _objectEntryLocalService;

}