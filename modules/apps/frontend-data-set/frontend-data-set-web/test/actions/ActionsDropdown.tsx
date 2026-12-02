/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {render, screen} from '@testing-library/react';
import React from 'react';

import '@testing-library/jest-dom';

import {IItemsActions} from '../../src/main/resources/META-INF/resources';
import FrontendDataSetContext from '../../src/main/resources/META-INF/resources/FrontendDataSetContext';
import ActionsDropdown from '../../src/main/resources/META-INF/resources/actions/ActionsDropdown';

const testActions: IItemsActions[] = [
	{
		href: '/edit/{id}',
		label: 'Edit',
		target: 'link',
	},
	{
		href: '/view/{id}',
		label: 'View',
		target: 'link',
	},
];

const renderActionsDropdown = (
	getItemActionsHelpText?: (itemData: any) => string | undefined
) =>
	render(
		<FrontendDataSetContext.Provider
			value={{getItemActionsHelpText} as any}
		>
			<ActionsDropdown
				actions={testActions}
				itemData={{id: 1, title: 'Item 1'}}
				itemId={1}
				loading={false}
				menuActive
				onClick={jest.fn()}
				setLoading={jest.fn()}
			/>
		</FrontendDataSetContext.Provider>
	);

describe('ActionsDropdown', () => {
	it('displays the help text of the item above the actions', () => {
		renderActionsDropdown((itemData) => `Help text for ${itemData.title}`);

		expect(screen.getByRole('alert')).toHaveTextContent(
			'Help text for Item 1'
		);

		expect(
			screen.getByRole('menuitem', {name: 'Edit'})
		).toBeInTheDocument();
	});

	it('displays no help text when the item has none', () => {
		renderActionsDropdown(() => undefined);

		expect(screen.queryByRole('alert')).not.toBeInTheDocument();

		expect(
			screen.getByRole('menuitem', {name: 'Edit'})
		).toBeInTheDocument();
	});
});
