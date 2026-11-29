/**
 * SPDX-FileCopyrightText: (c) 2024 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.template.internal.info.field.transformer;

import com.liferay.portal.kernel.json.JSONArray;
import com.liferay.portal.kernel.json.JSONFactory;

import java.util.Map;

/**
 * @author Lourdes Fernández Besada
 */
public class PicklistMultiselectInfoFieldTypeTemplateNodeTransformer
	extends MultiselectInfoFieldTypeTemplateNodeTransformer {

	public PicklistMultiselectInfoFieldTypeTemplateNodeTransformer(
		JSONFactory jsonFactory) {

		super(jsonFactory);
	}

	@Override
	protected String getData(
		Map<String, String> optionsMap,
		JSONArray selectedOptionValuesJSONArray) {

		return getLabel(optionsMap, selectedOptionValuesJSONArray);
	}

}