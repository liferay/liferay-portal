/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {LiferayEditorConfig} from 'frontend-editor-ckeditor-web';
import React from 'react';

import ObjectFieldInput from '../../../../common/components/forms/ObjectFieldInput';
import toString from '../../../../common/utils/toString';
import {AvailableField} from '../types/EditFolder';

type LocalizedValue = Record<string, unknown>;

interface DefaultValueInputProps {
	defaultLanguageId: string;
	editorConfig?: LiferayEditorConfig;
	field: AvailableField;
	id: string;
	languageId: string;
	onChange: (value: unknown) => void;
	value: unknown;
}

export function getLocalizedValue(value: unknown): LocalizedValue {
	if (value && typeof value === 'object' && !Array.isArray(value)) {
		return value as LocalizedValue;
	}

	return {};
}

export default function DefaultValueInput({
	defaultLanguageId,
	editorConfig,
	field,
	id,
	languageId,
	onChange,
	value,
}: DefaultValueInputProps) {
	const localizedValue = getLocalizedValue(value);

	const currentValue = field.localized ? localizedValue[languageId] : value;

	const placeholder =
		field.localized && languageId !== defaultLanguageId
			? toString(localizedValue[defaultLanguageId])
			: undefined;

	const handleChange = (nextValue: unknown) => {
		if (field.localized) {
			onChange({...localizedValue, [languageId]: nextValue});
		}
		else {
			onChange(nextValue);
		}
	};

	return (
		<ObjectFieldInput
			editorConfig={editorConfig}
			field={{
				businessType: field.type,
				label: field.label,
				maxLength: field.maxLength,
				name: field.name,
				options: field.options,
			}}
			id={id}
			key={field.type === 'RichText' ? languageId : undefined}
			onChange={handleChange}
			placeholder={placeholder}
			value={currentValue}
		/>
	);
}
