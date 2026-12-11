/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import CMSDefaultPermissionService from '../../common/services/CMSDefaultPermissionService';
import {AssetRoleSelectedActions} from '../default_permission/DefaultPermissionTypes';

export type DefaultPermissionsLoader = () => Promise<AssetRoleSelectedActions>;

export default function createDefaultPermissionsLoader({
	classExternalReferenceCode,
	className,
}: {
	classExternalReferenceCode: string;
	className: string;
}): DefaultPermissionsLoader {
	let defaultPermissionsPromise: Promise<AssetRoleSelectedActions> | null =
		null;

	return () => {
		if (defaultPermissionsPromise) {
			return defaultPermissionsPromise;
		}

		defaultPermissionsPromise =
			CMSDefaultPermissionService.fetchObjectEntry({
				classExternalReferenceCode,
				className,
			})
				.then((objectEntry) =>
					JSON.parse(objectEntry?.defaultPermissions || '{}')
				)
				.catch((error) => {
					defaultPermissionsPromise = null;

					throw error;
				});

		return defaultPermissionsPromise;
	};
}
