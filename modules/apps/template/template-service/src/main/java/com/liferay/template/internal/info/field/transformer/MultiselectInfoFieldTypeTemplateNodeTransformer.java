/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.template.internal.info.field.transformer;

import com.liferay.info.field.InfoField;
import com.liferay.info.field.type.MultiselectInfoFieldType;
import com.liferay.info.field.type.OptionInfoFieldType;
import com.liferay.petra.function.transform.TransformUtil;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.json.JSONArray;
import com.liferay.portal.kernel.json.JSONFactory;
import com.liferay.portal.kernel.json.JSONUtil;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.ListUtil;

import java.util.List;
import java.util.Map;

/**
 * @author Eudaldo Alonso
 */
public class MultiselectInfoFieldTypeTemplateNodeTransformer
	extends BaseSelectInfoFieldTypeTemplateNodeTransformer {

	public MultiselectInfoFieldTypeTemplateNodeTransformer(
		JSONFactory jsonFactory) {

		super(jsonFactory);
	}

	@Override
	protected Map<String, String> getAttributes() {
		return HashMapBuilder.put(
			"multiple", Boolean.TRUE.toString()
		).build();
	}

	@Override
	protected String getKey(JSONArray selectedOptionValuesJSONArray) {
		return JSONUtil.toString(selectedOptionValuesJSONArray);
	}

	@Override
	protected String getLabel(
		Map<String, String> optionsMap,
		JSONArray selectedOptionValuesJSONArray) {

		if (JSONUtil.isEmpty(selectedOptionValuesJSONArray)) {
			return StringPool.BLANK;
		}

		return ListUtil.toString(
			TransformUtil.transform(
				JSONUtil.toStringList(selectedOptionValuesJSONArray),
				key -> {
					if (!optionsMap.containsKey(key)) {
						return null;
					}

					return optionsMap.get(key);
				}),
			StringPool.BLANK);
	}

	@Override
	protected List<OptionInfoFieldType> getOptionInfoFieldTypes(
		InfoField infoField) {

		return (List<OptionInfoFieldType>)infoField.getAttribute(
			MultiselectInfoFieldType.OPTIONS);
	}

}