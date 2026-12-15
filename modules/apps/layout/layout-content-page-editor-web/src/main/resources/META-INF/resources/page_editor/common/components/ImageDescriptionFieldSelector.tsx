/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import ClayForm, {ClaySelect, ClaySelectWithOption} from '@clayui/form';
import ClayIcon from '@clayui/icon';
import {PopoverTooltip} from '@liferay/layout-js-components-web';
import {useId} from 'frontend-js-components-web';
import {sub} from 'frontend-js-web';
import React, {useEffect, useState} from 'react';

import InfoItemService from '../../app/services/InfoItemService';
import {MappingField, MappingFields} from '../../types/MappingField';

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
	fieldsRequest: Record<string, number | string>;
	helpText?: string | null;
	onAltFieldIdChanged: (altFieldId: string | null) => void;
}

export function ImageDescriptionFieldSelector({
	allowManual = false,
	altFieldId,
	fieldsRequest,
	helpText,
	onAltFieldIdChanged,
}: Props) {
	const [fields, setFields] = useState<MappingFields | null>(null);

	const fieldInputId = useId();
	const sourceInputId = useId();
	const tooltipId = useId();

	useEffect(() => {
		let cancelled = false;

		setFields(null);

		const loadFields = async () => {
			let nextFields: MappingFields = [];

			try {
				const response =
					await InfoItemService.getImageDescriptionFields(
						fieldsRequest
					);

				if (Array.isArray(response)) {
					nextFields = response;
				}
			}
			catch (error) {
				nextFields = [];
			}

			if (!cancelled) {
				setFields(nextFields);
			}
		};

		loadFields();

		return () => {
			cancelled = true;
		};
	}, [fieldsRequest]);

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
									{field.fields.map((fieldSetField) => (
										<ClaySelect.Option
											key={
												(fieldSetField as MappingField)
													.key
											}
											label={
												(fieldSetField as MappingField)
													.label
											}
											value={
												(fieldSetField as MappingField)
													.key
											}
										/>
									))}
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

function getDefaultFieldKey(fields: MappingFields): string {
	const flatFields = getFlatFields(fields);

	return (flatFields.find((field) => field.default) || flatFields[0]).key;
}

function getFlatFields(fields: MappingFields): MappingField[] {
	return fields.flatMap((field) =>
		'fields' in field ? getFlatFields(field.fields) : [field]
	);
}
