/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.kernel.workflow;

import com.liferay.portal.kernel.module.service.Snapshot;
import com.liferay.portal.kernel.util.OrderByComparator;
import com.liferay.portal.kernel.workflow.search.WorkflowModelSearchResult;

import java.io.Serializable;

import java.util.List;
import java.util.Map;

/**
 * @author Micha Kiener
 * @author Shuyang Zhou
 * @author Brian Wing Shun Chan
 * @author Marcellus Tavares
 * @author Raymond Augé
 */
public class WorkflowInstanceManagerUtil {

	public static void deleteWorkflowInstance(
			long companyId, long workflowInstanceId)
		throws WorkflowException {

		WorkflowInstanceManager workflowInstanceManager =
			_workflowInstanceManagerSnapshot.get();

		workflowInstanceManager.deleteWorkflowInstance(
			companyId, workflowInstanceId);
	}

	public static WorkflowInstance getWorkflowInstance(
			long companyId, long workflowInstanceId)
		throws WorkflowException {

		WorkflowInstanceManager workflowInstanceManager =
			_workflowInstanceManagerSnapshot.get();

		return workflowInstanceManager.getWorkflowInstance(
			companyId, workflowInstanceId);
	}

	public static WorkflowInstance getWorkflowInstance(
			long companyId, long userId, long workflowInstanceId)
		throws WorkflowException {

		WorkflowInstanceManager workflowInstanceManager =
			_workflowInstanceManagerSnapshot.get();

		return workflowInstanceManager.getWorkflowInstance(
			companyId, userId, workflowInstanceId);
	}

	public static int getWorkflowInstanceCount(
			long companyId, Long userId, String assetClassName,
			Long assetClassPK, Boolean completed)
		throws WorkflowException {

		WorkflowInstanceManager workflowInstanceManager =
			_workflowInstanceManagerSnapshot.get();

		return workflowInstanceManager.getWorkflowInstanceCount(
			companyId, userId, assetClassName, assetClassPK, completed);
	}

	public static List<WorkflowInstance> getWorkflowInstances(
			long companyId, Long userId, String[] assetClassNames,
			Boolean completed, int start, int end,
			OrderByComparator<WorkflowInstance> orderByComparator)
		throws WorkflowException {

		WorkflowInstanceManager workflowInstanceManager =
			_workflowInstanceManagerSnapshot.get();

		return workflowInstanceManager.getWorkflowInstances(
			companyId, userId, assetClassNames, completed, start, end,
			orderByComparator);
	}

	public static WorkflowInstance liberalStartWorkflowInstance(
			long companyId, long groupId, long userId,
			String workflowDefinitionName, Integer workflowDefinitionVersion,
			String transitionName, Map<String, Serializable> workflowContext,
			boolean waitForCompletion)
		throws WorkflowException {

		WorkflowInstanceManager workflowInstanceManager =
			_workflowInstanceManagerSnapshot.get();

		return workflowInstanceManager.liberalStartWorkflowInstance(
			companyId, groupId, userId, workflowDefinitionName,
			workflowDefinitionVersion, transitionName, workflowContext,
			waitForCompletion);
	}

	public static WorkflowModelSearchResult<WorkflowInstance>
			searchWorkflowInstances(
				long companyId, Long userId, Boolean active,
				String assetClassName, String assetTitle,
				String assetDescription, String nodeName,
				String kaleoDefinitionName, Boolean completed,
				boolean searchByActiveWorkflowHandlers, int start, int end,
				OrderByComparator<WorkflowInstance> orderByComparator)
		throws WorkflowException {

		WorkflowInstanceManager workflowInstanceManager =
			_workflowInstanceManagerSnapshot.get();

		return workflowInstanceManager.searchWorkflowInstances(
			companyId, userId, active, assetClassName, assetTitle,
			assetDescription, nodeName, kaleoDefinitionName, completed,
			searchByActiveWorkflowHandlers, start, end, orderByComparator);
	}

	private static final Snapshot<WorkflowInstanceManager>
		_workflowInstanceManagerSnapshot = new Snapshot<>(
			WorkflowInstanceManagerUtil.class, WorkflowInstanceManager.class);

}