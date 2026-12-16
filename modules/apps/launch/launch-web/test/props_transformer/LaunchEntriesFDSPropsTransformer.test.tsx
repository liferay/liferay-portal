/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {screen, waitFor} from '@testing-library/react';
import fetchMock from 'jest-fetch-mock';

import '@testing-library/jest-dom';

import LaunchEntriesFDSPropsTransformer from '../../src/main/resources/META-INF/resources/js/props_transformer/LaunchEntriesFDSPropsTransformer';
import {LaunchEntry} from '../../src/main/resources/META-INF/resources/js/types/LaunchEntry';

const LAUNCH_ENTRY: LaunchEntry = {
	baseVersionKey: '1.0',
	className: 'com.liferay.journal.model.JournalArticle',
	classPK: 100,
	draftId: 200,
	id: 7,
	r_launchSetToLaunchEntries_l_launchSetId: 42,
};

function deleteLaunchEntry(loadData: () => void) {
	LaunchEntriesFDSPropsTransformer({
		additionalProps: {
			getLaunchEntrySummaryURL: 'http://localhost/summary',
			getLaunchEntryVersionsURL: 'http://localhost/versions',
			itemSelectedEventName: 'itemSelected',
			launchEntryManagers: [],
			launchSetId: 42,
			published: false,
			resolveLaunchEntryURL: 'http://localhost/resolve',
		},
		portletNamespace: '_namespace_',
	}).onActionDropdownItemClick({
		action: {data: {id: 'delete'}},
		itemData: LAUNCH_ENTRY,
		loadData,
	});
}

describe('LaunchEntriesFDSPropsTransformer', () => {
	describe('delete action', () => {
		it('removes the entry and reloads the list', async () => {
			const loadData = jest.fn();

			fetchMock.mockResponseOnce('', {status: 204});

			deleteLaunchEntry(loadData);

			await waitFor(() => expect(loadData).toHaveBeenCalled());

			const [url, init] = fetchMock.mock.calls[0];

			expect(url).toBe('/o/launch-entries/7');
			expect(init?.method).toBe('DELETE');
		});

		it('shows an error and keeps the list when the entry cannot be removed', async () => {
			const loadData = jest.fn();

			fetchMock.mockResponseOnce(JSON.stringify({}), {status: 500});

			deleteLaunchEntry(loadData);

			expect(
				await screen.findByText('unable-to-remove-a-launch-entry')
			).toBeInTheDocument();
			expect(loadData).not.toHaveBeenCalled();
		});
	});
});
