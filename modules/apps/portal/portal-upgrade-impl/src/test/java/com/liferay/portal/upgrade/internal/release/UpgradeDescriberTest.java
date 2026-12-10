/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.upgrade.internal.release;

import com.liferay.portal.json.JSONFactoryImpl;
import com.liferay.portal.kernel.json.JSONArray;
import com.liferay.portal.kernel.json.JSONFactoryUtil;
import com.liferay.portal.kernel.json.JSONUtil;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.upgrade.DummyUpgradeProcess;
import com.liferay.portal.kernel.upgrade.DummyUpgradeStep;
import com.liferay.portal.kernel.upgrade.UpgradeStep;
import com.liferay.portal.test.rule.LiferayUnitTestRule;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

/**
 * @author Luis Ortiz
 */
public class UpgradeDescriberTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Test
	public void testGetOperationsJSONArray() {
		JSONFactoryUtil jsonFactoryUtil = new JSONFactoryUtil();

		jsonFactoryUtil.setJSONFactory(new JSONFactoryImpl());

		_assertOperationsJSONArray(
			"customChange",
			new DummyUpgradeProcess() {
			});
		_assertOperationsJSONArray(
			"customChange",
			new DummyUpgradeStep() {
			});
		_assertOperationsJSONArray("noop", new DummyUpgradeProcess());
		_assertOperationsJSONArray("noop", new DummyUpgradeStep());
	}

	private void _assertOperationsJSONArray(
		String expectedType, UpgradeStep upgradeStep) {

		JSONArray operationsJSONArray = ReflectionTestUtil.invoke(
			new UpgradeDescriber(), "_getOperationsJSONArray",
			new Class<?>[] {UpgradeStep.class}, upgradeStep);

		Assert.assertEquals(
			JSONUtil.putAll(
				JSONUtil.put("type", expectedType)
			).toString(),
			operationsJSONArray.toString());
	}

}