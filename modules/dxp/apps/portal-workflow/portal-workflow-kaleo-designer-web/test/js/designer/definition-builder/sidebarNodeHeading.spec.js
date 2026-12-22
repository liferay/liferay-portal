/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {render, screen} from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import React from 'react';

import '@testing-library/jest-dom';

const NODE_TYPES = [
	'ai-decision',
	'ai-hub-agent',
	'ask-a-human',
	'condition',
	'end',
	'fork',
	'http-request',
	'join',
	'join-xor',
	'llm',
	'service',
	'start',
	'state',
	'task',
];

describe('The heading of the node properties panel', () => {
	let MockDefinitionBuilderContext;
	let MockDiagramBuilderContext;
	let nodeDescription;
	let nodeIcons;
	let nodeTypes;
	let Sidebar;

	beforeAll(() => {
		Liferay.FeatureFlags['LPD-115774'] = true;
		Liferay.FeatureFlags['LPD-62272'] = true;
		Liferay.PropsValues = {
			...Liferay.PropsValues,
			ENTERPRISE_PRODUCT_AI_HUB_ENABLED: true,
		};

		const sidebarModule = require('../../../../src/main/resources/META-INF/resources/designer/js/definition-builder/diagram-builder/components/sidebar/Sidebar');

		Sidebar = sidebarModule.default;

		const nodeUtils = require('../../../../src/main/resources/META-INF/resources/designer/js/definition-builder/diagram-builder/components/nodes/utils');

		nodeDescription = nodeUtils.nodeDescription;
		nodeIcons = nodeUtils.nodeIcons;
		nodeTypes = {...nodeUtils.nodeTypes};

		MockDefinitionBuilderContext =
			require('../../../mock/MockDefinitionBuilderContext').default;
		MockDiagramBuilderContext =
			require('../../../mock/MockDiagramBuilderContext').default;
	});

	afterAll(() => {
		Liferay.FeatureFlags['LPD-115774'] = false;
		Liferay.FeatureFlags['LPD-62272'] = false;

		delete Liferay.PropsValues.ENTERPRISE_PRODUCT_AI_HUB_ENABLED;
	});

	const renderSidebar = ({data, type}) =>
		render(
			<MockDefinitionBuilderContext>
				<MockDiagramBuilderContext
					mockSelectedNode={{data, id: 'node', type}}
				>
					<Sidebar />
				</MockDiagramBuilderContext>
			</MockDefinitionBuilderContext>
		);

	it('falls back to the node type when the label is empty', async () => {
		renderSidebar({data: {label: {en_US: 'Review'}}, type: 'task'});

		await userEvent.clear(screen.getByDisplayValue('Review'));

		expect(screen.queryByText('Review')).not.toBeInTheDocument();
		expect(screen.getAllByText('task')).toHaveLength(2);
	});

	it('keeps the default description in the help icon after the description is edited', async () => {
		renderSidebar({
			data: {description: 'Old', label: {en_US: 'Answer Question'}},
			type: 'llm',
		});

		const descriptionInput = screen.getByDisplayValue('Old');

		await userEvent.clear(descriptionInput);
		await userEvent.type(descriptionInput, 'New');

		expect(
			screen.getByRole('img', {name: nodeDescription['llm']})
		).toBeInTheDocument();
	});

	it('shows the label as it is typed, with the node type below it', async () => {
		renderSidebar({data: {label: {en_US: 'Answer'}}, type: 'llm'});

		await userEvent.type(screen.getByDisplayValue('Answer'), ' Question');

		const label = screen.getByText('Answer Question');

		expect(label).toBeInTheDocument();
		expect(label).not.toHaveAttribute('title');
		expect(screen.getByText('llm-node')).toBeInTheDocument();
	});

	it.each(NODE_TYPES)(
		'uses the icon and color of the %s node on the canvas',
		(nodeType) => {
			const {className, icon} = nodeIcons[nodeType];
			const Node = nodeTypes[nodeType];

			const {container: canvas} = render(
				<MockDefinitionBuilderContext>
					<MockDiagramBuilderContext>
						<Node />
					</MockDiagramBuilderContext>
				</MockDefinitionBuilderContext>
			);
			const {container: sidebar} = renderSidebar({
				data: {label: {en_US: 'Label'}},
				type: nodeType,
			});

			[
				canvas.querySelector('.node'),
				sidebar.querySelector('.node-heading'),
			].forEach((element) => {
				expect(element).toHaveClass(className);
				expect(element.querySelector('.node-icon svg')).toHaveClass(
					`lexicon-icon-${icon}`
				);
			});
		}
	);
});
