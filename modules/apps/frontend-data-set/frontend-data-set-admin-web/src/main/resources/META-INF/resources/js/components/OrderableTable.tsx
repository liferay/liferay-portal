/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import ClayButton, {ClayButtonWithIcon} from '@clayui/button';
import ClayDropDown, {ClayDropDownWithItems} from '@clayui/drop-down';
import ClayEmptyState from '@clayui/empty-state';
import ClayIcon from '@clayui/icon';
import ClayLayout from '@clayui/layout';
import ClayTable from '@clayui/table';
import classNames from 'classnames';
import {ManagementToolbar} from 'frontend-js-components-web';
import fuzzy from 'fuzzy';
import React, {useEffect, useRef, useState} from 'react';
import {DndProvider, useDrag, useDrop} from 'react-dnd';
import {HTML5Backend} from 'react-dnd-html5-backend';

import {FUZZY_OPTIONS} from '../utils/constants';
import Search from './Search';

import '../../css/components/OrderableTable.scss';

const ROW_DRAGGABLE = 'rowDraggable';

interface IAction {
	icon: string;
	isVisible?: ({item}: {item: any}) => boolean;
	label: string;
	onClick: Function;
}

interface IContentRendererProps {
	item: any;
	query: string;
}

interface IContentRenderer {
	component: React.FC<
		{children?: React.ReactNode | undefined} & IContentRendererProps
	>;
	textMatch?: Function;
}

interface IField {
	contentRenderer?: IContentRenderer;
	headingTitle?: boolean;
	label: string;
	name: string;
}

type TOnRowClick = ({item}: {item: any}) => void;

type TDropPosition = 'bottom' | 'top';

const Row = ({
	actions,
	dropPosition,
	fields,
	index,
	isMoving,
	item,
	onDragEnd,
	onDragHover,
	onHandleBlur,
	onHandleKeyDown,
	onRowClick,
	query,
}: {
	actions?: Array<IAction>;
	dropPosition: TDropPosition | null;
	fields: Array<IField>;
	index: number;
	isMoving: boolean;
	item: any;
	onDragEnd: () => void;
	onDragHover: (position: TDropPosition) => void;
	onHandleBlur: () => void;
	onHandleKeyDown: (event: React.KeyboardEvent<HTMLButtonElement>) => void;
	onRowClick?: TOnRowClick;
	query: string;
}) => {
	const tableRowRef = useRef<HTMLTableRowElement>(null);

	const [{isDragging}, dragRef] = useDrag({
		collect: (monitor) => ({
			isDragging: monitor.isDragging(),
		}),
		end: onDragEnd,
		item: {
			index,
			type: ROW_DRAGGABLE,
		},
	});

	const [, dropRef] = useDrop({
		accept: ROW_DRAGGABLE,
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

				<ClayButtonWithIcon
					aria-label={Liferay.Util.sub(
						Liferay.Language.get('drag-x'),
						item.label || Liferay.Language.get('item')
					)}
					displayType={null}
					onBlur={onHandleBlur}
					onKeyDown={onHandleKeyDown}
					size="sm"
					symbol="drag"
				/>
			</ClayTable.Cell>

			{fields.map((field) => {
				if (field.contentRenderer) {
					const Component = field.contentRenderer
						.component as React.FC<
						{
							children?: React.ReactNode | undefined;
						} & IContentRendererProps
					>;

					return (
						<ClayTable.Cell key={field.name}>
							<Component item={item} query={query} />
						</ClayTable.Cell>
					);
				}

				const itemFieldValue = String(item[field.name]);

				const fuzzyMatch = fuzzy.match(
					query,
					itemFieldValue,
					FUZZY_OPTIONS
				);

				return (
					<ClayTable.Cell
						headingTitle={field.headingTitle}
						key={field.name}
					>
						{fuzzyMatch ? (
							<span
								dangerouslySetInnerHTML={{
									__html: fuzzyMatch.rendered,
								}}
							/>
						) : (
							<span>{itemFieldValue}</span>
						)}
					</ClayTable.Cell>
				);
			})}

			<ClayTable.Cell className="actions-cell">
				{actions &&
					!!actions.filter(
						(action) =>
							!action.isVisible || action.isVisible({item})
					).length && (
						<ClayDropDown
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
								{actions.map(
									({icon, isVisible, label, onClick}) => {
										if (isVisible && !isVisible({item})) {
											return;
										}

										return (
											<ClayDropDown.Item
												key={label}
												onClick={() =>
													onClick({
														item,
													})
												}
											>
												{icon && (
													<span className="pr-2">
														<ClayIcon
															symbol={icon}
														/>
													</span>
												)}

												{label}
											</ClayDropDown.Item>
										);
									}
								)}
							</ClayDropDown.ItemList>
						</ClayDropDown>
					)}
			</ClayTable.Cell>
		</ClayTable.Row>
	);
};

const Table = ({
	actions,
	fields,
	items,
	onMove,
	onRowClick,
	query,
	showHeader,
}: {
	actions?: Array<IAction>;
	fields: Array<IField>;
	items: Array<any>;
	onMove: (draggedIndex: number, targetIndex: number) => void;
	onRowClick?: TOnRowClick;
	query: string;
	showHeader: boolean;
}) => {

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
		accept: ROW_DRAGGABLE,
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
						<ClayTable.Cell className="drag-handle-cell" />

						{fields.map((field) => (
							<ClayTable.Cell
								className={`cell-${field.name}`}
								headingCell
								key={field.name}
							>
								{field.label}
							</ClayTable.Cell>
						))}

						{actions && <ClayTable.Cell className="actions-cell" />}
					</ClayTable.Row>
				</ClayTable.Head>
			)}

			<ClayTable.Body>
				{items.map((item, index) => (
					<Row
						actions={actions}
						dropPosition={getDropPosition(index)}
						fields={fields}
						index={index}
						isMoving={movingIndex === index}
						item={item}
						key={item.externalReferenceCode || item.id || index}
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
								move(index);
							}
						}}
						onHandleKeyDown={(event) =>
							onHandleKeyDown(event, index)
						}
						onRowClick={onRowClick}
						query={query}
					/>
				))}
			</ClayTable.Body>
		</ClayTable>
	);
};

