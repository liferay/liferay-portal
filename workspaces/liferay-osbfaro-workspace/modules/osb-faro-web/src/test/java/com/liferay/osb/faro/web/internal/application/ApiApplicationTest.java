/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.osb.faro.web.internal.application;

import com.liferay.oauth2.provider.scope.RequiresScope;

import jakarta.ws.rs.Path;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;

import org.junit.Assert;
import org.junit.Test;

import org.springframework.test.util.ReflectionTestUtils;

/**
 * @author Leslie Wong
 */
public class ApiApplicationTest {

	@Test
	public void testGetSingletons() throws Exception {
		int count = 0;

		ApiApplication apiApplication = _createApiApplication();

		for (Object singleton : apiApplication.getSingletons()) {
			Class<?> clazz = singleton.getClass();

			if (!clazz.isAnnotationPresent(Path.class)) {
				continue;
			}

			Assert.assertTrue(
				clazz.getName() + " must declare @RequiresScope",
				clazz.isAnnotationPresent(RequiresScope.class));

			count++;
		}

		Assert.assertTrue(count > 0);
	}

	private ApiApplication _createApiApplication() throws Exception {
		ApiApplication apiApplication = new ApiApplication();

		for (Field field : ApiApplication.class.getDeclaredFields()) {
			Class<?> clazz = field.getType();

			String className = clazz.getName();

			if (!className.startsWith("com.liferay.osb.faro.web.internal.")) {
				continue;
			}

			Constructor<?> constructor = clazz.getDeclaredConstructor();

			ReflectionTestUtils.setField(
				apiApplication, field.getName(), constructor.newInstance());
		}

		return apiApplication;
	}

}