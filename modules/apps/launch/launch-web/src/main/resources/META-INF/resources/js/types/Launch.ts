/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

export interface Launch {
	dateModified?: string;
	description?: string;
	id: number;
	name: string;
	publishErrorsCount?: number | string;
	scheduledDate?: string;
	status?: {code: number};
}

export type LaunchStatus = 'failed' | 'open' | 'published' | 'scheduled';
