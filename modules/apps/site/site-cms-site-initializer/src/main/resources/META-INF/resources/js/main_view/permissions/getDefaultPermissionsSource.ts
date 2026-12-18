/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import CMSDefaultPermissionService from '../../common/services/CMSDefaultPermissionService';
import {
	AssetRoleSelectedActions,
	CMSDefaultPermissionObjectEntryDTO,
} from '../default_permission/DefaultPermissionTypes';
import {PermissionsSource} from './PermissionsPageConfig';

function parseDefaultPermissions(
	objectEntry: CMSDefaultPermissionObjectEntryDTO | null
): AssetRoleSelectedActions {
	return JSON.parse(objectEntry?.defaultPermissions || '{}');
}

export default function getDefaultPermissionsSource({
	classExternalReferenceCode,
	className,
}: {
	classExternalReferenceCode: string;
	className: string;
}): PermissionsSource {
	let objectEntryPromise: Promise<CMSDefaultPermissionObjectEntryDTO | null> | null =
		null;

	function fetchObjectEntry() {
		if (objectEntryPromise) {
			return objectEntryPromise;
		}

		objectEntryPromise = CMSDefaultPermissionService.fetchObjectEntry({
			classExternalReferenceCode,
			className,
		}).catch((error) => {
			objectEntryPromise = null;

			throw error;
		});

		return objectEntryPromise;
	}

	return {
		load: async () => {
			return parseDefaultPermissions(await fetchObjectEntry());
		},
	};
}
