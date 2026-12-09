/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {sub} from 'frontend-js-web';

import {AvailableField, DefaultValue} from '../types/EditFolder';
import {getDefaultValueKey} from './getUnsavedChanges';

const NUMERIC_TYPES = ['Decimal', 'Integer', 'LongInteger', 'PrecisionDecimal'];

export function getAvailableField(
	availableFields: AvailableField[],
	defaultValue: Pick<DefaultValue, 'listTypeDefinitionERC' | 'name' | 'type'>
): AvailableField | undefined {
	const key = getDefaultValueKey(defaultValue);

	return availableFields.find(
		(availableField) => getDefaultValueKey(availableField) === key
	);
}

export function getDefaultValueFieldLabel(
	availableFields: AvailableField[],
	defaultValue: Pick<DefaultValue, 'listTypeDefinitionERC' | 'name' | 'type'>
): string {
	const availableField = getAvailableField(availableFields, defaultValue);

	if (!availableField) {
		return defaultValue.name;
	}

	const key = getDefaultValueKey(availableField);

	const clashingAvailableFields = availableFields.filter(
		(curAvailableField) =>
			curAvailableField.label === availableField.label &&
			getDefaultValueKey(curAvailableField) !== key
	);

	if (!clashingAvailableFields.length) {
		return availableField.label;
	}

	if (
		availableField.listTypeDefinitionName &&
		clashingAvailableFields.some(
			(clashingAvailableField) =>
				clashingAvailableField.typeLabel === availableField.typeLabel
		)
	) {
		return sub(
			Liferay.Language.get('x-y'),
			availableField.label,
			availableField.listTypeDefinitionName
		);
	}

	return sub(
		Liferay.Language.get('x-y'),
		availableField.label,
		availableField.typeLabel
	);
}

export function getStoredValue(type: string, value: unknown): unknown {
	if (
		NUMERIC_TYPES.includes(type) &&
		typeof value === 'string' &&
		value.trim() !== '' &&
		!isNaN(Number(value))
	) {
		return Number(value);
	}

	return value;
}
