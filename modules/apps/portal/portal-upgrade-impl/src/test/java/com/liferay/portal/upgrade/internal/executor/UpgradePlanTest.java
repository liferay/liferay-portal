/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.upgrade.internal.executor;

import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.model.Release;
import com.liferay.portal.kernel.model.ReleaseConstants;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.upgrade.DummyUpgradeStep;
import com.liferay.portal.test.rule.LiferayUnitTestRule;
import com.liferay.portal.upgrade.internal.registry.UpgradeInfo;

import java.util.Arrays;
import java.util.Collections;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

import org.mockito.Mockito;

/**
 * @author Luis Ortiz
 */
public class UpgradePlanTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Test
	public void testGetSchemaVersion() {
		UpgradePlan upgradePlan = _createUpgradePlan(null, true);

		Assert.assertNull(upgradePlan.getSchemaVersion());

		upgradePlan = _createUpgradePlan(
			_createRelease(StringPool.BLANK), true);

		Assert.assertNull(upgradePlan.getSchemaVersion());

		upgradePlan = _createUpgradePlan(_createRelease("1.0.0"), true);

		Assert.assertEquals("1.0.0", upgradePlan.getSchemaVersion());
	}

	@Test
	public void testGetState() {
		UpgradePlan upgradePlan = _createUpgradePlan(null, true);

		Assert.assertNull(upgradePlan.getState());

		Release release = Mockito.mock(Release.class);

		Mockito.when(
			release.getState()
		).thenReturn(
			ReleaseConstants.STATE_UPGRADE_FAILURE
		);

		upgradePlan = _createUpgradePlan(release, true);

		Assert.assertEquals(
			Integer.valueOf(ReleaseConstants.STATE_UPGRADE_FAILURE),
			upgradePlan.getState());
	}

	@Test
	public void testGetTargetSchemaVersion() {
		UpgradePlan upgradePlan = _createUpgradePlan(null, true);

		Assert.assertNull(upgradePlan.getTargetSchemaVersion());

		upgradePlan = _createUpgradePlan(_createRelease("2.0.0"), true);

		Assert.assertEquals("2.0.0", upgradePlan.getTargetSchemaVersion());

		upgradePlan = _createUpgradePlan(
			_createRelease("1.0.0"), true, _createUpgradeInfo("1.0.0", "2.0.0"),
			_createUpgradeInfo("2.0.0", "3.0.0"));

		Assert.assertEquals("3.0.0", upgradePlan.getTargetSchemaVersion());
	}

	@Test
	public void testIsInitialRelease() {
		UpgradePlan upgradePlan = _createUpgradePlan(
			null, true,
			new UpgradeInfo(
				"0.0.0", true, Collections.singletonList(null), "2.0.0",
				new DummyUpgradeStep()));

		Assert.assertTrue(upgradePlan.isInitialRelease());

		upgradePlan = _createUpgradePlan(
			_createRelease("1.0.0"), true,
			_createUpgradeInfo("1.0.0", "2.0.0"));

		Assert.assertFalse(upgradePlan.isInitialRelease());

		upgradePlan = _createUpgradePlan(_createRelease("2.0.0"), true);

		Assert.assertFalse(upgradePlan.isInitialRelease());
	}

	@Test
	public void testIsUpdateIndexes() {
		UpgradePlan upgradePlan = _createUpgradePlan(
			null, false, _createUpgradeInfo("1.0.0", "2.0.0"));

		Assert.assertFalse(upgradePlan.isUpdateIndexes());

		upgradePlan = _createUpgradePlan(_createRelease("2.0.0"), true);

		Assert.assertFalse(upgradePlan.isUpdateIndexes());

		upgradePlan = _createUpgradePlan(
			null, true, _createUpgradeInfo("0.0.0", "1.0.0"));

		Assert.assertFalse(upgradePlan.isUpdateIndexes());

		upgradePlan = _createUpgradePlan(
			null, true, _createUpgradeInfo("0.0.0", "1.0.0"),
			_createUpgradeInfo("1.0.0", "2.0.0"));

		Assert.assertTrue(upgradePlan.isUpdateIndexes());

		upgradePlan = _createUpgradePlan(
			null, true, _createUpgradeInfo("1.0.0", "2.0.0"));

		Assert.assertTrue(upgradePlan.isUpdateIndexes());
	}

	private Release _createRelease(String schemaVersion) {
		Release release = Mockito.mock(Release.class);

		Mockito.when(
			release.getSchemaVersion()
		).thenReturn(
			schemaVersion
		);

		return release;
	}

	private UpgradeInfo _createUpgradeInfo(
		String fromSchemaVersionString, String toSchemaVersionString) {

		return new UpgradeInfo(
			fromSchemaVersionString, toSchemaVersionString,
			new DummyUpgradeStep());
	}

	private UpgradePlan _createUpgradePlan(
		Release release, boolean schemaBundle, UpgradeInfo... upgradeInfos) {

		return new UpgradePlan(
			RandomTestUtil.randomString(), release, schemaBundle,
			Arrays.asList(upgradeInfos));
	}

}