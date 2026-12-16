/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {act, render, screen, waitFor, within} from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import React from 'react';

import '@testing-library/jest-dom';

import PersonalMenuDropDown from '../../src/main/resources/META-INF/resources/personal_menu/PersonalMenuDropDown';

const mockLoadModule = jest.fn();

jest.mock('frontend-js-web', () => ({
	...jest.requireActual('frontend-js-web'),
	loadModule: (module: string) => mockLoadModule(module),
}));

const ITEMS = JSON.stringify([
	{
		items: [{href: '/my-profile', label: 'My Profile'}],
		label: 'Group Label',
		type: 'group',
	},
]);

const fetchMock = fetch as unknown as {
	mock: {calls: Array<unknown>};
	mockResponseOnce: (body: string | (() => Promise<string>)) => void;
};

function TestDropDown({
	name = 'Menu',
	showColorSchemeButton = false,
}: {
	name?: string;
	showColorSchemeButton?: boolean;
}) {
	return (
		<PersonalMenuDropDown
			itemsURL="/items-url"
			menuClassName="test-personal-menu"
			showColorSchemeButton={showColorSchemeButton}
			trigger={(triggerProps) => (
				<button {...triggerProps} type="button">
					{name}
				</button>
			)}
		/>
	);
}

async function waitForClayToMoveFocusIntoMenu() {
	await act(() => new Promise((resolve) => setTimeout(resolve, 50)));
}

describe('PersonalMenuDropDown', () => {
	beforeEach(() => {
		mockLoadModule.mockReset();

		// JSDOM has no layout, so Clay would find nothing focusable in the
		// menu. Report a parent like a browser does for a visible element.

		jest.spyOn(
			HTMLElement.prototype,
			'offsetParent',
			'get'
		).mockImplementation(function (this: HTMLElement) {
			return this.parentElement;
		});

		document.documentElement.dataset.colorScheme = 'light';
	});

	afterEach(() => {
		jest.restoreAllMocks();

		delete document.documentElement.dataset.colorScheme;
	});

	it('focuses the menu of the trigger that was opened when two menus are on the page', async () => {
		let releaseSecondItems: () => void = () => {};

		fetchMock.mockResponseOnce(ITEMS);
		fetchMock.mockResponseOnce(
			() =>
				new Promise((resolve) => {
					releaseSecondItems = () => resolve(ITEMS);
				})
		);

		render(
			<>
				<TestDropDown name="First" showColorSchemeButton />
				<TestDropDown name="Second" showColorSchemeButton />
			</>
		);

		const secondTrigger = screen.getByRole('button', {name: 'Second'});

		await userEvent.hover(screen.getByRole('button', {name: 'First'}));
		await userEvent.tab();
		await userEvent.tab();

		expect(secondTrigger).toHaveFocus();

		await userEvent.keyboard('{Enter}');

		const secondMenu = document.getElementById(
			secondTrigger.getAttribute('aria-controls')!
		)!;

		await waitForClayToMoveFocusIntoMenu();

		expect(within(secondMenu).getByRole('progressbar')).toBeInTheDocument();
		expect(secondTrigger).toHaveFocus();

		act(() => releaseSecondItems());

		await waitFor(() =>
			expect(within(secondMenu).getByRole('button')).toHaveFocus()
		);
	});

	it('loads the module of an item and calls it with its configuration when the item is clicked', async () => {
		const onClick = jest.fn();

		mockLoadModule.mockResolvedValue(onClick);

		fetchMock.mockResponseOnce(
			JSON.stringify([
				{
					items: [
						{
							jsOnClickConfig: {url: '/sign-out'},
							label: 'Sign Out',
							onClickESModule: 'sign-out-web/js/signOut',
						},
					],
					label: 'Group Label',
					type: 'group',
				},
			])
		);

		render(<TestDropDown />);

		await userEvent.click(screen.getByRole('button', {name: 'Menu'}));
		await userEvent.click(
			await screen.findByRole('menuitem', {name: 'Sign Out'})
		);

		await waitFor(() =>
			expect(onClick).toHaveBeenCalledWith({url: '/sign-out'})
		);

		expect(mockLoadModule).toHaveBeenCalledWith('sign-out-web/js/signOut');
	});

	it('requests the items once when the trigger is focused and hovered', async () => {
		fetchMock.mockResponseOnce(ITEMS);

		render(<TestDropDown />);

		const trigger = screen.getByRole('button', {name: 'Menu'});

		await userEvent.tab();
		await userEvent.hover(trigger);
		await userEvent.unhover(trigger);
		await userEvent.hover(trigger);

		expect(trigger).toHaveFocus();
		expect(fetchMock.mock.calls).toHaveLength(1);
	});

	it('keeps the focus on the trigger when the menu is opened with the mouse', async () => {
		fetchMock.mockResponseOnce(ITEMS);

		render(<TestDropDown showColorSchemeButton />);

		const trigger = screen.getByRole('button', {name: 'Menu'});

		await userEvent.hover(trigger);
		await waitFor(() => expect(fetchMock.mock.calls).toHaveLength(1));
		await userEvent.click(trigger);

		await screen.findByText('Group Label');

		await waitForClayToMoveFocusIntoMenu();

		expect(trigger).toHaveFocus();
	});

	it('names the first group when the color scheme button is not shown', async () => {
		fetchMock.mockResponseOnce(ITEMS);

		render(<TestDropDown />);

		await userEvent.click(screen.getByRole('button', {name: 'Menu'}));

		expect(
			await screen.findByRole('group', {name: 'Group Label'})
		).toBeInTheDocument();
	});
});
