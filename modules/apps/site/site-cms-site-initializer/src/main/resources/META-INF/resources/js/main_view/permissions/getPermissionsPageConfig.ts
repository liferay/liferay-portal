/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {OBJECT_ENTRY_FOLDER_CLASS_NAME} from '../../common/utils/constants';
import {ActionsMap} from '../default_permission/DefaultPermissionTypes';
import {
	DefaultSection,
	OWN_PERMISSIONS,
	PermissionsPageConfig,
	PermissionsSection,
	PermissionsSource,
} from './PermissionsPageConfig';
import getDefaultPermissionsSource from './getDefaultPermissionsSource';
import ContentsDefaultPermissionSection from './sections/ContentsDefaultPermissionSection';
import FilesDefaultPermissionSection from './sections/FilesDefaultPermissionSection';
import FolderOwnPermissionSection from './sections/FolderOwnPermissionSection';
import SubfoldersDefaultPermissionSection from './sections/SubfoldersDefaultPermissionSection';

function getDefaultSection({
	actions,
	defaultSection,
	source,
}: {
	actions: ActionsMap;
	defaultSection: DefaultSection;
	source: PermissionsSource;
}): PermissionsSection {
	const params = {actions, source};

	if (defaultSection === 'contents') {
		return new ContentsDefaultPermissionSection(params);
	}

	if (defaultSection === 'files') {
		return new FilesDefaultPermissionSection(params);
	}

	return new SubfoldersDefaultPermissionSection(params);
}

function getOwnSection({
	actions,
	className,
	classPK,
}: {
	actions: ActionsMap;
	className: string;
	classPK: number;
}): PermissionsSection {
	if (className === OBJECT_ENTRY_FOLDER_CLASS_NAME) {
		return new FolderOwnPermissionSection({
			actions,
			objectEntryFolderId: classPK,
		});
	}

	return {
		actions: [],
		key: OWN_PERMISSIONS,
		label: Liferay.Language.get('permissions'),
	};
}

export default function getPermissionsPageConfig({
	actions,
	classExternalReferenceCode,
	className,
	classPK,
	defaultSections,
}: {
	actions: ActionsMap;
	classExternalReferenceCode: string;
	className: string;
	classPK: number;
	defaultSections: DefaultSection[];
}): PermissionsPageConfig {
	const defaultPermissionsSource = getDefaultPermissionsSource({
		classExternalReferenceCode,
		className,
	});

	return {
		sections: [
			getOwnSection({actions, className, classPK}),
			...defaultSections.map((defaultSection) =>
				getDefaultSection({
					actions,
					defaultSection,
					source: defaultPermissionsSource,
				})
			),
		],
	};
}
