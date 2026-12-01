/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {render, screen} from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import React from 'react';

import '@testing-library/jest-dom';

// eslint-disable-next-line @liferay/portal/no-cross-module-deep-import
import {checkAccessibility} from '@liferay/layout-js-components-web/test/__lib__/index';

import OrderableTable from '../../src/main/resources/META-INF/resources/js/components/OrderableTable';

const DEFAULT_PROPS = {
	fields: [{label: 'Name', name: 'label'}],
	items: [
		{externalReferenceCode: 'one', label: 'One'},
		{externalReferenceCode: 'two', label: 'Two'},
	],
	noItemsButtonLabel: 'New',
	noItemsDescription: 'No items yet.',
	noItemsTitle: 'No Items',
	onOrderChange: jest.fn(),
};

const THREE_ITEMS = [
	{externalReferenceCode: 'one', label: 'One'},
	{externalReferenceCode: 'two', label: 'Two'},
	{externalReferenceCode: 'three', label: 'Three'},
];

// Each row's drag handle is named after its item

const getRowNames = () =>
	screen
		.getAllByRole('button', {name: /^drag-/})
		.map((button) => button.getAttribute('aria-label')!.slice(5));

const getRow = (name: string) =>
	screen.getAllByRole('row').find((row) => row.textContent?.includes(name))!;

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
		expect(onOrderChange).toHaveBeenCalledWith({order: 'two,one,three'});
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
		expect(onOrderChange).toHaveBeenCalledWith({order: 'one,two,three'});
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
		screen.getAllByRole('row').forEach((row) => {
			expect(row).not.toHaveClass('drop-top');
			expect(row).not.toHaveClass('drop-bottom');
		});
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
		screen.getAllByRole('row').forEach((row) => {
			expect(row).not.toHaveClass('drop-top');
			expect(row).not.toHaveClass('drop-bottom');
		});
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
