/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import ClayForm, {ClayCheckbox, ClayInput, ClayToggle} from '@clayui/form';
import {
	BooleanEntryBaseField,
	DateEntryBaseField,
	Input,
	ListTypeEntryBaseField,
	NumericEntryBaseField,
	RichTextEntryBaseField,
} from '@liferay/object-js-components-web';
import {LiferayEditorConfig} from 'frontend-editor-ckeditor-web';
import React from 'react';

import toString from '../../utils/toString';
import FieldWrapper from './FieldWrapper';

export interface ObjectFieldInputOption {
	key: string;
	label: string;
}

export interface ObjectFieldInputField {
	businessType: string;
	label: string;
	maxLength?: number;
	name: string;
	options?: ObjectFieldInputOption[] | null;
	required?: boolean;
}

interface ObjectFieldInputProps {
	editorConfig?: LiferayEditorConfig;
	field: ObjectFieldInputField;
	id: string;
	onChange: (value: unknown) => void;
	placeholder?: string;
	value: unknown;
}

export default function ObjectFieldInput({
	editorConfig,
	field,
	id,
	onChange,
	placeholder,
	value,
}: ObjectFieldInputProps) {
	const {businessType, label, maxLength, options, required} = field;

	if (businessType === 'Boolean') {
		if (required) {
			return (
				<ClayForm.Group>
					<ClayToggle
						id={id}
						label={label}
						onToggle={onChange}
						toggled={Boolean(value)}
					/>
				</ClayForm.Group>
			);
		}

		return (
			<BooleanEntryBaseField
				label={label}
				onChange={(selected) => {
					if (selected === 'true') {
						onChange(true);
					}
					else if (selected === 'false') {
						onChange(false);
					}
					else {
						onChange(undefined);
					}
				}}
				selectedBooleanItem={toString(value)}
			/>
		);
	}

	if (businessType === 'Date' || businessType === 'DateTime') {
		return (
			<DateEntryBaseField
				id={id}
				label={label}
				onChange={onChange}
				required={required}
				type={businessType === 'Date' ? 'date' : 'date_time'}
				value={toString(value)}
			/>
		);
	}

	if (businessType === 'Encrypted') {
		return (
			<FieldWrapper fieldId={id} label={label} required={required}>
				<ClayInput
					id={id}
					onChange={(event) => onChange(event.target.value)}
					placeholder={placeholder}
					required={required}
					type="password"
					value={toString(value)}
				/>
			</FieldWrapper>
		);
	}

	if (businessType === 'MultiselectPicklist') {
		const values = Array.isArray(value) ? (value as string[]) : [];

		return (
			<FieldWrapper fieldId={id} label={label} required={required}>
				<div aria-label={label} id={id} role="group">
					{(options ?? []).map((option) => (
						<ClayCheckbox
							checked={values.includes(option.key)}
							key={option.key}
							label={option.label}
							onChange={(event) =>
								onChange(
									event.target.checked
										? [...values, option.key]
										: values.filter(
												(curValue) =>
													curValue !== option.key
											)
								)
							}
						/>
					))}
				</div>
			</FieldWrapper>
		);
	}

	if (
		businessType === 'Decimal' ||
		businessType === 'Integer' ||
		businessType === 'LongInteger' ||
		businessType === 'PrecisionDecimal'
	) {
		return (
			<NumericEntryBaseField
				id={id}
				label={label}
				onChange={(event) => onChange(event.target.value)}
				placeholder={placeholder}
				required={required}
				value={toString(value)}
			/>
		);
	}

	if (businessType === 'Picklist') {
		return (
			<ListTypeEntryBaseField
				label={label}
				onChange={(listTypeEntry) => onChange(listTypeEntry?.key)}
				picklistItems={(options ?? []).map((option, index) => ({
					externalReferenceCode: option.key,
					id: index,
					key: option.key,
					listTypeDefinitionId: 0,
					name: option.label,
					name_i18n: {},
				}))}
				placeholder={placeholder}
				required={required}
				selectedPicklistItemKey={toString(value)}
			/>
		);
	}

	if (businessType === 'RichText') {
		return (
			<RichTextEntryBaseField
				ckEditor5Config={editorConfig}
				label={label}
				onChange={(_event, editor) => onChange(editor.getData())}
				required={required}
				value={toString(value)}
			/>
		);
	}

	return (
		<Input
			component={businessType === 'LongText' ? 'textarea' : 'input'}
			id={id}
			label={label}
			maxLength={maxLength}
			onChange={(event) => onChange(event.target.value)}
			placeholder={placeholder}
			required={required}
			type="text"
			value={toString(value)}
		/>
	);
}
