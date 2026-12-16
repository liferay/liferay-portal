/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {render, screen, waitFor} from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import fetchMock from 'jest-fetch-mock';
import React from 'react';

import '@testing-library/jest-dom';

import NewLaunchModal from '../../../src/main/resources/META-INF/resources/js/components/modals/NewLaunchModal';

const VIEW_LAUNCH_URL =
	'http://localhost/launches?_portlet_launchSetId={id}&_portlet_launchSetName={name}';

async function renderNewLaunchModal() {
	render(
		<NewLaunchModal
			closeModal={jest.fn()}
			viewLaunchURL={VIEW_LAUNCH_URL}
		/>
	);

	await screen.findByLabelText('name');
}

async function fillLaunch() {
	await userEvent.type(screen.getByLabelText('name'), 'Halloween Campaign');
	await userEvent.type(screen.getByLabelText('description'), 'Pumpkins');
}

describe('NewLaunchModal', () => {
	const {location} = window;

	beforeAll(() => {
		delete (window as any).location;

		(window as any).location = {...location, href: ''};
	});

	afterAll(() => {
		(window as any).location = location;
	});

	it('enables Save only once a name is set', async () => {
		await renderNewLaunchModal();

		expect(screen.getByRole('button', {name: 'save'})).toBeDisabled();

		await userEvent.type(
			screen.getByLabelText('name'),
			'Halloween Campaign'
		);

		expect(screen.getByRole('button', {name: 'save'})).toBeEnabled();
	});

	it('creates a draft launch and opens it', async () => {
		await renderNewLaunchModal();

		await fillLaunch();

		fetchMock.mockResponseOnce(
			JSON.stringify({id: 42, name: 'Halloween Campaign'})
		);

		await userEvent.click(screen.getByRole('button', {name: 'save'}));

		await waitFor(() =>
			expect(window.location.href).toBe(
				'http://localhost/launches?_portlet_launchSetId=42&_portlet_launchSetName=Halloween+Campaign'
			)
		);

		const [url, init] = fetchMock.mock.calls[0];

		expect(url).toBe('/o/launch-sets');
		expect(init?.method).toBe('POST');
		expect(JSON.parse(init?.body as string)).toEqual({
			description: 'Pumpkins',
			name: 'Halloween Campaign',
			status: {code: 2},
		});
	});

	it('shows an error when the launch cannot be created', async () => {
		await renderNewLaunchModal();

		await fillLaunch();

		fetchMock.mockResponseOnce(JSON.stringify({}), {status: 500});

		await userEvent.click(screen.getByRole('button', {name: 'save'}));

		expect(
			await screen.findByText('unable-to-create-a-launch')
		).toBeInTheDocument();
	});
});
