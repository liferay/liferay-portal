/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.redirect.exception;

import com.liferay.petra.string.StringBundler;
import com.liferay.portal.kernel.exception.PortalException;

/**
 * @author Brian Wing Shun Chan
 */
public class RedirectEntrySourceURLException extends PortalException {

	public static class MustBeValidPattern
		extends RedirectEntrySourceURLException {

		public MustBeValidPattern(String sourceURL, Throwable throwable) {
			super(
				StringBundler.concat(
					"Source URL \"", sourceURL,
					"\" must be a valid regular expression"),
				throwable);
		}

	}

	public static class MustNotExceedMaximumLength
		extends RedirectEntrySourceURLException {

		public MustNotExceedMaximumLength(int sourceURLMaxLength) {
			super(
				"Source URL must not have more than " + sourceURLMaxLength +
					" characters");
		}

	}

	private RedirectEntrySourceURLException(String msg) {
		super(msg);
	}

	private RedirectEntrySourceURLException(String msg, Throwable throwable) {
		super(msg, throwable);
	}

}