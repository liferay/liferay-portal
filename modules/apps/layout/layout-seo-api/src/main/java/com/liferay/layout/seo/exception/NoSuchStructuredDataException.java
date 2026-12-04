/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.layout.seo.exception;

import com.liferay.portal.kernel.exception.NoSuchModelException;

/**
 * @author Brian Wing Shun Chan
 */
public class NoSuchStructuredDataException extends NoSuchModelException {

	public NoSuchStructuredDataException() {
	}

	public NoSuchStructuredDataException(String msg) {
		super(msg);
	}

	public NoSuchStructuredDataException(String msg, Throwable throwable) {
		super(msg, throwable);
	}

	public NoSuchStructuredDataException(Throwable throwable) {
		super(throwable);
	}

}