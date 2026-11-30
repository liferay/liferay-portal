/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {render, screen} from '@testing-library/react';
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
