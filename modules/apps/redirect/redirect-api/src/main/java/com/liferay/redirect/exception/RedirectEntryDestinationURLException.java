/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.redirect.exception;

import com.liferay.portal.kernel.exception.PortalException;

/**
 * @author Brian Wing Shun Chan
 */
public class RedirectEntryDestinationURLException extends PortalException {

	public static class MustNotExceedMaximumLength
		extends RedirectEntryDestinationURLException {

		public MustNotExceedMaximumLength(int destinationURLMaxLength) {
			super(
				"Destination URL must not have more than " +
					destinationURLMaxLength + " characters");
		}

	}

	private RedirectEntryDestinationURLException(String msg) {
		super(msg);
	}

}