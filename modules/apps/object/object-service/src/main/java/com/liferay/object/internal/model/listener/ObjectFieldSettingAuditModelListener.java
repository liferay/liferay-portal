/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.object.internal.model.listener;

import com.liferay.object.model.ObjectFieldSetting;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.model.ModelListener;

import org.osgi.service.component.annotations.Component;

/**
 * @author Marcela Cunha
 */
@Component(service = ModelListener.class)
public class ObjectFieldSettingAuditModelListener
	extends BaseAuditModelListener<ObjectFieldSetting> {

	@Override
	protected String[] getAttributeNames() {
		return new String[] {"objectFieldId", "name", "value"};
	}

	@Override
	protected void putAdditionalInfo(
		JSONObject additionalInfoJSONObject,
		ObjectFieldSetting objectFieldSetting) {

		additionalInfoJSONObject.put(
			"name", objectFieldSetting.getName()
		).put(
			"objectFieldId", objectFieldSetting.getObjectFieldId()
		).put(
			"value", objectFieldSetting.getValue()
		);
	}

}