/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.object.internal.model.listener;

import com.liferay.object.model.ObjectLayout;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.model.ModelListener;

import org.osgi.service.component.annotations.Component;

/**
 * @author Marcela Cunha
 */
@Component(service = ModelListener.class)
public class ObjectLayoutAuditModelListener
	extends BaseAuditModelListener<ObjectLayout> {

	@Override
	protected String[] getAttributeNames() {
		return new String[] {"defaultObjectLayout", "nameMap"};
	}

	@Override
	protected void putAdditionalInfo(
		JSONObject additionalInfoJSONObject, ObjectLayout objectLayout) {

		additionalInfoJSONObject.put(
			"defaultObjectLayout", objectLayout.isDefaultObjectLayout()
		).put(
			"nameMap", objectLayout.getNameMap()
		);
	}

}