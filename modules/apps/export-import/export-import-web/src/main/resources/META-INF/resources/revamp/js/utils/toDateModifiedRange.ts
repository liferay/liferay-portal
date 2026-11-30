/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {DateModifiedRange} from '@liferay/layout-js-components-web';

import {DateFilter} from '../types/exportImportProcess';

const MILLISECONDS_PER_HOUR = 60 * 60 * 1000;

export function toDateModifiedRange(
	dateFilter: DateFilter | undefined,
	now = Date.now()
): DateModifiedRange | undefined {
	if (dateFilter?.type === 'DateRange') {
		const {endDate, startDate} = dateFilter;

		if (!endDate && !startDate) {
			return undefined;
		}

		return {endDate, startDate};
	}

	if (dateFilter?.type === 'LastHours') {
		return {
			startDate: new Date(
				now - dateFilter.hours * MILLISECONDS_PER_HOUR
			).toISOString(),
		};
	}

	return undefined;
}
