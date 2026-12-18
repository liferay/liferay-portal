/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {
	Action,
	ActionsMap,
	DefaultAssetTypes,
} from '../../default_permission/DefaultPermissionTypes';
import {PermissionsSection, PermissionsSource} from '../PermissionsPageConfig';

export interface DefaultPermissionsSectionParams {
	actions: ActionsMap;
	source: PermissionsSource;
}

interface BaseDefaultPermissionsSectionParams
	extends DefaultPermissionsSectionParams {
	assetType: DefaultAssetTypes;
}

export default abstract class BaseDefaultPermissionsSection
	implements PermissionsSection
{
	readonly actions: Action[];
	abstract readonly description: string;
	readonly key: DefaultAssetTypes;
	abstract readonly label: string;
	readonly source: PermissionsSource;

	constructor({
		actions,
		assetType,
		source,
	}: BaseDefaultPermissionsSectionParams) {
		this.actions = actions[assetType] || [];
		this.key = assetType;
		this.source = source;
	}
}
