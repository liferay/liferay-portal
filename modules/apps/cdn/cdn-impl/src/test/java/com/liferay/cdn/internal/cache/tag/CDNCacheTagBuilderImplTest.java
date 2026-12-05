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
public class CDNCacheTagBuilderImplTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Test
	@TestInfo("LPD-118828")
	public void testBuild() {
		String namespace = RandomTestUtil.randomString();

		CDNCacheTagBuilderImpl cdnCacheTagBuilderImpl =
			new CDNCacheTagBuilderImpl(
				_infoItemServiceRegistry, _mockInfoSearchClassMapperRegistry(),
				namespace);

		long companyId = RandomTestUtil.randomLong();

		cdnCacheTagBuilderImpl.add(Company.class.getName(), companyId);
		cdnCacheTagBuilderImpl.add(Company.class.getName(), companyId);

		long groupId = RandomTestUtil.randomLong();

		cdnCacheTagBuilderImpl.add(Group.class.getName(), groupId);

		cdnCacheTagBuilderImpl.add(
			User.class.getName(), RandomTestUtil.randomLong());

		Assert.assertEquals(
			Arrays.asList(
				namespace + "company" + companyId,
				namespace + "group" + groupId),
			new ArrayList<>(cdnCacheTagBuilderImpl.build()));
	}

	@Test
	@TestInfo("LPD-118828")
	public void testGet() {
		long classPK = RandomTestUtil.randomLong();
		String expectedCacheTag = RandomTestUtil.randomString();
		String namespace = RandomTestUtil.randomString();

		Mockito.when(
			_infoItemCDNCacheTagProvider.get(classPK, namespace)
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

		CDNCacheTagBuilderImpl cdnCacheTagBuilderImpl =
			new CDNCacheTagBuilderImpl(
				_infoItemServiceRegistry, _mockInfoSearchClassMapperRegistry(),
				namespace);

		Assert.assertEquals(
			expectedCacheTag, cdnCacheTagBuilderImpl.get(className, classPK));
		Assert.assertNull(
			cdnCacheTagBuilderImpl.get(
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