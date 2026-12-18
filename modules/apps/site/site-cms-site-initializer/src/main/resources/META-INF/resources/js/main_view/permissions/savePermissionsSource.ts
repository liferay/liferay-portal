/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {RoleSelectedActions} from '../default_permission/DefaultPermissionTypes';
import {PermissionsSection, PermissionsSource} from './PermissionsPageConfig';

export default async function savePermissionsSource({
	draftPermissions,
	sections,
	source,
}: {
	draftPermissions: Record<string, RoleSelectedActions>;
	sections: PermissionsSection[];
	source: PermissionsSource;
}): Promise<Record<string, RoleSelectedActions> | null> {
	try {
		const sourcePermissions = await source.save(
			Object.fromEntries(
				sections.map(({key}) => [key, draftPermissions[key]])
			)
		);

		return Object.fromEntries(
			sections.map(({key}) => [key, sourcePermissions[key]])
		);
	}
	catch {
		return null;
	}
}
