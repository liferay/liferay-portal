/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.configuration.settings.internal.test;

import com.liferay.portal.configuration.metatype.annotations.ExtendedObjectClassDefinition;
import com.liferay.portal.configuration.settings.internal.constants.SettingsLocatorTestConstants;
import com.liferay.portal.kernel.settings.GroupServiceSettingsLocator;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.util.PortletKeys;

import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;

/**
 * @author Drew Brokke
 */
public class GroupServiceSettingsLocatorTest
	extends BaseSettingsLocatorTestCase {

	@Before
	public void setUp() throws Exception {
		settingsLocator = new GroupServiceSettingsLocator(
			groupId, portletId,
			SettingsLocatorTestConstants.TEST_CONFIGURATION_PID);
	}

	@Test
	public void testReturnsGroupScopedValues() throws Exception {
		Assert.assertEquals(
			SettingsLocatorTestConstants.TEST_DEFAULT_VALUE,
			getSettingsValue(SettingsLocatorTestConstants.TEST_KEY));

		String companyConfigurationValue = saveFactoryConfiguration(
			SettingsLocatorTestConstants.TEST_CONFIGURATION_PID,
			ExtendedObjectClassDefinition.Scope.COMPANY, companyId, null, null,
			SettingsLocatorTestConstants.TEST_KEY,
			RandomTestUtil.randomString());

		Assert.assertEquals(
			companyConfigurationValue,
			getSettingsValue(SettingsLocatorTestConstants.TEST_KEY));

		String companyPortletPreferencesValue = savePortletPreferences(
			companyId, PortletKeys.PREFS_OWNER_TYPE_COMPANY, portletId,
			PortletKeys.PREFS_PLID_SHARED,
			SettingsLocatorTestConstants.TEST_KEY,
			RandomTestUtil.randomString());

		Assert.assertEquals(
			companyPortletPreferencesValue,
			getSettingsValue(SettingsLocatorTestConstants.TEST_KEY));

		String groupConfigurationValue = saveFactoryConfiguration(
			SettingsLocatorTestConstants.TEST_CONFIGURATION_PID,
			ExtendedObjectClassDefinition.Scope.GROUP, groupId, null, null,
			SettingsLocatorTestConstants.TEST_KEY,
			RandomTestUtil.randomString());

		Assert.assertEquals(
			groupConfigurationValue,
			getSettingsValue(SettingsLocatorTestConstants.TEST_KEY));

		String groupPortletPreferencesValue = savePortletPreferences(
			groupId, PortletKeys.PREFS_OWNER_TYPE_GROUP, portletId,
			PortletKeys.PREFS_PLID_SHARED,
			SettingsLocatorTestConstants.TEST_KEY,
			RandomTestUtil.randomString());

		Assert.assertEquals(
			groupPortletPreferencesValue,
			getSettingsValue(SettingsLocatorTestConstants.TEST_KEY));
	}

}