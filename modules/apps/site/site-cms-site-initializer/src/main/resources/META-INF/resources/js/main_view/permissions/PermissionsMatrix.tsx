/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import ClayLoadingIndicator from '@clayui/loading-indicator';
import React from 'react';

import DefaultPermissionForm from '../default_permission/DefaultPermissionForm';
import {
	Role,
	RoleSelectedActions,
} from '../default_permission/DefaultPermissionTypes';
import {PermissionsSection} from './PermissionsPageConfig';
import toRoleSelectedActions from './toRoleSelectedActions';

interface PermissionsMatrixProps {
	onChange: (sectionKey: string, values: RoleSelectedActions) => void;
	roles: Role[];
	section: PermissionsSection;
	values?: RoleSelectedActions;
}

export default function PermissionsMatrix({
	onChange,
	roles,
	section,
	values,
}: PermissionsMatrixProps) {
	if (!values) {
		return section.loadValues ? <ClayLoadingIndicator /> : null;
	}

	return (
		<DefaultPermissionForm
			actions={section.actions}
			onChange={(checkedRoleActions) =>
				onChange(section.key, toRoleSelectedActions(checkedRoleActions))
			}
			roles={roles}
			values={values}
		/>
	);
}
