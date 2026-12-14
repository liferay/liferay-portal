/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.util;

import com.liferay.portal.test.rule.LiferayUnitTestRule;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

/**
 * @author Mariano Álvaro Sáiz
 */
public class CompanyHomeURLUtilTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Test
	public void testIsValidHomeURL() {
		Assert.assertTrue(
			CompanyHomeURLUtil.isValidHomeURL(
				"/web/guest/%E6%97%A5%E6%9C%AC?a=b"));
		Assert.assertTrue(CompanyHomeURLUtil.isValidHomeURL(null));

		Assert.assertFalse(
			CompanyHomeURLUtil.isValidHomeURL("/%57eb-inf/web.xml"));
		Assert.assertFalse(
			CompanyHomeURLUtil.isValidHomeURL("/META-INF/MANIFEST.MF"));
		Assert.assertFalse(
			CompanyHomeURLUtil.isValidHomeURL("/WEB-INF;a=b/web.xml"));
		Assert.assertFalse(CompanyHomeURLUtil.isValidHomeURL("/web/guest/%zz"));
		Assert.assertFalse(CompanyHomeURLUtil.isValidHomeURL("/web/guest/.."));
		Assert.assertFalse(
			CompanyHomeURLUtil.isValidHomeURL("/web\\WEB-INF\\web.xml"));
		Assert.assertFalse(CompanyHomeURLUtil.isValidHomeURL("web/guest"));
	}

}