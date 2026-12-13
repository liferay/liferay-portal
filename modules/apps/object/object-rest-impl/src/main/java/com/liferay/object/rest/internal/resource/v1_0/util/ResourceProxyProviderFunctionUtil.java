/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.object.rest.internal.resource.v1_0.util;

import com.liferay.portal.kernel.util.ProxyUtil;

import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationHandler;

import java.util.function.Function;

/**
 * @author Shuyang Zhou
 */
public class ResourceProxyProviderFunctionUtil {

	public static <T> Function<InvocationHandler, T> getProxyProviderFunction(
		Class<T> clazz) {

		Class<?> proxyClass = ProxyUtil.getProxyClass(
			clazz.getClassLoader(), clazz);

		try {
			Constructor<T> constructor =
				(Constructor<T>)proxyClass.getConstructor(
					InvocationHandler.class);

			return invocationHandler -> {
				try {
					return constructor.newInstance(invocationHandler);
				}
				catch (ReflectiveOperationException
							reflectiveOperationException) {

					throw new InternalError(reflectiveOperationException);
				}
			};
		}
		catch (NoSuchMethodException noSuchMethodException) {
			throw new InternalError(noSuchMethodException);
		}
	}

}