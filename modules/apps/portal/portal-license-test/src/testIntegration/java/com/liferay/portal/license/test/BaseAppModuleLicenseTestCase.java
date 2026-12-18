/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.license.test;

import com.liferay.petra.lang.SafeCloseable;
import com.liferay.portal.kernel.license.AppEntitlement;
import com.liferay.portal.kernel.license.util.App;
import com.liferay.portal.kernel.license.util.EntitlementManagerUtil;
import com.liferay.portal.kernel.util.Time;

import java.util.Date;

import org.junit.AfterClass;
import org.junit.Assert;
import org.junit.BeforeClass;
import org.junit.Test;

/**
 * @author Kevin Lee
 */
public abstract class BaseAppModuleLicenseTestCase extends BaseLicenseTestCase {

	@BeforeClass
	public static void setUpClass() {
		_disableKeyValidatorSafeCloseable = disableValidateWithSafeCloseable();
		_setVersionSafeCloseable = setVersionWithSafeCloseable("2026.Q1.0 LTS");
	}

	@AfterClass
	public static void tearDownClass() {
		_disableKeyValidatorSafeCloseable.close();
		_setVersionSafeCloseable.close();
	}

	@Test
	public void testAppLicenses() throws Exception {
		for (App app : getApps()) {
			try (SafeCloseable safeCloseable =
					resetLicenseDataWithSafeCloseble()) {

				assertLicensePropertiesNotExisted(getProductId(app));

				Assert.assertFalse(EntitlementManagerUtil.isAppEnabled(app));
				Assert.assertNull(
					EntitlementManagerUtil.getAppEntitlement(app));

				long startTime = System.currentTimeMillis();

				deployAppLicense(app, startTime, Time.HOUR);

				assertLicensePropertiesExisted(getProductId(app));

				Assert.assertTrue(EntitlementManagerUtil.isAppEnabled(app));

				AppEntitlement appEntitlement =
					EntitlementManagerUtil.getAppEntitlement(app);

				Assert.assertEquals(
					getDateString(new Date(startTime + Time.HOUR)),
					getDateString(appEntitlement.getExpirationDate()));
			}
		}
	}

	protected abstract App[] getApps();

	private static SafeCloseable _disableKeyValidatorSafeCloseable;
	private static SafeCloseable _setVersionSafeCloseable;

}