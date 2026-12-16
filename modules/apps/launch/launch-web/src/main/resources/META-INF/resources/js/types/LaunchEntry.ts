/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

export interface LaunchEntry {
	baseVersionKey: string;
	className: string;
	classPK: number;
	draftId: number;
	id: number;
	r_launchSetToLaunchEntries_l_launchSetId: number;
	versionKey?: string;
}

export interface LaunchEntrySummary {
	author: string;
	editURL: string | null;
	modified: string;
	space: string;
	status: number;
	title: string;
	type: string;
	version: string;
}

export interface LaunchEntryVersion {
	label: string;
	modified: string;
	status: number;
	userName: string;
	versionKey: string;
}
