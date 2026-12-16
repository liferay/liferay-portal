/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {act, fireEvent, render, screen, within} from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import React from 'react';

import '@testing-library/jest-dom';

// eslint-disable-next-line
import {checkAccessibility} from '@liferay/layout-js-components-web/test/__lib__/index';

import OrderableTable from '../../src/main/resources/META-INF/resources/orderable_table/OrderableTable';

interface IItem {
	id: string;
	label: string;
	locked?: boolean;
}

const TWO_ITEMS: IItem[] = [
	{id: 'one', label: 'One'},
	{id: 'two', label: 'Two'},
];

const THREE_ITEMS: IItem[] = [
	{id: 'one', label: 'One'},
	{id: 'two', label: 'Two'},
	{id: 'three', label: 'Three'},
];

const DEFAULT_PROPS = {
	fields: [{label: 'Name', name: 'label'}],
	getItemId: (item: IItem) => item.id,
	items: TWO_ITEMS,
	noItemsButtonLabel: 'New',
	noItemsDescription: 'No items yet.',
	noItemsTitle: 'No Items',
	onOrderChange: jest.fn(),
};

// Each row's drag handle is named after its item

const getRowNames = () =>
	screen
		.getAllByRole('button', {name: /^drag-/})
		.map((button) => button.getAttribute('aria-label')!.slice(5));

const getMenuItems = () =>
	screen
		.getAllByRole('menuitem')
		.map((item) =>
			item.hasAttribute('disabled')
				? `${item.textContent} (disabled)`
				: item.textContent
		);

const getRow = (name: string) =>
	screen.getAllByRole('row').find((row) => row.textContent?.includes(name))!;

// The HTML5 backend of react-dnd reads the data transfer in every drag event
// and publishes the dragged row in a timer

const dragRow = (name: string, targetName: string) => {
	const dataTransfer = {
		dropEffect: 'none',
		effectAllowed: 'all',
		files: [],
		getData: () => '',
		items: [],
		setData: () => {},
		setDragImage: () => {},
		types: [],
	};

	jest.useFakeTimers();

	const started = fireEvent.dragStart(getRow(name), {dataTransfer});

	act(() => {
		jest.runAllTimers();
	});

	jest.useRealTimers();

	// A browser fires no more drag events once the start is prevented

	if (!started) {
		return;
	}

	fireEvent.dragEnter(getRow(targetName), {dataTransfer});
	fireEvent.dragOver(getRow(targetName), {dataTransfer});
	fireEvent.drop(getRow(targetName), {dataTransfer});
	fireEvent.dragEnd(getRow(name), {dataTransfer});
};

const expectNoDropLine = () =>
	screen.getAllByRole('row').forEach((row) => {
		expect(row).not.toHaveClass('drop-top');
		expect(row).not.toHaveClass('drop-bottom');
	});

