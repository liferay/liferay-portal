/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.osb.faro.engine.client.model;

import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * @author Caio Pinheiro
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public class MarketoActivitiesImport {

	public String getErrorMessage() {
		return _errorMessage;
	}

	public String getStatus() {
		return _status;
	}

	public void setErrorMessage(String errorMessage) {
		_errorMessage = errorMessage;
	}

	public void setStatus(String status) {
		_status = status;
	}

	private String _errorMessage;
	private String _status;

}