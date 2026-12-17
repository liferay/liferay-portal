/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import '@testing-library/jest-dom';

// eslint-disable-next-line @liferay/portal/no-cross-module-deep-import
import {checkAccessibility} from '@liferay/layout-js-components-web/test/__lib__/index';
import {fireEvent, render, screen, waitFor} from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import React from 'react';

import RegisterAgentDefinition from '../../../src/main/resources/META-INF/resources/js/RegisterAgentDefinition/RegisterAgentDefinition';

jest.mock('frontend-js-web', () => ({
	...jest.requireActual('frontend-js-web'),
	getOpener: () => globalThis,
}));

const mockFetch = fetch as jest.MockedFunction<typeof fetch>;

const AGENT_DEFINITIONS = [
	{externalReferenceCode: 'ERC_1', title: 'Agent Definition 1'},
	{externalReferenceCode: 'ERC_2', title: 'Agent Definition 2'},
];

const PORTLET_NAMESPACE = '_portletNamespace_';

const REDIRECT = 'http://localhost/service-accounts';

const REGISTER_AI_HUB_AGENT_DEFINITION_URL =
	'http://localhost/register-ai-hub-agent-definition';

const SUBMIT_BUTTON_ID = '_portletNamespace_registerAIHubAgentDefinitionButton';

function jsonResponse(body: unknown) {
	return {
		json: () => Promise.resolve(body),
		ok: true,
		status: 200,
		statusText: 'OK',
	};
}

function submit() {
	fireEvent.submit(screen.getByRole('combobox').closest('form')!);
}

function renderComponent(
	props: Partial<React.ComponentProps<typeof RegisterAgentDefinition>> = {}
) {
	const submitButton = document.createElement('button');

	submitButton.id = SUBMIT_BUTTON_ID;
	submitButton.textContent = 'register';

	document.body.appendChild(submitButton);

	return render(
		<RegisterAgentDefinition
			agentDefinitions={AGENT_DEFINITIONS}
			portletNamespace={PORTLET_NAMESPACE}
			redirect={REDIRECT}
			registerAIHubAgentDefinitionURL={
				REGISTER_AI_HUB_AGENT_DEFINITION_URL
			}
			submitButtonId={SUBMIT_BUTTON_ID}
			{...props}
		/>
	);
}

describe('RegisterAgentDefinition', () => {
	beforeEach(() => {
		jest.clearAllMocks();
	});

	afterEach(() => {
		document.getElementById(SUBMIT_BUTTON_ID)?.remove();
	});

	it('registers the selected agent definition and closes the modal', async () => {
		mockFetch.mockResolvedValueOnce(jsonResponse({userId: 1}) as never);

		renderComponent();

		expect(screen.getByRole('button', {name: 'register'})).toBeEnabled();

		await userEvent.selectOptions(screen.getByRole('combobox'), 'ERC_2');
		submit();

		await waitFor(() =>
			expect(Liferay.fire).toHaveBeenCalledWith('closeModal', {
				redirect: REDIRECT,
			})
		);

		const [url, init] = mockFetch.mock.calls[0];

		expect(url).toBe(REGISTER_AI_HUB_AGENT_DEFINITION_URL);
		expect(
			(init?.body as FormData).get(
				`${PORTLET_NAMESPACE}aiHubAgentDefinitionExternalReferenceCode`
			)
		).toBe('ERC_2');
	});

	it('shows an error and keeps the modal open when the registration fails', async () => {
		mockFetch.mockResolvedValueOnce(jsonResponse({error: true}) as never);

		renderComponent();

		submit();

		expect(
			await screen.findByText('an-unexpected-error-occurred')
		).toBeInTheDocument();
		expect(Liferay.fire).not.toHaveBeenCalled();
	});

	it('shows the message the server returns when the registration fails', async () => {
		mockFetch.mockResolvedValueOnce(
			jsonResponse({
				errorMessage: 'This agent is already registered.',
			}) as never
		);

		renderComponent();

		submit();

		expect(
			await screen.findByText('This agent is already registered.')
		).toBeInTheDocument();
		expect(
			screen.queryByText('an-unexpected-error-occurred')
		).not.toBeInTheDocument();
		expect(Liferay.fire).not.toHaveBeenCalled();
	});

	it('shows an error when the agent definitions cannot be loaded', () => {
		renderComponent({agentDefinitions: null});

		expect(
			screen.getByText('an-unexpected-error-occurred')
		).toBeInTheDocument();
		expect(
			screen.queryByText('all-agents-are-already-registered')
		).not.toBeInTheDocument();
		expect(screen.getByRole('button', {name: 'register'})).toBeDisabled();
	});

	it('tells the user when every agent definition is already registered', () => {
		renderComponent({agentDefinitions: []});

		expect(
			screen.getByText('all-agents-are-already-registered')
		).toBeInTheDocument();
		expect(screen.queryByRole('combobox')).not.toBeInTheDocument();
		expect(screen.getByRole('button', {name: 'register'})).toBeDisabled();
	});

	it('has no accessibility violations', async () => {
		const {container} = renderComponent();

		await checkAccessibility({bestPractices: true, context: container});
	});
});
