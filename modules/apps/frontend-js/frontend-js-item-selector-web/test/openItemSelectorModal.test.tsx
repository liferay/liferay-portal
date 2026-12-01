/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import '@testing-library/jest-dom';
import {IView} from '@liferay/frontend-data-set-web';
import {act, screen, waitFor, within} from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import {fetch} from 'frontend-js-web';

import openItemSelectorModal from '../src/main/resources/META-INF/resources/item_selector/openItemSelectorModal';

type TestItem = {
	itemId: number;
	name: string;
};

jest.mock('frontend-js-web', () => ({
	...(jest.requireActual('frontend-js-web') as any),
	fetch: jest.fn(),
}));

const mockedFetch = fetch as jest.Mock;

describe('openItemSelectorModal', () => {
	let root: {unmount?: () => void} | undefined;

	async function openModal(
		onClose: () => void,
		onItemsChange: (items: TestItem[]) => void = () => {}
	) {
		root = openItemSelectorModal<TestItem>({
			apiURL: `${location.origin}/o/headless-delivery/v1.0/test-api-url`,
			fdsProps: {
				id: 'openItemSelectorModal-test',
				pagination: {
					deltas: [{label: 20}],
					initialDelta: 20,
				},
				views: [
					{
						contentRenderer: 'cards',
						label: 'Cards',
						name: 'cards',
						schema: {
							description: 'description',
							title: 'name',
						},
						thumbnail: 'cards2',
					} as IView,
				],
			},
			itemTypeLabel: 'Item',
			items: [],
			locator: {
				id: 'itemId',
				label: 'name',
				value: 'itemId',
			},
			onClose,
			onItemsChange,
		}) as {unmount?: () => void};

		const dialog = await screen.findByRole('dialog');

		await within(dialog).findByRole('radio');

		return dialog;
	}

	beforeAll(() => {
		Object.assign(Liferay.ThemeDisplay, {
			isImpersonated: () => false,
		});
	});

	beforeEach(() => {
		mockedFetch.mockImplementation(() =>
			Promise.resolve({
				json: () =>
					Promise.resolve({
						items: [{itemId: 1, name: 'Item Name'}],
						lastPage: 1,
						page: 1,
						totalCount: 1,
					}),
				ok: true,
			})
		);
	});

	afterEach(() => {
		root?.unmount?.();
		root = undefined;

		document.body.innerHTML = '';
	});

	afterAll(() => {
		Object.assign(Liferay.ThemeDisplay, {
			isImpersonated: undefined,
		});
	});

	it('calls onClose when the modal is canceled', async () => {
		const user = userEvent.setup();

		const onClose = jest.fn();

		const dialog = await openModal(onClose);

		expect(onClose).not.toHaveBeenCalled();

		await user.click(within(dialog).getByRole('button', {name: 'cancel'}));

		await waitFor(() => {
			expect(onClose).toHaveBeenCalledTimes(1);
		});
	});

	it('calls onClose after onItemsChange when an item is selected', async () => {
		const user = userEvent.setup();

		const onClose = jest.fn();
		const onItemsChange = jest.fn();

		const dialog = await openModal(onClose, onItemsChange);

		await user.click(within(dialog).getByRole('radio'));

		await user.click(within(dialog).getByRole('button', {name: 'select'}));

		await waitFor(() => {
			expect(onClose).toHaveBeenCalledTimes(1);
		});

		expect(onItemsChange).toHaveBeenCalledWith([
			expect.objectContaining({itemId: 1}),
		]);
		expect(onItemsChange.mock.invocationCallOrder[0]).toBeLessThan(
			onClose.mock.invocationCallOrder[0]
		);
	});

	it('calls onClose when the modal is destroyed while open', async () => {
		const onClose = jest.fn();

		await openModal(onClose);

		act(() => {
			root?.unmount?.();
		});

		expect(onClose).toHaveBeenCalledTimes(1);
	});
});
