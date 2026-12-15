/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.object.internal.model.listener;

import com.liferay.object.model.ObjectLayoutTab;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.model.ModelListener;

import org.osgi.service.component.annotations.Component;

/**
 * @author Marcela Cunha
 */
@Component(service = ModelListener.class)
public class ObjectLayoutTabAuditModelListener
	extends BaseAuditModelListener<ObjectLayoutTab> {

	@Override
	protected String[] getAttributeNames() {
		return new String[] {
			"nameMap", "objectLayoutId", "objectRelationshipId", "priority"
		};
	}

	@Override
	protected void putAdditionalInfo(
		JSONObject additionalInfoJSONObject, ObjectLayoutTab objectLayoutTab) {

		additionalInfoJSONObject.put(
			"nameMap", objectLayoutTab.getNameMap()
		).put(
			"objectLayoutId", objectLayoutTab.getObjectLayoutId()
		).put(
			"objectRelationshipId", objectLayoutTab.getObjectRelationshipId()
		).put(
			"priority", objectLayoutTab.getPriority()
		);
	}

}