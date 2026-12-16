/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {act, screen, waitFor} from '@testing-library/react';
import fetchMock from 'jest-fetch-mock';

import '@testing-library/jest-dom';

import openAddToLaunchModal from '../../../src/main/resources/META-INF/resources/js/components/add_to_launch/openAddToLaunchModal';
import {Launch} from '../../../src/main/resources/META-INF/resources/js/services/launches';

const mockOpenItemSelectorModal = jest.fn();

jest.mock('@liferay/frontend-js-item-selector-web', () => ({
	openItemSelectorModal: (props: unknown) => mockOpenItemSelectorModal(props),
}));

const ASSET = {
	className: 'com.liferay.journal.model.JournalArticle',
	classPK: 1001,
	classVersion: '1.0',
};

const LAUNCH: Launch = {
	id: 42,
	name: 'Halloween Campaign',
	status: {code: 2},
};

function getLaunchItemSelectorProps() {
	return mockOpenItemSelectorModal.mock.calls.at(-1)[0];
}

function mockLaunchEntries(launchSetIds: number[]) {
	fetchMock.mockResponseOnce(
		JSON.stringify({
			items: launchSetIds.map((launchSetId) => ({
				r_launchSetToLaunchEntries_l_launchSetId: launchSetId,
			})),
		})
	);
}

async function openLaunchItemSelector() {
	const calls = mockOpenItemSelectorModal.mock.calls.length;

	const result = openAddToLaunchModal(ASSET);

	await waitFor(() =>
		expect(mockOpenItemSelectorModal).toHaveBeenCalledTimes(calls + 1)
	);

	return {result};
}

async function closeLaunchItemSelector() {
	await act(async () => {
		getLaunchItemSelectorProps().onClose();
	});
}

async function confirmLaunch(launch: Launch) {
	await act(async () => {
		getLaunchItemSelectorProps().onItemsChange([launch]);
		getLaunchItemSelectorProps().onClose();
	});
}

describe('openAddToLaunchModal', () => {
	beforeEach(() => {
		jest.clearAllMocks();

		fetchMock.resetMocks();
	});

	afterEach(async () => {
		if (mockOpenItemSelectorModal.mock.calls.length) {
			await closeLaunchItemSelector();
		}
	});

	it('opens the Launch selector without the launches that already contain the asset', async () => {
		mockLaunchEntries([7, 8]);

		await openLaunchItemSelector();

		expect(decodeURIComponent(fetchMock.mock.calls[0][0] as string)).toBe(
			"/o/launch-entries?filter=className eq 'com.liferay.journal.model.JournalArticle' and classPK eq 1001&pageSize=-1"
		);
		expect(decodeURIComponent(getLaunchItemSelectorProps().apiURL)).toBe(
			"/o/launch-sets?filter=status in (2, 7) and not (id in ('7', '8'))"
		);
	});

	it('adds the asset to the selected launch and resolves with the launch and its entry', async () => {
		mockLaunchEntries([]);

		const {result} = await openLaunchItemSelector();

		fetchMock.mockResponseOnce(JSON.stringify({id: 1}));

		await confirmLaunch(LAUNCH);

		await expect(result).resolves.toEqual({
			launch: LAUNCH,
			launchEntry: {id: 1},
		});

		const [url, init] = fetchMock.mock.calls[1];

		expect(url).toBe('/o/launch-entries');
		expect(init?.method).toBe('POST');
		expect(JSON.parse(init?.body as string)).toEqual({
			baseVersionKey: '1.0',
			className: ASSET.className,
			classPK: ASSET.classPK,
			r_launchSetToLaunchEntries_l_launchSetId: 42,
		});
		expect(
			await screen.findByText('the-item-was-added-to-x')
		).toBeInTheDocument();
	});

	it('resolves null when the Launch selector is closed without a selection', async () => {
		mockLaunchEntries([]);

		const {result} = await openLaunchItemSelector();

		await closeLaunchItemSelector();

		await expect(result).resolves.toBeNull();
		expect(fetchMock).toHaveBeenCalledTimes(1);
	});

	it('shows an error and resolves null when the asset cannot be added', async () => {
		mockLaunchEntries([]);

		const {result} = await openLaunchItemSelector();

		fetchMock.mockResponseOnce(JSON.stringify({title: 'unable-to-add'}), {
			status: 400,
		});

		await confirmLaunch(LAUNCH);

		await expect(result).resolves.toBeNull();
		expect(await screen.findByText('unable-to-add')).toBeInTheDocument();
	});

	it('shows an error and resolves null when the launch entries cannot be loaded', async () => {
		fetchMock.mockResponseOnce('', {status: 500});

		await act(async () => {
			await expect(openAddToLaunchModal(ASSET)).resolves.toBeNull();
		});

		expect(mockOpenItemSelectorModal).not.toHaveBeenCalled();
		expect(
			await screen.findByText('unable-to-list-launch-entries')
		).toBeInTheDocument();
	});

	it('resolves null for another call until the current one ends', async () => {
		mockLaunchEntries([]);

		const {result} = await openLaunchItemSelector();

		await expect(openAddToLaunchModal(ASSET)).resolves.toBeNull();
		expect(mockOpenItemSelectorModal).toHaveBeenCalledTimes(1);
		expect(fetchMock).toHaveBeenCalledTimes(1);

		await closeLaunchItemSelector();

		await result;

		mockLaunchEntries([]);

		await openLaunchItemSelector();

		expect(mockOpenItemSelectorModal).toHaveBeenCalledTimes(2);
	});
});
