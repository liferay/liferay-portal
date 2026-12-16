/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import '@testing-library/jest-dom';
import {render, screen, waitFor} from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import fetchMock from 'jest-fetch-mock';
import React from 'react';

import LaunchEntryBaseVersionRenderer from '../../../src/main/resources/META-INF/resources/js/props_transformer/cell_renderers/LaunchEntryBaseVersionRenderer';

jest.mock('frontend-js-components-web', () => ({
	...jest.requireActual('frontend-js-components-web'),
	openModal: ({
		contentComponent,
	}: {
		contentComponent: (props: {closeModal: () => void}) => JSX.Element;
	}) => {
		const {render} = jest.requireActual('@testing-library/react');

		const {unmount} = render(
			contentComponent({closeModal: () => unmount()})
		);
	},
}));

const LAUNCH_ENTRY_VERSIONS = [
	{
		label: '1.0',
		modified: '2026-01-01T00:00:00Z',
		status: 0,
		userName: 'Test Test',
		versionKey: '1.0',
	},
	{
		label: '1.1',
		modified: '2026-02-01T00:00:00Z',
		status: 0,
		userName: 'Test Test',
		versionKey: '1.1',
	},
	{
		label: '1.2',
		modified: '2026-03-01T00:00:00Z',
		status: 0,
		userName: 'Test Test',
		versionKey: '1.2',
	},
];

let classPK = 3000;

function mockRequests({
	launchEntryVersions = LAUNCH_ENTRY_VERSIONS,
}: {launchEntryVersions?: typeof LAUNCH_ENTRY_VERSIONS} = {}) {
	fetchMock.mockResponse(async (request) => {
		if (request.url.includes('get_launch_entry_summary')) {
			return JSON.stringify({
				author: 'Test Test',
				editURL: null,
				modified: '2026-12-16T10:00:00Z',
				space: 'Guest',
				status: 0,
				title: 'Halloween Article',
				type: 'Web Content',
				version: '1.1',
			});
		}

		if (request.url.includes('get_launch_entry_versions')) {
			return JSON.stringify(launchEntryVersions);
		}

		return JSON.stringify({id: 1});
	});
}

async function openVersionModal({
	baseVersionKey = '1.1',
	loadData = jest.fn(),
}: {baseVersionKey?: string; loadData?: () => void} = {}) {
	classPK += 1;

	render(
		<LaunchEntryBaseVersionRenderer
			getLaunchEntrySummaryURL="http://localhost/get_launch_entry_summary"
			getLaunchEntryVersionsURL="http://localhost/get_launch_entry_versions"
			itemData={{
				baseVersionKey,
				className: 'com.liferay.journal.model.JournalArticle',
				classPK,
				draftId: 0,
				id: 7,
				r_launchSetToLaunchEntries_l_launchSetId: 42,
			}}
			loadData={loadData}
			portletNamespace="_portlet_"
			published={false}
		/>
	);

	await userEvent.click(await screen.findByRole('link', {name: '1.1'}));

	await screen.findByText('select-version');
}

function getPatchCalls() {
	return fetchMock.mock.calls.filter(
		([, init]) => (init as RequestInit | undefined)?.method === 'PATCH'
	);
}

describe('LaunchEntryBaseVersionRenderer', () => {
	afterEach(async () => {
		const cancelButton = screen.queryByRole('button', {name: 'cancel'});

		if (cancelButton) {
			await userEvent.click(cancelButton);
		}

		await waitFor(() =>
			expect(screen.queryByText('select-version')).not.toBeInTheDocument()
		);
	});

	it('lists the versions of the item with the base version selected', async () => {
		mockRequests();

		await openVersionModal();

		const radios = await screen.findAllByRole('radio');

		expect(radios).toHaveLength(3);
		expect(radios[0]).not.toBeChecked();
		expect(radios[1]).toBeChecked();
		expect(radios[2]).not.toBeChecked();
	});

	it('selects the first version when the base version is not in the list', async () => {
		mockRequests();

		await openVersionModal({baseVersionKey: '0.9'});

		const radios = await screen.findAllByRole('radio');

		expect(radios[0]).toBeChecked();
	});

	it('disables Add when the item has no versions', async () => {
		mockRequests({launchEntryVersions: []});

		await openVersionModal();

		expect(screen.queryAllByRole('radio')).toHaveLength(0);
		expect(screen.getByRole('button', {name: 'add'})).toBeDisabled();
	});

	it('changes the base version of the entry and reloads the list', async () => {
		mockRequests();

		const loadData = jest.fn();

		await openVersionModal({loadData});

		await userEvent.click((await screen.findAllByRole('radio'))[2]);
		await userEvent.click(screen.getByRole('button', {name: 'add'}));

		await waitFor(() => expect(loadData).toHaveBeenCalled());

		const [[url, init]] = getPatchCalls();

		expect(url).toBe('/o/launch-entries/7');
		expect(JSON.parse((init as RequestInit).body as string)).toEqual({
			baseVersionKey: '1.2',
			className: 'com.liferay.journal.model.JournalArticle',
			classPK,
			draftId: 0,
		});
	});

	it('keeps the base version when the modal is cancelled', async () => {
		mockRequests();

		const loadData = jest.fn();

		await openVersionModal({loadData});

		await userEvent.click(screen.getByRole('button', {name: 'cancel'}));

		await waitFor(() =>
			expect(screen.queryByText('select-version')).not.toBeInTheDocument()
		);

		expect(getPatchCalls()).toHaveLength(0);
		expect(loadData).not.toHaveBeenCalled();
	});
});
