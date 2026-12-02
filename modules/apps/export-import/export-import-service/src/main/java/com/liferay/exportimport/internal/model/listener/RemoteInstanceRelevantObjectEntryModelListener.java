/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.exportimport.internal.model.listener;

import com.liferay.exportimport.internal.constants.RemoteInstanceConstants;
import com.liferay.object.constants.ObjectDefinitionConstants;
import com.liferay.object.entry.util.ObjectEntryThreadLocal;
import com.liferay.object.exception.ObjectEntryValuesException;
import com.liferay.object.model.ObjectDefinition;
import com.liferay.object.model.ObjectEntry;
import com.liferay.object.model.listener.RelevantObjectEntryModelListener;
import com.liferay.object.rest.filter.factory.FilterFactory;
import com.liferay.object.service.ObjectDefinitionLocalService;
import com.liferay.object.service.ObjectEntryLocalService;
import com.liferay.petra.sql.dsl.expression.Predicate;
import com.liferay.petra.string.StringBundler;
import com.liferay.portal.kernel.backgroundtask.constants.BackgroundTaskConstants;
import com.liferay.portal.kernel.exception.ModelListenerException;
import com.liferay.portal.kernel.model.BaseModelListener;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Adolfo Pérez
 */
@Component(service = RelevantObjectEntryModelListener.class)
public class RemoteInstanceRelevantObjectEntryModelListener
	extends BaseModelListener<ObjectEntry>
	implements RelevantObjectEntryModelListener {

	@Override
	public String getObjectDefinitionExternalReferenceCode() {
		return RemoteInstanceConstants.
			OBJECT_DEFINITION_EXTERNAL_REFERENCE_CODE_REMOTE_INSTANCE;
	}

	@Override
	public void onBeforeRemove(ObjectEntry objectEntry)
		throws ModelListenerException {

		try {
			if (_hasRemoteImportProcessesInProgress(objectEntry)) {
				throw new ObjectEntryValuesException.InvalidObjectField(
					null,
					"The remote environment cannot be deleted while it has " +
						"remote imports in progress",
					"the-remote-environment-cannot-be-deleted-while-it-has-" +
						"remote-imports-in-progress");
			}
		}
		catch (Exception exception) {
			throw new ModelListenerException(exception);
		}
	}

	private boolean _hasRemoteImportProcessesInProgress(ObjectEntry objectEntry)
		throws Exception {

		ObjectDefinition objectDefinition =
			_objectDefinitionLocalService.
				fetchObjectDefinitionByExternalReferenceCode(
					RemoteInstanceConstants.
						OBJECT_DEFINITION_EXTERNAL_REFERENCE_CODE_REMOTE_IMPORT_PROCESS,
					objectEntry.getCompanyId());

		if (objectDefinition == null) {
			return false;
		}

		boolean skipObjectEntryResourcePermission =
			ObjectEntryThreadLocal.isSkipObjectEntryResourcePermission();

		ObjectEntryThreadLocal.setSkipObjectEntryResourcePermission(true);

		try {
			int valuesListCount = _objectEntryLocalService.getValuesListCount(
				new Long[] {0L}, objectEntry.getCompanyId(),
				objectDefinition.getUserId(),
				objectDefinition.getObjectDefinitionId(),
				_filterFactory.create(
					StringBundler.concat(
						"importStatus eq ",
						BackgroundTaskConstants.STATUS_IN_PROGRESS, " and ",
						RemoteInstanceConstants.
							OBJECT_FIELD_NAME_REMOTE_INSTANCE_ID,
						" eq '", objectEntry.getObjectEntryId(), "'"),
					objectDefinition),
				false, null);

			if (valuesListCount > 0) {
				return true;
			}

			return false;
		}
		finally {
			ObjectEntryThreadLocal.setSkipObjectEntryResourcePermission(
				skipObjectEntryResourcePermission);
		}
	}

	@Reference(
		target = "(filter.factory.key=" + ObjectDefinitionConstants.STORAGE_TYPE_DEFAULT + ")"
	)
	private FilterFactory<Predicate> _filterFactory;

	@Reference
	private ObjectDefinitionLocalService _objectDefinitionLocalService;

	@Reference
	private ObjectEntryLocalService _objectEntryLocalService;

}