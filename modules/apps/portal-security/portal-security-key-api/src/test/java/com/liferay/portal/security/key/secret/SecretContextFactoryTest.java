/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.security.key.secret;

import com.liferay.portal.kernel.settings.SettingsLocator;
import com.liferay.portal.kernel.settings.SystemSettingsLocator;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.HashMapDictionary;
import com.liferay.portal.test.rule.LiferayUnitTestRule;

import java.util.Dictionary;
import java.util.Map;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

/**
 * @author Rafael Praxedes
 */
public class SecretContextFactoryTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Test
	public void testFromConfiguration() {
		String key = RandomTestUtil.randomString();
		Map<String, Object> properties = HashMapBuilder.<String, Object>put(
			RandomTestUtil.randomString(), RandomTestUtil.randomString()
		).build();

		_assertConfigurationSecretContext(
			SecretContextFactory.fromConfiguration(
				key, new HashMapDictionary<>(properties)),
			key, properties);
		_assertConfigurationSecretContext(
			SecretContextFactory.fromConfiguration(key, properties), key,
			properties);

		Assert.assertThrows(
			IllegalArgumentException.class,
			() -> SecretContextFactory.fromConfiguration(
				key, (Dictionary<String, ?>)null));
		Assert.assertThrows(
			IllegalArgumentException.class,
			() -> SecretContextFactory.fromConfiguration(
				key, (Map<String, ?>)null));
		Assert.assertThrows(
			IllegalArgumentException.class,
			() -> SecretContextFactory.fromConfiguration(null, properties));
	}

	@Test
	public void testFromSettings() throws Exception {
		String key = RandomTestUtil.randomString();
		SettingsLocator settingsLocator = new SystemSettingsLocator(
			RandomTestUtil.randomString());

		SettingsSecretContext settingsSecretContext =
			SecretContextFactory.fromSettings(key, settingsLocator);

		Assert.assertNull(settingsSecretContext.getGroup());
		Assert.assertEquals(key, settingsSecretContext.getKey());
		Assert.assertSame(
			settingsLocator, settingsSecretContext.getSettingsLocator());

		Assert.assertThrows(
			IllegalArgumentException.class,
			() -> SecretContextFactory.fromSettings(key, null));
		Assert.assertThrows(
			IllegalArgumentException.class,
			() -> SecretContextFactory.fromSettings(null, settingsLocator));
	}

	private void _assertConfigurationSecretContext(
		ConfigurationSecretContext configurationSecretContext,
		String expectedKey, Map<String, Object> expectedProperties) {

		Assert.assertEquals(expectedKey, configurationSecretContext.getKey());

		Map<String, Object> properties =
			configurationSecretContext.getProperties();

		Assert.assertEquals(expectedProperties, properties);
		Assert.assertThrows(
			UnsupportedOperationException.class,
			() -> properties.put(
				RandomTestUtil.randomString(), RandomTestUtil.randomString()));
	}

}