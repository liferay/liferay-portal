/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.template.internal.transformer;

import com.liferay.info.field.InfoField;
import com.liferay.info.field.InfoFieldValue;
import com.liferay.info.field.type.CategoriesInfoFieldType;
import com.liferay.info.field.type.DateInfoFieldType;
import com.liferay.info.field.type.InfoFieldType;
import com.liferay.info.field.type.MultiselectInfoFieldType;
import com.liferay.info.field.type.PicklistMultiselectInfoFieldType;
import com.liferay.info.field.type.PicklistSelectInfoFieldType;
import com.liferay.info.field.type.SelectInfoFieldType;
import com.liferay.info.field.type.TagsInfoFieldType;
import com.liferay.portal.kernel.json.JSONFactory;
import com.liferay.portal.kernel.templateparser.TemplateNode;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.template.info.field.transformer.BaseTemplateNodeTransformer;
import com.liferay.template.info.field.transformer.TemplateNodeTransformer;
import com.liferay.template.internal.info.field.transformer.CategoriesInfoFieldTypeTemplateNodeTransformer;
import com.liferay.template.internal.info.field.transformer.DateInfoFieldTypeTemplateNodeTransformer;
import com.liferay.template.internal.info.field.transformer.DefaultRepeatableFieldTemplateNodeTransformer;
import com.liferay.template.internal.info.field.transformer.MultiselectInfoFieldTypeTemplateNodeTransformer;
import com.liferay.template.internal.info.field.transformer.PicklistMultiselectInfoFieldTypeTemplateNodeTransformer;
import com.liferay.template.internal.info.field.transformer.PicklistSelectInfoFieldTypeTemplateNodeTransformer;
import com.liferay.template.internal.info.field.transformer.SelectInfoFieldTypeTemplateNodeTransformer;
import com.liferay.template.transformer.TemplateNodeFactory;

import java.util.Map;

import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Lourdes Fernández Besada
 */
@Component(service = TemplateNodeFactory.class)
public class TemplateNodeFactoryImpl implements TemplateNodeFactory {

	@Override
	public TemplateNode createTemplateNode(
		InfoFieldValue<Object> infoFieldValue, ThemeDisplay themeDisplay) {

		InfoField<?> infoField = infoFieldValue.getInfoField();

		InfoFieldType infoFieldType = infoField.getInfoFieldType();

		Class<?> infoFieldTypeClass = infoFieldType.getClass();

		TemplateNodeTransformer templateNodeTransformer =
			_getTemplateNodeTransformer(infoFieldTypeClass.getName());

		return templateNodeTransformer.transform(infoFieldValue, themeDisplay);
	}

	@Activate
	protected void activate() {
		_templateNodeTransformers =
			HashMapBuilder.<String, TemplateNodeTransformer>put(
				CategoriesInfoFieldType.class.getName(),
				new CategoriesInfoFieldTypeTemplateNodeTransformer()
			).put(
				DateInfoFieldType.class.getName(),
				new DateInfoFieldTypeTemplateNodeTransformer()
			).put(
				MultiselectInfoFieldType.class.getName(),
				new MultiselectInfoFieldTypeTemplateNodeTransformer(
					_jsonFactory)
			).put(
				PicklistMultiselectInfoFieldType.class.getName(),
				new PicklistMultiselectInfoFieldTypeTemplateNodeTransformer(
					_jsonFactory)
			).put(
				PicklistSelectInfoFieldType.class.getName(),
				new PicklistSelectInfoFieldTypeTemplateNodeTransformer(
					_jsonFactory)
			).put(
				SelectInfoFieldType.class.getName(),
				new SelectInfoFieldTypeTemplateNodeTransformer(_jsonFactory)
			).put(
				TagsInfoFieldType.class.getName(),
				new DefaultRepeatableFieldTemplateNodeTransformer()
			).build();
	}

	private TemplateNodeTransformer _getTemplateNodeTransformer(
		String className) {

		TemplateNodeTransformer templateNodeTransformer =
			_templateNodeTransformers.get(className);

		if (templateNodeTransformer != null) {
			return templateNodeTransformer;
		}

		return _defaultTemplateNodeTransformer;
	}

	private static final TemplateNodeTransformer
		_defaultTemplateNodeTransformer = new BaseTemplateNodeTransformer() {

			@Override
			public TemplateNode transform(
				InfoFieldValue<Object> infoFieldValue,
				ThemeDisplay themeDisplay) {

				return getDefaultTemplateNode(infoFieldValue, themeDisplay);
			}

		};

	@Reference
	private JSONFactory _jsonFactory;

	private Map<String, TemplateNodeTransformer> _templateNodeTransformers;

}