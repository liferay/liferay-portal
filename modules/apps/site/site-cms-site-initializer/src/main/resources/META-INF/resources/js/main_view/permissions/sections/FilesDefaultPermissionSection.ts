/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {DefaultAssetTypes} from '../../default_permission/DefaultPermissionTypes';
import BaseDefaultPermissionsSection, {
	DefaultPermissionsSectionParams,
} from './BaseDefaultPermissionsSection';

export default class FilesDefaultPermissionSection extends BaseDefaultPermissionsSection {
	readonly description = Liferay.Language.get(
		'new-files-in-this-folder-get-these-permissions.-existing-files-keep-theirs-unless-you-apply-these-defaults-to-them'
	);
	readonly key = 'files';
	readonly label = Liferay.Language.get('files');

	constructor(params: DefaultPermissionsSectionParams) {
		super({...params, assetType: DefaultAssetTypes.L_FILES});
	}
}
