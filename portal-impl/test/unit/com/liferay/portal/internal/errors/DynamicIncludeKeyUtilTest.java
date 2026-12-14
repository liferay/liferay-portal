/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.internal.errors;

import com.liferay.portal.kernel.module.util.SystemBundleUtil;
import com.liferay.portal.kernel.servlet.taglib.DynamicInclude;
import com.liferay.portal.kernel.util.MapUtil;
import com.liferay.portal.kernel.util.ProxyFactory;
import com.liferay.portal.test.rule.LiferayUnitTestRule;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

import org.osgi.framework.BundleContext;
import org.osgi.framework.ServiceRegistration;

/**
 * @author Shuyang Zhou
 */
public class DynamicIncludeKeyUtilTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Test
	public void testGetDynamicIncludeKey() {
		BundleContext bundleContext = SystemBundleUtil.getBundleContext();

		ServiceRegistration<DynamicInclude> serviceRegistration =
			bundleContext.registerService(
				DynamicInclude.class,
				ProxyFactory.newDummyInstance(DynamicInclude.class),
				MapUtil.singletonDictionary(
					"dynamic.include.key",
					new String[] {
						"/errors/code.jsp#application/json",
						"/errors/code.jsp#text/html"
					}));

		try {
			Assert.assertEquals(
				"/errors/code.jsp#application/json",
				DynamicIncludeKeyUtil.getDynamicIncludeKey(
					"application/json;charset=UTF-8"));
			Assert.assertNull(
				DynamicIncludeKeyUtil.getDynamicIncludeKey("image/png"));
			Assert.assertEquals(
				"/errors/code.jsp#text/html",
				DynamicIncludeKeyUtil.getDynamicIncludeKey(
					"image/png, text/html; q=0.9"));
			Assert.assertEquals(
				"/errors/code.jsp#text/html",
				DynamicIncludeKeyUtil.getDynamicIncludeKey("text/html;"));
			Assert.assertEquals(
				"/errors/code.jsp#application/json",
				DynamicIncludeKeyUtil.getDynamicIncludeKey(
					"text/html;v=1;q=0.5, application/json;q=0.8"));
		}
		finally {
			serviceRegistration.unregister();
		}
	}

}