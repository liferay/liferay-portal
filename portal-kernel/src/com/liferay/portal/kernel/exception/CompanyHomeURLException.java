/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.kernel.exception;

/**
 * @author Mariano Álvaro Sáiz
 */
public class CompanyHomeURLException extends PortalException {

	public CompanyHomeURLException() {
	}

	public CompanyHomeURLException(String msg) {
		super(msg);
	}

	public CompanyHomeURLException(String msg, Throwable throwable) {
		super(msg, throwable);
	}

	public CompanyHomeURLException(Throwable throwable) {
		super(throwable);
	}

}