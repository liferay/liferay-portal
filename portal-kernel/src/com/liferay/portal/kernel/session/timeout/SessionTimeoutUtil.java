/**
 * SPDX-FileCopyrightText: (c) 2023 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.kernel.session.timeout;

import com.liferay.portal.kernel.module.service.Snapshot;

import jakarta.servlet.http.HttpServletRequest;

/**
 * @author Iván Zaera Avellón
 */
public class SessionTimeoutUtil {

	public static final boolean AUTO_EXTEND = false;

	public static final int AUTO_EXTEND_OFFSET = 70;

	public static int getAutoExtendOffset(
		HttpServletRequest httpServletRequest) {

		SessionTimeout sessionTimeout = _sessionTimeoutSnapshot.get();

		if (sessionTimeout == null) {
			return AUTO_EXTEND_OFFSET;
		}

		return sessionTimeout.getAutoExtendOffset(httpServletRequest);
	}

	public static boolean isAutoExtend(HttpServletRequest httpServletRequest) {
		SessionTimeout sessionTimeout = _sessionTimeoutSnapshot.get();

		if (sessionTimeout == null) {
			return AUTO_EXTEND;
		}

		return sessionTimeout.isAutoExtend(httpServletRequest);
	}

	private static final Snapshot<SessionTimeout> _sessionTimeoutSnapshot =
		new Snapshot<>(SessionTimeoutUtil.class, SessionTimeout.class);

}