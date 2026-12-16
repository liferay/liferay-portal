/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {act, renderHook, waitFor} from '@testing-library/react';
import fetchMock from 'jest-fetch-mock';

import useLaunchEntrySummary from '../../src/main/resources/META-INF/resources/js/hooks/useLaunchEntrySummary';
import {LaunchEntry} from '../../src/main/resources/META-INF/resources/js/types/LaunchEntry';

const RESOURCE_URL = 'http://localhost/get_launch_entry_summary';

const SUMMARY = {
	author: 'Test Test',
	editURL: null,
	modified: '2026-12-16T10:00:00Z',
	space: 'Guest',
	status: 2,
	title: 'Halloween Article',
	type: 'Web Content',
	version: '1.1',
};

let classPK = 1000;

function getLaunchEntry(): LaunchEntry {
	classPK += 1;

	return {
		baseVersionKey: '1.0',
		className: 'com.liferay.journal.model.JournalArticle',
		classPK,
		draftId: 2001,
		id: 1,
		r_launchSetToLaunchEntries_l_launchSetId: 42,
		versionKey: '1.1',
	};
}

function renderSummary(launchEntry: LaunchEntry) {
	return renderHook(() =>
		useLaunchEntrySummary(launchEntry, '_portlet_', RESOURCE_URL)
	);
}

describe('useLaunchEntrySummary', () => {
	it('loads the summary of the launch entry', async () => {
		const launchEntry = getLaunchEntry();

		fetchMock.mockResponseOnce(JSON.stringify(SUMMARY));

		const {result} = renderSummary(launchEntry);

		expect(result.current).toBeNull();

		await waitFor(() => expect(result.current).toEqual(SUMMARY));

		const url = new URL(fetchMock.mock.calls[0][0] as string);

		expect(Object.fromEntries(url.searchParams)).toEqual({
			_portlet_className: launchEntry.className,
			_portlet_classPK: String(launchEntry.classPK),
			_portlet_draftId: '2001',
			_portlet_launchSetId: '42',
			_portlet_redirect: window.location.href,
			_portlet_versionKey: '1.1',
		});
	});

	it('requests the summary once for every cell of the same launch entry', async () => {
		const launchEntry = getLaunchEntry();

		fetchMock.mockResponseOnce(JSON.stringify(SUMMARY));

		const {result: titleCell} = renderSummary(launchEntry);
		const {result: statusCell} = renderSummary(launchEntry);

		await waitFor(() => expect(titleCell.current).toEqual(SUMMARY));
		await waitFor(() => expect(statusCell.current).toEqual(SUMMARY));

		expect(fetchMock).toHaveBeenCalledTimes(1);
	});

	it('requests the summary again after a failed request', async () => {
		const launchEntry = getLaunchEntry();

		fetchMock.mockResponseOnce('', {status: 500});

		const {result: failedCell} = renderSummary(launchEntry);

		await waitFor(() => expect(fetchMock).toHaveBeenCalledTimes(1));

		await act(async () => {});

		expect(failedCell.current).toBeNull();

		fetchMock.mockResponseOnce(JSON.stringify(SUMMARY));

		const {result} = renderSummary(launchEntry);

		await waitFor(() => expect(result.current).toEqual(SUMMARY));

		expect(fetchMock).toHaveBeenCalledTimes(2);
	});
});
