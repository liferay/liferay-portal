/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import React, {useMemo, useState} from 'react';

import css from '../styles/index.css';
import {
	IColumn,
	findColumn,
	getColumns,
	getStatusPatchValue,
} from '../utils/columns';
import {getText} from '../utils/values';
import Column from './Column';

import type {
	FDSVisualizationModeArgs,
	FDSVisualizationModeItem,
} from '@liferay/js-api/data-set';

interface IDraggedCard {
	column: IColumn;
	item: FDSVisualizationModeItem;
}

export default function Kanban({args}: {args: FDSVisualizationModeArgs}) {
	const [busy, setBusy] = useState(false);
	const [dragged, setDragged] = useState<IDraggedCard | null>(null);

	const items = args.items;

	const dateTimeFormat = useMemo(
		() =>
			new Intl.DateTimeFormat(args.locale, {
				dateStyle: 'medium',
				timeZone: 'UTC',
			}),
		[args.locale]
	);

	const columns = getColumns(args, items);

	// Each item goes to the column of its status. The ones that match no column
	// are not shown, so the board lists their statuses in a warning.

	const itemsByColumn = new Map<IColumn, FDSVisualizationModeItem[]>(
		columns.map((column) => [column, []])
	);
	const unmatchedStatuses = new Set<string>();

	items.forEach((item) => {
		const status = args.getItemValue(item, 'status');

		const column = findColumn(columns, status);

		if (column) {
			itemsByColumn.get(column)?.push(item);
		}
		else {
			unmatchedStatuses.add(getText(status) || '(empty)');
		}
	});

	const statusFieldName = args.schema?.status ?? 'status';

	// A status in a nested field cannot be saved by a flat patch.

	const movable = !statusFieldName.includes('.');

	// The data set updates the item and draws the board again, so the card
	// moves once the change is saved. When it fails, the data set tells the user
	// and there is nothing to undo.

	const moveItem = async (
		item: FDSVisualizationModeItem,
		column: IColumn
	) => {
		const fieldName = args.schema?.status;

		if (!fieldName) {
			return;
		}

		setBusy(true);

		try {
			await args.updateItem(item, {
				[fieldName]: getStatusPatchValue(item[fieldName], column),
			});
		}
		catch {
		}
		finally {
			setBusy(false);
		}
	};

	return (
		<>
			<style>{css}</style>

			{args.total > items.length && (
				<div className="alert alert-info" role="alert">
					{`The board shows only ${items.length} of ${args.total} items.`}
				</div>
			)}

			{!!unmatchedStatuses.size && (
				<div className="alert alert-warning" role="alert">
					{`Some items are not shown because the "${statusFieldName}" field has values that do not match any column: ${[
						...unmatchedStatuses,
					].join(', ')}. Expected one of: ${columns
						.map(({value}) => value)
						.join(', ')}.`}
				</div>
			)}

			<div
				aria-busy={busy}
				aria-label="Kanban"
				className="liferay-sample-fds-kanban"
				role="group"
			>
				{columns.map((column) => (
					<Column
						args={args}
						column={column}
						columns={columns}
						dateTimeFormat={dateTimeFormat}
						draggedFrom={dragged?.column ?? null}
						items={itemsByColumn.get(column) ?? []}
						key={column.value}
						movable={movable}
						onDragEnd={() => setDragged(null)}
						onDragStart={(item, from) =>
							setDragged({column: from, item})
						}
						onDrop={(target) => {
							if (dragged) {
								moveItem(dragged.item, target);
							}

							setDragged(null);
						}}
						onMove={moveItem}
					/>
				))}
			</div>
		</>
	);
}
