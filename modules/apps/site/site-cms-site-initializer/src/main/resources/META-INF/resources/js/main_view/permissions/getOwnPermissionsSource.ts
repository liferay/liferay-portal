/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import CategorizationPermissionService from '../../common/services/CategorizationPermissionService';
import {RoleSelectedActions} from '../default_permission/DefaultPermissionTypes';
import {OWN_PERMISSIONS, PermissionsSource} from './PermissionsPageConfig';

export default function getOwnPermissionsSource({
	permissionsURL,
}: {
	permissionsURL: string;
}): PermissionsSource {
	let valuesPromise: Promise<Record<string, RoleSelectedActions>> | null =
		null;

	return {
		load: () => {
			if (valuesPromise) {
				return valuesPromise;
			}

			valuesPromise = CategorizationPermissionService.getPermissions(
				permissionsURL
			)
				.then((permissions) => {
					const roleSelectedActions: RoleSelectedActions = {};

					for (const {actionIds, roleName} of permissions) {
						roleSelectedActions[roleName] = actionIds;
					}

					return {[OWN_PERMISSIONS]: roleSelectedActions};
				})
				.catch((error) => {
					valuesPromise = null;

					throw error;
				});

			return valuesPromise;
		},
	};
}
