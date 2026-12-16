/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {act, screen} from '@testing-library/react';
import {openModal} from 'frontend-js-components-web';
import {navigate} from 'frontend-js-web';
import fetchMock from 'jest-fetch-mock';

import '@testing-library/jest-dom';

import confirmAndUnscheduleLaunchAction from '../../../src/main/resources/META-INF/resources/js/props_transformer/actions/confirmAndUnscheduleLaunchAction';

jest.mock('frontend-js-components-web', () => ({
	...jest.requireActual('frontend-js-components-web'),
	openModal: jest.fn(),
}));

jest.mock('frontend-js-web', () => ({
	...jest.requireActual('frontend-js-web'),
	navigate: jest.fn(),
}));

const UNSCHEDULE_LAUNCH_URL = '/unschedule_launch';

async function clickButton(label: string) {
	const {buttons} = (openModal as jest.Mock).mock.calls.at(-1)[0];

	const button = buttons.find(
		(button: {label: string}) => button.label === label
	);

	const processClose = jest.fn();

	await act(async () => {
		await button.onClick({processClose});
	});

	return {processClose};
}

describe('confirmAndUnscheduleLaunchAction', () => {
	beforeEach(() => {
		jest.clearAllMocks();
	});

	it('asks for confirmation before unscheduling', () => {
		confirmAndUnscheduleLaunchAction({
			unscheduleLaunchURL: UNSCHEDULE_LAUNCH_URL,
		});

		expect(openModal).toHaveBeenCalledWith(
			expect.objectContaining({
				role: 'alertdialog',
				title: 'unschedule',
			})
		);
	});

	it('does not unschedule the launch when the user cancels', async () => {
		confirmAndUnscheduleLaunchAction({
			unscheduleLaunchURL: UNSCHEDULE_LAUNCH_URL,
		});

		const {processClose} = await clickButton('cancel');

		expect(processClose).toHaveBeenCalled();
		expect(fetchMock).not.toHaveBeenCalled();
	});

	it('unschedules the launch and reloads the data set', async () => {
		const loadData = jest.fn();

		confirmAndUnscheduleLaunchAction({
			loadData,
			unscheduleLaunchURL: UNSCHEDULE_LAUNCH_URL,
		});

		fetchMock.mockResponseOnce(JSON.stringify({}));

		await clickButton('confirm');

		const [url, init] = fetchMock.mock.calls[0];

		expect(url).toBe(UNSCHEDULE_LAUNCH_URL);
		expect(init?.method).toBe('POST');
		expect(loadData).toHaveBeenCalled();
		expect(
			await screen.findByText('your-request-completed-successfully')
		).toBeInTheDocument();
	});

	it('goes to the redirect when there is no data set to reload', async () => {
		confirmAndUnscheduleLaunchAction({
			unscheduleLaunchURL: UNSCHEDULE_LAUNCH_URL,
		});

		fetchMock.mockResponseOnce(JSON.stringify({redirect: '/launch'}));

		await clickButton('confirm');

		expect(navigate).toHaveBeenCalledWith('/launch');
	});

	it('shows the error returned by the server', async () => {
		const loadData = jest.fn();

		confirmAndUnscheduleLaunchAction({
			loadData,
			unscheduleLaunchURL: UNSCHEDULE_LAUNCH_URL,
		});

		fetchMock.mockResponseOnce(
			JSON.stringify({error: 'The launch is not scheduled.'})
		);

		await clickButton('confirm');

		expect(
			await screen.findByText('The launch is not scheduled.')
		).toBeInTheDocument();
		expect(loadData).not.toHaveBeenCalled();
	});
});
