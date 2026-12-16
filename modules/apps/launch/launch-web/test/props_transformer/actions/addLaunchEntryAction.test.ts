/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {screen, waitFor} from '@testing-library/react';
import {openSelectionModal} from 'frontend-js-components-web';
import fetchMock from 'jest-fetch-mock';

import '@testing-library/jest-dom';

import addLaunchEntryAction from '../../../src/main/resources/META-INF/resources/js/props_transformer/actions/addLaunchEntryAction';

jest.mock('frontend-js-components-web', () => ({
	...jest.requireActual('frontend-js-components-web'),
	openSelectionModal: jest.fn(),
}));

const CLASS_NAME = 'com.liferay.journal.model.JournalArticle';

function openItemSelector(onAdd = jest.fn()) {
	addLaunchEntryAction({
		itemSelectedEventName: '_portlet_selectItem',
		launchEntryManager: {
			className: CLASS_NAME,
			itemSelectorURL: '/item_selector',
			label: 'Web Content',
		},
		launchSetId: 42,
		onAdd,
		portletNamespace: '_portlet_',
		resolveLaunchEntryURL: 'http://localhost/resolve_launch_entry',
	});

	return {onAdd};
}

function selectItem() {
	const {onSelect} = (openSelectionModal as jest.Mock).mock.calls.at(-1)[0];

	onSelect({value: JSON.stringify({articleId: 'ABC'})});
}

describe('addLaunchEntryAction', () => {
	beforeEach(() => {
		jest.clearAllMocks();
	});

	it('opens the item selector of the launch entry manager', () => {
		openItemSelector();

		expect(openSelectionModal).toHaveBeenCalledWith(
			expect.objectContaining({
				selectEventName: '_portlet_selectItem',
				title: 'Web Content',
				url: '/item_selector',
			})
		);
	});

	it('adds the selected item to the launch', async () => {
		const {onAdd} = openItemSelector();

		fetchMock.mockResponses(
			JSON.stringify({baseVersionKey: '1.0', classPK: 1001}),
			JSON.stringify({items: []}),
			JSON.stringify({id: 1})
		);

		selectItem();

		await waitFor(() => expect(onAdd).toHaveBeenCalled());

		const resolveURL = new URL(fetchMock.mock.calls[0][0] as string);

		expect(resolveURL.searchParams.get('_portlet_className')).toBe(
			CLASS_NAME
		);
		expect(
			JSON.parse(
				resolveURL.searchParams.get('_portlet_selectedItemData')!
			)
		).toEqual({
			articleId: 'ABC',
			value: JSON.stringify({articleId: 'ABC'}),
		});

		expect(decodeURIComponent(fetchMock.mock.calls[1][0] as string)).toBe(
			`/o/launch-entries?filter=className eq '${CLASS_NAME}' and classPK eq 1001 and r_launchSetToLaunchEntries_l_launchSetId eq '42'`
		);

		const [url, init] = fetchMock.mock.calls[2];

		expect(url).toBe('/o/launch-entries');
		expect(init?.method).toBe('POST');
		expect(JSON.parse(init?.body as string)).toEqual({
			baseVersionKey: '1.0',
			className: CLASS_NAME,
			classPK: 1001,
			r_launchSetToLaunchEntries_l_launchSetId: 42,
		});
	});

	it('does not add an item that is already in the launch', async () => {
		const {onAdd} = openItemSelector();

		fetchMock.mockResponses(
			JSON.stringify({baseVersionKey: '1.0', classPK: 1001}),
			JSON.stringify({items: [{id: 7}]})
		);

		selectItem();

		expect(
			await screen.findByText('this-item-is-already-in-the-launch')
		).toBeInTheDocument();
		expect(fetchMock).toHaveBeenCalledTimes(2);
		expect(onAdd).not.toHaveBeenCalled();
	});

	it('shows an error when the item does not support launches', async () => {
		const {onAdd} = openItemSelector();

		fetchMock.mockResponseOnce(
			JSON.stringify({baseVersionKey: '', classPK: 0})
		);

		selectItem();

		expect(
			await screen.findByText('this-item-does-not-support-launches')
		).toBeInTheDocument();
		expect(onAdd).not.toHaveBeenCalled();
	});

	it('shows an error when the selected item cannot be read', async () => {
		const {onAdd} = openItemSelector();

		fetchMock.mockResponseOnce('', {status: 500});

		selectItem();

		expect(
			await screen.findByText('unable-to-read-the-selected-item')
		).toBeInTheDocument();
		expect(onAdd).not.toHaveBeenCalled();
	});
});
