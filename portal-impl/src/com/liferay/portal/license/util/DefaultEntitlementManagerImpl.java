/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.license.util;

import com.liferay.portal.kernel.license.AppEntitlement;
import com.liferay.portal.kernel.license.PortalEntitlement;
import com.liferay.portal.kernel.license.util.App;
import com.liferay.portal.kernel.license.util.EntitlementManager;

/**
 * @author Amos Fong
 */
public class DefaultEntitlementManagerImpl implements EntitlementManager {

	@Override
	public AppEntitlement getAppEntitlement(App app) {
		return null;
	}

	@Override
	public AppEntitlement getAppEntitlement(String productId) {
		return null;
	}

	@Override
	public PortalEntitlement getPortalEntitlement() {
		return null;
	}

	@Override
	public boolean isAppEnabled(App app) {
		return true;
	}

	@Override
	public boolean isFreeTier() {
		return false;
	}

}