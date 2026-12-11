/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {render, screen, waitFor} from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import React from 'react';

import '@testing-library/jest-dom';

import {requestActionOutcome} from '../../../../src/main/resources/META-INF/resources/js/AIAssistantChat/api';
import MultiSelectComponentMessageBalloon from '../../../../src/main/resources/META-INF/resources/js/AIAssistantChat/components/MultiSelectComponentMessageBalloon';
import {AgentComponent} from '../../../../src/main/resources/META-INF/resources/js/AIAssistantChat/types';

jest.mock(
	'../../../../src/main/resources/META-INF/resources/js/AIAssistantChat/api',
	() => ({requestActionOutcome: jest.fn()})
);

const mockRequestActionOutcome = requestActionOutcome as jest.MockedFunction<
	typeof requestActionOutcome
>;

const HREF = '/o/ai-hub/v1.0/agent-instances/123/resume';

function getComponent(
	overrides: Partial<AgentComponent> = {},
	selected: boolean[] = [false, false]
): AgentComponent {
	return {
		options: [
			{id: 'en_US', label: 'English'},
			{id: 'es_ES', label: 'Spanish'},
		].map(({id, label}, index) => ({
			action: {
				'http-request': {
					body: {
						context: {selectedLanguageIds: id},
						transitionName: 'next',
					},
					href: HREF,
					method: 'PUT',
				},
			},
			label,
			selected: selected[index],
		})),
		submitLabel: 'Translate',
		title: 'Which languages?',
		type: 'multi-select',
		...overrides,
	};
}

describe('MultiSelectComponentMessageBalloon', () => {
	beforeEach(() => {
		mockRequestActionOutcome.mockReset();

		mockRequestActionOutcome.mockResolvedValue({success: true});
	});

	it('re-enables the form and stops generating when the request fails', async () => {
		mockRequestActionOutcome.mockResolvedValue({success: false});

		const onAction = jest.fn();
		const setIsGenerating = jest.fn();

		render(
			<MultiSelectComponentMessageBalloon
				component={getComponent({displayStyle: 'checkbox'}, [true])}
				onAction={onAction}
				setIsGenerating={setIsGenerating}
			/>
		);

		await userEvent.click(screen.getByRole('button', {name: 'Translate'}));

		await waitFor(() =>
			expect(setIsGenerating).toHaveBeenLastCalledWith(false)
		);

		expect(screen.getByLabelText('English')).toBeEnabled();
		expect(onAction).toHaveBeenCalledWith({success: false});
	});

	it('renders every option as a checkbox with the checkbox display style', () => {
		render(
			<MultiSelectComponentMessageBalloon
				component={getComponent({displayStyle: 'checkbox'}, [true])}
				setIsGenerating={jest.fn()}
			/>
		);

		expect(screen.getByLabelText('English')).toBeChecked();
		expect(screen.getByLabelText('Spanish')).not.toBeChecked();
	});

	it('renders the title and hides the submit button until an option is selected', () => {
		render(
			<MultiSelectComponentMessageBalloon
				component={getComponent({displayStyle: undefined})}
				setIsGenerating={jest.fn()}
			/>
		);

		expect(screen.getByText('Which languages?')).toBeInTheDocument();
		expect(
			screen.queryByRole('button', {name: 'Translate'})
		).not.toBeInTheDocument();
	});

	it('sends the selected values as a JSON array merged with the extra context', async () => {
		const setIsGenerating = jest.fn();

		render(
			<MultiSelectComponentMessageBalloon
				component={getComponent({}, [true, true])}
				getContext={() => ({sourceLanguageId: 'en_US'})}
				onAction={jest.fn()}
				setIsGenerating={setIsGenerating}
			/>
		);

		await userEvent.click(screen.getByRole('button', {name: 'Translate'}));

		await waitFor(() =>
			expect(mockRequestActionOutcome).toHaveBeenCalledTimes(1)
		);

		expect(mockRequestActionOutcome).toHaveBeenCalledWith({
			body: {
				context: {
					selectedLanguageIds: '["en_US","es_ES"]',
					sourceLanguageId: 'en_US',
				},
				transitionName: 'next',
			},
			href: HREF,
			method: 'PUT',
		});
		expect(setIsGenerating).toHaveBeenCalledWith(true);
	});

	it('shows the preselected options as labels and the submit button', () => {
		render(
			<MultiSelectComponentMessageBalloon
				component={getComponent({}, [false, true])}
				setIsGenerating={jest.fn()}
			/>
		);

		expect(screen.getByText('Spanish')).toBeInTheDocument();
		expect(screen.queryByText('English')).not.toBeInTheDocument();
		expect(
			screen.getByRole('button', {name: 'Translate'})
		).toBeInTheDocument();
	});

	it('submits an empty array when no checkbox is selected', async () => {
		render(
			<MultiSelectComponentMessageBalloon
				component={getComponent({displayStyle: 'checkbox'})}
				onAction={jest.fn()}
				setIsGenerating={jest.fn()}
			/>
		);

		await userEvent.click(screen.getByRole('button', {name: 'Translate'}));

		await waitFor(() =>
			expect(mockRequestActionOutcome).toHaveBeenCalledTimes(1)
		);

		expect(mockRequestActionOutcome.mock.calls[0][0].body?.context).toEqual(
			{selectedLanguageIds: '[]'}
		);
	});

	it('toggles a checkbox and disables the form after submitting', async () => {
		render(
			<MultiSelectComponentMessageBalloon
				component={getComponent({displayStyle: 'checkbox'})}
				onAction={jest.fn()}
				setIsGenerating={jest.fn()}
			/>
		);

		await userEvent.click(screen.getByLabelText('Spanish'));

		expect(screen.getByLabelText('Spanish')).toBeChecked();

		await userEvent.click(screen.getByRole('button', {name: 'Translate'}));

		await waitFor(() =>
			expect(screen.getByLabelText('Spanish')).toBeDisabled()
		);

		expect(mockRequestActionOutcome.mock.calls[0][0].body?.context).toEqual(
			{selectedLanguageIds: '["es_ES"]'}
		);
	});
});
