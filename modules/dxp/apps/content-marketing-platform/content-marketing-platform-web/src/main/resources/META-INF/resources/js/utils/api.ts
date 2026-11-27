/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {TSort} from '@liferay/frontend-data-set-web';
import {ApiHelper} from '@liferay/site-cms-site-initializer';

import {SUBTASKS_NESTED_FIELDS} from './constants';
import {
	ChangeTransition,
	ISubtaskObjectEntry,
	ITask,
	ITaskObjectEntry,
} from './types';

type WorkflowTaskAssignee = {
	assignableUsers: Array<{id: number; name: string}>;
	workflowTaskId: number;
};

export async function bulkAssignWorkflowTasks(
	assignments: Array<{assigneeId: number; workflowTaskId: number}>
) {
	return ApiHelper.patch(
		assignments,
		'/o/headless-admin-workflow/v1.0/workflow-tasks/assign-to-user'
	);
}

export async function bulkChangeWorkflowTaskTransitions(
	changeTransitions: ChangeTransition[]
) {
	return ApiHelper.patch(
		changeTransitions,
		'/o/headless-admin-workflow/v1.0/workflow-tasks/change-transition'
	);
}

export async function bulkUpdateWorkflowTaskDueDate(
	updates: Array<{dueDate: string; workflowTaskId: number}>
) {
	return ApiHelper.patch(
		updates,
		'/o/headless-admin-workflow/v1.0/workflow-tasks/update-due-date'
	);
}

export async function deleteTaskById({taskId}: {taskId: string}) {
	return await ApiHelper.delete(`/o/cmp/tasks/${taskId}`);
}

export async function getAllProjects(cmpProjectObjectDefinitionId: number) {
	return await ApiHelper.get(
		`/o/search/v1.0/search?emptySearch=true&filter=objectDefinitionId eq ${cmpProjectObjectDefinitionId}&nestedFields=embedded`
	);
}

export async function getAllStates() {
	return await ApiHelper.get(
		'/o/headless-admin-list-type/v1.0/list-type-definitions/by-external-reference-code/L_CMP_STATES/list-type-entries'
	);
}

export async function getAssignableUsersForWorkflowTasks(
	workflowTaskIds: number[]
) {
	return ApiHelper.post<{
		workflowTaskAssignableUsers: WorkflowTaskAssignee[];
	}>('/o/headless-admin-workflow/v1.0/workflow-tasks/assignable-users', {
		workflowTaskIds,
	});
}

export async function getProcessingBulkActionTasksCount() {
	const {data} = await ApiHelper.get<{totalCount: number}>(
		`/o/cms/bulk-action-tasks?filter=${encodeURIComponent(
			"executionStatus eq 'initial' or executionStatus eq 'started'"
		)}&pageSize=1`
	);

	return data?.totalCount ?? 0;
}

/**
 * Reuses the search URL of the tasks data set, so the subtasks come back in
 * the same shape as the data set items.
 */
export async function getSubtasks({
	apiURL,
	parentTaskId,
	sorts = [],
}: {
	apiURL: string;
	parentTaskId: number;
	sorts?: TSort[];
}) {
	const url = new URL(
		Liferay.ThemeDisplay.getPortalURL() +
			Liferay.ThemeDisplay.getPathContext() +
			apiURL
	);

	const filter = url.searchParams.get('filter');
	const nestedFields = url.searchParams.get('nestedFields');

	url.searchParams.set(
		'filter',
		[filter, `cmpParentTaskId eq ${parentTaskId}`]
			.filter(Boolean)
			.join(' and ')
	);
	url.searchParams.set(
		'nestedFields',
		[nestedFields, SUBTASKS_NESTED_FIELDS].filter(Boolean).join(',')
	);
	url.searchParams.set('pageSize', '200');

	const sortParameter = sorts
		.filter((sort) => sort.active !== false)
		.map((sort) => `${sort.key}:${sort.direction}`)
		.join(',');

	if (sortParameter) {
		url.searchParams.set('sort', sortParameter);
	}

	return await ApiHelper.get<{items: ITask[]}>(url.toString());
}

