/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import ClayButton, {ClayButtonWithIcon} from '@clayui/button';
import ClayDropDown, {ClayDropDownWithItems} from '@clayui/drop-down';
import ClayEmptyState from '@clayui/empty-state';
import {ClayInput} from '@clayui/form';
import ClayIcon from '@clayui/icon';
import ClayLayout from '@clayui/layout';
import ClayTable from '@clayui/table';
import classNames from 'classnames';
import React, {useEffect, useRef, useState} from 'react';
import {DndProvider, useDrag, useDrop} from 'react-dnd';
import {HTML5Backend} from 'react-dnd-html5-backend';

import useId from '../hooks/useId';
import ManagementToolbar from '../management_toolbar/ManagementToolbar';
import Highlight from './Highlight';

import './OrderableTable.scss';

export interface IOrderableTableAction<T> {
	icon?: string;
	isVisible?: ({item}: {item: T}) => boolean;
	label: string;
	onClick: ({item}: {item: T}) => void;
}

export interface IOrderableTableField<T> {
	className?: string;
	contentRenderer?: {
		component: React.ComponentType<{item: T; query: string}>;
		textMatch?: (item: T) => string;
	};
	headingTitle?: boolean;
	label: string;
	name: string;
}

export interface IOrderableTableProps<T extends object> {
	actions?: Array<IOrderableTableAction<T>>;
	className?: string;
	creationMenuItems?: React.ComponentProps<
		typeof ClayDropDownWithItems
	>['items'];
	creationMenuLabel?: string;
	fields: Array<IOrderableTableField<T>>;

	getItemId: (item: T) => string;
	getItemLabel?: (item: T) => string;
	isItemMovable?: (item: T) => boolean;
	items: Array<T>;
	movableWhileSearching?: boolean;
	noItemsButtonLabel?: string;
	noItemsDescription: string;
	noItemsTitle: string;
	onOrderChange: ({items, order}: {items: Array<T>; order: string[]}) => void;
	onRowClick?: ({item}: {item: T}) => void;
	showHeader?: boolean;
	showSearch?: boolean;
	title?: string;
}

type TDropPosition = 'bottom' | 'top';

const getFieldText = <T extends object>(
	item: T,
	field: IOrderableTableField<T>
) =>
	String(
		field.contentRenderer?.textMatch
			? field.contentRenderer.textMatch(item)
			: (item as Record<string, unknown>)[field.name] ?? ''
	);

const filterItems = <T extends object>(
	items: Array<T>,
	fields: Array<IOrderableTableField<T>>,
	query: string
) => {
	if (!query) {
		return items;
	}

	const lowerCaseQuery = query.toLowerCase();

	return items.filter((item) =>
		fields.some((field) =>
			getFieldText(item, field).toLowerCase().includes(lowerCaseQuery)
		)
	);
};

