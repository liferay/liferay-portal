/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {assignPrioritiesByOrder, sortByPriority} from '../../utils/priority';

describe('assignPrioritiesByOrder', () => {
	it('assigns priorities that follow the order of the items', () => {
		expect(
			assignPrioritiesByOrder([
				{id: 3, priority: 1000},
				{id: 1},
				{id: 2, priority: 5},
			])
		).toEqual([
			{id: 3, priority: 1000},
			{id: 1, priority: 2000},
			{id: 2, priority: 3000},
		]);
	});
});

describe('sortByPriority', () => {
	it('orders the items by priority', () => {
		expect(
			sortByPriority([
				{id: 1, priority: 3000},
				{id: 2, priority: 1000},
				{id: 3, priority: 2000},
			]).map(({id}) => id)
		).toEqual([2, 3, 1]);
	});

	it('orders the items with the same priority by ID', () => {
		expect(
			sortByPriority([
				{id: 3, priority: 1000},
				{id: 1, priority: 1000},
				{id: 2},
			]).map(({id}) => id)
		).toEqual([2, 1, 3]);
	});
});
