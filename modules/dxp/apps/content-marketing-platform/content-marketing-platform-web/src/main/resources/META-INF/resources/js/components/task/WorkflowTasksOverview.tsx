/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {TasksQuickFilters as WorkflowTasksQuickFilters} from '@liferay/site-cms-site-initializer';
import React from 'react';

import {cmpWorkflowTasksFDSAtom} from '../props_transformer/atoms';

const WORKFLOW_TASKS_FDS_NAME = '-workflow-tasks';

export default function WorkflowTasksOverview({
	filterURL,
}: {
	filterURL?: string;
}) {
	if (!filterURL) {
		return null;
	}

	return (
		<div className="c-pt-2">
			<WorkflowTasksQuickFilters
				apiURL={filterURL}
				fdsAtom={cmpWorkflowTasksFDSAtom}
				fdsName={WORKFLOW_TASKS_FDS_NAME}
			/>
		</div>
	);
}
