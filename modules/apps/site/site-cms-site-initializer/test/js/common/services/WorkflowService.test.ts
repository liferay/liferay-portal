/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import ApiHelper from '../../../../src/main/resources/META-INF/resources/js/common/services/ApiHelper';
import {getWorkflowTasksAssignedToMe} from '../../../../src/main/resources/META-INF/resources/js/common/services/WorkflowService';

describe('WorkflowService.getWorkflowTasksAssignedToMe', () => {
	const getWorkflowTask = (assetType: string) => ({
		completed: false,
		id: 1,
		name: 'review',
		objectReviewed: {assetTitle: 'Asset Title', assetType, id: 2},
		workflowLogs: [
			{
				auditPerson: {image: '/image', name: 'Test Test'},
				dateCreated: '2026-12-09T10:00:00Z',
				id: 3,
				type: 'TaskAssign',
			},
		],
	});

	const mockWorkflowTasks = (assetType: string) =>
		jest.spyOn(ApiHelper, 'get').mockResolvedValue({
			data: {items: [getWorkflowTask(assetType)], totalCount: 1},
			error: null,
		} as any);

	afterEach(() => {
		jest.restoreAllMocks();
	});

	it('returns the tasks whose asset type is translated to the language of the user', async () => {
		Liferay.ThemeDisplay.getLanguageId = jest.fn(() => 'es_ES');

		mockWorkflowTasks('Contenido web básico');

		const {items, totalCount} = await getWorkflowTasksAssignedToMe({
			objectDefinitions: [
				{
					defaultLanguageId: 'en_US',
					label: {
						en_US: 'Basic Web Content',
						es_ES: 'Contenido web básico',
					},
				},
			],
			page: 1,
			pageSize: 8,
		});

		expect(totalCount).toBe(1);
		expect(items[0].objectReviewed.assetTitle).toBe('Asset Title');
	});

	it('returns the tasks whose asset type has no translation for the language of the user', async () => {
		Liferay.ThemeDisplay.getLanguageId = jest.fn(() => 'es_ES');

		mockWorkflowTasks('Basic Web Content');

		const {totalCount} = await getWorkflowTasksAssignedToMe({
			objectDefinitions: [
				{
					defaultLanguageId: 'en_US',
					label: {en_US: 'Basic Web Content'},
				},
			],
			page: 1,
			pageSize: 8,
		});

		expect(totalCount).toBe(1);
	});
});
