/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.cdn.internal.cache.tag.provider;

import com.liferay.cdn.cache.tag.provider.ClassedModelCDNCacheTagProvider;
import com.liferay.osgi.service.tracker.collections.map.ServiceTrackerMap;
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
 * @author Lourdes Fernández Besada
 */
public class ClassedModelCDNCacheTagProviderRegistryTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Test
	@TestInfo("LPD-120955")
	public void testGetClassedModelCDNCacheTagProvider() {
		String className = RandomTestUtil.randomString();

		ClassedModelCDNCacheTagProvider classedModelCDNCacheTagProvider =
			Mockito.mock(ClassedModelCDNCacheTagProvider.class);

		Mockito.when(
			_serviceTrackerMap.getService(className)
		).thenReturn(
			classedModelCDNCacheTagProvider
		);

		ClassedModelCDNCacheTagProviderRegistry
			classedModelCDNCacheTagProviderRegistry =
				new ClassedModelCDNCacheTagProviderRegistry();

		ReflectionTestUtil.setFieldValue(
			classedModelCDNCacheTagProviderRegistry, "_serviceTrackerMap",
			_serviceTrackerMap);

		Assert.assertNull(
			classedModelCDNCacheTagProviderRegistry.
				getClassedModelCDNCacheTagProvider(
					RandomTestUtil.randomString()));
		Assert.assertSame(
			classedModelCDNCacheTagProvider,
			classedModelCDNCacheTagProviderRegistry.
				getClassedModelCDNCacheTagProvider(className));
	}

	private final ServiceTrackerMap<String, ClassedModelCDNCacheTagProvider>
		_serviceTrackerMap = Mockito.mock(ServiceTrackerMap.class);

}