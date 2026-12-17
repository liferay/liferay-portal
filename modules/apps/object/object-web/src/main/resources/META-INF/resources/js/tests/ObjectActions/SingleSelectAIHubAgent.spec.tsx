/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import '@testing-library/jest-dom';
import {render, screen} from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import React from 'react';

import {SingleSelectAIHubAgent} from '../../components/ObjectAction/tabs/ActionContainer/SingleSelectAIHubAgent';

const aiHubAgentDefinitions: AIHubAgentDefinition[] = [
	{
		description: 'Fixes the spelling and grammar of a text.',
		externalReferenceCode: 'fix-spelling',
		inputVariables: [{name: 'text'}],
		system: true,
		title: 'Fix Spelling and Grammar',
	},
	{
		description: 'Summarizes a ticket.',
		externalReferenceCode: 'summarize-ticket',
		inputVariables: [{name: 'subject'}, {name: 'description'}],
		system: false,
		title: 'Summarize Ticket',
	},
];

function renderSingleSelectAIHubAgent({
	aiHubAgentDefinitions,
	setValues = jest.fn(),
	values = {},
}: {
	aiHubAgentDefinitions: AIHubAgentDefinition[];
	setValues?: jest.Mock;
	values?: Partial<ObjectAction>;
}) {
	render(
		<SingleSelectAIHubAgent
			aiHubAgentDefinitions={aiHubAgentDefinitions}
			errors={{}}
			setValues={setValues}
			values={values}
		/>
	);
}

describe('The SingleSelectAIHubAgent component should', () => {
	it('ask to choose an agent', () => {
		renderSingleSelectAIHubAgent({aiHubAgentDefinitions});

		expect(screen.getByRole('combobox')).toHaveTextContent(
			'choose-an-agent'
		);
	});

	it('create one input per agent input and keep the other parameters', async () => {
		const setValues = jest.fn();

		renderSingleSelectAIHubAgent({
			aiHubAgentDefinitions,
			setValues,
			values: {
				parameters: {
					agentDefinitionExternalReferenceCode: 'fix-spelling',
					lineCount: 1,
				},
			},
		});

		await userEvent.click(screen.getByRole('combobox'));
		await userEvent.click(
			screen.getByRole('option', {name: /Summarize Ticket/})
		);

		expect(setValues).toHaveBeenCalledWith({
			parameters: {
				agentDefinitionExternalReferenceCode: 'summarize-ticket',
				lineCount: 1,
				predefinedValues: [
					{
						businessType: 'Text',
						inputAsValue: false,
						label: {en_US: 'subject'},
						name: 'subject',
						value: '',
					},
					{
						businessType: 'Text',
						inputAsValue: false,
						label: {en_US: 'description'},
						name: 'description',
						value: '',
					},
				],
			},
		});
	});

	it('disable the picker when no agents are registered', () => {
		renderSingleSelectAIHubAgent({aiHubAgentDefinitions: []});

		expect(screen.getByRole('combobox')).toBeDisabled();
		expect(screen.getByText('no-agents-were-found')).toBeInTheDocument();
	});

	it('display an error when the selected agent is no longer available', () => {
		renderSingleSelectAIHubAgent({
			aiHubAgentDefinitions,
			values: {
				parameters: {
					agentDefinitionExternalReferenceCode: 'deactivated-agent',
				},
			},
		});

		expect(
			screen.getByText(
				'the-selected-agent-is-no-longer-available.-please-choose-another-agent'
			)
		).toBeInTheDocument();
	});

	it('keep the typed inputs when the same agent is picked again', async () => {
		const setValues = jest.fn();

		renderSingleSelectAIHubAgent({
			aiHubAgentDefinitions,
			setValues,
			values: {
				parameters: {
					agentDefinitionExternalReferenceCode: 'fix-spelling',
					predefinedValues: [
						{
							businessType: 'Text',
							inputAsValue: false,
							label: {en_US: 'text'},
							name: 'text',
							value: 'typed text',
						},
					],
				},
			},
		});

		await userEvent.click(screen.getByRole('combobox'));
		await userEvent.click(
			screen.getByRole('option', {name: /Fix Spelling and Grammar/})
		);

		expect(setValues).not.toHaveBeenCalled();
	});

	it('label each agent as provided by Liferay or custom', async () => {
		renderSingleSelectAIHubAgent({aiHubAgentDefinitions});

		await userEvent.click(screen.getByRole('combobox'));

		expect(
			screen.getByRole('option', {name: /Fix Spelling and Grammar/})
		).toHaveTextContent('provided-by-liferay');
		expect(
			screen.getByRole('option', {name: /Summarize Ticket/})
		).toHaveTextContent('custom');
	});
});
