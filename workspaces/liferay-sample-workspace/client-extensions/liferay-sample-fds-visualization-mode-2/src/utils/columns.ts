/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {getKey, getText, isRecord} from './values';

import type {
	FDSVisualizationModeArgs,
	FDSVisualizationModeItem,
} from '@liferay/js-api/data-set';

export interface IColumn {
	label: string;
	value: string;
}

// The columns come from the configuration of the visualization mode in the
// Data Set Manager, such as {"columns": ["To Do", {"label": "Done", "value": "done"}]}.
// Without it, the board makes a column for each status that the items have.

export function getColumns(
	args: FDSVisualizationModeArgs,
	items: ReadonlyArray<FDSVisualizationModeItem>
): IColumn[] {
	const configuredColumns = getConfiguredColumns(args.config);

	return configuredColumns.length
		? configuredColumns
		: getColumnsFromItems(args, items);
}

function getConfiguredColumns(config: FDSVisualizationModeArgs['config']) {
	if (!Array.isArray(config?.columns)) {
		return [];
	}

	return config.columns.flatMap((column: unknown): IColumn[] => {
		if (typeof column === 'string' && column) {
			return [{label: column, value: column}];
		}

		if (
			isRecord(column) &&
			typeof column.value === 'string' &&
			column.value
		) {
			return [
				{
					label:
						typeof column.label === 'string' && column.label
							? column.label
							: column.value,
					value: column.value,
				},
			];
		}

		return [];
	});
}

function getColumnsFromItems(
	{getItemValue, locale}: FDSVisualizationModeArgs,
	items: ReadonlyArray<FDSVisualizationModeItem>
) {
	const columns = new Map<string, IColumn>();

	for (const item of items) {
		const value = getItemValue(item, 'status');

		const key = getKey(value);

		if (!columns.has(key)) {
			columns.set(key, {label: getText(value) || '(empty)', value: key});
		}
	}

	return [...columns.values()].sort((a, b) =>
		a.label.localeCompare(b.label, locale)
	);
}

// The status of an item matches a column by its value or by its label, ignoring
// the case.

export function findColumn(columns: IColumn[], status: unknown) {
	const key = getKey(status).toLowerCase();
	const text = getText(status).toLowerCase();

	return columns.find(
		({label, value}) =>
			value.toLowerCase() === key || label.toLowerCase() === text
	);
}

// What to save in the status field to move an item to a column, in the same
// shape as the field already has: a boolean, an object with a key or a text.

export function getStatusPatchValue(currentStatus: unknown, column: IColumn) {
	if (typeof currentStatus === 'boolean') {
		return column.value === 'true';
	}

	if (isRecord(currentStatus)) {
		return {key: column.value};
	}

	return column.value;
}
