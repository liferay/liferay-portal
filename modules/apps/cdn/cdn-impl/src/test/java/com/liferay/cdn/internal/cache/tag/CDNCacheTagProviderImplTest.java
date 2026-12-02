/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.cdn.internal.cache.tag;

import com.liferay.cdn.configuration.CDNConfiguration;
import com.liferay.journal.model.JournalArticle;
import com.liferay.portal.configuration.module.configuration.ConfigurationProvider;
import com.liferay.portal.kernel.model.User;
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
		long companyId = RandomTestUtil.randomLong();

		CDNConfiguration cdnConfiguration = Mockito.mock(
			CDNConfiguration.class);

		String cacheTagNamespace = RandomTestUtil.randomString();

		Mockito.when(
			cdnConfiguration.cacheTagNamespace()
		).thenReturn(
			cacheTagNamespace
		);

		ConfigurationProvider configurationProvider = Mockito.mock(
			ConfigurationProvider.class);

		Mockito.when(
			configurationProvider.getCompanyConfiguration(
				CDNConfiguration.class, companyId)
		).thenReturn(
			cdnConfiguration
		);

		CDNCacheTagProviderImpl cdnCacheTagProviderImpl =
			new CDNCacheTagProviderImpl();

		ReflectionTestUtil.setFieldValue(
			cdnCacheTagProviderImpl, "_configurationProvider",
			configurationProvider);

		long classPK = RandomTestUtil.randomLong();

		Assert.assertEquals(
			cacheTagNamespace + "ja" + classPK,
			cdnCacheTagProviderImpl.getCacheTag(
				JournalArticle.class.getName(), classPK, companyId));
		Assert.assertNull(
			cdnCacheTagProviderImpl.getCacheTag(
				User.class.getName(), classPK, companyId));
	}

}