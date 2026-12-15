/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.object.internal.model.listener;

import com.liferay.object.model.ObjectValidationRule;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.model.ModelListener;

import org.osgi.service.component.annotations.Component;

/**
 * @author Marcela Cunha
 */
@Component(service = ModelListener.class)
public class ObjectValidationRuleAuditModelListener
	extends BaseAuditModelListener<ObjectValidationRule> {

	@Override
	protected String[] getAttributeNames() {
		return new String[] {
			"active", "engine", "errorLabelMap", "nameMap", "script"
		};
	}

	@Override
	protected void putAdditionalInfo(
		JSONObject additionalInfoJSONObject,
		ObjectValidationRule objectValidationRule) {

		additionalInfoJSONObject.put(
			"active", objectValidationRule.isActive()
		).put(
			"engine", objectValidationRule.getEngine()
		).put(
			"errorLabelMap", objectValidationRule.getErrorLabelMap()
		).put(
			"nameMap", objectValidationRule.getNameMap()
		).put(
			"script", objectValidationRule.getScript()
		);
	}

}