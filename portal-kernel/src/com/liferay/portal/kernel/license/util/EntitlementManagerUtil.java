/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.kernel.license.util;

import com.liferay.portal.kernel.license.AppEntitlement;
import com.liferay.portal.kernel.license.PortalEntitlement;

/**
 * @author Amos Fong
 */
public class EntitlementManagerUtil {

	public static void checkFreeTier() {
		if (isFreeTier()) {
			throw new UnsupportedOperationException();
		}
	}

	public static AppEntitlement getAppEntitlement(App app) {
		return _entitlementManager.getAppEntitlement(app);
	}

	public static AppEntitlement getAppEntitlement(String productId) {
		return _entitlementManager.getAppEntitlement(productId);
	}

	public static EntitlementManager getEntitlementManager() {
		return _entitlementManager;
	}

	public static PortalEntitlement getPortalEntitlement() {
		return _entitlementManager.getPortalEntitlement();
	}

	public static boolean isAppEnabled(App app) {
		return _entitlementManager.isAppEnabled(app);
	}

	public static boolean isFreeTier() {
		return _entitlementManager.isFreeTier();
	}

	public void setEntitlementManager(EntitlementManager entitlementManager) {
		_entitlementManager = entitlementManager;
	}

	private static EntitlementManager _entitlementManager;

}