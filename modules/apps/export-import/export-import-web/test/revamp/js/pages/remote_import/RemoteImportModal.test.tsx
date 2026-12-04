/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

// eslint-disable-next-line @liferay/portal/no-cross-module-deep-import
import {checkAccessibility} from '@liferay/layout-js-components-web/test/__lib__/index';
import {render, screen, within} from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import fetch from 'jest-fetch-mock';
import React from 'react';

import '@testing-library/jest-dom';

import RemoteImportModal from '../../../../../src/main/resources/META-INF/resources/revamp/js/pages/remote_import/RemoteImportModal';

const REMOTE_INSTANCES = [
	{id: 1, name: 'Production'},
	{id: 2, name: 'UAT'},
];

type MockResponse = {body: string; init?: {status: number}};

function mockFetch({
	remoteImportProcessResponses = [],
	remoteInstances = REMOTE_INSTANCES,
	remoteInstancesResponse,
}: {
	remoteImportProcessResponses?: MockResponse[];
	remoteInstances?: typeof REMOTE_INSTANCES;
	remoteInstancesResponse?: MockResponse;
} = {}) {
	fetch.mockResponse(async (request) => {
		if (request.url.includes('/o/remote-instances')) {
			if (remoteInstancesResponse) {
				return {
					body: remoteInstancesResponse.body,
					...remoteInstancesResponse.init,
				};
			}

			return {
				body: JSON.stringify({
					items: remoteInstances,
					lastPage: 1,
					page: 1,
					totalCount: remoteInstances.length,
				}),
				headers: {'Content-Type': 'application/json'},
			};
		}

		const response = remoteImportProcessResponses.shift();

		if (!response) {
			throw new Error(`Unexpected request to ${request.url}`);
		}

		return {body: response.body, ...response.init};
	});
}

function renderModal() {
	const closeModal = jest.fn();

	const {container} = render(
		<RemoteImportModal closeModal={closeModal} exportProcessId={99} />
	);

	return {closeModal, container};
}

async function selectRemoteEnvironment(name: string) {
	await userEvent.click(await screen.findByLabelText(/^remote-environments/));

	await userEvent.click(
		await screen.findByRole('option', {name}, {timeout: 2000})
	);
}

function getRemoteImportProcessRequestBodies() {
	return fetch.mock.calls
		.filter(([input]) =>
			String(
				typeof input === 'string' || input instanceof URL
					? input
					: input?.url
			).includes('/o/remote-import-processes')
		)
		.map(([, init]) => JSON.parse(String(init?.body)));
}

