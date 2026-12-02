/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import classNames from 'classnames';
import React from 'react';

interface PermissionsSectionHeaderProps {
	description?: string;
	label: string;
}

export default function PermissionsSectionHeader({
	description,
	label,
}: PermissionsSectionHeaderProps) {
	return (
		<>
			<h2 className={classNames('text-5', {'mb-1': description})}>
				{label}
			</h2>

			{description && (
				<p className="text-3 text-secondary">{description}</p>
			)}
		</>
	);
}
