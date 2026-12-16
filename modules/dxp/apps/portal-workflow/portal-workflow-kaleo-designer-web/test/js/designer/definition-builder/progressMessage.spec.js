/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import '@testing-library/jest-dom';
import {render, screen} from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import React from 'react';

import AIDecisionNode from '../../../../src/main/resources/META-INF/resources/designer/js/definition-builder/diagram-builder/components/nodes/AIDecisionNode';
import AIHubAgentNode from '../../../../src/main/resources/META-INF/resources/designer/js/definition-builder/diagram-builder/components/nodes/AIHubAgentNode';
import HTTPRequestNode from '../../../../src/main/resources/META-INF/resources/designer/js/definition-builder/diagram-builder/components/nodes/HTTPRequestNode';
import LLMNode from '../../../../src/main/resources/META-INF/resources/designer/js/definition-builder/diagram-builder/components/nodes/LLMNode';
import ServiceNode from '../../../../src/main/resources/META-INF/resources/designer/js/definition-builder/diagram-builder/components/nodes/ServiceNode';
import MockDefinitionBuilderContext from '../../../mock/MockDefinitionBuilderContext';
import MockDiagramBuilderContext from '../../../mock/MockDiagramBuilderContext';

const PROGRESS_MESSAGE = {en_US: 'Searching', pt_BR: 'Buscando'};

describe('Progress message', () => {
	let DeserializeUtil;
	let Sidebar;
	let serializeDefinition;

	const getProgressMessage = (xmlDefinition) =>
		JSON.parse(
			xmlDefinition.match(
				/<progress-message>\s*<!\[CDATA\[([\s\S]*?)\]\]>/
			)[1]
		);

	const saveDefinition = (type) =>
		serializeDefinition(
			{
				'xmlns': 'urn:liferay.com:liferay-workflow_7.4.0',
				'xmlns:xsi': 'http://www.w3.org/2001/XMLSchema-instance',
			},
			{description: '', name: 'definition', version: 1},
			new DeserializeUtil(`
				<workflow-definition xmlns="urn:liferay.com:liferay-workflow_7.4.0" xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance">
					<name>definition</name>
					<version>1</version>
					<${type}>
						<name>${type}</name>
						<output-variables><![CDATA[[{"name": "output", "type": "string"}]]]></output-variables>
						<progress-message><![CDATA[${JSON.stringify(PROGRESS_MESSAGE)}]]></progress-message>
					</${type}>
				</workflow-definition>
			`).getElements(),
			[]
		);

	beforeAll(() => {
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
		Liferay.FeatureFlags['LPD-62272'] = false;

		delete Liferay.PropsValues.ENTERPRISE_PRODUCT_AI_HUB_ENABLED;
	});

	it.each(['ai-decision', 'ai-hub-agent', 'http-request', 'llm', 'service'])(
		'Keeps the progress message of an %s node in schema order when the definition is saved again',
		(type) => {
			const xmlDefinition = saveDefinition(type);

			expect(getProgressMessage(xmlDefinition)).toStrictEqual(
				PROGRESS_MESSAGE
			);
			expect(xmlDefinition).toMatch(
				/<\/output-variables>\s*<progress-message>/
			);
		}
	);

	it.each([
		['ai-decision', AIDecisionNode],
		['ai-hub-agent', AIHubAgentNode],
		['http-request', HTTPRequestNode],
		['llm', LLMNode],
		['service', ServiceNode],
	])(
		'Shows and updates the progress message of an %s node when it is selected',
		async (type, Node) => {
			render(
				<MockDefinitionBuilderContext>
					<MockDiagramBuilderContext>
						<Node
							data={{
								label: {en_US: 'Node Label'},
								progressMessage: PROGRESS_MESSAGE,
							}}
							id="node"
						/>

						<Sidebar />
					</MockDiagramBuilderContext>
				</MockDefinitionBuilderContext>
			);

			await userEvent.click(screen.getByText('Node Label'));

			const input = screen.getByLabelText('progress-message');

			expect(input).toHaveValue('Searching');

			await userEvent.type(input, ' products');

			expect(input).toHaveValue('Searching products');
		}
	);
});
