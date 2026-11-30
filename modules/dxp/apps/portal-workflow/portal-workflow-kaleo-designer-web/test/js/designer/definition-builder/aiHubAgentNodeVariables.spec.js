/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import '@testing-library/jest-dom';
import {render, screen} from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import React from 'react';
import {isEdge, isNode} from 'react-flow-renderer';

import AIHubAgentNode from '../../../../src/main/resources/META-INF/resources/designer/js/definition-builder/diagram-builder/components/nodes/AIHubAgentNode';
import MockDefinitionBuilderContext from '../../../mock/MockDefinitionBuilderContext';
import MockDiagramBuilderContext from '../../../mock/MockDiagramBuilderContext';

const INPUT_VARIABLES = [
	{name: 'count', type: 'string', value: '1'},
	{
		name: 'gaps',
		source: {path: 'gaps', variable: 'analysisResult'},
		type: 'string',
	},
	{name: 'projectId', type: 'string'},
];

const METADATA = {description: '', name: 'definition', version: 1};

const OUTPUT_VARIABLES = [{name: 'output', type: 'string'}];

const XML_DEFINITION = `
	<workflow-definition xmlns="urn:liferay.com:liferay-workflow_7.4.0" xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance">
		<name>definition</name>
		<version>1</version>
		<ai-hub-agent>
			<name>generateContent</name>
			<labels>
				<label language-id="en_US">Generate Content</label>
			</labels>
			<agent-definition-external-reference-code>L_GENERATE_CONTENT</agent-definition-external-reference-code>
			<input-variables><![CDATA[${JSON.stringify(INPUT_VARIABLES)}]]></input-variables>
			<output-variables><![CDATA[${JSON.stringify(OUTPUT_VARIABLES)}]]></output-variables>
			<timeout>60000</timeout>
			<transitions>
				<transition>
					<name>generated</name>
					<target>generated</target>
					<default>true</default>
				</transition>
			</transitions>
		</ai-hub-agent>
		<state>
			<name>generated</name>
		</state>
	</workflow-definition>
`;

const XML_NAMESPACE = {
	'xmlns': 'urn:liferay.com:liferay-workflow_7.4.0',
	'xmlns:xsi': 'http://www.w3.org/2001/XMLSchema-instance',
};

describe('AI Hub Agent node variables', () => {
	let DeserializeUtil;
	let Sidebar;
	let serializeDefinition;

	const getAIHubAgentElement = (xmlDefinition) =>
		xmlDefinition.match(/<ai-hub-agent>[\s\S]*?<\/ai-hub-agent>/)[0];

	const getVariables = (aiHubAgentElement, tagName) =>
		JSON.parse(
			aiHubAgentElement.match(
				new RegExp(
					`<${tagName}>\\s*<!\\[CDATA\\[([\\s\\S]*?)\\]\\]>\\s*</${tagName}>`
				)
			)[1]
		);

	beforeAll(() => {
		Liferay.FeatureFlags['LPD-115774'] = true;
		Liferay.FeatureFlags['LPD-62272'] = true;
		Liferay.PropsValues = {
			...Liferay.PropsValues,
			ENTERPRISE_PRODUCT_AI_HUB_ENABLED: true,
		};

		DeserializeUtil =
			require('../../../../src/main/resources/META-INF/resources/designer/js/definition-builder/source-builder/deserializeUtil').default;
		Sidebar =
			require('../../../../src/main/resources/META-INF/resources/designer/js/definition-builder/diagram-builder/components/sidebar/Sidebar').default;
		serializeDefinition =
			require('../../../../src/main/resources/META-INF/resources/designer/js/definition-builder/source-builder/serializeUtil').serializeDefinition;
	});

	afterAll(() => {
		Liferay.FeatureFlags['LPD-115774'] = false;
		Liferay.FeatureFlags['LPD-62272'] = false;

		delete Liferay.PropsValues.ENTERPRISE_PRODUCT_AI_HUB_ENABLED;
	});

	it('Keeps the variables of an AI Hub Agent node when the definition is saved again', () => {
		const elements = new DeserializeUtil(XML_DEFINITION).getElements();

		const aiHubAgentElement = getAIHubAgentElement(
			serializeDefinition(
				XML_NAMESPACE,
				METADATA,
				elements.filter(isNode),
				elements.filter(isEdge)
			)
		);

		expect(
			getVariables(aiHubAgentElement, 'input-variables')
		).toStrictEqual(INPUT_VARIABLES);
		expect(
			getVariables(aiHubAgentElement, 'output-variables')
		).toStrictEqual(OUTPUT_VARIABLES);

		// The definition schema requires this order inside an AI Hub Agent node

		const tagNames = [
			'<labels>',
			'<agent-definition-external-reference-code>',
			'<input-variables>',
			'<output-variables>',
			'<timeout>',
			'<transitions>',
		];

		const positions = tagNames.map((tagName) =>
			aiHubAgentElement.indexOf(tagName)
		);

		expect(positions).not.toContain(-1);
		expect(positions).toStrictEqual([...positions].sort((a, b) => a - b));
	});

	it('Leaves out the variables of an AI Hub Agent node that has none', () => {
		const aiHubAgentElement = getAIHubAgentElement(
			serializeDefinition(
				XML_NAMESPACE,
				METADATA,
				[
					{
						data: {
							agentDefinitionExternalReferenceCode:
								'L_GENERATE_CONTENT',
							label: {en_US: 'Generate Content'},
							newNode: true,
						},
						id: 'generateContent',
						position: {x: 0, y: 0},
						type: 'ai-hub-agent',
					},
				],
				[]
			)
		);

		expect(aiHubAgentElement).not.toContain('<input-variables>');
		expect(aiHubAgentElement).not.toContain('<output-variables>');
	});

	it('Shows the input and output variables of an AI Hub Agent node when it is selected', async () => {
		render(
			<MockDefinitionBuilderContext>
				<MockDiagramBuilderContext>
					<AIHubAgentNode
						data={{
							agentDefinitionExternalReferenceCode:
								'L_GENERATE_CONTENT',
							inputVariables: INPUT_VARIABLES,
							label: {en_US: 'Generate Content'},
							outputVariables: OUTPUT_VARIABLES,
						}}
						id="generateContent"
					/>

					<Sidebar />
				</MockDiagramBuilderContext>
			</MockDefinitionBuilderContext>
		);

		await userEvent.click(screen.getByText('Generate Content'));

		expect(screen.getByLabelText('input-variables')).toHaveValue(
			JSON.stringify(INPUT_VARIABLES, null, 2)
		);
		expect(screen.getByLabelText('output-variables')).toHaveValue(
			JSON.stringify(OUTPUT_VARIABLES, null, 2)
		);
	});
});
