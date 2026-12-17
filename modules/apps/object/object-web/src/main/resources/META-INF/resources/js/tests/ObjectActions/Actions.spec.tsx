/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import '@testing-library/jest-dom';
import {render, screen, within} from '@testing-library/react';

// @ts-ignore

import fetchMock from 'fetch-mock';
import React from 'react';

import Actions from '../../components/ObjectAction/Actions';

afterAll(() => {
	jest.restoreAllMocks();
});

afterEach(() => {
	fetchMock.hardReset();
});

beforeEach(() => {
	fetchMock.mockGlobal();

	fetchMock.get(/object-definitions\/1\/object-actions/, {
		body: {
			items: [
				{
					active: true,
					id: 1,
					label: 'Translate to Spanish',
					objectActionExecutorKey: 'ai-hub-agent',
					status: {code: 0, label: 'never-ran', label_i18n: ''},
					system: false,
				},
				{
					active: true,
					id: 2,
					label: 'Notify the Author',
					objectActionExecutorKey: 'notification',
					status: {code: 0, label: 'never-ran', label_i18n: ''},
					system: false,
				},
			],
			lastPage: 1,
			page: 1,
			pageSize: 20,
			totalCount: 2,
		},
	});
});

describe('The Actions component should', () => {
	it('mark only the AI Hub agent actions', async () => {
		render(
			<Actions
				apiURL="/o/object-admin/v1.0/object-definitions/1/object-actions"
				id="actions"
				items={[]}
				objectDefinitionExternalReferenceCode=""
				url=""
				views={[]}
			/>
		);

		const aiHubAgentRow = (
			await screen.findByText('Translate to Spanish')
		).closest('tr') as HTMLElement;

		expect(
			within(aiHubAgentRow).getByText('ai-hub-agent')
		).toBeInTheDocument();

		const notificationRow = screen
			.getByText('Notify the Author')
			.closest('tr') as HTMLElement;

		expect(
			within(notificationRow).queryByText('ai-hub-agent')
		).not.toBeInTheDocument();
	});
});
