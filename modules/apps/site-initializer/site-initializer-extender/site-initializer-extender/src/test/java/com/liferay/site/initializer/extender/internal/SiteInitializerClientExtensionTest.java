/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.site.initializer.extender.internal;

import com.liferay.portal.kernel.exception.NoSuchCompanyException;
import com.liferay.portal.kernel.model.Company;
import com.liferay.portal.kernel.service.CompanyLocalServiceWrapper;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.util.FileUtil;
import com.liferay.portal.kernel.util.HashMapDictionaryBuilder;
import com.liferay.portal.kernel.util.ProxyUtil;
import com.liferay.portal.test.rule.LiferayUnitTestRule;
import com.liferay.portal.util.FileImpl;

import java.io.File;

import java.util.Collections;

import org.junit.Assert;
import org.junit.BeforeClass;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import org.osgi.framework.Bundle;

/**
 * @author Shuyang Zhou
 */
public class SiteInitializerClientExtensionTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@BeforeClass
	public static void setUpClass() {
		FileUtil fileUtil = new FileUtil();

		fileUtil.setFile(new FileImpl());
	}

	@Test
	public void testAddingBundle() throws Exception {
		SiteInitializerClientExtension siteInitializerClientExtension =
			new SiteInitializerClientExtension();

		ReflectionTestUtil.setFieldValue(
			siteInitializerClientExtension, "_companyLocalService",
			new CompanyLocalServiceWrapper() {

				@Override
				public Company getCompanyByWebId(String webId)
					throws NoSuchCompanyException {

					throw new NoSuchCompanyException(webId);
				}

			});

		File dataFile = new File(
			temporaryFolder.getRoot(),
			".liferay-client-extension-site-initializer");

		Bundle bundle = (Bundle)ProxyUtil.newProxyInstance(
			Bundle.class.getClassLoader(), new Class<?>[] {Bundle.class},
			(proxy, method, arguments) -> {
				String methodName = method.getName();

				if (methodName.equals("findEntries")) {
					return Collections.emptyEnumeration();
				}

				if (methodName.equals("getDataFile")) {
					return dataFile;
				}

				if (methodName.equals("getHeaders")) {
					return HashMapDictionaryBuilder.put(
						"Liferay-Client-Extension-Site-Initializer",
						RandomTestUtil.randomString()
					).put(
						"Liferay-Virtual-Instance-Id",
						RandomTestUtil.randomString()
					).build();
				}

				if (methodName.equals("getLastModified")) {
					return RandomTestUtil.randomLong();
				}

				return null;
			});

		try {
			siteInitializerClientExtension.addingBundle(bundle, null);

			Assert.fail();
		}
		catch (RuntimeException runtimeException) {
			Assert.assertTrue(
				runtimeException.getCause() instanceof NoSuchCompanyException);
		}

		Assert.assertFalse(dataFile.exists());
	}

	@Rule
	public final TemporaryFolder temporaryFolder = new TemporaryFolder();

}