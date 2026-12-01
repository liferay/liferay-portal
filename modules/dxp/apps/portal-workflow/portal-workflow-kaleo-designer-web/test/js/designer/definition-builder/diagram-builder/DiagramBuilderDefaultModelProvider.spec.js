/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import '@testing-library/jest-dom';
import {fireEvent, render, screen, waitFor} from '@testing-library/react';
import React, {useState} from 'react';
import {ReactFlowProvider} from 'react-flow-renderer';

const DEFAULT_MODEL_PROVIDER = {
	defaultChatModelName: 'anthropic.claude-sonnet-4-5',
	externalReferenceCode: 'defaultProviderERC',
	markedAsDefault: true,
};

describe('Dropping an AI node', () => {
	let DefinitionBuilderContextProvider;
	let DiagramBuilder;
	let defaultModelProviders;
	let defaultModelProvidersOk;
	let originalFetch;

	beforeAll(() => {
		originalFetch = global.fetch;

		Liferay.FeatureFlags['LPD-62272'] = true;
		Liferay.FeatureFlags['LPD-69628'] = true;
		Liferay.PropsValues = {
			...Liferay.PropsValues,
			ENTERPRISE_PRODUCT_AI_HUB_ENABLED: true,
		};

		DiagramBuilder =
			require('../../../../../src/main/resources/META-INF/resources/designer/js/definition-builder/diagram-builder/DiagramBuilder').default;
		DefinitionBuilderContextProvider =
			require('../../../../../src/main/resources/META-INF/resources/designer/js/definition-builder/DefinitionBuilderContext').DefinitionBuilderContextProvider;
	});

	beforeEach(() => {
		defaultModelProvidersOk = true;

		global.fetch = jest.fn((url) => {
			let items = [DEFAULT_MODEL_PROVIDER];

			if (url.includes('markedAsDefault')) {
				if (!defaultModelProvidersOk) {
					return Promise.resolve({ok: false});
				}

				items = defaultModelProviders;
			}
			else if (url.endsWith('/models')) {
				items = [
					{
						label: 'Claude Sonnet 4.5',
						name: DEFAULT_MODEL_PROVIDER.defaultChatModelName,
					},
				];
			}

			return Promise.resolve({
				json: () => Promise.resolve({items}),
				ok: true,
			});
		});
	});

	afterAll(() => {
		global.fetch = originalFetch;

		Liferay.FeatureFlags['LPD-62272'] = false;
		Liferay.FeatureFlags['LPD-69628'] = false;

		delete Liferay.PropsValues.ENTERPRISE_PRODUCT_AI_HUB_ENABLED;
	});

	const DefinitionBuilder = () => {
		const [elements, setElements] = useState([]);

		return (
			<DefinitionBuilderContextProvider
				blockingError={{}}
				defaultLanguageId={themeDisplay.getLanguageId()}
				elements={elements}
				selectedLanguageId=""
				setBlockingError={() => {}}
				setElements={setElements}
				setShowDefinitionInfo={() => {}}
				workflowDefinitionVersions={[]}
			>
				<ReactFlowProvider>
					<DiagramBuilder />
				</ReactFlowProvider>
			</DefinitionBuilderContextProvider>
		);
	};

	const NODES = [
		['AI Decision', '.ai-decision', 'ai-decision'],
		['LLM', '.llm-node', 'llm'],
	];

	const dropNode = async (selector, type) => {
		const {container} = render(<DefinitionBuilder />);

		await waitFor(() =>
			expect(global.fetch).toHaveBeenCalledWith(
				expect.stringContaining('markedAsDefault'),
				expect.anything()
			)
		);

		fireEvent.dragStart(
			container.querySelector(`.sidebar-body ${selector}`),
			{
				dataTransfer: {setData: jest.fn()},
			}
		);

		fireEvent.drop(container.querySelector('.react-flow'), {
			clientX: 1000,
			clientY: 1000,
			dataTransfer: {getData: () => type},
		});
	};

	it.each([
		['the flag LPD-69628 is off', 'LPD-69628'],
		['the instance is not an AI Hub', 'ENTERPRISE_PRODUCT_AI_HUB_ENABLED'],
	])(
		'does not look up the default provider when %s',
		async (_label, setting) => {
			if (setting === 'LPD-69628') {
				Liferay.FeatureFlags['LPD-69628'] = false;
			}
			else {
				Liferay.PropsValues.ENTERPRISE_PRODUCT_AI_HUB_ENABLED = false;
			}

			try {
				const {container} = render(<DefinitionBuilder />);

				await waitFor(() =>
					expect(
						container.querySelector('.react-flow')
					).toBeInTheDocument()
				);

				expect(global.fetch).not.toHaveBeenCalledWith(
					expect.stringContaining('markedAsDefault'),
					expect.anything()
				);
			}
			finally {
				Liferay.FeatureFlags['LPD-69628'] = true;
				Liferay.PropsValues.ENTERPRISE_PRODUCT_AI_HUB_ENABLED = true;
			}
		}
	);

	it('leaves a new LLM node empty when the default provider fails to load', async () => {
		defaultModelProvidersOk = false;

		await dropNode('.llm-node', 'llm');

		await waitFor(() =>
			expect(screen.getByLabelText('provider')).toBeInTheDocument()
		);

		expect(screen.getByLabelText('provider')).toHaveValue('');
	});

	it('leaves a new LLM node empty when there is no default provider', async () => {
		defaultModelProviders = [
			{
				...DEFAULT_MODEL_PROVIDER,
				markedAsDefault: false,
			},
		];

		await dropNode('.llm-node', 'llm');

		await waitFor(() =>
			expect(screen.getByLabelText('provider')).toBeInTheDocument()
		);

		expect(screen.getByLabelText('provider')).toHaveValue('');
	});

	it('leaves the model of a new LLM node empty when the default provider has no default model', async () => {
		defaultModelProviders = [
			{
				externalReferenceCode:
					DEFAULT_MODEL_PROVIDER.externalReferenceCode,
				markedAsDefault: true,
			},
		];

		await dropNode('.llm-node', 'llm');

		await waitFor(() =>
			expect(screen.getByLabelText('provider')).toHaveValue(
				DEFAULT_MODEL_PROVIDER.externalReferenceCode
			)
		);

		expect(screen.getByLabelText('model')).toHaveValue('');
	});

	it.each(NODES)(
		'preselects the default provider and model in a new %s node',
		async (_label, selector, type) => {
			defaultModelProviders = [
				{
					externalReferenceCode: 'otherProviderERC',
					markedAsDefault: false,
				},
				DEFAULT_MODEL_PROVIDER,
			];

			await dropNode(selector, type);

			await waitFor(() =>
				expect(screen.getByLabelText('model')).toHaveValue(
					DEFAULT_MODEL_PROVIDER.defaultChatModelName
				)
			);

			expect(screen.getByLabelText('provider')).toHaveValue(
				DEFAULT_MODEL_PROVIDER.externalReferenceCode
			);
		}
	);
});