export async function getTaskById({taskId}: {taskId: string}) {
	return await ApiHelper.get<ITaskObjectEntry>(`/o/cmp/tasks/${taskId}`);
}

export async function getTasks({
	filter,
	scopeKey,
}: {
	filter: string;
	scopeKey: string;
}) {
	return await ApiHelper.get<{items: ISubtaskObjectEntry[]}>(
		`/o/cmp/tasks/scopes/${scopeKey}?fields=id,r_cmpTaskToCMPTasks_c_cmpTaskId,state&filter=${encodeURIComponent(filter)}&pageSize=-1`
	);
}

export async function getTasksByParentTaskIds({
	scopeKey,
	taskIds,
}: {
	scopeKey: string;
	taskIds: number[];
}) {
	return await ApiHelper.get<{items: Array<{id: number}>}>(
		`/o/cmp/tasks/scopes/${scopeKey}?${new URLSearchParams({
			fields: 'id',
			filter: `r_cmpTaskToCMPTasks_c_cmpTaskId in (${taskIds
				.map((taskId) => `'${taskId}'`)
				.join(', ')})`,
			pageSize: '-1',
		})}`
	);
}

export async function getTasksCount(apiURL: string) {
	const url = new URL(
		Liferay.ThemeDisplay.getPortalURL() +
			Liferay.ThemeDisplay.getPathContext() +
			apiURL
	);

	url.searchParams.delete('nestedFields');
	url.searchParams.set('pageSize', '1');

	const {data} = await ApiHelper.get<{totalCount: number}>(url.toString());

	return data?.totalCount;
}

export async function getUserAccount(id: string) {
	return ApiHelper.get(`/o/headless-admin-user/v1.0/user-accounts/${id}`)
		.then((response) => {
			return response.data;
		})
		.catch(() => {
			throw new Error('Failed to fetch user data.');
		});
}

export async function getVocabularyByExternalReferenceCode({
	siteGroupId,
	vocabularyERC,
}: {
	siteGroupId: number | string;
	vocabularyERC: string;
}) {
	return await ApiHelper.get<{id: number}>(
		`/o/headless-admin-taxonomy/v1.0/sites/${siteGroupId}/taxonomy-vocabularies/by-external-reference-code/${vocabularyERC}`
	);
}

export async function patchProjectById({
	body,
	projectId,
}: {
	body: {[key: string]: any};
	projectId: string;
}) {
	return await ApiHelper.patch(body, `/o/cmp/projects/${projectId}`);
}

export async function patchTaskById({
	body,
	taskId,
}: {
	body: {[key: string]: any};
	taskId: string;
}) {
	return await ApiHelper.patch<ITaskObjectEntry>(
		body,
		`/o/cmp/tasks/${taskId}`
	);
}

export async function postSubscribeTaskByExternalReferenceCode({
	externalReferenceCode,
	scopeKey,
}: {
	externalReferenceCode: string;
	scopeKey: string;
}) {
	return await ApiHelper.post(
		`/o/cmp/tasks/scopes/${scopeKey}/by-external-reference-code/${externalReferenceCode}/subscribe`
	);
}

export async function postUnsubscribeTaskByExternalReferenceCode({
	externalReferenceCode,
	scopeKey,
}: {
	externalReferenceCode: string;
	scopeKey: string;
}) {
	return await ApiHelper.post(
		`/o/cmp/tasks/scopes/${scopeKey}/by-external-reference-code/${externalReferenceCode}/unsubscribe`
	);
}

export async function postTaskByScope({
	body,
	scopeKey,
}: {
	body: {[key: string]: any};
	scopeKey: string;
}) {
	return await ApiHelper.post(`/o/cmp/tasks/scopes/${scopeKey}`, body);
}
