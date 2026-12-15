/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import ClayForm, {ClaySelect, ClaySelectWithOption} from '@clayui/form';
import ClayIcon from '@clayui/icon';
import {PopoverTooltip} from '@liferay/layout-js-components-web';
import {useId} from 'frontend-js-components-web';
import {sub} from 'frontend-js-web';
import React, {useEffect, useMemo, useState} from 'react';

import {EDITABLE_TYPES} from '../../app/config/constants/editableTypes';
import InfoItemService from '../../app/services/InfoItemService';
import filterMappingFields from '../../app/utils/filterMappingFields';
import {
	MappingField,
	MappingFieldSet,
	MappingFields,
} from '../../types/MappingField';

const SOURCE_OPTIONS = {
	field: {
		label: Liferay.Language.get('from-image-field'),
		value: 'field',
	},
	manual: {
		label: Liferay.Language.get('manual'),
		value: 'manual',
	},
};

interface Props {
	allowManual?: boolean;
	altFieldId?: string | null;
	fields?: MappingFieldSet[] | null;
	helpText?: string | null;
	onAltFieldIdChanged: (altFieldId: string | null) => void;
}

export function ImageDescriptionFieldSelector({
	allowManual = false,
	altFieldId,
	fields: initialFields,
	helpText,
	onAltFieldIdChanged,
}: Props) {
	const fields = useMemo<MappingFields | null | undefined>(
		() =>
			initialFields &&
			filterMappingFields(initialFields, EDITABLE_TYPES.text),
		[initialFields]
	);

	const fieldInputId = useId();
	const sourceInputId = useId();
	const tooltipId = useId();

	if (!fields || (!fields.length && !altFieldId)) {
		return null;
	}

	const fieldSelected = Boolean(altFieldId);

	const missingField =
		altFieldId &&
		!getFlatFields(fields).some((field) => field.key === altFieldId);

	return (
		<>
			{allowManual && (
				<ClayForm.Group small>
					<label htmlFor={sourceInputId}>
						<span>{Liferay.Language.get('image-description')}</span>

						<PopoverTooltip
							content={Liferay.Language.get(
								'this-value-is-used-for-alt-text'
							)}
							header={Liferay.Language.get('image-description')}
							id={tooltipId}
							trigger={
								<ClayIcon
									aria-label={Liferay.Language.get(
										'show-more'
									)}
									className="ml-2"
									symbol="question-circle-full"
								/>
							}
						/>
					</label>

					<ClaySelectWithOption
						id={sourceInputId}
						onChange={(event) =>
							onAltFieldIdChanged(
								event.target.value ===
									SOURCE_OPTIONS.field.value
									? getDefaultFieldKey(fields)
									: null
							)
						}
						options={[SOURCE_OPTIONS.manual, SOURCE_OPTIONS.field]}
						value={
							fieldSelected
								? SOURCE_OPTIONS.field.value
								: SOURCE_OPTIONS.manual.value
						}
					/>
				</ClayForm.Group>
			)}

			{(fieldSelected || !allowManual) && (
				<ClayForm.Group small>
					<label htmlFor={fieldInputId}>
						{allowManual
							? Liferay.Language.get('field')
							: Liferay.Language.get('image-description')}
					</label>

					<ClaySelect
						id={fieldInputId}
						onChange={(event) =>
							onAltFieldIdChanged(event.target.value || null)
						}
						value={altFieldId || ''}
					>
						{!allowManual && (
							<ClaySelect.Option
								label={sub(
									Liferay.Language.get('x-default'),
									Liferay.Language.get('description')
								)}
								value=""
							/>
						)}

						{missingField && (
							<ClaySelect.Option
								label={altFieldId}
								value={altFieldId}
							/>
						)}

						{fields.map((field, index) =>
							'fields' in field ? (
								<ClaySelect.OptGroup
									key={`${field.name}${index}`}
									label={field.label}
								>
									{getFlatFields(field.fields).map(
										(fieldSetField) => (
											<ClaySelect.Option
												key={fieldSetField.key}
												label={fieldSetField.label}
												value={fieldSetField.key}
											/>
										)
									)}
								</ClaySelect.OptGroup>
							) : (
								<ClaySelect.Option
									key={field.key}
									label={field.label}
									value={field.key}
								/>
							)
						)}
					</ClaySelect>

					{helpText && (
						<p className="mb-0 mt-1 small text-secondary">
							{helpText}
						</p>
					)}
				</ClayForm.Group>
			)}
		</>
	);
}

export function useImageDescriptionFields(
	fieldsRequest: Record<string, number | string> | null
) {
	const [fields, setFields] = useState<MappingFieldSet[] | null>(null);

	useEffect(() => {
		let cancelled = false;

		setFields(null);

		if (!fieldsRequest) {
			return;
		}

		InfoItemService.getImageDescriptionFields(fieldsRequest)
			.then((response) => (Array.isArray(response) ? response : []))
			.catch(() => [])
			.then((nextFields) => {
				if (!cancelled) {
					setFields(nextFields);
				}
			});

		return () => {
			cancelled = true;
		};
	}, [fieldsRequest]);

	return fields;
}

function getDefaultFieldKey(fields: MappingFields): string {
	const flatFields = getFlatFields(fields);

	return (flatFields.find((field) => field.default) || flatFields[0]).key;
}

function getFlatFields(fields: MappingFields): MappingField[] {
	return fields.flatMap((field) =>
		'fields' in field ? getFlatFields(field.fields) : [field]
	);
}