function Row<T extends object>({
	actions,
	dragType,
	dropPosition,
	fields,
	index,
	isMoving,
	item,
	itemsCount,
	label,
	movable,
	moveDisabled,
	onDragEnd,
	onDragHover,
	onHandleBlur,
	onHandleKeyDown,
	onMoveTo,
	onRowClick,
	query,
	showActionsCell,
}: {
	actions?: Array<IOrderableTableAction<T>>;
	dragType: string;
	dropPosition: TDropPosition | null;
	fields: Array<IOrderableTableField<T>>;
	index: number;
	isMoving: boolean;
	item: T;
	itemsCount: number;
	label: string;
	movable: boolean;
	moveDisabled: boolean;
	onDragEnd: () => void;
	onDragHover: (position: TDropPosition) => void;
	onHandleBlur: () => void;
	onHandleKeyDown: (event: React.KeyboardEvent<HTMLButtonElement>) => void;
	onMoveTo: (targetIndex: number) => void;
	onRowClick?: ({item}: {item: T}) => void;
	query: string;
	showActionsCell: boolean;
}) {
	const tableRowRef = useRef<HTMLTableRowElement>(null);

	const [{isDragging}, dragRef] = useDrag({
		canDrag: () => movable && !moveDisabled,
		collect: (monitor) => ({
			isDragging: monitor.isDragging(),
		}),
		end: onDragEnd,
		item: {
			index,
			type: dragType,
		},
	});

	const [, dropRef] = useDrop({
		accept: dragType,
		hover(_item, monitor) {
			const draggedOffset = monitor.getClientOffset();

			if (!tableRowRef.current || !draggedOffset) {
				return;
			}

			const {height, top} = tableRowRef.current.getBoundingClientRect();

			onDragHover(draggedOffset.y - top < height / 2 ? 'top' : 'bottom');
		},
	});

	dragRef(dropRef(tableRowRef));

	const onClick = (event: React.MouseEvent<HTMLTableRowElement>) => {
		if (
			!onRowClick ||
			(event.target as HTMLElement).closest(
				'a, button, input, label, .dropdown-menu'
			)
		) {
			return;
		}

		onRowClick({item});
	};

	const visibleActions =
		actions?.filter(
			(action) => !action.isVisible || action.isVisible({item})
		) ?? [];

	const lastIndex = itemsCount - 1;

	const moveActions =
		movable && itemsCount > 1
			? [
					{
						disabled: moveDisabled || index === 0,
						icon: 'order-arrow-up',
						label: Liferay.Language.get('move-to-top'),
						targetIndex: 0,
					},
					{
						disabled: moveDisabled || index === 0,
						icon: 'angle-up',
						label: Liferay.Language.get('move-up'),
						targetIndex: index - 1,
					},
					{
						disabled: moveDisabled || index === lastIndex,
						icon: 'angle-down',
						label: Liferay.Language.get('move-down'),
						targetIndex: index + 1,
					},
					{
						disabled: moveDisabled || index === lastIndex,
						icon: 'order-arrow-down',
						label: Liferay.Language.get('move-to-bottom'),
						targetIndex: lastIndex,
					},
				]
			: [];

	const hasMenuItems = !!moveActions.length || !!visibleActions.length;

	return (
		<ClayTable.Row
			className={classNames('orderable-table-row', {
				'dragging': isDragging || isMoving,
				'drop-bottom': dropPosition === 'bottom',
				'drop-top': dropPosition === 'top',
				'orderable-table-row-clickable': onRowClick,
			})}
			onClick={onClick}
			ref={tableRowRef}
		>
			<ClayTable.Cell className="drag-handle-cell">
				{isMoving ? (
					<span aria-live="assertive" className="sr-only">
						{Liferay.Language.get(
							'use-up-and-down-arrows-to-move-the-field-and-press-enter-to-place-it-in-desired-position'
						)}
					</span>
				) : null}

				{movable && (
					<ClayButtonWithIcon
						aria-disabled={moveDisabled}
						aria-label={Liferay.Util.sub(
							Liferay.Language.get('drag-x'),
							label
						)}
						className={classNames({disabled: moveDisabled})}
						displayType={null}
						onBlur={onHandleBlur}
						onKeyDown={moveDisabled ? undefined : onHandleKeyDown}
						size="sm"
						symbol="drag"
						title={
							moveDisabled
								? Liferay.Language.get(
										'clear-the-search-to-arrange-the-order'
									)
								: undefined
						}
					/>
				)}
			</ClayTable.Cell>

			{fields.map((field) => {
				if (field.contentRenderer) {
					const Component = field.contentRenderer.component;

					return (
						<ClayTable.Cell
							className={field.className}
							key={field.name}
						>
							<Component item={item} query={query} />
						</ClayTable.Cell>
					);
				}

				return (
					<ClayTable.Cell
						className={field.className}
						headingTitle={field.headingTitle}
						key={field.name}
					>
						<Highlight
							query={query}
							text={getFieldText(item, field)}
						/>
					</ClayTable.Cell>
				);
			})}

			{showActionsCell && (
				<ClayTable.Cell className="actions-cell">
					{hasMenuItems && (
						<ClayDropDown
							closeOnClick
							trigger={
								<ClayButton
									className="component-action"
									displayType="unstyled"
								>
									<ClayIcon symbol="ellipsis-v" />

									<span className="sr-only">
										{Liferay.Language.get('actions')}
									</span>
								</ClayButton>
							}
						>
							<ClayDropDown.ItemList>
								{visibleActions.map(
									({icon, label: actionLabel, onClick}) => (
										<ClayDropDown.Item
											key={actionLabel}
											onClick={() => onClick({item})}
										>
											{icon && (
												<span className="pr-2">
													<ClayIcon symbol={icon} />
												</span>
											)}

											{actionLabel}
										</ClayDropDown.Item>
									)
								)}

								{!!visibleActions.length &&
									!!moveActions.length && (
										<ClayDropDown.Divider />
									)}

								{moveActions.map(
									({
										disabled,
										icon,
										label: actionLabel,
										targetIndex,
									}) => (
										<ClayDropDown.Item
											disabled={disabled}
											key={actionLabel}
											onClick={() =>
												onMoveTo(targetIndex)
											}
										>
											<span className="pr-2">
												<ClayIcon symbol={icon} />
											</span>

											{actionLabel}
										</ClayDropDown.Item>
									)
								)}
							</ClayDropDown.ItemList>
						</ClayDropDown>
					)}
				</ClayTable.Cell>
			)}
		</ClayTable.Row>
	);
}