describe('RemoteImportModal', () => {
	const {ResizeObserver: ResizeObserverOriginal} = window;

	beforeAll(() => {
		window.ResizeObserver = jest.fn().mockImplementation(() => ({
			disconnect: jest.fn(),
			observe: jest.fn(),
			unobserve: jest.fn(),
		}));
	});

	afterAll(() => {
		window.ResizeObserver = ResizeObserverOriginal;
	});

	beforeEach(() => {
		jest.clearAllMocks();
	});

	it('has no accessibility violations', async () => {
		mockFetch();

		const {container} = renderModal();

		await screen.findByLabelText(/^remote-environments/);

		await checkAccessibility({bestPractices: true, context: container});
	});

	it('explains when there are no remote environments', async () => {
		mockFetch({remoteInstances: []});

		renderModal();

		expect(
			await screen.findByText('no-remote-environments-have-been-added')
		).toBeInTheDocument();
		expect(
			screen.queryByLabelText(/^remote-environments/)
		).not.toBeInTheDocument();
		expect(screen.getByRole('button', {name: 'execute'})).toBeDisabled();
	});

	it('shows the error when the remote environments cannot be loaded', async () => {
		mockFetch({
			remoteInstancesResponse: {
				body: JSON.stringify({title: 'Forbidden'}),
				init: {status: 403},
			},
		});

		renderModal();

		expect(await screen.findByRole('alert')).toHaveTextContent('Forbidden');
		expect(
			screen.queryByText('no-remote-environments-have-been-added')
		).not.toBeInTheDocument();
		expect(
			screen.queryByLabelText(/^remote-environments/)
		).not.toBeInTheDocument();
	});

	it('requires at least one remote environment', async () => {
		mockFetch();

		renderModal();

		expect(screen.getByRole('button', {name: 'execute'})).toBeDisabled();

		await selectRemoteEnvironment('UAT');

		expect(screen.getByRole('button', {name: 'execute'})).toBeEnabled();
	});

	it('sends the export once to the selected remote environment', async () => {
		mockFetch({
			remoteImportProcessResponses: [{body: JSON.stringify({id: 7})}],
		});

		const {closeModal} = renderModal();

		await selectRemoteEnvironment('UAT');
		await selectRemoteEnvironment('UAT');

		await userEvent.click(screen.getByRole('button', {name: 'execute'}));

		expect(closeModal).toHaveBeenCalled();
		expect(getRemoteImportProcessRequestBodies()).toEqual([
			{
				exportProcessId: 99,
				r_remoteInstanceToRemoteImportProcesses_c_remoteInstanceId: 2,
			},
		]);
		expect(Liferay.Util.openToast).toHaveBeenCalledTimes(1);
		expect(Liferay.Util.openToast).toHaveBeenCalledWith({
			message:
				'the-remote-import-was-requested.-you-will-be-notified-when-it-starts-and-when-it-finishes',
			type: 'success',
		});
	});

	it('sends the export to every selected remote environment', async () => {
		mockFetch({
			remoteImportProcessResponses: [
				{body: JSON.stringify({id: 7})},
				{body: JSON.stringify({id: 8})},
			],
		});

		const {closeModal} = renderModal();

		await selectRemoteEnvironment('Production');
		await selectRemoteEnvironment('UAT');

		await userEvent.click(screen.getByRole('button', {name: 'execute'}));

		expect(closeModal).toHaveBeenCalled();
		expect(getRemoteImportProcessRequestBodies()).toEqual([
			{
				exportProcessId: 99,
				r_remoteInstanceToRemoteImportProcesses_c_remoteInstanceId: 1,
			},
			{
				exportProcessId: 99,
				r_remoteInstanceToRemoteImportProcesses_c_remoteInstanceId: 2,
			},
		]);
		expect(Liferay.Util.openToast).toHaveBeenCalledTimes(1);
		expect(Liferay.Util.openToast).toHaveBeenCalledWith({
			message:
				'the-remote-imports-were-requested.-you-will-be-notified-when-each-one-starts-and-when-it-finishes',
			type: 'success',
		});
	});

	it('keeps only the remote environments that failed', async () => {
		mockFetch({
			remoteImportProcessResponses: [
				{
					body: JSON.stringify({
						title: 'The remote instance does not exist',
					}),
					init: {status: 400},
				},
				{body: JSON.stringify({id: 8})},
			],
		});

		const {closeModal} = renderModal();

		await selectRemoteEnvironment('Production');
		await selectRemoteEnvironment('UAT');

		await userEvent.click(screen.getByRole('button', {name: 'execute'}));

		expect(closeModal).not.toHaveBeenCalled();
		expect(Liferay.Util.openToast).toHaveBeenCalledTimes(1);
		expect(Liferay.Util.openToast).toHaveBeenCalledWith({
			message:
				'the-remote-import-was-requested.-you-will-be-notified-when-it-starts-and-when-it-finishes',
			type: 'success',
		});
		expect(screen.getByRole('alert')).toBeInTheDocument();
		expect(screen.getByText('Production')).toBeInTheDocument();
		expect(screen.queryByText('UAT')).not.toBeInTheDocument();
	});

	it('sends the export again only to the remote environments that failed', async () => {
		mockFetch({
			remoteImportProcessResponses: [
				{
					body: JSON.stringify({
						title: 'The remote instance does not exist',
					}),
					init: {status: 400},
				},
				{body: JSON.stringify({id: 8})},
				{body: JSON.stringify({id: 9})},
			],
		});

		const {closeModal} = renderModal();

		await selectRemoteEnvironment('Production');
		await selectRemoteEnvironment('UAT');

		await userEvent.click(screen.getByRole('button', {name: 'execute'}));

		expect(closeModal).not.toHaveBeenCalled();

		await userEvent.click(screen.getByRole('button', {name: 'execute'}));

		expect(closeModal).toHaveBeenCalled();
		expect(getRemoteImportProcessRequestBodies()).toEqual([
			{
				exportProcessId: 99,
				r_remoteInstanceToRemoteImportProcesses_c_remoteInstanceId: 1,
			},
			{
				exportProcessId: 99,
				r_remoteInstanceToRemoteImportProcesses_c_remoteInstanceId: 2,
			},
			{
				exportProcessId: 99,
				r_remoteInstanceToRemoteImportProcesses_c_remoteInstanceId: 1,
			},
		]);
	});

	it('lists every remote environment that failed', async () => {
		mockFetch({
			remoteImportProcessResponses: [
				{
					body: JSON.stringify({
						title: 'The remote instance does not exist',
					}),
					init: {status: 400},
				},
				{
					body: JSON.stringify({
						title: 'The remote instance does not exist',
					}),
					init: {status: 400},
				},
			],
		});

		const {closeModal} = renderModal();

		await selectRemoteEnvironment('Production');
		await selectRemoteEnvironment('UAT');

		await userEvent.click(screen.getByRole('button', {name: 'execute'}));

		expect(closeModal).not.toHaveBeenCalled();
		expect(Liferay.Util.openToast).not.toHaveBeenCalled();
		expect(
			within(screen.getByRole('alert')).getAllByRole('listitem')
		).toHaveLength(2);
	});

	it('keeps the modal open when no remote import can be added', async () => {
		mockFetch({
			remoteImportProcessResponses: [
				{
					body: JSON.stringify({
						title: 'Only a successful export can be sent',
					}),
					init: {status: 400},
				},
			],
		});

		const {closeModal} = renderModal();

		await selectRemoteEnvironment('UAT');

		await userEvent.click(screen.getByRole('button', {name: 'execute'}));

		expect(closeModal).not.toHaveBeenCalled();
		expect(Liferay.Util.openToast).not.toHaveBeenCalled();
		expect(screen.getByRole('alert')).toBeInTheDocument();
	});
});
