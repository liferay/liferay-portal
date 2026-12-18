/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {
	Action,
	ActionsMap,
	DefaultAssetTypes,
} from '../../default_permission/DefaultPermissionTypes';
import {
	OWN_PERMISSIONS,
	PermissionsSection,
	PermissionsSource,
} from '../PermissionsPageConfig';
import getOwnPermissionsSource from '../getOwnPermissionsSource';

export default class FolderOwnPermissionSection implements PermissionsSection {
	readonly actions: Action[];
	readonly description = Liferay.Language.get(
		'these-permissions-are-only-applied-to-this-folder'
	);
	readonly key = OWN_PERMISSIONS;
	readonly label = Liferay.Language.get('this-folder');
	readonly source: PermissionsSource;

	constructor({
		actions,
		objectEntryFolderId,
	}: {
		actions: ActionsMap;
		objectEntryFolderId: number;
	}) {
		this.actions = actions[DefaultAssetTypes.OBJECT_ENTRY_FOLDERS] || [];
		this.source = getOwnPermissionsSource({
			errorMessage: Liferay.Language.get(
				'the-folder-permissions-could-not-be-saved'
			),
			permissionsURL: `/o/headless-object/v1.0/object-entry-folders/${objectEntryFolderId}/permissions`,
		});
	}
}