interface IOrderableTableProps {
	actions?: Array<IAction>;
	className?: string;
	creationMenuItems?: React.ComponentProps<
		typeof ClayDropDownWithItems
	>['items'];
	creationMenuLabel?: string;
	fields: Array<IField>;
	items: Array<any>;
	noItemsButtonLabel: string;
	noItemsDescription: string;
	noItemsTitle: string;
	onOrderChange: (args: {order: string}) => void;
	onRowClick?: TOnRowClick;
	showHeader?: boolean;
	showSearch?: boolean;
	title?: string;
}

const filterItems = ({
	fields,
	items,
	query,
}: {
	fields: IOrderableTableProps['fields'];
	items: IOrderableTableProps['items'];
	query: string;
}) => {
	if (!query) {
		return items;
	}

	const lowerCaseQuery = query.toLowerCase();

	return items.filter((item) =>
		fields.some((field) => {
			const text = field.contentRenderer?.textMatch
				? field.contentRenderer.textMatch(item)
				: item[field.name];

			return String(text).toLowerCase().includes(lowerCaseQuery);
		})
	);
};

const OrderableTable = ({
	actions,
	className,
	creationMenuItems,
	creationMenuLabel = Liferay.Language.get('new'),
	fields,
	items: initialItems,
	noItemsButtonLabel,
	noItemsDescription,
	noItemsTitle,
	onOrderChange,
	onRowClick,
	showHeader = true,
	showSearch = true,
	title,
}: IOrderableTableProps) => {
	const [items, setItems] = useState(initialItems);
	const [order, setOrder] = useState(
		initialItems.map((item) => item.externalReferenceCode).join(',')
	);
	const [query, setQuery] = useState('');

	// Keep the search applied when the items change, e.g. after reordering

	useEffect(
		() => setItems(filterItems({fields, items: initialItems, query})),
		[fields, initialItems, query]
	);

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
				{(showSearch || !!creationMenuItems?.length) && (
					<ManagementToolbar.Container>
						<ManagementToolbar.ItemList expand>
							{showSearch && (
								<ManagementToolbar.Item className="nav-item-expand">
									<Search onSearch={setQuery} query={query} />
								</ManagementToolbar.Item>
							)}

							{creationMenuItems?.length && (
								<ManagementToolbar.Item>
									{creationMenuItems.length > 1 ? (
										<ClayDropDownWithItems
											items={creationMenuItems}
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
												creationMenuItems[0].label ??
												creationMenuLabel
											}
											className="nav-btn nav-btn-monospaced"
											onClick={
												creationMenuItems[0].onClick
											}
											symbol="plus"
											title={
												creationMenuItems[0].label ??
												creationMenuLabel
											}
										/>
									)}
								</ManagementToolbar.Item>
							)}
						</ManagementToolbar.ItemList>
					</ManagementToolbar.Container>
				)}

				{items.length ? (

					// @ts-ignore

					<DndProvider backend={HTML5Backend} context={window}>
						<Table
							actions={actions}
							fields={fields}
							items={items}
							onMove={(draggedIndex, targetIndex) => {
								const orderedItems = [...items];

								orderedItems.splice(draggedIndex, 1);
								orderedItems.splice(
									targetIndex,
									0,
									items[draggedIndex]
								);

								setItems(orderedItems);

								const newOrder = orderedItems
									.map((item) => item.externalReferenceCode)
									.join(',');

								if (newOrder !== order) {
									setOrder(newOrder);

									onOrderChange({order: newOrder});
								}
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
						{creationMenuItems?.length &&
							(creationMenuItems.length > 1 ? (
								<ClayDropDownWithItems
									alignmentPosition={4}
									items={creationMenuItems}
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
									onClick={creationMenuItems[0].onClick}
								>
									{noItemsButtonLabel}
								</ClayButton>
							))}
					</ClayEmptyState>
				)}
			</ClayLayout.SheetSection>
		</ClayLayout.Sheet>
	);
};

export default OrderableTable;
