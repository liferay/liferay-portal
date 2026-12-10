/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.redirect.exception;

import com.liferay.portal.kernel.exception.PortalException;

/**
 * @author Brian Wing Shun Chan
 */
public class RedirectEntryUserAgentException extends PortalException {

	public RedirectEntryUserAgentException() {
	}

	public RedirectEntryUserAgentException(String msg) {
		super(msg);
	}

	public RedirectEntryUserAgentException(String msg, Throwable throwable) {
		super(msg, throwable);
	}

	public RedirectEntryUserAgentException(Throwable throwable) {
		super(throwable);
	}

}