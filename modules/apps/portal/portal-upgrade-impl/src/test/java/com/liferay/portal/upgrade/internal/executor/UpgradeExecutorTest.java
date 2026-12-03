/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.upgrade.internal.executor;

import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.upgrade.DummyUpgradeStep;
import com.liferay.portal.kernel.util.HashMapDictionaryBuilder;
import com.liferay.portal.test.rule.LiferayUnitTestRule;
import com.liferay.portal.upgrade.internal.registry.UpgradeInfo;

import java.util.Arrays;
import java.util.Collections;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

import org.mockito.Mockito;

import org.osgi.framework.Bundle;

/**
 * @author Mariano Álvaro Sáiz
 */
public class UpgradeExecutorTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Test
	public void testIsUpdateIndexesRequired() {
		Assert.assertFalse(
			_upgradeExecutor.isUpdateIndexesRequired(
				_createBundle(
					RandomTestUtil.randomString(),
					RandomTestUtil.randomString()),
				Collections.singletonList(
					_createUpgradeInfo("1.0.0", "2.0.0"))));

		Bundle schemaBundle = _createBundle("Liferay-Service", "true");

		Assert.assertFalse(
			_upgradeExecutor.isUpdateIndexesRequired(
				schemaBundle, Collections.emptyList()));
		Assert.assertFalse(
			_upgradeExecutor.isUpdateIndexesRequired(
				schemaBundle,
				Collections.singletonList(
					_createUpgradeInfo("0.0.0", "1.0.0"))));
		Assert.assertTrue(
			_upgradeExecutor.isUpdateIndexesRequired(
				schemaBundle,
				Arrays.asList(
					_createUpgradeInfo("0.0.0", "1.0.0"),
					_createUpgradeInfo("1.0.0", "2.0.0"))));
		Assert.assertTrue(
			_upgradeExecutor.isUpdateIndexesRequired(
				schemaBundle,
				Collections.singletonList(
					_createUpgradeInfo("1.0.0", "2.0.0"))));

		Assert.assertTrue(
			_upgradeExecutor.isUpdateIndexesRequired(
				_createBundle(
					"Liferay-Require-SchemaVersion",
					RandomTestUtil.randomString()),
				Collections.singletonList(
					_createUpgradeInfo("1.0.0", "2.0.0"))));
	}

	private Bundle _createBundle(String headerName, String headerValue) {
		Bundle bundle = Mockito.mock(Bundle.class);

		Mockito.when(
			bundle.getHeaders(StringPool.BLANK)
		).thenReturn(
			HashMapDictionaryBuilder.put(
				headerName, headerValue
			).build()
		);

		return bundle;
	}

	private UpgradeInfo _createUpgradeInfo(
		String fromSchemaVersionString, String toSchemaVersionString) {

		return new UpgradeInfo(
			fromSchemaVersionString, toSchemaVersionString,
			new DummyUpgradeStep());
	}

	private final UpgradeExecutor _upgradeExecutor = new UpgradeExecutor();

}