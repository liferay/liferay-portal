/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {render, screen, within} from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import React from 'react';

import '@testing-library/jest-dom';

import FrontendDataSet from '../../../src/main/resources/META-INF/resources/FrontendDataSet';

const ITEMS = [
	{id: 1, link: {href: '#first', label: 'First Link'}, name: 'First'},
	{id: 2, link: {href: '#second', label: 'Second Link'}, name: 'Second'},
];

const VIEWS = [
	{
		contentRenderer: 'table',
		default: true,
		label: 'Table',
		name: 'table',
		schema: {
			fields: [
				{fieldName: 'name', label: 'Name'},
				{contentRenderer: 'link', fieldName: 'link', label: 'Link'},
			],
		},
	},
];

let fdsCount = 0;

function getRowCheckbox(name: string) {
	return within(screen.getByText(name).closest('tr')!).getByRole('checkbox');
}

describe('Table', () => {
	beforeEach(async () => {
		render(
			<FrontendDataSet
				id={`table-${++fdsCount}`}
				items={ITEMS}
				selectedItemsKey="id"
				selectionType="multiple"
				showPagination={false}
				views={VIEWS}
			/>
		);

		await screen.findByText('First');
	});

	it('selects the row when clicking on the row', async () => {
		await userEvent.click(screen.getByText('First'));

		expect(getRowCheckbox('First')).toBeChecked();
	});

	it('selects every row checked with its checkbox', async () => {
		await userEvent.click(getRowCheckbox('First'));
		await userEvent.click(getRowCheckbox('Second'));

		expect(getRowCheckbox('First')).toBeChecked();
		expect(getRowCheckbox('Second')).toBeChecked();
	});

	it('does not select the row when clicking a link in the row', async () => {
		await userEvent.click(screen.getByText('First Link'));

		expect(getRowCheckbox('First')).not.toBeChecked();
	});
});
