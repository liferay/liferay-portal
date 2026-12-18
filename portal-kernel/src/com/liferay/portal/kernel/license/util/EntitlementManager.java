/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.kernel.license.util;

import com.liferay.portal.kernel.license.AppEntitlement;
import com.liferay.portal.kernel.license.PortalEntitlement;

import org.osgi.annotation.versioning.ProviderType;

/**
 * @author Amos Fong
 */
@ProviderType
public interface EntitlementManager {

	public AppEntitlement getAppEntitlement(App app);

	public AppEntitlement getAppEntitlement(String productId);

	public PortalEntitlement getPortalEntitlement();

	public boolean isAppEnabled(App app);

	public boolean isFreeTier();

}