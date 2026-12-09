/**
 * SPDX-FileCopyrightText: (c) 2025 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import getPaginatedList from '../../main_view/home/util/getPaginatedList';
import {AssignableUser} from '../types/AssignableUser';
import {Workflow} from '../types/Workflow';
import {WorkflowTask} from '../types/WorkflowTask';
import ApiHelper from './ApiHelper';

export async function getWorkflowDefinitions(): Promise<Workflow[]> {
	return await ApiHelper.getAll<Workflow>({
		url: '/o/headless-admin-workflow/v1.0/workflow-definitions',
	});
}

export async function getWorkflowTasksAssignedToMe({
	objectDefinitions,
	page,
	pageSize,
}: {
	objectDefinitions: any[];
	page: number;
	pageSize: number;
}): Promise<{items: WorkflowTask[]; totalCount: number}> {
	let fetchUrl =
		'/o/headless-admin-workflow/v1.0/workflow-tasks/assigned-to-me?nestedFields=workflowLogs&';

	fetchUrl =
		fetchUrl +
		new URLSearchParams({
			page: String(-1),
			pageSize: String(-1),
		}).toString();

	const {data, error} = await ApiHelper.get<{
		items: WorkflowTask[];
		totalCount: number;
	}>(fetchUrl);

	if (data) {
		const languageId = Liferay.ThemeDisplay.getLanguageId();

		const assetTypes = objectDefinitions.map(
			(item) =>
				item.label[languageId] ?? item.label[item.defaultLanguageId]
		);

		const filteredWorkflowTasks = data.items.filter(
			(item) =>
				!item.completed &&
				(item.name === 'review' || item.name === 'update') &&
				assetTypes.includes(item.objectReviewed.assetType)
		);

		const assignedWorkflowTasks = filteredWorkflowTasks.map(
			(workflowTask) => ({
				assignWorkflowLog: workflowTask.workflowLogs.find(
					(item) => item.type === 'TaskAssign'
				)!,
				workflowTask,
			})
		);

		assignedWorkflowTasks.sort(
			(a, b) =>
				new Date(b.assignWorkflowLog.dateCreated).getTime() -
					new Date(a.assignWorkflowLog.dateCreated).getTime() ||
				b.assignWorkflowLog.id - a.assignWorkflowLog.id
		);

		const transformedWorkflowTasks = assignedWorkflowTasks.map(
			({assignWorkflowLog, workflowTask}) => ({
				...workflowTask,
				assignedDate: assignWorkflowLog.dateCreated,
				auditUser: assignWorkflowLog.auditPerson.name,
				auditUserImageURL: assignWorkflowLog.auditPerson.image,
			})
		);

		return {
			items: getPaginatedList({
				delta: pageSize,
				items: transformedWorkflowTasks,
				page,
			}),
			totalCount: transformedWorkflowTasks.length,
		};
	}

	throw new Error(error);
}

export async function getPendingWorkflowTask({
	assetClassName,
	assetPrimaryKey,
}: {
	assetClassName: string;
	assetPrimaryKey: number;
}): Promise<WorkflowTask | null> {
	const {data: workflowInstancesData, error: workflowInstancesError} =
		await ApiHelper.get<{
			items: {id: number}[];
		}>(
			`/o/headless-admin-workflow/v1.0/workflow-instances?${new URLSearchParams(
				{
					assetClassName,
					assetPrimaryKey: String(assetPrimaryKey),
					completed: 'false',
				}
			).toString()}`
		);

	if (workflowInstancesError) {
		throw new Error(workflowInstancesError);
	}

	const workflowInstanceId = workflowInstancesData?.items?.[0]?.id;

	if (!workflowInstanceId) {
		return null;
	}

	const {data: workflowTasksData, error: workflowTasksError} =
		await ApiHelper.get<{
			items: WorkflowTask[];
		}>(
			`/o/headless-admin-workflow/v1.0/workflow-instances/${workflowInstanceId}/workflow-tasks`
		);

	if (workflowTasksError) {
		throw new Error(workflowTasksError);
	}

	const workflowTasks = workflowTasksData?.items ?? [];

	return (
		workflowTasks.find((workflowTask) => !workflowTask.completed) ?? null
	);
}

export async function getAssignableUsers(
	workflowTaskId: number
): Promise<AssignableUser[]> {
	const {data, error} = await ApiHelper.get<{items: AssignableUser[]}>(
		`/o/headless-admin-workflow/v1.0/workflow-tasks/${workflowTaskId}/assignable-users`
	);

	if (data) {
		return data.items;
	}

	throw new Error(error);
}

export async function assignToMe({
	comment,
	workflowTaskId,
}: {
	comment: string;
	workflowTaskId: number;
}) {
	return await ApiHelper.post<WorkflowTask>(
		`/o/headless-admin-workflow/v1.0/workflow-tasks/${workflowTaskId}/assign-to-me`,
		{
			comment,
			workflowTaskId,
		}
	);
}

export async function assignToUser({
	assigneeId,
	comment,
	workflowTaskId,
}: {
	assigneeId: number;
	comment: string;
	workflowTaskId: number;
}) {
	return await ApiHelper.post<WorkflowTask>(
		`/o/headless-admin-workflow/v1.0/workflow-tasks/${workflowTaskId}/assign-to-user`,
		{
			assigneeId,
			comment,
			workflowTaskId,
		}
	);
}

export async function updateDueDate({
	comment,
	dueDate,
	workflowTaskId,
}: {
	comment: string;
	dueDate: string;
	workflowTaskId: number;
}) {
	return await ApiHelper.post<WorkflowTask>(
		`/o/headless-admin-workflow/v1.0/workflow-tasks/${workflowTaskId}/update-due-date`,
		{
			comment,
			dueDate,
			workflowTaskId,
		}
	);
}

export async function transitionWorkflowState({
	comment,
	transitionName,
	workflowTaskId,
}: {
	comment: string;
	transitionName: string;
	workflowTaskId: number;
}) {
	return await ApiHelper.post<WorkflowTask>(
		`/o/headless-admin-workflow/v1.0/workflow-tasks/${workflowTaskId}/change-transition`,
		{
			comment,
			transitionName,
			workflowTaskId,
		}
	);
}
