/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.commerce.product.exception;

import com.liferay.portal.kernel.exception.PortalException;

/**
 * @author Marco Leo
 */
public class CPConfigurationListGroupIdException extends PortalException {

	public CPConfigurationListGroupIdException() {
	}

	public CPConfigurationListGroupIdException(String msg) {
		super(msg);
	}

	public CPConfigurationListGroupIdException(
		String msg, Throwable throwable) {

		super(msg, throwable);
	}

	public CPConfigurationListGroupIdException(Throwable throwable) {
		super(throwable);
	}

}