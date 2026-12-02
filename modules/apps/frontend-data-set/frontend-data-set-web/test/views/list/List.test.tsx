/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {render, screen, within} from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import React from 'react';

import '@testing-library/jest-dom';

import FrontendDataSet from '../../../src/main/resources/META-INF/resources/FrontendDataSet';

const CUSTOM_RENDERERS = {
	listSection: [
		{
			component: ({value}: {value: string}) => (
				<a href="#title">{value}</a>
			),
			name: 'titleLink',
			type: 'internal' as const,
		},
	],
};

const ITEMS = [
	{description: 'First Description', id: 1, title: 'First'},
	{description: 'Second Description', id: 2, title: 'Second'},
];

const VIEWS = [
	{
		contentRenderer: 'list',
		default: true,
		label: 'List',
		name: 'list',
		schema: {
			description: 'description',
			title: 'title',
			titleRendererName: 'titleLink',
		},
	},
];

let fdsCount = 0;

function getItemCheckbox(name: string) {
	return within(screen.getByText(name).closest('li')!).getByRole('checkbox');
}

describe('List', () => {
	beforeEach(async () => {
		render(
			<FrontendDataSet
				customRenderers={CUSTOM_RENDERERS}
				id={`list-${++fdsCount}`}
				items={ITEMS}
				selectedItemsKey="id"
				selectionType="multiple"
				showPagination={false}
				views={VIEWS}
			/>
		);

		await screen.findByText('First');
	});

	it('selects the item when clicking on the item', async () => {
		await userEvent.click(screen.getByText('First Description'));

		expect(getItemCheckbox('First')).toBeChecked();
	});

	it('does not select the item when clicking a link in the item', async () => {
		await userEvent.click(screen.getByText('First'));

		expect(getItemCheckbox('First')).not.toBeChecked();
	});
});
