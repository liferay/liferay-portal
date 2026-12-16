/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {render, screen} from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import React from 'react';

import '@testing-library/jest-dom';

import {DeleteAPIApplicationModalContent} from '../../../src/main/resources/META-INF/resources/js/components/modals/DeleteAPIApplicationModalContent';

describe('DeleteAPIApplicationModalContent', () => {
	const languageGet = Liferay.Language.get as jest.Mock;

	const languageGetImplementation = languageGet.getMockImplementation();

	beforeEach(() => {
		languageGet.mockImplementation((key: string) =>
			key === 'please-type-the-api-title-x-to-confirm'
				? 'Please type the API title "{0}" to confirm.'
				: languageGetImplementation!(key)
		);
	});

	afterEach(() => {
		languageGet.mockImplementation(languageGetImplementation);
	});

	const renderComponent = (title: string) =>
		render(
			<DeleteAPIApplicationModalContent
				closeModal={jest.fn()}
				itemData={
					{
						actions: {
							delete: {
								href: '/o/headless-builder/applications/{id}',
							},
						},
						id: 1,
						title,
					} as unknown as APIApplicationItem
				}
				loadData={jest.fn()}
			/>
		);

	it('renders the title as text', () => {
		const title = '<img src="x" onerror="alert(1)"><b>My API</b>';

		renderComponent(title);

		const titleElement = screen.getByText(title);

		expect(titleElement.tagName).toBe('STRONG');
		expect(titleElement).toHaveTextContent(title);
		expect(titleElement.childElementCount).toBe(0);
		expect(screen.queryByRole('img')).not.toBeInTheDocument();
	});

	it('enables the delete button when the title is typed', async () => {
		const title = '<b>My API</b>';

		renderComponent(title);

		const deleteButton = screen.getByRole('button', {name: 'delete'});

		expect(deleteButton).toBeDisabled();

		const input = screen.getByRole('textbox');

		await userEvent.type(input, 'My API');

		expect(deleteButton).toBeDisabled();
		expect(
			screen.getByText('please-type-the-api-title-mentioned-above')
		).toBeInTheDocument();

		await userEvent.clear(input);
		await userEvent.type(input, title);

		expect(deleteButton).toBeEnabled();
		expect(
			screen.queryByText('please-type-the-api-title-mentioned-above')
		).not.toBeInTheDocument();
	});
});
