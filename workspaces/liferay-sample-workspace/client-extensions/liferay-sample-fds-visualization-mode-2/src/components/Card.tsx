/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import React, {useState} from 'react';

import {getText} from '../utils/values';
import CardFooter from './CardFooter';
import CardMenu from './CardMenu';

import type {
	FDSVisualizationModeArgs,
	FDSVisualizationModeItem,
} from '@liferay/js-api/data-set';

import type {IColumn} from '../utils/columns';

interface ICardProps {
	args: FDSVisualizationModeArgs;
	column: IColumn;
	columns: IColumn[];
	dateTimeFormat: Intl.DateTimeFormat;
	item: FDSVisualizationModeItem;
	movable: boolean;
	onDragEnd: () => void;
	onDragStart: () => void;
	onMove: (column: IColumn) => void;
}

// The names are the sections of client-extension.yaml, which the data set maps
// to the fields of its items.

export default function Card({
	args,
	column,
	columns,
	dateTimeFormat,
	item,
	movable,
	onDragEnd,
	onDragStart,
	onMove,
}: ICardProps) {
	const [dragging, setDragging] = useState(false);

	const {canUpdateItem, getItemActions, getItemValue} = args;

	const title = getText(getItemValue(item, 'title'));
	const description = getText(getItemValue(item, 'description'));

	const assignee = getItemValue(item, 'assignee');
	const dueDate = getItemValue(item, 'dueDate');
	const priority = getItemValue(item, 'priority');

	const canMove = movable && canUpdateItem(item);

	const actions = getItemActions(item);

	const moves = canMove
		? columns
				.filter(({value}) => value !== column.value)
				.map((targetColumn) => ({
					action: () => onMove(targetColumn),
					label: `Move to ${targetColumn.label}`,
				}))
		: [];

	return (
		<li
			className={`card liferay-sample-fds-kanban-card ${dragging ? 'liferay-sample-fds-kanban-dragging' : ''}`}
			draggable={canMove}
			onDragEnd={() => {
				setDragging(false);

				onDragEnd();
			}}
			onDragStart={(event) => {
				event.dataTransfer.effectAllowed = 'move';

				// Firefox does not start a drag without some data.

				event.dataTransfer.setData('text/plain', title);

				setDragging(true);

				onDragStart();
			}}
		>
			<div className="card-body p-3">
				<div className="align-items-start d-flex">
					<div className="flex-grow-1 font-weight-semi-bold">
						{title}
					</div>

					{(!!moves.length || !!actions.length) && (
						<CardMenu
							actions={actions}
							moves={moves}
							title={title}
						/>
					)}
				</div>

				{!!description && (
					<p className="liferay-sample-fds-kanban-description mb-0 mt-1 small text-secondary">
						{description}
					</p>
				)}

				<CardFooter
					assignee={assignee}
					dateTimeFormat={dateTimeFormat}
					dueDate={dueDate}
					priority={priority}
				/>
			</div>
		</li>
	);
}
