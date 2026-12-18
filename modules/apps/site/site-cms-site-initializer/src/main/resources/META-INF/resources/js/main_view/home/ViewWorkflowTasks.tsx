/**
 * SPDX-FileCopyrightText: (c) 2025 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import ClayLink from '@clayui/link';
import {
	FrontendDataSet,
	IInternalRenderer,
	IItemsActions,
} from '@liferay/frontend-data-set-web';
import {sub} from 'frontend-js-web';
import React, {useCallback, useEffect, useState} from 'react';

import {
	CMPTask,
	getPendingCMPTasks,
} from '../../common/services/CMPTaskService';
import {getWorkflowTasksAssignedToMe} from '../../common/services/WorkflowService';
import {WorkflowTask} from '../../common/types/WorkflowTask';
import {FDS_EVENT_ACTION_PERFORMED} from '../../common/utils/constants';
import getCMSSectionURL from '../dashboard/governance/getCMSSectionURL';
import getSectionHref, {
	toFDSConfigFilters,
} from '../dashboard/governance/getSectionHref';
import CMPTaskRenderer from '../props_transformer/cell_renderers/CMPTaskRenderer';
import WorkflowTaskRenderer from '../props_transformer/cell_renderers/WorkflowTaskRenderer';
import {onWorkflowTaskActionClick} from '../tasks/onWorkflowTaskActionClick';
import {TASK_QUICK_FILTER_UPDATES} from '../tasks/taskQuickFilterUpdates';

const MAX_TASKS = 8;

const NO_ACTIONS = {};

const VIEWS = [
	{
		contentRenderer: 'table',
		label: 'Table',
		name: 'table',
		schema: {
			accessibleNameField: 'objectReviewed.assetTitle',
			fields: [
				{
					contentRenderer: 'workflowTaskTableCellRenderer',
					fieldName: 'renderer',
					label: Liferay.Language.get('renderer'),
				},
			],
		},
		style: 'fluid',
		thumbnail: 'table',
	},
];

type AssigneeFilter = {id: string; value: number | string};

type CMPTaskItem = CMPTask & {actions: typeof NO_ACTIONS; cmpTaskURL: string};

type WorkflowTaskItem = WorkflowTask & {embedded: WorkflowTask};

type TaskItem = CMPTaskItem | WorkflowTaskItem;

function isCMPTaskItem(taskItem: TaskItem): taskItem is CMPTaskItem {
	return 'cmpTaskURL' in taskItem;
}

async function getCMPTaskItems(
	cmpAssignTo: string,
	cmpTaskClassNameId?: string
): Promise<CMPTaskItem[]> {
	if (!cmpTaskClassNameId) {
		return [];
	}

	const cmpTasks = await getPendingCMPTasks({
		assignTo: cmpAssignTo,
		pageSize: MAX_TASKS,
	});

	const searchParams = new URLSearchParams({
		redirect: window.location.pathname + window.location.search,
	});

	return cmpTasks.map((cmpTask) => ({
		...cmpTask,
		actions: NO_ACTIONS,
		cmpTaskURL: `${getCMSSectionURL(
			`e/task/${cmpTaskClassNameId}/${cmpTask.id}`
		)}?${searchParams}`,
	}));
}

function getTaskTime(taskItem: TaskItem) {
	return new Date(
		isCMPTaskItem(taskItem) ? taskItem.dateModified : taskItem.assignedDate
	).getTime();
}

function getTasksHref(
	assigneeFilter: AssigneeFilter,
	cmpTaskClassNameId: string | undefined,
	tasksSectionFDSName: string
) {
	const pendingFilters = cmpTaskClassNameId
		? []
		: toFDSConfigFilters(TASK_QUICK_FILTER_UPDATES.pending());

	return getSectionHref('tasks', tasksSectionFDSName, {
		filters: [
			{
				id: assigneeFilter.id,
				selectedData: {
					exclude: false,
					selectedItems: [
						{
							label: Liferay.ThemeDisplay.getUserName(),
							value: assigneeFilter.value,
						},
					],
				},
			},
			...pendingFilters,
		],
	});
}

function TaskRenderer({itemData}: {itemData: TaskItem}) {
	return isCMPTaskItem(itemData) ? (
		<CMPTaskRenderer itemData={itemData} />
	) : (
		<WorkflowTaskRenderer itemData={itemData} />
	);
}

export default function ViewWorkflowTasks({
	assigneeFilter,
	cmpTaskClassNameId,
	fdsActionDropdownItems,
	id,
	objectDefinitions,
	tasksSectionFDSName,
	workflowTaskURL,
}: {
	assigneeFilter: AssigneeFilter;
	cmpTaskClassNameId?: string;
	fdsActionDropdownItems: IItemsActions[];
	id: string;
	objectDefinitions: any[];
	tasksSectionFDSName: string;
	workflowTaskURL: string;
}) {
	const [tasks, setTasks] = useState<TaskItem[]>([]);

	const cmpAssignTo = String(assigneeFilter.value);

	const getTasks = useCallback(async () => {
		try {
			const [cmpTaskItems, {items: workflowTasks}] = await Promise.all([
				getCMPTaskItems(cmpAssignTo, cmpTaskClassNameId),
				getWorkflowTasksAssignedToMe({
					objectDefinitions,
					page: 1,
					pageSize: MAX_TASKS,
				}),
			]);

			const taskItems: TaskItem[] = [
				...cmpTaskItems,
				...workflowTasks.map((item) => {
					const workflowTask = {...item, workflowTaskURL};

					return {...workflowTask, embedded: workflowTask};
				}),
			];

			taskItems.sort(
				(taskItem1, taskItem2) =>
					getTaskTime(taskItem2) - getTaskTime(taskItem1)
			);

			setTasks(taskItems.slice(0, MAX_TASKS));
		}
		catch (error) {
			setTasks([]);
		}
	}, [cmpAssignTo, cmpTaskClassNameId, objectDefinitions, workflowTaskURL]);

	useEffect(() => {
		getTasks();
	}, [getTasks]);

	useEffect(() => {
		const handleActionPerformed = (event?: {id?: string}) => {
			if (event?.id === id) {
				getTasks();
			}
		};

		Liferay.on(FDS_EVENT_ACTION_PERFORMED, handleActionPerformed);

		return () => {
			Liferay.detach(FDS_EVENT_ACTION_PERFORMED, handleActionPerformed);
		};
	}, [getTasks, id]);

	return (
		<div className="container-fluid-max p-2 p-sm-3">
			<div className="align-items-center d-flex justify-content-between mb-4">
				<span
					aria-level={2}
					className="font-weight-semi-bold text-4"
					role="heading"
				>
					{Liferay.Language.get('my-tasks')}
				</span>

				<ClayLink
					aria-label={sub(
						Liferay.Language.get('view-all-x'),
						Liferay.Language.get('my-tasks')
					)}
					borderless
					className="font-weight-semi-bold text-3"
					href={getTasksHref(
						assigneeFilter,
						cmpTaskClassNameId,
						tasksSectionFDSName
					)}
					small
				>
					{Liferay.Language.get('view-all')}
				</ClayLink>
			</div>

			<div className="cms-fds-fluid cms-home-my-tasks cms-section custom-empty-state table-valign-top">
				<FrontendDataSet
					customRenderers={{
						tableCell: [
							{
								component: TaskRenderer,
								name: 'workflowTaskTableCellRenderer',
								type: 'internal',
							} as IInternalRenderer,
						],
					}}
					emptyState={{
						description: Liferay.Language.get(
							'there-are-no-tasks-assigned-to-you'
						),
						image: '/states/cms_empty_state_tasks.svg',
						title: Liferay.Language.get('no-tasks-yet'),
					}}
					hideManagementBarInEmptyState
					id={id}
					items={tasks}
					itemsActions={fdsActionDropdownItems}
					onActionDropdownItemClick={(
						props: Parameters<typeof onWorkflowTaskActionClick>[0]
					) =>
						onWorkflowTaskActionClick({
							...props,
							loadData: getTasks,
						})
					}
					showManagementBar={false}
					showPagination={false}
					showSearch={false}
					showSelectAll={false}
					views={VIEWS}
				/>
			</div>
		</div>
	);
}
