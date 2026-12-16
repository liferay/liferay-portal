/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {fetch} from 'frontend-js-web';

import {Launch} from '../types/Launch';
import {WORKFLOW_STATUS} from '../utils/constants';

const DEFAULT_HEADERS = {
	'Content-Type': 'application/json',
};

const LAUNCH_SETS_URL = '/o/launch-sets';

export type RequestResult =
	| {data: {redirect?: string}; error: null}
	| {data: null; error: string | null};

async function postLaunchAction(
	url: string,
	body: FormData
): Promise<RequestResult> {
	try {
		const response = await fetch(url, {
			body,
			method: 'POST',
		});

		if (response.status === 401) {
			window.location.reload();

			return {data: null, error: null};
		}

		const {error, redirect, validationError} = await response.json();

		if (error || validationError) {
			return {data: null, error: error || validationError};
		}

		return {data: {redirect}, error: null};
	}
	catch (error) {
		return {
			data: null,
			error: Liferay.Language.get('an-unexpected-error-occurred'),
		};
	}
}

async function getLaunch(id: number): Promise<Launch> {
	const response = await fetch(`${LAUNCH_SETS_URL}/${id}`, {
		headers: DEFAULT_HEADERS,
	});

	if (!response.ok) {
		throw new Error(Liferay.Language.get('unable-to-load-a-launch'));
	}

	return response.json();
}

function getItemSelectorURL(excludeLaunchIds: number[]): string {
	let filter = `status in (${WORKFLOW_STATUS.DRAFT}, ${WORKFLOW_STATUS.SCHEDULED})`;

	if (excludeLaunchIds.length) {
		filter += ` and not (id in (${excludeLaunchIds
			.map((launchId) => `'${launchId}'`)
			.join(', ')}))`;
	}

	return `${LAUNCH_SETS_URL}?filter=${encodeURIComponent(filter)}`;
}

async function getLaunches({pageSize = 50}: {pageSize?: number} = {}): Promise<
	Launch[]
> {
	const response = await fetch(`${LAUNCH_SETS_URL}?pageSize=${pageSize}`, {
		headers: DEFAULT_HEADERS,
	});

	if (!response.ok) {
		throw new Error(Liferay.Language.get('unable-to-list-launches'));
	}

	const data = await response.json();

	return data.items || [];
}

async function patchLaunch({
	description,
	id,
	name,
}: {
	description: string;
	id: number;
	name: string;
}): Promise<Launch> {
	const response = await fetch(`${LAUNCH_SETS_URL}/${id}`, {
		body: JSON.stringify({description, name}),
		headers: DEFAULT_HEADERS,
		method: 'PATCH',
	});

	if (!response.ok) {
		throw new Error(Liferay.Language.get('unable-to-save-a-launch'));
	}

	return response.json();
}

async function postLaunch({
	description,
	name,
}: {
	description: string;
	name: string;
}): Promise<Launch> {
	const response = await fetch(LAUNCH_SETS_URL, {
		body: JSON.stringify({
			description,
			name,
			status: {code: WORKFLOW_STATUS.DRAFT},
		}),
		headers: DEFAULT_HEADERS,
		method: 'POST',
	});

	if (!response.ok) {
		const error = await response.json().catch(() => ({}));

		throw new Error(
			error.title || Liferay.Language.get('unable-to-create-a-launch')
		);
	}

	return response.json();
}

function scheduleLaunch(scheduleLaunchURL: string, body: FormData) {
	return postLaunchAction(scheduleLaunchURL, body);
}

function unscheduleLaunch(unscheduleLaunchURL: string) {
	return postLaunchAction(unscheduleLaunchURL, new FormData());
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
