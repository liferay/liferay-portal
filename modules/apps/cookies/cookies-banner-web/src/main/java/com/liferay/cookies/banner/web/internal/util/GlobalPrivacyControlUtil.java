/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.cookies.banner.web.internal.util;

import com.liferay.cookies.configuration.CookiesConfigurationProvider;
import com.liferay.portal.configuration.metatype.annotations.ExtendedObjectClassDefinition;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.log.Log;
import com.liferay.portal.kernel.log.LogFactoryUtil;
import com.liferay.portal.kernel.util.PortalUtil;
import com.liferay.portal.kernel.util.StringUtil;

import jakarta.servlet.http.HttpServletRequest;

import java.util.Enumeration;
import java.util.Objects;

/**
 * @author Christian Moura
 */
public class GlobalPrivacyControlUtil {

	public static boolean isEnabled(
		CookiesConfigurationProvider cookiesConfigurationProvider,
		HttpServletRequest httpServletRequest) {

		ExtendedObjectClassDefinition.Scope scope =
			ExtendedObjectClassDefinition.Scope.COMPANY;
		long scopePK = PortalUtil.getCompanyId(httpServletRequest);

		try {
			long groupId = PortalUtil.getScopeGroupId(httpServletRequest);

			if (groupId > 0) {
				scope = ExtendedObjectClassDefinition.Scope.GROUP;
				scopePK = groupId;
			}
		}
		catch (PortalException portalException) {
			if (_log.isDebugEnabled()) {
				_log.debug(portalException);
			}
		}

		if (cookiesConfigurationProvider.isCookiesPreferenceHandlingEnabled(
				scope, scopePK) &&
			cookiesConfigurationProvider.
				isCookiesPreferenceHandlingGlobalPrivacyControlEnabled(
					scope, scopePK)) {

			return true;
		}

		return false;
	}

	public static boolean isSignalActive(
		CookiesConfigurationProvider cookiesConfigurationProvider,
		HttpServletRequest httpServletRequest) {

		if (!isEnabled(cookiesConfigurationProvider, httpServletRequest)) {
			return false;
		}

		Enumeration<String> enumeration = httpServletRequest.getHeaders(
			"Sec-GPC");

		while (enumeration.hasMoreElements()) {
			if (Objects.equals(
					StringUtil.trim(enumeration.nextElement()), "1")) {

				return true;
			}
		}

		return false;
	}

	private static final Log _log = LogFactoryUtil.getLog(
		GlobalPrivacyControlUtil.class);

}