function Table<T extends object>({
	actions,
	fields,
	getItemId,
	getItemLabel,
	isItemMovable,
	items,
	moveDisabled,
	onMove,
	onRowClick,
	query,
	showHeader,
}: {
	actions?: Array<IOrderableTableAction<T>>;
	fields: Array<IOrderableTableField<T>>;
	getItemId: (item: T) => string;
	getItemLabel: (item: T) => string;
	isItemMovable?: (item: T) => boolean;
	items: Array<T>;
	moveDisabled: boolean;
	onMove: (draggedIndex: number, targetIndex: number) => void;
	onRowClick?: ({item}: {item: T}) => void;
	query: string;
	showHeader: boolean;
}) {
	const dragType = useId();

	// Position where the dragged item would be inserted, from 0 to the
	// number of items, shown as a line between rows

	const [insertionIndex, setInsertionIndex] = useState<number | null>(null);
	const [movingIndex, setMovingIndex] = useState<number | null>(null);

	const reset = () => {
		setInsertionIndex(null);
		setMovingIndex(null);
	};

	const move = (draggedIndex: number) => {
		if (insertionIndex !== null) {
			const targetIndex =
				insertionIndex > draggedIndex
					? insertionIndex - 1
					: insertionIndex;

			if (targetIndex !== draggedIndex) {
				onMove(draggedIndex, targetIndex);
			}
		}

		reset();
	};

	const [{draggedIndex}, dropRef] = useDrop({
		accept: dragType,
		collect: (monitor) => ({
			draggedIndex: monitor.getItem()?.index ?? null,
		}),
		drop(item: {index: number; type: string}) {
			move(item.index);
		},
	});

	const onHandleKeyDown = (
		event: React.KeyboardEvent<HTMLButtonElement>,
		index: number
	) => {
		if (movingIndex === null) {
			if (event.key === 'Enter') {
				event.preventDefault();

				setInsertionIndex(index);
				setMovingIndex(index);
			}

			return;
		}

		if (event.key === 'Enter') {
			event.preventDefault();

			move(movingIndex);
		}
		else if (event.key === 'Escape') {
			event.preventDefault();
			event.stopPropagation();

			reset();
		}
		else if (event.key === 'ArrowDown' || event.key === 'ArrowUp') {
			event.preventDefault();

			const step = event.key === 'ArrowDown' ? 1 : -1;

			let nextIndex = (insertionIndex ?? movingIndex) + step;

			// Inserting right before or right after the item leaves it in
			// place, so skip that position

			if (nextIndex === movingIndex || nextIndex === movingIndex + 1) {
				nextIndex = step > 0 ? movingIndex + 2 : movingIndex - 1;
			}

			if (nextIndex >= 0 && nextIndex <= items.length) {
				setInsertionIndex(nextIndex);
			}
		}
	};

	const sourceIndex = movingIndex ?? draggedIndex;

	const isMovable = (item: T) => !isItemMovable || isItemMovable(item);

	const showActionsCell =
		!!actions || (items.length > 1 && items.some(isMovable));

	const getDropPosition = (index: number): TDropPosition | null => {
		if (
			insertionIndex === null ||
			sourceIndex === null ||
			insertionIndex === sourceIndex ||
			insertionIndex === sourceIndex + 1
		) {
			return null;
		}

		if (insertionIndex === index) {
			return 'top';
		}

		if (insertionIndex === items.length && index === items.length - 1) {
			return 'bottom';
		}

		return null;
	};

	return (
		<ClayTable className="orderable-table" ref={dropRef}>
			{showHeader && (
				<ClayTable.Head>
					<ClayTable.Row>
						<ClayTable.Cell
							className="drag-handle-cell"
							headingCell
						/>

						{fields.map((field) => (
							<ClayTable.Cell
								className={classNames(
									`cell-${field.name}`,
									field.className
								)}
								headingCell
								key={field.name}
							>
								{field.label}
							</ClayTable.Cell>
						))}

						{showActionsCell && (
							<ClayTable.Cell
								className="actions-cell"
								headingCell
							/>
						)}
					</ClayTable.Row>
				</ClayTable.Head>
			)}

			<ClayTable.Body>
				{items.map((item, index) => (
					<Row
						actions={actions}
						dragType={dragType}
						dropPosition={getDropPosition(index)}
						fields={fields}
						index={index}
						isMoving={movingIndex === index}
						item={item}
						itemsCount={items.length}
						key={getItemId(item)}
						label={getItemLabel(item)}
						movable={isMovable(item)}
						moveDisabled={moveDisabled}
						onDragEnd={() => setInsertionIndex(null)}
						onDragHover={(position) => {
							const nextIndex =
								position === 'top' ? index : index + 1;

							if (nextIndex !== insertionIndex) {
								setInsertionIndex(nextIndex);
							}
						}}
						onHandleBlur={() => {
							if (movingIndex === index) {
								reset();
							}
						}}
						onHandleKeyDown={(event) =>
							onHandleKeyDown(event, index)
						}
						onMoveTo={(targetIndex) => onMove(index, targetIndex)}
						onRowClick={onRowClick}
						query={query}
						showActionsCell={showActionsCell}
					/>
				))}
			</ClayTable.Body>
		</ClayTable>
	);
}

