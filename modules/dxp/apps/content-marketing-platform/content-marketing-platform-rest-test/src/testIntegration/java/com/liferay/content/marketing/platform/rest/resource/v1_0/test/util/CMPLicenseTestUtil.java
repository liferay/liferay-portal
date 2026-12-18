/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.content.marketing.platform.rest.resource.v1_0.test.util;

import com.liferay.portal.kernel.license.AppEntitlement;
import com.liferay.portal.kernel.license.util.App;
import com.liferay.portal.kernel.license.util.EntitlementManager;
import com.liferay.portal.kernel.license.util.EntitlementManagerUtil;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.util.ProxyUtil;
import com.liferay.portal.kernel.util.Time;

import java.util.Date;
import java.util.Objects;

/**
 * @author Alberto Sousa
 */
public class CMPLicenseTestUtil {

	public static AutoCloseable withAppDisabled() {
		return _withApp(false, null);
	}

	public static AutoCloseable withAppExpired() {
		return _withApp(true, new Date(System.currentTimeMillis() - Time.DAY));
	}

	private static AppEntitlement _getAppEntitlement(Date expirationDate) {
		return (AppEntitlement)ProxyUtil.newProxyInstance(
			AppEntitlement.class.getClassLoader(),
			new Class<?>[] {AppEntitlement.class},
			(proxy, method, arguments) -> {
				if (Objects.equals(method.getName(), "getExpirationDate")) {
					return expirationDate;
				}

				throw new UnsupportedOperationException();
			});
	}

	private static AutoCloseable _withApp(
		boolean appEnabled, Date expirationDate) {

		EntitlementManager entitlementManager =
			EntitlementManagerUtil.getEntitlementManager();

		return ReflectionTestUtil.setFieldValueWithAutoCloseable(
			EntitlementManagerUtil.class, "_entitlementManager",
			ProxyUtil.newProxyInstance(
				EntitlementManager.class.getClassLoader(),
				new Class<?>[] {EntitlementManager.class},
				(proxy, method, arguments) -> {
					String methodName = method.getName();

					if (Objects.equals(methodName, "getAppEntitlement") &&
						Objects.equals(arguments[0], App.CMP)) {

						if (expirationDate == null) {
							return null;
						}

						return _getAppEntitlement(expirationDate);
					}

					if (Objects.equals(methodName, "isAppEnabled") &&
						Objects.equals(arguments[0], App.CMP)) {

						return appEnabled;
					}

					return method.invoke(entitlementManager, arguments);
				}));
	}

}