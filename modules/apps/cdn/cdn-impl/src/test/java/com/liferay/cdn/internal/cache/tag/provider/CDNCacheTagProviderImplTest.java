/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.cdn.internal.cache.tag.provider;

import com.liferay.cdn.cache.tag.provider.ClassedModelCDNCacheTagProvider;
import com.liferay.cdn.configuration.CDNConfiguration;
import com.liferay.portal.configuration.module.configuration.ConfigurationProvider;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.test.rule.LiferayUnitTestRule;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

import org.mockito.Mockito;

/**
 * @author Gianmarco Brunialti Masera
 */
public class CDNCacheTagProviderImplTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Test
	@TestInfo("LPD-118828")
	public void testGet() throws Exception {
		String namespace = RandomTestUtil.randomString();

		Mockito.when(
			_cdnConfiguration.namespace()
		).thenReturn(
			namespace
		);

		long companyId = RandomTestUtil.randomLong();

		Mockito.when(
			_configurationProvider.getCompanyConfiguration(
				CDNConfiguration.class, companyId)
		).thenReturn(
			_cdnConfiguration
		);

		long classPK = RandomTestUtil.randomLong();
		String expectedCacheTag = RandomTestUtil.randomString();

		Mockito.when(
			_classedModelCDNCacheTagProvider.get(classPK, namespace)
		).thenReturn(
			expectedCacheTag
		);

		String className = RandomTestUtil.randomString();

		Mockito.when(
			_classedModelCDNCacheTagProviderRegistry.
				getClassedModelCDNCacheTagProvider(className)
		).thenReturn(
			_classedModelCDNCacheTagProvider
		);

		CDNCacheTagProviderImpl cdnCacheTagProviderImpl =
			new CDNCacheTagProviderImpl();

		ReflectionTestUtil.setFieldValue(
			cdnCacheTagProviderImpl, "_classedModelCDNCacheTagProviderRegistry",
			_classedModelCDNCacheTagProviderRegistry);
		ReflectionTestUtil.setFieldValue(
			cdnCacheTagProviderImpl, "_configurationProvider",
			_configurationProvider);

		Assert.assertEquals(
			expectedCacheTag,
			cdnCacheTagProviderImpl.get(className, classPK, companyId));
		Assert.assertNull(
			cdnCacheTagProviderImpl.get(
				RandomTestUtil.randomString(), classPK, companyId));
	}

	private final CDNConfiguration _cdnConfiguration = Mockito.mock(
		CDNConfiguration.class);
	private final ClassedModelCDNCacheTagProvider
		_classedModelCDNCacheTagProvider = Mockito.mock(
			ClassedModelCDNCacheTagProvider.class);
	private final ClassedModelCDNCacheTagProviderRegistry
		_classedModelCDNCacheTagProviderRegistry = Mockito.mock(
			ClassedModelCDNCacheTagProviderRegistry.class);
	private final ConfigurationProvider _configurationProvider = Mockito.mock(
		ConfigurationProvider.class);

}