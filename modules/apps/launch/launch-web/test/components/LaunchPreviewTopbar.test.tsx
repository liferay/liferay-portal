/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {render, screen} from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import fetchMock from 'jest-fetch-mock';
import React from 'react';

import '@testing-library/jest-dom';

import LaunchPreviewTopbar from '../../src/main/resources/META-INF/resources/js/components/LaunchPreviewTopbar';

async function renderLaunchPreviewTopbar() {
	fetchMock.mockResponseOnce(
		JSON.stringify({id: 42, name: 'Halloween Campaign'})
	);

	render(<LaunchPreviewTopbar launchSetId={42} noLaunchURL="/no-launch" />);

	return screen.findByRole('button', {name: 'Halloween Campaign'});
}

describe('LaunchPreviewTopbar', () => {
	it('shows an error when the launch cannot be loaded', async () => {
		fetchMock.mockResponseOnce(JSON.stringify({}), {status: 500});

		render(
			<LaunchPreviewTopbar launchSetId={42} noLaunchURL="/no-launch" />
		);

		expect(
			await screen.findByText('unable-to-load-a-launch')
		).toBeInTheDocument();
	});

	it('lists the launches once the picker is opened for the first time', async () => {
		const picker = await renderLaunchPreviewTopbar();

		expect(fetchMock).toHaveBeenCalledTimes(1);

		fetchMock.mockResponseOnce(
			JSON.stringify({
				items: [
					{id: 42, name: 'Halloween Campaign'},
					{id: 43, name: 'Christmas Campaign'},
				],
			})
		);

		await userEvent.click(picker);

		expect(
			await screen.findByText('Christmas Campaign')
		).toBeInTheDocument();
		expect(fetchMock.mock.calls[1][0]).toBe('/o/launch-sets?pageSize=50');

		await userEvent.click(picker);
		await userEvent.click(picker);

		expect(fetchMock).toHaveBeenCalledTimes(2);
	});

	it('shows an error when the launches cannot be listed', async () => {
		const picker = await renderLaunchPreviewTopbar();

		fetchMock.mockResponseOnce(JSON.stringify({}), {status: 500});

		await userEvent.click(picker);

		expect(
			await screen.findByText('unable-to-list-launches')
		).toBeInTheDocument();
	});
});
