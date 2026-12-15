/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {fireEvent, render, screen} from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import React from 'react';

import '@testing-library/jest-dom';

import OrderableListTypeTable from '../../components/ListTypeDefinition/OrderableListTypeTable';

const getListTypeEntry = (id: number, name: string): ListTypeEntry => ({
	externalReferenceCode: `erc-${id}`,
	id,
	key: `key${id}`,
	listTypeDefinitionId: 1,
	name,
	name_i18n: {en_US: name},
});

const LIST_TYPE_ENTRIES = [
	getListTypeEntry(101, 'High'),
	getListTypeEntry(102, 'Medium'),
	getListTypeEntry(103, 'Low'),
];

const fire = jest.fn();

const renderTable = ({
	listTypeEntries = LIST_TYPE_ENTRIES,
	onOrderChange = jest.fn(),
	readOnly = false,
} = {}) =>
	render(
		<OrderableListTypeTable
			listTypeDefinitionId={1}
			listTypeEntries={listTypeEntries}
			onOrderChange={onOrderChange}
			readOnly={readOnly}
		/>
	);

describe('OrderableListTypeTable', () => {
	beforeEach(() => {
		fire.mockClear();

		Liferay.Util.getOpener = () => ({Liferay: {fire}}) as unknown as Window;
	});

	it('reports the new order when an item is moved', () => {
		const onOrderChange = jest.fn();

		renderTable({onOrderChange});

		const handle = screen.getByRole('button', {name: 'drag-High'});

		fireEvent.keyDown(handle, {key: 'Enter'});
		fireEvent.keyDown(handle, {key: 'ArrowDown'});
		fireEvent.keyDown(handle, {key: 'Enter'});

		expect(onOrderChange).toHaveBeenCalledWith([
			LIST_TYPE_ENTRIES[1],
			LIST_TYPE_ENTRIES[0],
			LIST_TYPE_ENTRIES[2],
		]);
	});

	it('does not let a read only picklist be changed', () => {
		renderTable({readOnly: true});

		expect(screen.getAllByRole('link')).toHaveLength(3);
		expect(
			screen.queryByRole('button', {name: /^drag-/})
		).not.toBeInTheDocument();
		expect(
			screen.queryByRole('button', {name: 'add-item'})
		).not.toBeInTheDocument();
		expect(
			screen.queryByText(
				'arrange-the-items-in-the-order-you-want-the-new-order-is-saved-when-you-save-the-picklist'
			)
		).not.toBeInTheDocument();
	});

	it('lists the items in the given order with their key and external reference code', () => {
		renderTable();

		expect(
			screen.getAllByRole('link').map((link) => link.textContent)
		).toEqual(['High', 'Medium', 'Low']);
		expect(screen.getByText('key102')).toBeInTheDocument();
		expect(
			screen.getByText(
				'arrange-the-items-in-the-order-you-want-the-new-order-is-saved-when-you-save-the-picklist'
			)
		).toBeInTheDocument();
		expect(screen.getByText('erc-102')).toBeInTheDocument();
	});

	it('offers to add an item when the picklist has none', () => {
		renderTable({listTypeEntries: []});

		expect(screen.getByText('no-items')).toBeInTheDocument();
		expect(screen.getAllByRole('button', {name: 'add-item'})).toHaveLength(
			2
		);
	});

	it('opens the item when its name is clicked', async () => {
		renderTable();

		await userEvent.click(screen.getByRole('link', {name: 'Medium'}));

		expect(fire).toHaveBeenCalledWith(
			'openListTypeEntriesModal',
			expect.objectContaining({
				itemId: 102,
				itemKey: 'key102',
				modalType: 'edit',
				pickListId: 1,
			})
		);
	});

	it('opens the new item modal from the add button', async () => {
		renderTable();

		await userEvent.click(screen.getByRole('button', {name: 'add-item'}));

		expect(fire).toHaveBeenCalledWith(
			'openListTypeEntriesModal',
			expect.objectContaining({modalType: 'add', pickListId: 1})
		);
	});
});
