/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {MappingField, MappingFieldSet} from '../../types/MappingField';
import {EDITABLE_TYPES} from '../config/constants/editableTypes';

export default function filterMappingFields(
	initialFields: MappingFieldSet[],
	fieldType: string,
	filterLinkTypes?: boolean,
	selectedRelationship?: string,
	relationships?: {name?: string}[]
): MappingFieldSet[] {
	let fields = initialFields;

	if (selectedRelationship) {
		fields = initialFields.filter(
			(fieldSet) => fieldSet.name === selectedRelationship
		);
	}

	if (relationships && !selectedRelationship) {
		fields = fields.filter(
			(fieldSet) =>
				!relationships
					.map((relationship) => relationship.name)
					.includes(fieldSet.name)
		);
	}

	return fields.reduce<MappingFieldSet[]>((acc, fieldSet) => {
		const newFields = fieldSet.fields.filter((fieldSetField) => {
			const field = fieldSetField as MappingField;

			if (fieldType === EDITABLE_TYPES['date-time']) {
				return field.type === 'date' || field.type === 'date-time';
			}
			else if (fieldType === EDITABLE_TYPES.link && filterLinkTypes) {
				return (
					field.type !== EDITABLE_TYPES.action &&
					field.type !== EDITABLE_TYPES.image &&
					field.type !== 'boolean' &&
					field.type !== 'categories' &&
					field.type !== 'date' &&
					field.type !== 'tags'
				);
			}
			else if (
				fieldType === EDITABLE_TYPES.image ||
				fieldType === EDITABLE_TYPES.backgroundImage
			) {
				return field.type === EDITABLE_TYPES.image;
			}
			else if (fieldType === EDITABLE_TYPES.action) {
				return field.type === EDITABLE_TYPES.action;
			}
			else {
				return field.type !== EDITABLE_TYPES.image;
			}
		});

		if (newFields.length) {
			return [
				...acc,
				{
					...fieldSet,
					fields: newFields,
				},
			];
		}

		return acc;
	}, []);
}
