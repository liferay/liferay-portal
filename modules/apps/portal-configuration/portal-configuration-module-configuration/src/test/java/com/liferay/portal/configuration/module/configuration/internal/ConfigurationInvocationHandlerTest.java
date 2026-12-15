/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.configuration.module.configuration.internal;

import aQute.bnd.annotation.metatype.Meta;

import com.liferay.portal.kernel.settings.BaseSettings;
import com.liferay.portal.kernel.settings.TypedSettings;
import com.liferay.portal.test.rule.LiferayUnitTestRule;

import java.util.Collections;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

/**
 * @author Shuyang Zhou
 */
public class ConfigurationInvocationHandlerTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Test
	public void testCreateProxy() {
		ConfigurationInvocationHandler<TestConfiguration>
			configurationInvocationHandler =
				new ConfigurationInvocationHandler<>(
					TestConfiguration.class,
					new TypedSettings(
						new BaseSettings() {

							@Override
							protected String doGetValue(String key) {
								if (key.equals("missing.key")) {
									return null;
								}

								return key + "Value";
							}

							@Override
							protected String[] doGetValues(String key) {
								return null;
							}

						},
						Collections.emptyList()));

		TestConfiguration testConfiguration =
			configurationInvocationHandler.createProxy();

		Assert.assertEquals("id.keyValue", testConfiguration.idKey());
		Assert.assertEquals("keyValue", testConfiguration.key());
		Assert.assertEquals(
			"missingIdKeyValue", testConfiguration.missingIdKey());
		Assert.assertEquals("noIdKeyValue", testConfiguration.noIdKey());
	}

	private interface TestConfiguration {

		@Meta.AD(id = "id.key")
		public String idKey();

		public String key();

		@Meta.AD(id = "missing.key")
		public String missingIdKey();

		@Meta.AD(required = false)
		public String noIdKey();

	}

}