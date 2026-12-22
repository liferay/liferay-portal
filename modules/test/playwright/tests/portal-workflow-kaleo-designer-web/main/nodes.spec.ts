/**
 * SPDX-FileCopyrightText: (c) 2024 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {expect, mergeTests} from '@playwright/test';

import {apiHelpersTest} from '../../../fixtures/apiHelpersTest';
import {loginTest} from '../../../fixtures/loginTest';
import {workflowPagesTest} from '../../../fixtures/workflowPagesTest';
import postSingleApproverCopy from './utils/postSingleApproverCopy';

export const test = mergeTests(apiHelpersTest, loginTest(), workflowPagesTest);

let workflowDefinitionId: number;
let workflowDefinitionName: string;

test.beforeEach(async ({apiHelpers}) => {
	const workFlowDefinition = await postSingleApproverCopy(apiHelpers);

	workflowDefinitionId = workFlowDefinition.id;
	workflowDefinitionName = workFlowDefinition.name;
});

test.afterEach(async ({apiHelpers, scriptManagementPage}) => {
	await apiHelpers.headlessAdminWorkflow.deleteWorkflowDefinition(
		workflowDefinitionId
	);

	await scriptManagementPage.enableScriptManagementConfiguration();
});

test.describe('Manage condition node', () => {
	test('check if condition node will not be visible when script management is disabled', async ({
		conditionNode,
		processBuilderPage,
		scriptManagementPage,
	}) => {
		await scriptManagementPage.disableScriptManagementConfiguration();

		await processBuilderPage.goto();

		await processBuilderPage.clickWorkflowDefinitionName(
			workflowDefinitionName
		);

		await expect(conditionNode.conditionNodeSideBarItem).not.toBeVisible();
	});

	test('cannot save workflow definition with condition node when script management is disabled', async ({
		conditionNode,
		diagramViewPage,
		page,
		processBuilderPage,
		scriptManagementPage,
	}) => {
		await scriptManagementPage.enableScriptManagementConfiguration();

		await processBuilderPage.goto();

		await processBuilderPage.clickWorkflowDefinitionName(
			workflowDefinitionName
		);

		await conditionNode.dragConditionNodeToDiagram();

		await conditionNode.fillConditionNodeFields(
			'Groovy Condition Node',
			'Groovy',
			'scriptTest'
		);

		await diagramViewPage.saveWorkflowDefinition();

		await scriptManagementPage.disableScriptManagementConfiguration();

		await processBuilderPage.goto();

		await processBuilderPage.clickWorkflowDefinitionName(
			workflowDefinitionName
		);

		await diagramViewPage.saveWorkflowDefinition();

		await expect(page.getByText('Error Updating Definition')).toBeVisible();
	});
});

test.describe('Manage start node', () => {
	test('can add and edit node into diagram by drag and drop', async ({
		diagramViewPage,
		nodePropertiesSidebarPage,
		processBuilderPage,
	}) => {
		const newLabel = 'Start Node Edited';

		await processBuilderPage.goto();

		await processBuilderPage.clickWorkflowDefinitionName(
			workflowDefinitionName
		);

		await nodePropertiesSidebarPage.dragNodeToDiagram('Start', 200, 200);

		await nodePropertiesSidebarPage.nodeLabelInput.fill(newLabel);

		await diagramViewPage.saveWorkflowDefinition();

		expect(nodePropertiesSidebarPage.nodeLabelInput).toHaveValue(newLabel);

		expect(
			diagramViewPage.diagramNodes.filter({hasText: newLabel})
		).toBeVisible();
	});
});

test.describe('Manage task node', () => {
	test(
		'shows which node is being edited in the properties panel',
		{tag: '@LPD-120363'},
		async ({
			diagramViewPage,
			nodePropertiesSidebarPage,
			processBuilderPage,
		}) => {
			const {nodeLabelInput, sidebar, sidebarHeader} =
				nodePropertiesSidebarPage;

			await test.step('Open a workflow definition', async () => {
				await processBuilderPage.goto();

				await processBuilderPage.clickWorkflowDefinitionName(
					workflowDefinitionName
				);
			});

			await test.step('Open the task node and check the panel width, node type, and help icon', async () => {
				await diagramViewPage.clickNode('review');

				await expect(sidebar).toHaveCSS('width', '480px');
				await expect(
					sidebarHeader.getByText('Task', {exact: true})
				).toBeVisible();
				await expect(
					sidebarHeader.getByRole('img', {
						name: 'Ask a user to work on the item.',
					})
				).toBeVisible();
			});

			await test.step('Enter a long label and check that it stays on one line in the header', async () => {
				const label = sidebarHeader.getByText('review', {exact: true});

				const {height} = await label.boundingBox();

				const longLabel = 'Review the content before publishing it. '
					.repeat(5)
					.trim();

				await nodeLabelInput.fill(longLabel);

				const longLabelHeading = sidebarHeader.getByText(longLabel, {
					exact: true,
				});

				await expect(longLabelHeading).toBeVisible();
				await expect(longLabelHeading).toHaveCSS(
					'height',
					`${height}px`
				);
				await expect(sidebar).toHaveCSS('width', '480px');
			});
		}
	);
});
