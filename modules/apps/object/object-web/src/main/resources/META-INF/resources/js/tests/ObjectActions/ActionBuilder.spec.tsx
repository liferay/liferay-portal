/**
 * SPDX-FileCopyrightText: (c) 2025 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import '@testing-library/jest-dom';
import {render, screen} from '@testing-library/react';

// @ts-ignore

import fetchMock from 'fetch-mock';
import React from 'react';

import ActionBuilder from '../../components/ObjectAction/tabs/ActionBuilder';

afterAll(() => {
	jest.restoreAllMocks();
});

afterEach(() => {
	fetchMock.hardReset();
});

beforeEach(() => {
	fetchMock.mockGlobal();

	fetchMock.get(
		'/o/object-admin/v1.0/object-definitions/by-external-reference-code/',
		{
			body: {},
		}
	);
});

const aiHubAgentDefinitions: AIHubAgentDefinition[] = [
	{
		description: 'Fixes the spelling and grammar of a text.',
		externalReferenceCode: 'fix-spelling',
		inputVariables: [{name: 'text'}, {name: 'language'}],
		model: {name: 'Example Model'},
		system: true,
		title: 'Fix Spelling and Grammar',
	},
];

function renderActionBuilder({
	aiHubAgentDefinitions = [],
	companyAdmin,
	setValues = jest.fn(),
	values,
}: {
	aiHubAgentDefinitions?: AIHubAgentDefinition[];
	companyAdmin: boolean;
	setValues?: jest.Mock;
	values: Partial<ObjectAction>;
}) {
	render(
		<ActionBuilder
			aiHubAgentDefinitions={aiHubAgentDefinitions}
			companyAdmin={companyAdmin}
			disableGroovyAction={false}
			errors={{}}
			hasUserNotificationHandler={false}
			isApproved={false}
			objectActionCodeEditorElements={[]}
			objectActionExecutors={[]}
			objectActionTriggers={[]}
			objectDefinitionExternalReferenceCode=""
			objectDefinitionId={0}
			objectDefinitionsRelationshipsURL=""
			objectFields={[]}
			scriptManagementConfigurationPortletURL=""
			setValues={setValues}
			systemObject={false}
			validateExpressionURL=""
			values={values}
		/>
	);
}

describe('The ActionBuilder component should', () => {
	it('disable the webhook hosts allowed input when local network access is disabled', () => {
		renderActionBuilder({
			companyAdmin: true,
			values: {
				objectActionExecutorKey: 'webhook',
				parameters: {
					url: 'https://standalone.com',
				},
			},
		});

		expect(
			screen.getByLabelText('allow-local-network-access')
		).not.toBeChecked();
		expect(screen.getByLabelText('hosts-allowed')).toBeDisabled();
	});

	it('disable the webhook network access settings for non-administrators', () => {
		renderActionBuilder({
			companyAdmin: false,
			values: {
				objectActionExecutorKey: 'webhook',
				parameters: {
					url: 'http://127.0.0.1/webhook',
					urlHostsAllowed: '127.0.0.1',
					urlLocalNetworkAccessEnabled: true,
				},
			},
		});

		expect(
			screen.getByLabelText('allow-local-network-access')
		).toBeDisabled();
		expect(screen.getByLabelText('hosts-allowed')).toBeDisabled();
		expect(screen.getByLabelText('url', {exact: false})).toBeDisabled();
	});

	it('display the AI Hub agent inputs table with its name and description', () => {
		renderActionBuilder({
			companyAdmin: false,
			values: {
				objectActionExecutorKey: 'ai-hub-agent',
				parameters: {
					agentDefinitionExternalReferenceCode: 'fix-spelling',
					predefinedValues: [
						{
							businessType: 'Text',
							inputAsValue: false,
							label: {en_US: 'text'},
							name: 'text',
							value: '',
						},
					],
				},
			},
		});

		expect(screen.getByText('agent-inputs')).toBeInTheDocument();
		expect(
			screen.getByText(
				'map-each-input-to-an-entry-field-with-an-expression'
			)
		).toBeInTheDocument();
	});

	it('display the AI Hub agent inputs without the field management and input method column', () => {
		renderActionBuilder({
			companyAdmin: false,
			values: {
				objectActionExecutorKey: 'ai-hub-agent',
				parameters: {
					agentDefinitionExternalReferenceCode: 'fix-spelling',
					predefinedValues: [
						{
							businessType: 'Text',
							inputAsValue: false,
							label: {en_US: 'text'},
							name: 'text',
							value: 'Hello',
						},
					],
				},
			},
		});

		expect(screen.getByText('agent-input')).toBeInTheDocument();
		expect(screen.queryByText('add-fields')).not.toBeInTheDocument();
		expect(screen.queryByText('input-method')).not.toBeInTheDocument();
	});

	it('display the enable condition checkbox for the onAfterLogin trigger', () => {
		renderActionBuilder({
			companyAdmin: false,
			values: {
				objectActionTriggerKey: 'onAfterLogin',
			},
		});

		expect(screen.getByText('enable-condition')).toBeInTheDocument();
	});

	it('display the picked AI Hub agent with its model', () => {
		renderActionBuilder({
			aiHubAgentDefinitions,
			companyAdmin: false,
			values: {
				objectActionExecutorKey: 'ai-hub-agent',
				parameters: {
					agentDefinitionExternalReferenceCode: 'fix-spelling',
					predefinedValues: [],
				},
			},
		});

		expect(
			screen.getByText('Fixes the spelling and grammar of a text.')
		).toBeInTheDocument();
		expect(screen.getByText('Example Model')).toBeInTheDocument();
	});

	it('display the webhook network access settings for administrators', () => {
		renderActionBuilder({
			companyAdmin: true,
			values: {
				objectActionExecutorKey: 'webhook',
				parameters: {
					url: 'http://127.0.0.1/webhook',
					urlHostsAllowed: '127.0.0.1',
					urlLocalNetworkAccessEnabled: true,
				},
			},
		});

		expect(
			screen.getByLabelText('allow-local-network-access')
		).toBeChecked();
		expect(
			screen.getByLabelText('allow-local-network-access')
		).toBeEnabled();
		expect(screen.getByLabelText('hosts-allowed')).toHaveValue('127.0.0.1');
		expect(screen.getByLabelText('hosts-allowed')).toBeEnabled();
	});

	it('hide the AI Hub agent inputs when the agent has none', () => {
		renderActionBuilder({
			aiHubAgentDefinitions: [
				{
					...aiHubAgentDefinitions[0],
					inputVariables: [],
				},
			],
			companyAdmin: false,
			values: {
				objectActionExecutorKey: 'ai-hub-agent',
				parameters: {
					agentDefinitionExternalReferenceCode: 'fix-spelling',
					predefinedValues: [],
				},
			},
		});

		expect(
			screen.getByText('Fixes the spelling and grammar of a text.')
		).toBeInTheDocument();
		expect(screen.queryByText('agent-inputs')).not.toBeInTheDocument();
	});

	it('load the current inputs of the AI Hub agent and keep their saved values', () => {
		const setValues = jest.fn();

		renderActionBuilder({
			aiHubAgentDefinitions,
			companyAdmin: false,
			setValues,
			values: {
				objectActionExecutorKey: 'ai-hub-agent',
				parameters: {
					agentDefinitionExternalReferenceCode: 'fix-spelling',
					predefinedValues: [
						{
							businessType: 'Text',
							inputAsValue: false,
							label: {en_US: 'tone'},
							name: 'tone',
							value: 'formal',
						},
						{
							businessType: 'Text',
							inputAsValue: false,
							label: {en_US: 'text'},
							name: 'text',
							value: 'Hello',
						},
					],
				},
			},
		});

		expect(setValues).toHaveBeenCalledWith({
			parameters: {
				agentDefinitionExternalReferenceCode: 'fix-spelling',
				predefinedValues: [
					{
						businessType: 'Text',
						inputAsValue: false,
						label: {en_US: 'text'},
						name: 'text',
						value: 'Hello',
					},
					{
						businessType: 'Text',
						inputAsValue: false,
						label: {en_US: 'language'},
						name: 'language',
						value: '',
					},
				],
			},
		});
	});

	it('warn when a required AI Hub agent input is empty', () => {
		renderActionBuilder({
			companyAdmin: false,
			values: {
				objectActionExecutorKey: 'ai-hub-agent',
				parameters: {
					agentDefinitionExternalReferenceCode: 'fix-spelling',
					predefinedValues: [
						{
							businessType: 'Text',
							inputAsValue: false,
							label: {en_US: 'text'},
							name: 'text',
							value: '',
						},
					],
				},
			},
		});

		expect(
			screen.getByText('required-agent-inputs-must-be-filled')
		).toBeInTheDocument();
	});
});
