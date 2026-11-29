/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.cdn.internal.events;

import com.liferay.cdn.constants.CDNConstants;
import com.liferay.cdn.provider.CDNProvider;
import com.liferay.cdn.provider.CDNProviderRegistry;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.cookies.CookiesManager;
import com.liferay.portal.kernel.cookies.constants.CookiesConstants;
import com.liferay.portal.kernel.events.LifecycleAction;
import com.liferay.portal.kernel.events.LifecycleEvent;
import com.liferay.portal.kernel.util.Portal;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.util.Objects;

import org.osgi.service.component.annotations.Reference;

/**
 * @author Gianmarco Brunialti Masera
 */
public abstract class BaseCDNSignedInMarkerAction implements LifecycleAction {

	@Override
	public void processLifecycleEvent(LifecycleEvent lifecycleEvent) {
		HttpServletRequest httpServletRequest = lifecycleEvent.getRequest();

		CDNProvider cdnProvider = cdnProviderRegistry.fetchCDNProvider(
			portal.getCompanyId(httpServletRequest));

		if (cdnProvider == null) {
			return;
		}

		String cookieValue = cookiesManager.getCookieValue(
			CDNConstants.COOKIE_NAME_SIGNED_IN_MARKER, httpServletRequest);

		if (isSignedIn(httpServletRequest)) {
			if (!Objects.equals(cookieValue, StringPool.TRUE)) {
				_addCookie(httpServletRequest, lifecycleEvent.getResponse());
			}
		}
		else if (cookieValue != null) {
			cookiesManager.deleteCookies(
				cookiesManager.getDomain(httpServletRequest),
				httpServletRequest, lifecycleEvent.getResponse(),
				CDNConstants.COOKIE_NAME_SIGNED_IN_MARKER);
		}
	}

	protected abstract boolean isSignedIn(
		HttpServletRequest httpServletRequest);

	@Reference
	protected CDNProviderRegistry cdnProviderRegistry;

	@Reference
	protected CookiesManager cookiesManager;

	@Reference
	protected Portal portal;

	private void _addCookie(
		HttpServletRequest httpServletRequest,
		HttpServletResponse httpServletResponse) {

		Cookie cookie = new Cookie(
			CDNConstants.COOKIE_NAME_SIGNED_IN_MARKER, StringPool.TRUE);

		cookie.setAttribute("SameSite", "Lax");
		cookie.setHttpOnly(true);

		cookiesManager.addCookie(
			CookiesConstants.CONSENT_TYPE_NECESSARY, cookie, httpServletRequest,
			httpServletResponse);
	}

}