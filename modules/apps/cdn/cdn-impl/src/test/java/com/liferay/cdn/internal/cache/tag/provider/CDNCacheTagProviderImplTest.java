/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.cdn.internal.cache.tag.provider;

import com.liferay.cdn.configuration.CDNConfiguration;
import com.liferay.cdn.info.item.provider.InfoItemCDNCacheTagProvider;
import com.liferay.info.item.InfoItemServiceRegistry;
import com.liferay.info.search.InfoSearchClassMapperRegistry;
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
	public void testGetCacheTag() throws Exception {
		String cacheTagNamespace = RandomTestUtil.randomString();

		Mockito.when(
			_cdnConfiguration.cacheTagNamespace()
		).thenReturn(
			cacheTagNamespace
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
			_infoItemCDNCacheTagProvider.getCacheTag(cacheTagNamespace, classPK)
		).thenReturn(
			expectedCacheTag
		);

		String className = RandomTestUtil.randomString();

		Mockito.when(
			_infoItemServiceRegistry.getFirstInfoItemService(
				InfoItemCDNCacheTagProvider.class, className)
		).thenReturn(
			_infoItemCDNCacheTagProvider
		);

		Mockito.when(
			_infoSearchClassMapperRegistry.getClassName(Mockito.anyString())
		).thenAnswer(
			invocation -> invocation.getArgument(0)
		);

		CDNCacheTagProviderImpl cdnCacheTagProviderImpl =
			new CDNCacheTagProviderImpl();

		ReflectionTestUtil.setFieldValue(
			cdnCacheTagProviderImpl, "_configurationProvider",
			_configurationProvider);
		ReflectionTestUtil.setFieldValue(
			cdnCacheTagProviderImpl, "_infoItemServiceRegistry",
			_infoItemServiceRegistry);
		ReflectionTestUtil.setFieldValue(
			cdnCacheTagProviderImpl, "_infoSearchClassMapperRegistry",
			_infoSearchClassMapperRegistry);

		Assert.assertEquals(
			expectedCacheTag,
			cdnCacheTagProviderImpl.getCacheTag(className, classPK, companyId));
		Assert.assertNull(
			cdnCacheTagProviderImpl.getCacheTag(
				RandomTestUtil.randomString(), classPK, companyId));
	}

	private final CDNConfiguration _cdnConfiguration = Mockito.mock(
		CDNConfiguration.class);
	private final ConfigurationProvider _configurationProvider = Mockito.mock(
		ConfigurationProvider.class);
	private final InfoItemCDNCacheTagProvider<?> _infoItemCDNCacheTagProvider =
		Mockito.mock(InfoItemCDNCacheTagProvider.class);
	private final InfoItemServiceRegistry _infoItemServiceRegistry =
		Mockito.mock(InfoItemServiceRegistry.class);
	private final InfoSearchClassMapperRegistry _infoSearchClassMapperRegistry =
		Mockito.mock(InfoSearchClassMapperRegistry.class);

}