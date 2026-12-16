/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.cdn.internal.events.util;

import com.liferay.cdn.provider.CDNProvider;
import com.liferay.cdn.provider.CDNProviderRegistry;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.cookies.CookiesManagerUtil;
import com.liferay.portal.kernel.cookies.constants.CookiesConstants;
import com.liferay.portal.kernel.util.PortalUtil;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * @author Lourdes Fernández Besada
 */
public class CDNSignedInCookieUtil {

	public static void updateSignedInCookie(
		CDNProviderRegistry cdnProviderRegistry,
		HttpServletRequest httpServletRequest,
		HttpServletResponse httpServletResponse, boolean signedIn) {

		CDNProvider cdnProvider = cdnProviderRegistry.fetchCDNProvider(
			PortalUtil.getCompanyId(httpServletRequest));

		if (cdnProvider == null) {
			return;
		}

		String cookieValue = CookiesManagerUtil.getCookieValue(
			CookiesConstants.NAME_SIGNED_IN, httpServletRequest);

		if (signedIn) {
			if (!StringPool.TRUE.equals(cookieValue)) {
				_addCookie(httpServletRequest, httpServletResponse);
			}
		}
		else if (cookieValue != null) {
			CookiesManagerUtil.deleteCookies(
				CookiesManagerUtil.getDomain(httpServletRequest),
				httpServletRequest, httpServletResponse,
				CookiesConstants.NAME_SIGNED_IN);
		}
	}

	private static void _addCookie(
		HttpServletRequest httpServletRequest,
		HttpServletResponse httpServletResponse) {

		Cookie cookie = new Cookie(
			CookiesConstants.NAME_SIGNED_IN, StringPool.TRUE);

		cookie.setAttribute("SameSite", "Lax");
		cookie.setHttpOnly(true);

		CookiesManagerUtil.addCookie(
			CookiesConstants.CONSENT_TYPE_NECESSARY, cookie, httpServletRequest,
			httpServletResponse);
	}

}