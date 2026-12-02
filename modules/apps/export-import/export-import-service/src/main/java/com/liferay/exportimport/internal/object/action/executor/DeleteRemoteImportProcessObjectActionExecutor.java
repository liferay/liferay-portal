/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.exportimport.internal.object.action.executor;

import com.liferay.object.action.executor.BaseObjectActionExecutor;
import com.liferay.object.action.executor.ObjectActionExecutor;
import com.liferay.object.scope.ObjectDefinitionScoped;
import com.liferay.object.service.ObjectEntryLocalService;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.util.UnicodeProperties;

import java.util.List;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Alberto Moreno
 */
@Component(
	property = "object.action.executor.key=" + DeleteRemoteImportProcessObjectActionExecutor.KEY,
	service = ObjectActionExecutor.class
)
public class DeleteRemoteImportProcessObjectActionExecutor
	extends BaseObjectActionExecutor implements ObjectDefinitionScoped {

	public static final String KEY = "delete-remote-import-process";

	@Override
	public List<String> getAllowedObjectDefinitionNames() {
		return List.of("RemoteImportProcess");
	}

	@Override
	public String getKey() {
		return KEY;
	}

	@Override
	protected void doExecute(
			long companyId, long objectActionId,
			UnicodeProperties parametersUnicodeProperties,
			JSONObject payloadJSONObject, long userId)
		throws Exception {

		_objectEntryLocalService.deleteObjectEntry(
			payloadJSONObject.getLong("classPK"));
	}

	@Reference
	private ObjectEntryLocalService _objectEntryLocalService;

}