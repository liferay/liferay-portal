/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

// The data set gives each item as its REST endpoint returns it, so a field can
// hold a plain value or an object, such as a picklist entry with a key and a
// name. These functions read both the same way.

export function isRecord(value: unknown): value is Record<string, unknown> {
	return typeof value === 'object' && value !== null && !Array.isArray(value);
}

export function getText(value: unknown): string {
	if (
		typeof value === 'boolean' ||
		typeof value === 'number' ||
		typeof value === 'string'
	) {
		return String(value);
	}

	if (isRecord(value)) {
		return getText(value.name ?? value.label ?? value.key);
	}

	return '';
}

export function getKey(value: unknown): string {
	if (isRecord(value)) {
		return getText(value.key ?? value.code ?? value.name);
	}

	return getText(value);
}