describe('OrderableTable', () => {
	it('shows the search and the header by default', () => {
		render(<OrderableTable {...DEFAULT_PROPS} />);

		expect(screen.getByPlaceholderText('search')).toBeInTheDocument();
		expect(
			screen.getByRole('columnheader', {name: 'Name'})
		).toBeInTheDocument();
	});

	it('hides the search', () => {
		render(<OrderableTable {...DEFAULT_PROPS} showSearch={false} />);

		expect(screen.queryByPlaceholderText('search')).not.toBeInTheDocument();
		expect(screen.getAllByRole('row')).toHaveLength(3);
	});

	it('hides the header', () => {
		render(<OrderableTable {...DEFAULT_PROPS} showHeader={false} />);

		expect(
			screen.queryByRole('columnheader', {name: 'Name'})
		).not.toBeInTheDocument();
		expect(screen.getAllByRole('row')).toHaveLength(2);
		expect(screen.getByPlaceholderText('search')).toBeInTheDocument();
	});

	it('announces the new position and the total after a move', async () => {
		render(<OrderableTable {...DEFAULT_PROPS} items={THREE_ITEMS} />);

		expect(screen.queryByText(/moved-to-position/)).not.toBeInTheDocument();

		screen.getByRole('button', {name: 'drag-One'}).focus();

		await userEvent.keyboard('{Enter}{ArrowDown}{Enter}');

		// The Liferay.Util.sub mock joins the item, its position and the total

		expect(
			screen.getByText('One,2,3-moved-to-position-x-of-x').parentElement
		).toHaveAttribute('aria-live', 'polite');
	});

	it('announces a repeated move again after the order is reset outside', async () => {
		const {rerender} = render(
			<OrderableTable {...DEFAULT_PROPS} items={THREE_ITEMS} />
		);

		screen.getByRole('button', {name: 'drag-One'}).focus();

		await userEvent.keyboard('{Enter}{ArrowDown}{Enter}');

		const announcement = screen.getByText(
			'One,2,3-moved-to-position-x-of-x'
		);

		rerender(
			<OrderableTable {...DEFAULT_PROPS} items={[...THREE_ITEMS]} />
		);

		expect(getRowNames()).toEqual(['One', 'Two', 'Three']);

		screen.getByRole('button', {name: 'drag-One'}).focus();

		await userEvent.keyboard('{Enter}{ArrowDown}{Enter}');

		// Screen readers only announce a live region when its content changes

		expect(screen.getByText('One,2,3-moved-to-position-x-of-x')).not.toBe(
			announcement
		);
	});

	it('announces the position in the whole list after a move while searching', async () => {
		render(<OrderableTable {...DEFAULT_PROPS} items={THREE_ITEMS} />);

		await userEvent.type(screen.getByPlaceholderText('search'), 't');

		expect(getRowNames()).toEqual(['Two', 'Three']);

		screen.getByRole('button', {name: 'drag-Two'}).focus();

		await userEvent.keyboard('{Enter}{ArrowDown}{Enter}');

		expect(getRowNames()).toEqual(['Three', 'Two']);
		expect(
			screen.getByText('Two,3,3-moved-to-position-x-of-x')
		).toBeInTheDocument();
	});

	it('moves a row with the keyboard, showing where it will land', async () => {
		const onOrderChange = jest.fn();

		render(
			<OrderableTable
				{...DEFAULT_PROPS}
				items={THREE_ITEMS}
				onOrderChange={onOrderChange}
			/>
		);

		screen.getByRole('button', {name: 'drag-One'}).focus();

		await userEvent.keyboard('{Enter}{ArrowDown}');

		expect(getRow('Three')).toHaveClass('drop-top');
		expect(getRowNames()).toEqual(['One', 'Two', 'Three']);

		await userEvent.keyboard('{Enter}');

		expect(getRowNames()).toEqual(['Two', 'One', 'Three']);
		expect(onOrderChange).toHaveBeenCalledWith({
			items: [THREE_ITEMS[1], THREE_ITEMS[0], THREE_ITEMS[2]],
			order: ['two', 'one', 'three'],
		});
	});

	it('moves a row by dragging it', () => {
		const onOrderChange = jest.fn();

		render(
			<OrderableTable
				{...DEFAULT_PROPS}
				items={THREE_ITEMS}
				onOrderChange={onOrderChange}
			/>
		);

		dragRow('One', 'Two');

		expect(getRowNames()).toEqual(['Two', 'One', 'Three']);
		expect(onOrderChange).toHaveBeenCalledWith(
			expect.objectContaining({order: ['two', 'one', 'three']})
		);
	});

	it('moves a row to the end, showing the line below the last row', async () => {
		const onOrderChange = jest.fn();

		render(
			<OrderableTable
				{...DEFAULT_PROPS}
				items={THREE_ITEMS}
				onOrderChange={onOrderChange}
			/>
		);

		screen.getByRole('button', {name: 'drag-One'}).focus();

		await userEvent.keyboard('{Enter}{ArrowDown}{ArrowDown}');

		expect(getRow('Three')).toHaveClass('drop-bottom');

		await userEvent.keyboard('{ArrowDown}{Enter}');

		expect(getRowNames()).toEqual(['Two', 'Three', 'One']);
		expect(onOrderChange).toHaveBeenCalledWith(
			expect.objectContaining({order: ['two', 'three', 'one']})
		);
	});

	it('reports the new order after the items change outside', async () => {
		const onOrderChange = jest.fn();

		const {rerender} = render(
			<OrderableTable
				{...DEFAULT_PROPS}
				items={THREE_ITEMS}
				onOrderChange={onOrderChange}
			/>
		);

		rerender(
			<OrderableTable
				{...DEFAULT_PROPS}
				items={[THREE_ITEMS[1], THREE_ITEMS[0], THREE_ITEMS[2]]}
				onOrderChange={onOrderChange}
			/>
		);

		screen.getByRole('button', {name: 'drag-One'}).focus();

		await userEvent.keyboard('{Enter}{ArrowUp}{Enter}');

		expect(getRowNames()).toEqual(['One', 'Two', 'Three']);
		expect(onOrderChange).toHaveBeenCalledWith(
			expect.objectContaining({order: ['one', 'two', 'three']})
		);
	});

	it('cancels a keyboard move with Escape', async () => {
		const onOrderChange = jest.fn();

		render(
			<OrderableTable
				{...DEFAULT_PROPS}
				items={THREE_ITEMS}
				onOrderChange={onOrderChange}
			/>
		);

		screen.getByRole('button', {name: 'drag-One'}).focus();

		await userEvent.keyboard('{Enter}{ArrowDown}{ArrowDown}{Escape}');

		expect(getRowNames()).toEqual(['One', 'Two', 'Three']);
		expect(onOrderChange).not.toHaveBeenCalled();
		expectNoDropLine();
	});

	it('cancels a keyboard move when the handle loses focus', async () => {
		const onOrderChange = jest.fn();

		render(
			<OrderableTable
				{...DEFAULT_PROPS}
				items={THREE_ITEMS}
				onOrderChange={onOrderChange}
			/>
		);

		screen.getByRole('button', {name: 'drag-One'}).focus();

		await userEvent.keyboard('{Enter}{ArrowDown}{ArrowDown}');
		await userEvent.tab();

		expect(getRowNames()).toEqual(['One', 'Two', 'Three']);
		expect(onOrderChange).not.toHaveBeenCalled();
		expectNoDropLine();
	});

	it('does not move past the last position', async () => {
		const onOrderChange = jest.fn();

		render(
			<OrderableTable
				{...DEFAULT_PROPS}
				items={THREE_ITEMS}
				onOrderChange={onOrderChange}
			/>
		);

		screen.getByRole('button', {name: 'drag-Three'}).focus();

		await userEvent.keyboard('{Enter}{ArrowDown}{ArrowDown}{Enter}');

		expect(getRowNames()).toEqual(['One', 'Two', 'Three']);
		expect(onOrderChange).not.toHaveBeenCalled();
	});

	it('shows no handle for items that cannot move, but moves others past them', async () => {
		const onOrderChange = jest.fn();

		render(
			<OrderableTable
				{...DEFAULT_PROPS}
				isItemMovable={(item: IItem) => item.id === 'three'}
				items={THREE_ITEMS}
				onOrderChange={onOrderChange}
			/>
		);

		expect(getRowNames()).toEqual(['Three']);

		screen.getByRole('button', {name: 'drag-Three'}).focus();

		await userEvent.keyboard('{Enter}{ArrowUp}{ArrowUp}{Enter}');

		expect(onOrderChange).toHaveBeenCalledWith(
			expect.objectContaining({order: ['three', 'one', 'two']})
		);
	});

	it('names the handles with getItemLabel', () => {
		render(
			<OrderableTable
				{...DEFAULT_PROPS}
				getItemLabel={(item: IItem) => item.id.toUpperCase()}
			/>
		);

		expect(getRowNames()).toEqual(['ONE', 'TWO']);
	});

	it('keeps the hidden rows in place when moving one while searching', async () => {
		const onOrderChange = jest.fn();

		render(
			<OrderableTable
				{...DEFAULT_PROPS}
				items={[...THREE_ITEMS, {id: 'four', label: 'Four'}]}
				onOrderChange={onOrderChange}
			/>
		);

		await userEvent.type(screen.getByPlaceholderText('search'), 'o');

		expect(getRowNames()).toEqual(['One', 'Two', 'Four']);

		screen.getByRole('button', {name: 'drag-Four'}).focus();

		await userEvent.keyboard('{Enter}{ArrowUp}{ArrowUp}{Enter}');

		expect(getRowNames()).toEqual(['Four', 'One', 'Two']);
		expect(onOrderChange).toHaveBeenCalledWith(
			expect.objectContaining({order: ['four', 'one', 'three', 'two']})
		);
	});

	it('does not move rows while searching when told so', async () => {
		const onOrderChange = jest.fn();

		render(
			<OrderableTable
				{...DEFAULT_PROPS}
				items={THREE_ITEMS}
				movableWhileSearching={false}
				onOrderChange={onOrderChange}
			/>
		);

		const handle = screen.getByRole('button', {name: 'drag-One'});

		expect(handle).not.toHaveAttribute('aria-disabled', 'true');

		await userEvent.type(screen.getByPlaceholderText('search'), 'o');

		expect(getRowNames()).toEqual(['One', 'Two']);
		expect(handle).toHaveAttribute('aria-disabled', 'true');
		expect(handle).toHaveAttribute(
			'title',
			'clear-the-search-to-arrange-the-order'
		);

		handle.focus();

		await userEvent.keyboard('{Enter}{ArrowDown}{Enter}');

		expect(getRowNames()).toEqual(['One', 'Two']);
		expect(onOrderChange).not.toHaveBeenCalled();

		dragRow('One', 'Two');

		expect(getRowNames()).toEqual(['One', 'Two']);
		expect(onOrderChange).not.toHaveBeenCalled();

		await userEvent.click(
			within(getRow('One')).getByRole('button', {name: 'actions'})
		);

		expect(getMenuItems()).toEqual([
			'move-to-top (disabled)',
			'move-up (disabled)',
			'move-down (disabled)',
			'move-to-bottom (disabled)',
		]);

		await userEvent.keyboard('{Escape}');
		await userEvent.clear(screen.getByPlaceholderText('search'));

		expect(handle).not.toHaveAttribute('aria-disabled', 'true');
		expect(handle).not.toHaveAttribute('title');
	});

	it('highlights the search as text', async () => {
		render(
			<OrderableTable
				{...DEFAULT_PROPS}
				items={[{id: 'html', label: 'Price (<b>net</b>)'}]}
			/>
		);

		await userEvent.type(screen.getByPlaceholderText('search'), '(<b>');

		const mark = screen.getByText('(<b>');

		expect(mark.tagName).toBe('MARK');
		expect(getRow('net')).toHaveTextContent('Price (<b>net</b>)');
		expect(getRow('net').querySelector('b')).toBeNull();
	});

	it('renders nothing for an empty creation menu', () => {
		const {container} = render(
			<OrderableTable
				{...DEFAULT_PROPS}
				creationMenuItems={[]}
				items={[]}
				showSearch={false}
			/>
		);

		expect(screen.getByText('No Items')).toBeInTheDocument();
		expect(container).not.toHaveTextContent(/^0|[^\d]0$/);
		expect(screen.queryByRole('button')).not.toBeInTheDocument();
	});

	it('opens the creation action from the empty state', async () => {
		const onClick = jest.fn();

		render(
			<OrderableTable
				{...DEFAULT_PROPS}
				creationMenuItems={[{label: 'Add', onClick}]}
				items={[]}
			/>
		);

		await userEvent.click(screen.getByRole('button', {name: 'New'}));

		expect(onClick).toHaveBeenCalled();
	});

	it('runs a row action', async () => {
		const onClick = jest.fn();

		render(
			<OrderableTable
				{...DEFAULT_PROPS}
				actions={[{label: 'Remove', onClick}]}
			/>
		);

		await userEvent.click(
			screen.getAllByRole('button', {name: 'actions'})[0]
		);
		await userEvent.click(screen.getByRole('menuitem', {name: 'Remove'}));

		expect(onClick).toHaveBeenCalledWith({item: TWO_ITEMS[0]});
		expect(
			screen.getAllByRole('button', {name: 'actions'})[0]
		).toHaveFocus();
	});

	it('moves a row from its menu', async () => {
		const onOrderChange = jest.fn();

		render(
			<OrderableTable
				{...DEFAULT_PROPS}
				items={THREE_ITEMS}
				onOrderChange={onOrderChange}
			/>
		);

		const getMenuButton = (name: string) =>
			within(getRow(name)).getByRole('button', {name: 'actions'});

		const openMenu = (name: string) => userEvent.click(getMenuButton(name));

		await openMenu('One');

		expect(getMenuItems()).toEqual([
			'move-to-top (disabled)',
			'move-up (disabled)',
			'move-down',
			'move-to-bottom',
		]);

		await userEvent.click(
			screen.getByRole('menuitem', {name: 'move-to-bottom'})
		);

		expect(getRowNames()).toEqual(['Two', 'Three', 'One']);
		expect(getMenuButton('One')).toHaveFocus();
		expect(onOrderChange).toHaveBeenLastCalledWith({
			items: [THREE_ITEMS[1], THREE_ITEMS[2], THREE_ITEMS[0]],
			order: ['two', 'three', 'one'],
		});

		await openMenu('Three');

		expect(getMenuItems()).toEqual([
			'move-to-top',
			'move-up',
			'move-down',
			'move-to-bottom',
		]);

		await userEvent.keyboard('{Escape}');
		await openMenu('One');

		expect(getMenuItems()).toEqual([
			'move-to-top',
			'move-up',
			'move-down (disabled)',
			'move-to-bottom (disabled)',
		]);

		await userEvent.click(
			screen.getByRole('menuitem', {name: 'move-to-top'})
		);

		expect(getRowNames()).toEqual(['One', 'Two', 'Three']);
		expect(getMenuButton('One')).toHaveFocus();
		expect(onOrderChange).toHaveBeenCalledTimes(2);
	});

	it('does nothing when a disabled move is clicked', async () => {
		const onOrderChange = jest.fn();

		render(
			<OrderableTable {...DEFAULT_PROPS} onOrderChange={onOrderChange} />
		);

		await userEvent.click(
			within(getRow('One')).getByRole('button', {name: 'actions'})
		);
		await userEvent.click(screen.getByRole('menuitem', {name: 'move-up'}));
		await userEvent.keyboard('{Escape}');

		expect(getRowNames()).toEqual(['One', 'Two']);
		expect(onOrderChange).not.toHaveBeenCalled();
	});

	it('shows the row actions before the moves', async () => {
		render(
			<OrderableTable
				{...DEFAULT_PROPS}
				actions={[{label: 'Remove', onClick: jest.fn()}]}
			/>
		);

		await userEvent.click(
			within(getRow('Two')).getByRole('button', {name: 'actions'})
		);

		expect(getMenuItems()).toEqual([
			'Remove',
			'move-to-top',
			'move-up',
			'move-down (disabled)',
			'move-to-bottom (disabled)',
		]);
	});

	it('shows no moves for items that cannot move', async () => {
		render(
			<OrderableTable
				{...DEFAULT_PROPS}
				actions={[{label: 'Remove', onClick: jest.fn()}]}
				isItemMovable={(item: IItem) => item.id === 'two'}
			/>
		);

		await userEvent.click(
			within(getRow('One')).getByRole('button', {name: 'actions'})
		);

		expect(
			screen.getAllByRole('menuitem').map((item) => item.textContent)
		).toEqual(['Remove']);
	});

	it('shows no menu when nothing can move and there are no actions', () => {
		render(<OrderableTable {...DEFAULT_PROPS} items={[TWO_ITEMS[0]]} />);

		expect(
			screen.queryByRole('button', {name: 'actions'})
		).not.toBeInTheDocument();
	});

	it('has no accessibility violations without search and header', async () => {
		const {container} = render(
			<OrderableTable
				{...DEFAULT_PROPS}
				showHeader={false}
				showSearch={false}
			/>
		);

		await checkAccessibility({bestPractices: true, context: container});
	});
});
