/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.k8s.agent.environment;

/**
 * @author Brian Greenwald
 */
public class OnlineActivationOutcome {

	public OnlineActivationOutcome(
		String message,
		OnlineActivationOutcomeStatus onlineActivationOutcomeStatus,
		String reason) {

		_message = message;
		_onlineActivationOutcomeStatus = onlineActivationOutcomeStatus;
		_reason = reason;
	}

	public String getMessage() {
		return _message;
	}

	public OnlineActivationOutcomeStatus getOnlineActivationOutcomeStatus() {
		return _onlineActivationOutcomeStatus;
	}

	public String getReason() {
		return _reason;
	}

	private final String _message;
	private final OnlineActivationOutcomeStatus _onlineActivationOutcomeStatus;
	private final String _reason;

}