/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

interface IPrioritizedItem {
	id: number;
	priority?: number;
}

const PRIORITY_STEP = 1000;

/**
 * Returns the items with priorities that follow their order, spaced as the
 * back end spaces them.
 */
export function assignPrioritiesByOrder<T extends IPrioritizedItem>(
	items: T[]
) {
	return items.map((item, index) => ({
		...item,
		priority: (index + 1) * PRIORITY_STEP,
	}));
}

/**
 * Returns the items ordered by priority, and by ID when the priorities are
 * equal, as the back end orders them.
 */
export function sortByPriority<T extends IPrioritizedItem>(items: T[]) {
	return [...items].sort(
		(item1, item2) =>
			(item1.priority ?? 0) - (item2.priority ?? 0) || item1.id - item2.id
	);
}
