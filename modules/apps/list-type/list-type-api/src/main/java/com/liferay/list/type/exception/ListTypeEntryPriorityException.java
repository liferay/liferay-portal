/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.list.type.exception;

import com.liferay.portal.kernel.exception.PortalException;

/**
 * @author Gabriel Albuquerque
 */
public class ListTypeEntryPriorityException extends PortalException {

	public ListTypeEntryPriorityException() {
	}

	public ListTypeEntryPriorityException(String msg) {
		super(msg);
	}

	public ListTypeEntryPriorityException(String msg, Throwable throwable) {
		super(msg, throwable);
	}

	public ListTypeEntryPriorityException(Throwable throwable) {
		super(throwable);
	}

}