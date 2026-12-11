/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import '@testing-library/jest-dom';
import {FDS_EVENT} from '@liferay/frontend-data-set-web';
import {render, screen, waitFor} from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import React from 'react';

import {cmpWorkflowTasksFDSAtom} from '../../js/components/props_transformer/atoms';
import WorkflowTasksOverview from '../../js/components/task/WorkflowTasksOverview';
import {mockFetch} from '../js/__mocks__/frontend-js-web';

const mockSetWorkflowTasksFDSState = jest.fn();
const mockUseLiferayState = jest.fn();

jest.mock('@liferay/frontend-js-state-web/react', () => ({
	useLiferayState: (...args: any[]) => mockUseLiferayState(...args),
}));

jest.mock('@liferay/site-cms-site-initializer', () => ({
	TasksQuickFilters: jest.requireActual(
		'@liferay/site-cms-site-initializer/src/main/resources/META-INF/resources/js/main_view/tasks/TasksQuickFilters'
	).default,
}));

function mockWorkflowTasksResponse(totalCount: number) {
	return {
		json: async () => ({totalCount}),
		ok: true,
	} as Response;
}

function mockWorkflowTasksCounts({
	completed,
	overdue,
	pending,
}: {
	completed: number;
	overdue: number;
	pending: number;
}) {
	mockFetch
		.mockResolvedValueOnce(mockWorkflowTasksResponse(completed))
		.mockResolvedValueOnce(mockWorkflowTasksResponse(overdue))
		.mockResolvedValueOnce(mockWorkflowTasksResponse(pending));
}

