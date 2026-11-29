/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.oauth2.provider.scope.liferay.util;

import com.liferay.petra.string.StringPool;

import org.osgi.framework.Bundle;

/**
 * @author Carlos Sierra Andrés
 */
public class ScopeContextUtil {

	public static void clear() {
		_accessToken.remove();
		_applicationName.remove();
		_bundleSymbolicName.remove();
		_companyId.remove();
	}

	public static String getAccessToken() {
		return _accessToken.get();
	}

	public static String getApplicationName() {
		return _applicationName.get();
	}

	public static String getBundleSymbolicName() {
		return _bundleSymbolicName.get();
	}

	public static Long getCompanyId() {
		return _companyId.get();
	}

	public static void setAccessToken(String accessToken) {
		_accessToken.set(accessToken);
	}

	public static void setApplicationName(String applicationName) {
		_applicationName.set(applicationName);
	}

	public static void setBundle(Bundle bundle) {
		String symbolicName = null;

		if (bundle != null) {
			symbolicName = bundle.getSymbolicName();
		}

		_bundleSymbolicName.set(symbolicName);
	}

	public static void setCompanyId(long companyId) {
		_companyId.set(companyId);
	}

	private static final ThreadLocal<String> _accessToken =
		ThreadLocal.withInitial(() -> StringPool.BLANK);
	private static final ThreadLocal<String> _applicationName =
		ThreadLocal.withInitial(() -> StringPool.BLANK);
	private static final ThreadLocal<String> _bundleSymbolicName =
		ThreadLocal.withInitial(() -> StringPool.BLANK);
	private static final ThreadLocal<Long> _companyId = ThreadLocal.withInitial(
		() -> 0L);

}