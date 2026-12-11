/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.cdn.internal.cache.tag;

import com.liferay.cdn.cache.tag.provider.ClassedModelCDNCacheTagProvider;
import com.liferay.portal.kernel.model.Company;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.test.rule.LiferayUnitTestRule;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Objects;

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
			new CDNCacheTagBuilderImpl(className -> null, namespace);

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
			_classedModelCDNCacheTagProvider.get(classPK, namespace)
		).thenReturn(
			expectedCacheTag
		);

		String providerClassName = RandomTestUtil.randomString();

		CDNCacheTagBuilderImpl cdnCacheTagBuilderImpl =
			new CDNCacheTagBuilderImpl(
				className -> {
					if (Objects.equals(className, providerClassName)) {
						return _classedModelCDNCacheTagProvider;
					}

					return null;
				},
				namespace);

		Assert.assertEquals(
			expectedCacheTag,
			cdnCacheTagBuilderImpl.get(providerClassName, classPK));
		Assert.assertNull(
			cdnCacheTagBuilderImpl.get(
				RandomTestUtil.randomString(), RandomTestUtil.randomLong()));
	}

	private final ClassedModelCDNCacheTagProvider
		_classedModelCDNCacheTagProvider = Mockito.mock(
			ClassedModelCDNCacheTagProvider.class);

}