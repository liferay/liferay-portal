/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {
	LaunchEntry,
	LaunchEntrySummary,
	LaunchEntryVersion,
} from '../types/LaunchEntry';
import ApiHelper, {RequestResult} from './ApiHelper';

const LAUNCH_ENTRIES_URL = '/o/launch-entries';

function deleteLaunchEntry(id: number) {
	return ApiHelper.del(`${LAUNCH_ENTRIES_URL}/${id}`, {
		errorDefaultMessage: Liferay.Language.get(
			'unable-to-remove-a-launch-entry'
		),
	});
}

async function getLaunchEntries({
	className,
	classPK,
	launchSetId,
}: {
	className: string;
	classPK: number;
	launchSetId: number;
}): Promise<RequestResult<LaunchEntry[]>> {
	const filter = encodeURIComponent(
		`className eq '${className}' and classPK eq ${classPK} and r_launchSetToLaunchEntries_l_launchSetId eq '${launchSetId}'`
	);

	const result = await ApiHelper.get<{items?: LaunchEntry[]}>(
		`${LAUNCH_ENTRIES_URL}?filter=${filter}`,
		{
			errorDefaultMessage: Liferay.Language.get(
				'unable-to-list-launch-entries'
			),
		}
	);

	if (result.error !== null) {
		return result;
	}

	return {data: result.data?.items ?? [], error: null};
}

async function getLaunchEntriesForAsset({
	className,
	classPK,
}: {
	className: string;
	classPK: number;
}): Promise<RequestResult<LaunchEntry[]>> {
	const filter = encodeURIComponent(
		`className eq '${className}' and classPK eq ${classPK}`
	);

	const result = await ApiHelper.get<{items?: LaunchEntry[]}>(
		`${LAUNCH_ENTRIES_URL}?filter=${filter}&pageSize=-1`,
		{
			errorDefaultMessage: Liferay.Language.get(
				'unable-to-list-launch-entries'
			),
		}
	);

	if (result.error !== null) {
		return result;
	}

	return {data: result.data?.items ?? [], error: null};
}

function getLaunchEntrySummary({
	className,
	classPK,
	draftId,
	launchSetId,
	portletNamespace,
	resourceURL,
	versionKey,
}: {
	className: string;
	classPK: number;
	draftId: number;
	launchSetId: number;
	portletNamespace: string;
	resourceURL: string;
	versionKey?: string;
}) {
	const url = new URL(resourceURL, window.location.origin);

	url.searchParams.set(`${portletNamespace}className`, className);
	url.searchParams.set(`${portletNamespace}classPK`, String(classPK));
	url.searchParams.set(`${portletNamespace}draftId`, String(draftId));
	url.searchParams.set(`${portletNamespace}launchSetId`, String(launchSetId));
	url.searchParams.set(`${portletNamespace}redirect`, window.location.href);
	url.searchParams.set(`${portletNamespace}versionKey`, versionKey ?? '');

	return ApiHelper.get<LaunchEntrySummary>(url.toString(), {
		errorDefaultMessage: Liferay.Language.get(
			'unable-to-load-a-launch-entry'
		),
	});
}

function getLaunchEntryVersions({
	className,
	classPK,
	portletNamespace,
	resourceURL,
}: {
	className: string;
	classPK: number;
	portletNamespace: string;
	resourceURL: string;
}) {
	const url = new URL(resourceURL, window.location.origin);

	url.searchParams.set(`${portletNamespace}className`, className);
	url.searchParams.set(`${portletNamespace}classPK`, String(classPK));

	return ApiHelper.get<LaunchEntryVersion[]>(url.toString(), {
		errorDefaultMessage: Liferay.Language.get(
			'unable-to-list-the-versions-of-the-item'
		),
	});
}

async function getLaunchIdsForAsset(asset: {
	className: string;
	classPK: number;
}): Promise<RequestResult<number[]>> {
	const result = await getLaunchEntriesForAsset(asset);

	if (result.error !== null) {
		return result;
	}

	return {
		data: (result.data ?? []).map(
			(launchEntry) =>
				launchEntry.r_launchSetToLaunchEntries_l_launchSetId
		),
		error: null,
	};
}

function postLaunchEntry({
	baseVersionKey,
	className,
	classPK,
	launchSetId,
}: {
	baseVersionKey: string;
	className: string;
	classPK: number;
	launchSetId: number;
}) {
	return ApiHelper.post<LaunchEntry>(
		LAUNCH_ENTRIES_URL,
		{
			baseVersionKey,
			className,
			classPK,
			r_launchSetToLaunchEntries_l_launchSetId: launchSetId,
		},
		{
			errorDefaultMessage: Liferay.Language.get(
				'unable-to-add-the-item-to-a-launch'
			),
		}
	);
}

function rebaseLaunchEntry({
	baseVersionKey,
	className,
	classPK,
	id,
}: {
	baseVersionKey: string;
	className: string;
	classPK: number;
	id: number;
}) {
	return ApiHelper.patch<LaunchEntry>(
		`${LAUNCH_ENTRIES_URL}/${id}`,
		{
			baseVersionKey,
			className,
			classPK,
			draftId: 0,
		},
		{
			errorDefaultMessage: Liferay.Language.get(
				'unable-to-change-the-version-of-the-item'
			),
		}
	);
}

async function resolveLaunchEntry({
	className,
	portletNamespace,
	resourceURL,
	selectedItemData,
}: {
	className: string;
	portletNamespace: string;
	resourceURL: string;
	selectedItemData: Record<string, string>;
}): Promise<RequestResult<{baseVersionKey: string; classPK: number}>> {
	const url = new URL(resourceURL, window.location.origin);

	url.searchParams.set(`${portletNamespace}className`, className);
	url.searchParams.set(
		`${portletNamespace}selectedItemData`,
		JSON.stringify(selectedItemData)
	);

	const result = await ApiHelper.get<{
		baseVersionKey: string;
		classPK: number;
	}>(url.toString(), {
		errorDefaultMessage: Liferay.Language.get(
			'unable-to-read-the-selected-item'
		),
	});

	if (result.error !== null || !result.data) {
		return result;
	}

	const {baseVersionKey, classPK} = result.data;

	if (!classPK) {
		return {
			data: null,
			error: Liferay.Language.get('this-item-does-not-support-launches'),
		};
	}

	return {data: {baseVersionKey, classPK}, error: null};
}

export default {
	deleteLaunchEntry,
	getLaunchEntries,
	getLaunchEntrySummary,
	getLaunchEntryVersions,
	getLaunchIdsForAsset,
	postLaunchEntry,
	rebaseLaunchEntry,
	resolveLaunchEntry,
};
