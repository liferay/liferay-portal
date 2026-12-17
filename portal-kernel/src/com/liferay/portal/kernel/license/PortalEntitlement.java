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
public interface PortalEntitlement {

	public String getAccountName();

	public String getDescription();

	public Date getExpirationDate();

	public String getInstallationId();

	public String getInstanceSize();

	public int getMaxClusterNodes();

	public int getMaxHttpSessions();

	public int getMaxProcessorCores();

	public String getProductCategory();

	public String getProductId();

	public String getProductName();

	public String getProductVersion();

	public Date getStartDate();

	public int getState();

	public String getStatus();

}