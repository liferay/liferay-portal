/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {ReactPortal} from '@liferay/frontend-js-react-web';
import {render, screen} from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import React from 'react';

import isInteractiveElementClick from '../../src/main/resources/META-INF/resources/utils/isInteractiveElementClick';

function Row({
	children,
	onSelect,
}: {
	children: React.ReactNode;
	onSelect: () => void;
}) {
	return (
		<div
			onClick={(event) => {
				if (!isInteractiveElementClick(event)) {
					onSelect();
				}
			}}
			role="row"
		>
			{children}
		</div>
	);
}

describe('isInteractiveElementClick', () => {
	it('selects the row when clicking on its content', async () => {
		const onSelect = jest.fn();

		render(
			<Row onSelect={onSelect}>
				<span>Content</span>
			</Row>
		);

		await userEvent.click(screen.getByText('Content'));

		expect(onSelect).toHaveBeenCalledTimes(1);
	});

	it('does not select the row when clicking a button in the row', async () => {
		const onSelect = jest.fn();

		render(
			<Row onSelect={onSelect}>
				<button type="button">Edit</button>
			</Row>
		);

		await userEvent.click(screen.getByRole('button', {name: 'Edit'}));

		expect(onSelect).not.toHaveBeenCalled();
	});

	it('does not select the row when clicking a menu item rendered in a portal', async () => {
		const onSelect = jest.fn();

		render(
			<Row onSelect={onSelect}>
				<ReactPortal role="menu">
					<button role="menuitem" type="button">
						Delete
					</button>
				</ReactPortal>
			</Row>
		);

		await userEvent.click(screen.getByRole('menuitem', {name: 'Delete'}));

		expect(onSelect).not.toHaveBeenCalled();
	});

	it('selects the row when an interactive element wraps the whole row', async () => {
		const onSelect = jest.fn();

		render(
			<div role="button">
				<Row onSelect={onSelect}>
					<span>Content</span>
				</Row>
			</div>
		);

		await userEvent.click(screen.getByText('Content'));

		expect(onSelect).toHaveBeenCalledTimes(1);
	});
});
