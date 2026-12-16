/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {Launch} from '../types/Launch';
import {WORKFLOW_STATUS} from '../utils/constants';
import ApiHelper, {RequestResult} from './ApiHelper';

const LAUNCH_SETS_URL = '/o/launch-sets';

function getItemSelectorURL(excludeLaunchIds: number[]): string {
	let filter = `status in (${WORKFLOW_STATUS.DRAFT}, ${WORKFLOW_STATUS.SCHEDULED})`;

	if (excludeLaunchIds.length) {
		filter += ` and not (id in (${excludeLaunchIds
			.map((launchId) => `'${launchId}'`)
			.join(', ')}))`;
	}

	return `${LAUNCH_SETS_URL}?filter=${encodeURIComponent(filter)}`;
}

function getLaunch(id: number, {signal}: {signal?: AbortSignal} = {}) {
	return ApiHelper.get<Launch>(`${LAUNCH_SETS_URL}/${id}`, {
		errorDefaultMessage: Liferay.Language.get('unable-to-load-a-launch'),
		signal,
	});
}

async function getLaunches({pageSize = 50}: {pageSize?: number} = {}): Promise<
	RequestResult<Launch[]>
> {
	const result = await ApiHelper.get<{items?: Launch[]}>(
		`${LAUNCH_SETS_URL}?pageSize=${pageSize}`,
		{errorDefaultMessage: Liferay.Language.get('unable-to-list-launches')}
	);

	if (result.error !== null) {
		return result;
	}

	return {data: result.data?.items ?? [], error: null};
}

function patchLaunch({
	description,
	id,
	name,
}: {
	description: string;
	id: number;
	name: string;
}) {
	return ApiHelper.patch<Launch>(
		`${LAUNCH_SETS_URL}/${id}`,
		{description, name},
		{errorDefaultMessage: Liferay.Language.get('unable-to-save-a-launch')}
	);
}

function postLaunch({description, name}: {description: string; name: string}) {
	return ApiHelper.post<Launch>(
		LAUNCH_SETS_URL,
		{description, name, status: {code: WORKFLOW_STATUS.DRAFT}},
		{errorDefaultMessage: Liferay.Language.get('unable-to-create-a-launch')}
	);
}

function scheduleLaunch(scheduleLaunchURL: string, body: FormData) {
	return ApiHelper.postFormData<{redirect?: string}>(scheduleLaunchURL, body);
}

function unscheduleLaunch(unscheduleLaunchURL: string) {
	return ApiHelper.postFormData<{redirect?: string}>(
		unscheduleLaunchURL,
		new FormData()
	);
}

export default {
	getItemSelectorURL,
	getLaunch,
	getLaunches,
	patchLaunch,
	postLaunch,
	scheduleLaunch,
	unscheduleLaunch,
};