function OrderableTable<T extends object>({
	actions,
	className,
	creationMenuItems,
	creationMenuLabel = Liferay.Language.get('new'),
	fields,
	getItemId,
	getItemLabel,
	isItemMovable,
	items: initialItems,
	movableWhileSearching = true,
	noItemsButtonLabel,
	noItemsDescription,
	noItemsTitle,
	onOrderChange,
	onRowClick,
	showHeader = true,
	showSearch = true,
	title,
}: IOrderableTableProps<T>) {
	const [announcement, setAnnouncement] = useState({count: 0, text: ''});
	const [items, setItems] = useState(initialItems);
	const [query, setQuery] = useState('');

	useEffect(() => setItems(initialItems), [initialItems]);

	const visibleItems = filterItems(items, fields, query);

	const hasCreationMenu = !!creationMenuItems?.length;

	const defaultGetItemLabel = (item: T) => {
		const {label} = item as {label?: unknown};

		if (typeof label === 'string' && label) {
			return label;
		}

		return (
			(fields.length && getFieldText(item, fields[0])) ||
			Liferay.Language.get('item')
		);
	};

	return (
		<ClayLayout.Sheet
			className={classNames('orderable-table-sheet', className)}
		>
			{title && (
				<ClayLayout.SheetHeader>
					<h2 className="sheet-title">{title}</h2>
				</ClayLayout.SheetHeader>
			)}

			<ClayLayout.SheetSection>
				{(showSearch || hasCreationMenu) && (
					<ManagementToolbar.Container>
						<ManagementToolbar.ItemList expand>
							{showSearch && (
								<ManagementToolbar.Item className="nav-item-expand">
									<ClayInput.Group>
										<ClayInput.GroupItem>
											<ClayInput
												aria-label={Liferay.Language.get(
													'search'
												)}
												insetAfter
												onChange={(event) =>
													setQuery(event.target.value)
												}
												placeholder={Liferay.Language.get(
													'search'
												)}
												type="text"
												value={query}
											/>

											<ClayInput.GroupInsetItem
												after
												tag="span"
											>
												<ClayIcon symbol="search" />
											</ClayInput.GroupInsetItem>
										</ClayInput.GroupItem>
									</ClayInput.Group>
								</ManagementToolbar.Item>
							)}

							{hasCreationMenu && (
								<ManagementToolbar.Item>
									{creationMenuItems!.length > 1 ? (
										<ClayDropDownWithItems
											items={creationMenuItems!}
											trigger={
												<ClayButtonWithIcon
													aria-label={
														creationMenuLabel
													}
													className="nav-btn nav-btn-monospaced"
													symbol="plus"
													title={creationMenuLabel}
												/>
											}
										/>
									) : (
										<ClayButtonWithIcon
											aria-label={
												creationMenuItems![0].label ??
												creationMenuLabel
											}
											className="nav-btn nav-btn-monospaced"
											onClick={
												creationMenuItems![0]
													.onClick as React.MouseEventHandler<HTMLButtonElement>
											}
											symbol="plus"
											title={
												creationMenuItems![0].label ??
												creationMenuLabel
											}
										/>
									)}
								</ManagementToolbar.Item>
							)}
						</ManagementToolbar.ItemList>
					</ManagementToolbar.Container>
				)}

				<span aria-live="polite" className="sr-only">

					{/* A new element for each move, so that repeating the
					same text is announced again */}

					<span key={announcement.count}>{announcement.text}</span>
				</span>

				{visibleItems.length ? (

					// @ts-ignore

					<DndProvider backend={HTML5Backend} context={window}>
						<Table
							actions={actions}
							fields={fields}
							getItemId={getItemId}
							getItemLabel={getItemLabel ?? defaultGetItemLabel}
							isItemMovable={isItemMovable}
							items={visibleItems}
							moveDisabled={!movableWhileSearching && !!query}
							onMove={(draggedIndex, targetIndex) => {
								const orderedVisibleItems = [...visibleItems];

								orderedVisibleItems.splice(draggedIndex, 1);
								orderedVisibleItems.splice(
									targetIndex,
									0,
									visibleItems[draggedIndex]
								);

								// While searching, the visible items take the
								// places the visible rows held and the hidden
								// ones stay where they were

								let visibleIndex = 0;

								const orderedItems = items.map((item) =>
									visibleItems.includes(item)
										? orderedVisibleItems[visibleIndex++]
										: item
								);

								setItems(orderedItems);

								const movedItem = visibleItems[draggedIndex];

								setAnnouncement(({count}) => ({
									count: count + 1,
									text: Liferay.Util.sub(
										Liferay.Language.get(
											'x-moved-to-position-x-of-x'
										),
										(getItemLabel ?? defaultGetItemLabel)(
											movedItem
										),
										String(
											orderedItems.indexOf(movedItem) + 1
										),
										String(orderedItems.length)
									),
								}));

								onOrderChange({
									items: orderedItems,
									order: orderedItems.map(getItemId),
								});
							}}
							onRowClick={onRowClick}
							query={query}
							showHeader={showHeader}
						/>
					</DndProvider>
				) : query ? (
					<ClayEmptyState
						className="text-center"
						description={Liferay.Language.get(
							'sorry,-no-results-were-found'
						)}
						title={Liferay.Language.get('no-results-found')}
					/>
				) : (
					<ClayEmptyState
						className="text-center"
						description={noItemsDescription}
						title={noItemsTitle}
					>
						{hasCreationMenu &&
							noItemsButtonLabel &&
							(creationMenuItems!.length > 1 ? (
								<ClayDropDownWithItems
									alignmentPosition={4}
									items={creationMenuItems!}
									trigger={
										<ClayButton
											aria-label={creationMenuLabel}
											displayType="secondary"
										>
											{noItemsButtonLabel}
										</ClayButton>
									}
								/>
							) : (
								<ClayButton
									displayType="secondary"
									onClick={
										creationMenuItems![0]
											.onClick as React.MouseEventHandler<HTMLButtonElement>
									}
								>
									{noItemsButtonLabel}
								</ClayButton>
							))}
					</ClayEmptyState>
				)}
			</ClayLayout.SheetSection>
		</ClayLayout.Sheet>
	);
}

export default OrderableTable;
