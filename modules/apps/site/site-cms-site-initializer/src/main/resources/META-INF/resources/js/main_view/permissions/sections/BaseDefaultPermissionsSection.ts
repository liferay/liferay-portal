/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {
	Action,
	ActionsMap,
	DefaultAssetTypes,
	RoleSelectedActions,
} from '../../default_permission/DefaultPermissionTypes';
import {PermissionsSection} from '../PermissionsPageConfig';
import {DefaultPermissionsLoader} from '../createDefaultPermissionsLoader';

export interface DefaultPermissionsSectionParams {
	actions: ActionsMap;
	loadDefaultPermissions: DefaultPermissionsLoader;
}

export default abstract class BaseDefaultPermissionsSection
	implements PermissionsSection
{
	readonly actions: Action[];
	abstract readonly description: string;
	abstract readonly key: string;
	abstract readonly label: string;

	private readonly assetType: DefaultAssetTypes;
	private readonly loadDefaultPermissions: DefaultPermissionsLoader;

	constructor({
		actions,
		assetType,
		loadDefaultPermissions,
	}: DefaultPermissionsSectionParams & {assetType: DefaultAssetTypes}) {
		this.actions = actions[assetType] || [];
		this.assetType = assetType;
		this.loadDefaultPermissions = loadDefaultPermissions;
	}

	async loadValues(): Promise<RoleSelectedActions> {
		const defaultPermissions = await this.loadDefaultPermissions();

		return defaultPermissions[this.assetType] || {};
	}
}
