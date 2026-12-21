/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import ApiHelper from './ApiHelper';

export type CMPTask = {
	dateModified: string;
	dueDate?: string;
	id: number;
	r_cmpProjectToCMPTasks_c_cmpProject?: {title: string};
	state?: {
		key: string;
		name: string;
	};
	title: string;
};

export async function getPendingCMPTasks({
	cmpAssignTo,
	pageSize,
}: {
	cmpAssignTo: string;
	pageSize: number;
}): Promise<CMPTask[]> {
	const searchParams = new URLSearchParams({
		emptySearch: 'true',
		filter: `objectDefinitionExternalReferenceCode eq 'l_cmp_task' and cmpAssignTo eq '${cmpAssignTo}' and cmpState ne 'done'`,
		nestedFields: 'embedded,embedded.cmpProjectToCMPTasks',
		nestedFieldsDepth: '2',
		page: '1',
		pageSize: String(pageSize),
		sort: 'dateModified:desc',
	});

	const {data, error} = await ApiHelper.get<{
		items: {embedded: CMPTask}[];
	}>(`/o/search/v1.0/search?${searchParams}`);

	if (data) {
		return data.items.map(({embedded}) => embedded);
	}

	throw new Error(error);
}
