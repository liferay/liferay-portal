/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.workflow.metrics.internal.search.index;

import com.liferay.portal.workflow.metrics.internal.search.constants.WorkflowMetricsIndexTypeConstants;
import com.liferay.portal.workflow.metrics.search.index.constants.WorkflowMetricsIndexNameConstants;

/**
 * @author Rafael Praxedes
 */
public enum WorkflowMetricsIndex {

	INSTANCE(
		WorkflowMetricsIndexNameConstants.SUFFIX_INSTANCE,
		WorkflowMetricsIndexTypeConstants.INSTANCE_TYPE),
	NODE(
		WorkflowMetricsIndexNameConstants.SUFFIX_NODE,
		WorkflowMetricsIndexTypeConstants.NODE_TYPE),
	PROCESS(
		WorkflowMetricsIndexNameConstants.SUFFIX_PROCESS,
		WorkflowMetricsIndexTypeConstants.PROCESS_TYPE),
	SLA_INSTANCE_RESULT(
		WorkflowMetricsIndexNameConstants.SUFFIX_SLA_INSTANCE_RESULT,
		WorkflowMetricsIndexTypeConstants.SLA_INSTANCE_RESULT_TYPE),
	SLA_TASK_RESULT(
		WorkflowMetricsIndexNameConstants.SUFFIX_SLA_TASK_RESULT,
		WorkflowMetricsIndexTypeConstants.SLA_TASK_RESULT_TYPE),
	TASK(
		WorkflowMetricsIndexNameConstants.SUFFIX_TASK,
		WorkflowMetricsIndexTypeConstants.TASK_TYPE),
	TRANSITION(
		WorkflowMetricsIndexNameConstants.SUFFIX_TRANSITION,
		WorkflowMetricsIndexTypeConstants.TRANSITION_TYPE);

	public String getIndexNameSuffix() {
		return _indexNameSuffix;
	}

	public String getIndexType() {
		return _indexType;
	}

	private WorkflowMetricsIndex(String indexNameSuffix, String indexType) {
		_indexNameSuffix = indexNameSuffix;
		_indexType = indexType;
	}

	private final String _indexNameSuffix;
	private final String _indexType;

}