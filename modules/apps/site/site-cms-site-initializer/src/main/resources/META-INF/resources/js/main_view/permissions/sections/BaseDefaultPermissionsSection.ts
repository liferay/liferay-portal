/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {
	Action,
	ActionsMap,
	DefaultAssetTypes,
} from '../../default_permission/DefaultPermissionTypes';
import {PermissionsSection} from '../PermissionsPageConfig';

export interface DefaultPermissionsSectionParams {
	actions: ActionsMap;
}

export default abstract class BaseDefaultPermissionsSection
	implements PermissionsSection
{
	readonly actions: Action[];
	abstract readonly key: string;
	abstract readonly label: string;

	constructor(
		{actions}: DefaultPermissionsSectionParams,
		{assetType}: {assetType: DefaultAssetTypes}
	) {
		this.actions = actions[assetType] || [];
	}
}
