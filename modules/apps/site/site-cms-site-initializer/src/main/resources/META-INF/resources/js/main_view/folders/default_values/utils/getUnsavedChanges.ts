/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {
	DefaultValue,
	EditFolderValues,
	UnsavedChange,
} from '../types/EditFolder';

export function getDefaultValueKey({
	listTypeDefinitionERC,
	name,
	type,
}: Pick<DefaultValue, 'listTypeDefinitionERC' | 'name' | 'type'>): string {
	return `${listTypeDefinitionERC ?? ''}#${name}#${type}`;
}

export function normalizeValue(value: unknown): unknown {
	if (Array.isArray(value)) {
		return value.length ? value : undefined;
	}

	if (value !== null && typeof value === 'object') {
		const entries = Object.entries(value as Record<string, unknown>)
			.map(([key, entryValue]) => [key, normalizeValue(entryValue)])
			.filter(([, entryValue]) => entryValue !== undefined)
			.sort(([key1], [key2]) => String(key1).localeCompare(String(key2)));

		return entries.length ? Object.fromEntries(entries) : undefined;
	}

	if (value === null || value === '') {
		return undefined;
	}

	return value;
}

function getDefaultValues(defaultValues: DefaultValue[]) {
	const map = new Map<string, {name: string; value: string}>();

	for (const defaultValue of defaultValues) {
		const value = normalizeValue(defaultValue.value);

		if (value !== undefined) {
			map.set(getDefaultValueKey(defaultValue), {
				name: defaultValue.name,
				value: JSON.stringify(value),
			});
		}
	}

	return map;
}

export default function getUnsavedChanges(
	initialValues: EditFolderValues,
	values: EditFolderValues
): UnsavedChange[] {
	const unsavedChanges: UnsavedChange[] = [];

	for (const field of Object.keys(values) as Array<keyof EditFolderValues>) {
		if (
			field !== 'defaultValues' &&
			JSON.stringify(normalizeValue(initialValues[field])) !==
				JSON.stringify(normalizeValue(values[field]))
		) {
			unsavedChanges.push({
				field,
				navigation: 'general',
				type: 'changed',
			});
		}
	}

	const initialDefaultValues = getDefaultValues(initialValues.defaultValues);
	const defaultValues = getDefaultValues(values.defaultValues);

	for (const [key, defaultValue] of defaultValues) {
		const initialDefaultValue = initialDefaultValues.get(key);

		if (!initialDefaultValue) {
			unsavedChanges.push({
				field: defaultValue.name,
				key,
				navigation: 'default-values',
				type: 'added',
			});
		}
		else if (initialDefaultValue.value !== defaultValue.value) {
			unsavedChanges.push({
				field: defaultValue.name,
				key,
				navigation: 'default-values',
				type: 'changed',
			});
		}
	}

	for (const [key, initialDefaultValue] of initialDefaultValues) {
		if (!defaultValues.has(key)) {
			unsavedChanges.push({
				field: initialDefaultValue.name,
				key,
				navigation: 'default-values',
				type: 'removed',
			});
		}
	}

	return unsavedChanges;
}
