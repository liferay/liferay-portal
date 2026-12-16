/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {render, screen, waitFor} from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import fetchMock from 'jest-fetch-mock';
import React from 'react';

import '@testing-library/jest-dom';

import LaunchDetailsForm from '../../src/main/resources/META-INF/resources/js/components/LaunchDetailsForm';

async function renderLaunchDetailsForm() {
	fetchMock.mockResponseOnce(
		JSON.stringify({
			description: 'Pumpkins',
			id: 42,
			name: 'Halloween Campaign',
		})
	);

	render(<LaunchDetailsForm launchSetId={42} portletNamespace="_portlet_" />);

	await screen.findByDisplayValue('Halloween Campaign');
}

describe('LaunchDetailsForm', () => {
	const {location} = window;

	beforeAll(() => {
		delete (window as any).location;

		(window as any).location = {
			...location,
			href: 'http://localhost/launch?_portlet_launchSetId=42',
		};
	});

	afterAll(() => {
		(window as any).location = location;
	});

	it('loads the launch into the form', async () => {
		await renderLaunchDetailsForm();

		expect(fetchMock.mock.calls[0][0]).toBe('/o/launch-sets/42');
		expect(fetchMock.mock.calls[0][1]?.signal).toBeInstanceOf(AbortSignal);
		expect(screen.getByLabelText(/name/)).toHaveValue('Halloween Campaign');
		expect(screen.getByLabelText('description')).toHaveValue('Pumpkins');
	});

	it('shows an error when the launch cannot be loaded', async () => {
		fetchMock.mockResponseOnce(JSON.stringify({}), {status: 500});

		render(
			<LaunchDetailsForm launchSetId={42} portletNamespace="_portlet_" />
		);

		expect(
			await screen.findByText('unable-to-load-a-launch')
		).toBeInTheDocument();
	});

	it('saves the launch and reloads the page with the new name', async () => {
		await renderLaunchDetailsForm();

		await userEvent.clear(screen.getByLabelText(/name/));
		await userEvent.type(screen.getByLabelText(/name/), 'Christmas');

		fetchMock.mockResponseOnce(JSON.stringify({id: 42, name: 'Christmas'}));

		await userEvent.click(screen.getByRole('button', {name: 'save'}));

		expect(
			await screen.findByText('the-launch-was-saved-successfully')
		).toBeInTheDocument();

		await waitFor(() =>
			expect(window.location.href).toBe(
				'http://localhost/launch?_portlet_launchSetId=42&_portlet_launchSetName=Christmas'
			)
		);

		const [url, init] = fetchMock.mock.calls[1];

		expect(url).toBe('/o/launch-sets/42');
		expect(init?.method).toBe('PATCH');
		expect(JSON.parse(init?.body as string)).toEqual({
			description: 'Pumpkins',
			name: 'Christmas',
		});
	});

	it('shows the error message of the server when the launch cannot be saved', async () => {
		await renderLaunchDetailsForm();

		fetchMock.mockResponseOnce(
			JSON.stringify({title: 'The name is already in use.'}),
			{status: 400}
		);

		await userEvent.click(screen.getByRole('button', {name: 'save'}));

		expect(
			await screen.findByText('The name is already in use.')
		).toBeInTheDocument();
	});

	it('shows an error when the launch cannot be saved', async () => {
		await renderLaunchDetailsForm();

		fetchMock.mockResponseOnce(JSON.stringify({}), {status: 500});

		await userEvent.click(screen.getByRole('button', {name: 'save'}));

		expect(
			await screen.findByText('unable-to-save-a-launch')
		).toBeInTheDocument();
	});
});
