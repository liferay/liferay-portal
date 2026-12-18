/**
 * SPDX-FileCopyrightText: (c) 2025 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import '@testing-library/jest-dom';
import {serializeFDSConfig} from '@liferay/frontend-data-set-web';
import {render, screen, waitFor, within} from '@testing-library/react';
import React from 'react';

import ApiHelper from '../../../../src/main/resources/META-INF/resources/js/common/services/ApiHelper';
import * as WorkflowService from '../../../../src/main/resources/META-INF/resources/js/common/services/WorkflowService';
import ViewWorkflowTasks from '../../../../src/main/resources/META-INF/resources/js/main_view/home/ViewWorkflowTasks';

jest.mock('@liferay/frontend-data-set-web', () => ({
	...(jest.requireActual('@liferay/frontend-data-set-web') as object),
	serializeFDSConfig: jest.fn(() => 'SERIALIZED_CONFIG'),
}));

describe('[CMS Dashboard] Components: ViewWorkflowTasks', () => {
	const defaultProps = {
		assigneeFilter: {id: 'assigneeClassPKs', value: 20164},
		fdsActionDropdownItems: [],
		id: 'myWorkflowTasksSection',
		objectDefinitions: [],
		tasksSectionFDSName: 'tasksSection',
		workflowTaskURL:
			'http://www.test.com/workflowTask?p_p_id=com_liferay_portal_workflow_task_web_portlet_MyWorkflowTaskPortlet',
	};

	const cmpProps = {
		...defaultProps,
		assigneeFilter: {id: 'cmpAssignTo', value: '20008_20164'},
		cmpTaskClassNameId: '36001',
		tasksSectionFDSName:
			'com.liferay.content.marketing.platform.web-all-tasks',
	};

	const getWorkflowTask = (dateCreated: string, id: number) => ({
		actions: {get: {}},
		completed: false,
		id,
		name: 'review',
		objectReviewed: {
			assetTitle: 'Asset Title',
			assetType: 'Basic Web Content',
			id,
		},
		workflowLogs: [
			{
				auditPerson: {image: '/image', name: 'Test Test'},
				dateCreated,
				id,
				type: 'TaskAssign',
			},
		],
	});

	afterEach(() => {
		jest.restoreAllMocks();
	});

	beforeEach(() => {
		Liferay.ThemeDisplay.getPathFriendlyURLPublic = jest.fn(() => '/web');
		Liferay.ThemeDisplay.getUserId = jest.fn(() => '20164');
		Liferay.ThemeDisplay.getUserName = jest.fn(() => 'Test Test');
	});

	it('links View All to the pending tasks assigned to the user', () => {
		render(<ViewWorkflowTasks {...defaultProps} />);

		expect(
			screen.getByRole('heading', {name: 'my-tasks'})
		).toBeInTheDocument();
		expect(screen.getByText('view-all').closest('a')).toHaveAttribute(
			'href',
			'/web/cms/tasks?tasksSection_fdsConfig=SERIALIZED_CONFIG'
		);
		expect(serializeFDSConfig).toHaveBeenCalledWith({
			filters: [
				{
					id: 'assigneeClassPKs',
					selectedData: {
						exclude: false,
						selectedItems: [{label: 'Test Test', value: 20164}],
					},
				},
				{
					id: 'completed',
					selectedData: {
						exclude: false,
						selectedItems: [{label: 'pending', value: 'false'}],
					},
				},
			],
		});
	});

	it('links View All to all the tasks assigned to the user when CMP is installed', () => {
		render(<ViewWorkflowTasks {...cmpProps} />);

		expect(screen.getByText('view-all').closest('a')).toHaveAttribute(
			'href',
			'/web/cms/tasks?com.liferay.content.marketing.platform.web-all-tasks_fdsConfig=SERIALIZED_CONFIG'
		);
		expect(serializeFDSConfig).toHaveBeenLastCalledWith({
			filters: [
				{
					id: 'cmpAssignTo',
					selectedData: {
						exclude: false,
						selectedItems: [
							{label: 'Test Test', value: '20008_20164'},
						],
					},
				},
			],
		});
	});

	it('lists the pending CMP tasks with the workflow tasks, the most recent first, when CMP is installed', async () => {
		const get = jest
			.spyOn(ApiHelper, 'get')
			.mockImplementation(async (url: string) => {
				const items = url.startsWith('/o/search/v1.0/search')
					? [
							{
								embedded: {
									actions: {get: {}},
									dateModified: '2026-12-10T10:00:00Z',
									id: 5,
									title: 'CMP Task Title',
								},
							},
						]
					: [
							getWorkflowTask('2026-12-09T10:00:00Z', 1),
							getWorkflowTask('2026-12-11T10:00:00Z', 2),
						];

				return {data: {items}, error: null} as any;
			});

		render(
			<ViewWorkflowTasks
				{...cmpProps}
				fdsActionDropdownItems={[
					{
						data: {id: 'view', permissionKey: 'get'},
						href: '/view',
						label: 'view',
					},
					{
						data: {id: 'assign', permissionKey: 'get'},
						label: 'assign',
					},
				]}
				objectDefinitions={[
					{
						defaultLanguageId: 'en_US',
						label: {en_US: 'Basic Web Content'},
					},
				]}
			/>
		);

		const cmpTaskLink = await screen.findByRole('link', {
			name: 'CMP Task Title',
		});

		expect(cmpTaskLink).toHaveAttribute(
			'href',
			'/web/cms/e/task/36001/5?redirect=%2F'
		);

		const rows = screen
			.getAllByRole('row')
			.filter(
				(row) =>
					row.contains(cmpTaskLink) ||
					within(row).queryByText(
						'x-sent-you-x-for-x-in-the-workflow'
					)
			);

		expect(rows).toHaveLength(3);
		expect(rows[1]).toContainElement(cmpTaskLink);

		expect(within(rows[0]).getByRole('button')).toBeInTheDocument();
		expect(within(rows[1]).queryByRole('button')).not.toBeInTheDocument();

		const searchURL = get.mock.calls
			.map(([url]) => url)
			.find((url) => url.startsWith('/o/search/v1.0/search'))!;

		expect(
			new URL(searchURL, 'http://localhost').searchParams.get('filter')
		).toBe(
			"objectDefinitionExternalReferenceCode eq 'l_cmp_task' and cmpAssignTo eq '20008_20164' and cmpState ne 'done'"
		);
	});

	it('requests the first 8 tasks assigned to the user', async () => {
		const getWorkflowTasksAssignedToMe = jest
			.spyOn(WorkflowService, 'getWorkflowTasksAssignedToMe')
			.mockResolvedValue({items: [], totalCount: 0});

		render(<ViewWorkflowTasks {...defaultProps} />);

		await waitFor(() =>
			expect(getWorkflowTasksAssignedToMe).toHaveBeenCalledWith({
				objectDefinitions: [],
				page: 1,
				pageSize: 8,
			})
		);
	});
});
