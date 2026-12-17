/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.kernel.license;

import java.util.Date;

import org.osgi.annotation.versioning.ProviderType;

/**
 * @author Amos Fong
 */
@ProviderType
public interface AppEntitlement {

	public Date getExpirationDate();

	public String getProductCategory();

	public String getProductId();

	public String getProductName();

	public Date getStartDate();

	public int getState();

	public String getStatus();

}
