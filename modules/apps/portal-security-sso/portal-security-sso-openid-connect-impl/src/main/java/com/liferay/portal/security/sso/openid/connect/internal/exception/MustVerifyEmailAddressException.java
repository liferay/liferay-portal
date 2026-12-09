/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.security.sso.openid.connect.internal.exception;

import com.liferay.portal.kernel.exception.PortalException;

/**
 * @author Brian Wulbern
 */
public class MustVerifyEmailAddressException extends PortalException {

	public MustVerifyEmailAddressException(String emailAddress) {
		super(String.format("Email address %s must be verified", emailAddress));
	}

}