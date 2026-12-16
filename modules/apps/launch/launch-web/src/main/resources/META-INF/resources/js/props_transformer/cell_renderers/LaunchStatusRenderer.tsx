/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import React from 'react';

import StatusLabel from '../../components/StatusLabel';
import {Launch} from '../../types/Launch';
import getLaunchStatus from '../../utils/getLaunchStatus';

export default function LaunchStatusRenderer({itemData}: {itemData: Launch}) {
	const launchStatus = getLaunchStatus(itemData);

	if (launchStatus === 'published') {
		return (
			<StatusLabel displayType="success">
				{Liferay.Language.get('published')}
			</StatusLabel>
		);
	}

	if (launchStatus === 'failed') {
		return (
			<StatusLabel displayType="danger">
				{Liferay.Language.get('failed')}
			</StatusLabel>
		);
	}

	if (launchStatus === 'scheduled') {
		return (
			<StatusLabel displayType="info">
				{Liferay.Language.get('scheduled')}
			</StatusLabel>
		);
	}

	return (
		<StatusLabel displayType="info">
			{Liferay.Language.get('in-progress')}
		</StatusLabel>
	);
}
