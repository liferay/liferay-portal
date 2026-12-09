/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.k8s.agent.environment;

import java.util.Date;

/**
 * @author Brian Greenwald
 */
public class LiferayEnvironmentCondition {

	public LiferayEnvironmentCondition(
		Date lastTransitionDate, String message, String reason, String status,
		String type) {

		_lastTransitionDate = lastTransitionDate;
		_message = message;
		_reason = reason;
		_status = status;
		_type = type;
	}

	public Date getLastTransitionDate() {
		return _lastTransitionDate;
	}

	public String getMessage() {
		return _message;
	}

	public String getReason() {
		return _reason;
	}

	public String getStatus() {
		return _status;
	}

	public String getType() {
		return _type;
	}

	private final Date _lastTransitionDate;
	private final String _message;
	private final String _reason;
	private final String _status;
	private final String _type;

}