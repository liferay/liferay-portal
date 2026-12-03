/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.cdn.internal.cache.tag;

import com.liferay.cdn.info.item.provider.InfoItemCDNCacheTagProvider;
import com.liferay.info.item.InfoItemServiceRegistry;
import com.liferay.info.search.InfoSearchClassMapperRegistry;
import com.liferay.portal.kernel.model.Company;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.test.rule.LiferayUnitTestRule;

import java.util.ArrayList;
import java.util.Arrays;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

import org.mockito.Mockito;

/**
 * @author Gianmarco Brunialti Masera
 */
public class CDNCacheTagBuilderTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Test
	@TestInfo("LPD-118828")
	public void testBuild() {
		String cacheTagNamespace = RandomTestUtil.randomString();

		CDNCacheTagBuilder cdnCacheTagBuilder = new CDNCacheTagBuilder(
			cacheTagNamespace, _infoItemServiceRegistry,
			_mockInfoSearchClassMapperRegistry());

		long companyId = RandomTestUtil.randomLong();

		cdnCacheTagBuilder.add(Company.class.getName(), companyId);
		cdnCacheTagBuilder.add(Company.class.getName(), companyId);

		long groupId = RandomTestUtil.randomLong();

		cdnCacheTagBuilder.add(Group.class.getName(), groupId);

		cdnCacheTagBuilder.add(
			User.class.getName(), RandomTestUtil.randomLong());

		Assert.assertEquals(
			Arrays.asList(
				cacheTagNamespace + "company" + companyId,
				cacheTagNamespace + "group" + groupId),
			new ArrayList<>(cdnCacheTagBuilder.build()));
	}

	@Test
	@TestInfo("LPD-118828")
	public void testGet() {
		String cacheTagNamespace = RandomTestUtil.randomString();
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

		CDNCacheTagBuilder cdnCacheTagBuilder = new CDNCacheTagBuilder(
			cacheTagNamespace, _infoItemServiceRegistry,
			_mockInfoSearchClassMapperRegistry());

		Assert.assertEquals(
			expectedCacheTag, cdnCacheTagBuilder.get(className, classPK));
		Assert.assertNull(
			cdnCacheTagBuilder.get(
				RandomTestUtil.randomString(), RandomTestUtil.randomLong()));
	}

	private InfoSearchClassMapperRegistry _mockInfoSearchClassMapperRegistry() {
		InfoSearchClassMapperRegistry infoSearchClassMapperRegistry =
			Mockito.mock(InfoSearchClassMapperRegistry.class);

		Mockito.when(
			infoSearchClassMapperRegistry.getClassName(Mockito.anyString())
		).thenAnswer(
			invocation -> invocation.getArgument(0)
		);

		return infoSearchClassMapperRegistry;
	}

	private final InfoItemCDNCacheTagProvider<?> _infoItemCDNCacheTagProvider =
		Mockito.mock(InfoItemCDNCacheTagProvider.class);
	private final InfoItemServiceRegistry _infoItemServiceRegistry =
		Mockito.mock(InfoItemServiceRegistry.class);

}