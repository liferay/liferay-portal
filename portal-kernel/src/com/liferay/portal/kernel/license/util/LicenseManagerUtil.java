/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.kernel.license.util;

import com.liferay.portal.kernel.license.AppEntitlement;
import com.liferay.portal.kernel.license.PortalEntitlement;

/**
 * @author Amos Fong
 */
public class LicenseManagerUtil {

	public static void checkFreeTier() {
		if (isFreeTier()) {
			throw new UnsupportedOperationException();
		}
	}

	public static AppEntitlement getAppEntitlement(App app) {
		return _licenseManager.getAppEntitlement(app);
	}

	public static AppEntitlement getAppEntitlement(String productId) {
		return _licenseManager.getAppEntitlement(productId);
	}

	public static LicenseManager getLicenseManager() {
		return _licenseManager;
	}

	public static PortalEntitlement getPortalEntitlement() {
		return _licenseManager.getPortalEntitlement();
	}

	public static boolean isAppEnabled(App app) {
		return _licenseManager.isAppEnabled(app);
	}

	public static boolean isFreeTier() {
		return _licenseManager.isFreeTier();
	}

	public void setLicenseManager(LicenseManager licenseManager) {
		_licenseManager = licenseManager;
	}

	private static LicenseManager _licenseManager;

}