/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.k8s.agent.environment;

/**
 * @author Brian Greenwald
 */
public class OnlineActivationSubmission {

	public OnlineActivationSubmission(
		OnlineActivationSubmissionStatus onlineActivationSubmissionStatus,
		String workflowName) {

		_onlineActivationSubmissionStatus = onlineActivationSubmissionStatus;
		_workflowName = workflowName;
	}

	public OnlineActivationSubmissionStatus
		getOnlineActivationSubmissionStatus() {

		return _onlineActivationSubmissionStatus;
	}

	public String getWorkflowName() {
		return _workflowName;
	}

	private final OnlineActivationSubmissionStatus
		_onlineActivationSubmissionStatus;
	private final String _workflowName;

}