/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.cdn.internal.events;

import com.liferay.cdn.internal.events.util.CDNSignedInCookieUtil;
import com.liferay.cdn.provider.CDNProviderRegistry;
import com.liferay.portal.kernel.events.Action;
import com.liferay.portal.kernel.events.LifecycleAction;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Gianmarco Brunialti Masera
 */
@Component(property = "key=logout.events.post", service = LifecycleAction.class)
public class CDNSignedInLogoutPostAction extends Action {

	@Override
	public void run(
		HttpServletRequest httpServletRequest,
		HttpServletResponse httpServletResponse) {

		CDNSignedInCookieUtil.updateSignedInCookie(
			_cdnProviderRegistry, httpServletRequest, httpServletResponse,
			false);
	}

	@Reference
	private CDNProviderRegistry _cdnProviderRegistry;

}