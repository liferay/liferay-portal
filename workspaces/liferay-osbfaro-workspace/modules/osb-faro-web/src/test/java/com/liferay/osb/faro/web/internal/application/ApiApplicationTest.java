/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.osb.faro.web.internal.application;

import com.liferay.oauth2.provider.scope.RequiresScope;
import com.liferay.osb.faro.web.internal.controller.api.DemandbaseAccountFaroController;
import com.liferay.osb.faro.web.internal.controller.api.GraphQLFaroController;
import com.liferay.osb.faro.web.internal.controller.api.HubSpotWebhookFaroController;
import com.liferay.osb.faro.web.internal.controller.api.MarketoWebhookFaroController;
import com.liferay.osb.faro.web.internal.controller.api.RecommendationFaroController;
import com.liferay.osb.faro.web.internal.controller.api.ReportFaroController;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;

import java.util.Set;

import org.junit.Assert;
import org.junit.Test;

import org.springframework.test.util.ReflectionTestUtils;

/**
 * @author Leslie Wong
 */
public class ApiApplicationTest {

	@Test
	public void testGetSingletons() throws Exception {
		ApiApplication apiApplication = _createApiApplication();

		Set<Object> singletons = apiApplication.getSingletons();

		_assertIsSingletonWithRequiresScope(
			DemandbaseAccountFaroController.class, singletons);
		_assertIsSingletonWithRequiresScope(
			GraphQLFaroController.class, singletons);
		_assertIsSingletonWithRequiresScope(
			HubSpotWebhookFaroController.class, singletons);
		_assertIsSingletonWithRequiresScope(
			MarketoWebhookFaroController.class, singletons);
		_assertIsSingletonWithRequiresScope(
			RecommendationFaroController.class, singletons);
		_assertIsSingletonWithRequiresScope(
			ReportFaroController.class, singletons);
	}

	private void _assertIsSingletonWithRequiresScope(
		Class<?> clazz, Set<Object> singletons) {

		Assert.assertTrue(clazz.isAnnotationPresent(RequiresScope.class));
		Assert.assertTrue(_isSingleton(clazz, singletons));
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

	private boolean _isSingleton(Class<?> clazz, Set<Object> singletons) {
		for (Object singleton : singletons) {
			if (clazz.isInstance(singleton)) {
				return true;
			}
		}

		return false;
	}

}