/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.k8s.agent.environment;

/**
 * @author Brian Greenwald
 */
public enum OnlineActivationSubmissionStatus {

	ACCESS_DENIED, ALREADY_ACTIVATED, API_UNAVAILABLE, IN_PROGRESS,
	INVALID_ACTIVATION_CODE, OFFLINE_ENVIRONMENT, OPERATOR_UNAVAILABLE,
	SUBMITTED, WORKFLOW_TEMPLATE_MISSING

}