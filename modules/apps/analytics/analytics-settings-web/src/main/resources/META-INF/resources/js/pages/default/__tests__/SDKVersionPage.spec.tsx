/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {fireEvent, render, screen, waitFor} from '@testing-library/react';
import fetch from 'jest-fetch-mock';
import React from 'react';

import '@testing-library/jest-dom';

import SDKVersionPage from '../SDKVersionPage';

describe('SDKVersionPage', () => {
	it('saves the selected SDK version', async () => {
		fetch.mockResponseOnce(
			JSON.stringify({
				availableSDKVersions: ['1.5.0'],
				selectedSDKVersion: 'latest',
			})
		);

		render(<SDKVersionPage title="analytics-sdk-version" />);

		await screen.findByRole('option', {name: '1.5.0'});

		const select = screen.getByLabelText('analytics-sdk-version');

		expect(select).toHaveValue('latest');

		fetch.mockResponseOnce('', {status: 204});

		fireEvent.change(select, {target: {value: '1.5.0'}});
		fireEvent.click(screen.getByRole('button', {name: 'save'}));

		await waitFor(() =>
			expect(Liferay.Util.openToast).toHaveBeenCalledWith({
				message: 'analytics-sdk-version-has-been-saved',
			})
		);

		const [, init] = fetch.mock.calls[1];

		expect(init?.body).toBe(JSON.stringify({selectedSDKVersion: '1.5.0'}));
		expect(init?.method).toBe('PUT');
	});
});
