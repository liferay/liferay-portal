/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import React, {useState} from 'react';

import Card from './Card';

import type {
	FDSVisualizationModeArgs,
	FDSVisualizationModeItem,
} from '@liferay/js-api/data-set';

import type {IColumn} from '../utils/columns';

interface IColumnProps {
	args: FDSVisualizationModeArgs;
	column: IColumn;
	columns: IColumn[];
	dateTimeFormat: Intl.DateTimeFormat;
	draggedFrom: IColumn | null;
	items: FDSVisualizationModeItem[];
	movable: boolean;
	onDragEnd: () => void;
	onDragStart: (item: FDSVisualizationModeItem, column: IColumn) => void;
	onDrop: (column: IColumn) => void;
	onMove: (item: FDSVisualizationModeItem, column: IColumn) => void;
}

export default function Column({
	args,
	column,
	columns,
	dateTimeFormat,
	draggedFrom,
	items,
	movable,
	onDragEnd,
	onDragStart,
	onDrop,
	onMove,
}: IColumnProps) {
	const [dropTarget, setDropTarget] = useState(false);

	// A card can be dropped in any column but its own.

	const accepts = !!draggedFrom && draggedFrom.value !== column.value;

	return (
		<section
			className={`liferay-sample-fds-kanban-column ${dropTarget ? 'liferay-sample-fds-kanban-drop-target' : ''}`}
			onDragLeave={(event) => {
				if (
					!event.currentTarget.contains(event.relatedTarget as Node)
				) {
					setDropTarget(false);
				}
			}}
			onDragOver={(event) => {
				if (accepts) {
					event.preventDefault();

					setDropTarget(true);
				}
			}}
			onDrop={(event) => {
				event.preventDefault();

				setDropTarget(false);

				if (accepts) {
					onDrop(column);
				}
			}}
		>
			<div className="liferay-sample-fds-kanban-column-header">
				{column.label}

				<span className="badge badge-pill badge-secondary">
					{items.length}
				</span>
			</div>

			<ul
				aria-label={column.label}
				className="liferay-sample-fds-kanban-cards"
			>
				{items.map((item) => (
					<Card
						args={args}
						column={column}
						columns={columns}
						dateTimeFormat={dateTimeFormat}
						item={item}
						key={String(args.getItemKey(item))}
						movable={movable}
						onDragEnd={onDragEnd}
						onDragStart={() => onDragStart(item, column)}
						onMove={(targetColumn) => onMove(item, targetColumn)}
					/>
				))}
			</ul>
		</section>
	);
}
