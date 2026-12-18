/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {RoleSelectedActions} from '../default_permission/DefaultPermissionTypes';

export interface PermissionChange {
	actionId: string;
	granted: boolean;
	roleName: string;
}

export default function getPermissionChanges(
	persistedPermissions: RoleSelectedActions,
	draftPermissions: RoleSelectedActions
): PermissionChange[] {
	const permissionChanges: PermissionChange[] = [];

	const roleNames = new Set([
		...Object.keys(persistedPermissions),
		...Object.keys(draftPermissions),
	]);

	for (const roleName of roleNames) {
		const draftActionIds = draftPermissions[roleName] || [];
		const persistedActionIds = persistedPermissions[roleName] || [];

		for (const actionId of draftActionIds) {
			if (!persistedActionIds.includes(actionId)) {
				permissionChanges.push({actionId, granted: true, roleName});
			}
		}

		for (const actionId of persistedActionIds) {
			if (!draftActionIds.includes(actionId)) {
				permissionChanges.push({actionId, granted: false, roleName});
			}
		}
	}

	return permissionChanges;
}