describe('WorkflowTasksOverview', () => {
	const eventHandlers: Record<string, Function[]> = {};

	beforeEach(() => {
		jest.clearAllMocks();

		Object.keys(eventHandlers).forEach((key) => {
			delete eventHandlers[key];
		});

		(global as any).Liferay.ThemeDisplay.getTimeZone = () => 'UTC';

		(global as any).Liferay.on = jest.fn(
			(event: string, handler: Function) => {
				if (!eventHandlers[event]) {
					eventHandlers[event] = [];
				}

				eventHandlers[event].push(handler);
			}
		);

		(global as any).Liferay.detach = jest.fn(
			(event: string, handler: Function) => {
				if (eventHandlers[event]) {
					eventHandlers[event] = eventHandlers[event].filter(
						(h) => h !== handler
					);
				}
			}
		);

		(global as any).Liferay.fire = jest.fn(
			(event: string, data?: unknown) => {
				(eventHandlers[event] || []).forEach((fn) => fn(data));
			}
		);

		mockUseLiferayState.mockReturnValue([
			{
				filters: [
					{
						active: false,
						id: 'completed',
						selectedData: {
							exclude: false,
							selectedItems: [],
						},
					},
					{
						active: false,
						id: 'dueDate',
						selectedData: {
							from: null,
							to: null,
						},
					},
					{
						active: true,
						id: 'assetType',
						selectedData: {
							exclude: false,
							selectedItems: [
								{
									label: 'Blog',
									value: 'blog',
								},
							],
						},
					},
				],
				search: {
					query: '',
				},
			},
			mockSetWorkflowTasksFDSState,
		]);
	});

	it('clicking quick filters replaces the filters of the workflow tasks data set', async () => {
		mockWorkflowTasksCounts({completed: 20, overdue: 5, pending: 30});

		render(
			<WorkflowTasksOverview filterURL="/o/search/v1.0/search?filter=test" />
		);

		await userEvent.click(
			await screen.findByRole('button', {name: /completed$/})
		);

		expect(mockUseLiferayState).toHaveBeenCalledWith(
			cmpWorkflowTasksFDSAtom
		);

		expect(mockSetWorkflowTasksFDSState).toHaveBeenCalledWith(
			expect.objectContaining({
				filters: [
					expect.objectContaining({
						active: true,
						id: 'completed',
						selectedData: {
							exclude: false,
							selectedItems: [
								{
									label: 'completed',
									value: 'true',
								},
							],
						},
					}),
					expect.objectContaining({
						active: false,
						id: 'dueDate',
						selectedData: undefined,
					}),
					expect.objectContaining({
						active: false,
						id: 'assetType',
						selectedData: undefined,
					}),
				],
			})
		);

		mockSetWorkflowTasksFDSState.mockClear();

		const now = new Date();

		await userEvent.click(screen.getByRole('button', {name: /overdue$/}));

		expect(mockSetWorkflowTasksFDSState).toHaveBeenCalledWith(
			expect.objectContaining({
				filters: [
					expect.objectContaining({
						active: true,
						id: 'completed',
						selectedData: {
							exclude: false,
							selectedItems: [
								{
									label: 'pending',
									value: 'false',
								},
							],
						},
					}),
					expect.objectContaining({
						active: true,
						id: 'dueDate',
						selectedData: {
							exclude: false,
							from: null,
							to: expect.objectContaining({
								day: now.getUTCDate(),
								month: now.getUTCMonth() + 1,
								year: now.getUTCFullYear(),
							}),
						},
					}),
					expect.objectContaining({
						active: false,
						id: 'assetType',
						selectedData: undefined,
					}),
				],
			})
		);
	});

	it('refetches the counts only when the workflow tasks data set is updated', async () => {
		mockWorkflowTasksCounts({completed: 20, overdue: 5, pending: 30});
		mockWorkflowTasksCounts({completed: 21, overdue: 6, pending: 31});

		render(
			<WorkflowTasksOverview filterURL="/o/search/v1.0/search?filter=test" />
		);

		await screen.findByText('30');

		(global as any).Liferay.fire(FDS_EVENT.DISPLAY_UPDATED, {
			id: 'com.liferay.content.marketing.platform.web-project-tasks',
		});

		expect(mockFetch).toHaveBeenCalledTimes(3);

		(global as any).Liferay.fire(FDS_EVENT.DISPLAY_UPDATED, {
			id: 'com.liferay.content.marketing.platform.web-workflow-tasks',
		});

		expect(await screen.findByText('31')).toBeInTheDocument();
		expect(screen.getByText('6')).toBeInTheDocument();
		expect(screen.getByText('21')).toBeInTheDocument();
	});

	it('renders nothing and skips the fetch when filterURL is missing', async () => {
		const {container} = render(<WorkflowTasksOverview />);

		await waitFor(() => {
			expect(container.firstChild).toBeNull();
		});

		expect(mockFetch).not.toHaveBeenCalled();
	});

	it('renders nothing when the fetch fails', async () => {
		const consoleError = jest
			.spyOn(console, 'error')
			.mockImplementation(() => {});

		mockFetch.mockRejectedValueOnce(new Error('network error'));

		const {container} = render(
			<WorkflowTasksOverview filterURL="/o/search/v1.0/search?filter=test" />
		);

		await waitFor(() => {
			expect(consoleError).toHaveBeenCalled();
		});

		expect(container.firstChild).toBeEmptyDOMElement();

		consoleError.mockRestore();
	});

	it('renders nothing when there are no workflow tasks', async () => {
		mockWorkflowTasksCounts({completed: 0, overdue: 0, pending: 0});

		const {container} = render(
			<WorkflowTasksOverview filterURL="/o/search/v1.0/search?filter=test" />
		);

		await waitFor(() => {
			expect(mockFetch).toHaveBeenCalledTimes(3);
		});

		expect(container.firstChild).toBeEmptyDOMElement();
	});

	it('renders the pending, overdue and completed counts', async () => {
		mockWorkflowTasksCounts({completed: 20, overdue: 5, pending: 30});

		render(
			<WorkflowTasksOverview filterURL="/o/search/v1.0/search?filter=test" />
		);

		expect(
			await screen.findByRole('button', {name: /^30\s*pending$/})
		).toBeInTheDocument();
		expect(
			screen.getByRole('button', {name: /^5\s*overdue$/})
		).toBeInTheDocument();
		expect(
			screen.getByRole('button', {name: /^20\s*completed$/})
		).toBeInTheDocument();

		expect(mockFetch).toHaveBeenCalledWith(
			'/o/search/v1.0/search?filter=%28test%29+and+%28completed+eq+true%29&pageSize=1'
		);
		expect(mockFetch).toHaveBeenCalledWith(
			expect.stringMatching(
				/^\/o\/search\/v1\.0\/search\?filter=%28test%29\+and\+%28completed\+eq\+false\+and\+dueDate\+le\+[^&+]+%29&pageSize=1$/
			)
		);
		expect(mockFetch).toHaveBeenCalledWith(
			'/o/search/v1.0/search?filter=%28test%29+and+%28completed+eq+false%29&pageSize=1'
		);
	});
});
