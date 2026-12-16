/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {Launch, LaunchStatus} from '../types/Launch';
import {WORKFLOW_STATUS} from './constants';

export default function getLaunchStatus(launch: Launch): LaunchStatus {
	if (launch.status?.code === WORKFLOW_STATUS.APPROVED) {
		return 'published';
	}

	if (launch.status?.code === WORKFLOW_STATUS.SCHEDULED) {
		return 'scheduled';
	}

	if (
		launch.status?.code === WORKFLOW_STATUS.DRAFT &&
		Number(launch.publishErrorsCount) > 0
	) {
		return 'failed';
	}

	return 'open';
}
