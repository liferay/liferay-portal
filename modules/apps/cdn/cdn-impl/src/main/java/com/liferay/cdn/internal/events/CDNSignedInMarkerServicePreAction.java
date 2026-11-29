/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.cdn.internal.events;

import com.liferay.portal.kernel.events.LifecycleAction;

import jakarta.servlet.http.HttpServletRequest;

import org.osgi.service.component.annotations.Component;

/**
 * @author Gianmarco Brunialti Masera
 */
@Component(
	property = "key=servlet.service.events.pre", service = LifecycleAction.class
)
public class CDNSignedInMarkerServicePreAction
	extends BaseCDNSignedInMarkerAction {

	@Override
	protected boolean isSignedIn(HttpServletRequest httpServletRequest) {
		if (portal.getUserId(httpServletRequest) > 0) {
			return true;
		}

		return false;
	}

}