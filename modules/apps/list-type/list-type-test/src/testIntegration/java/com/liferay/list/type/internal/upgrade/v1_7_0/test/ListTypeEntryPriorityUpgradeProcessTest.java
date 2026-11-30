/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.list.type.internal.upgrade.v1_7_0.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.list.type.entry.util.ListTypeEntryUtil;
import com.liferay.list.type.model.ListTypeDefinition;
import com.liferay.list.type.model.ListTypeEntry;
import com.liferay.list.type.service.ListTypeDefinitionLocalService;
import com.liferay.list.type.service.ListTypeEntryLocalService;
import com.liferay.portal.kernel.cache.MultiVMPool;
import com.liferay.portal.kernel.dao.db.DB;
import com.liferay.portal.kernel.dao.db.DBManagerUtil;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.upgrade.UpgradeProcess;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.upgrade.registry.UpgradeStepRegistrator;
import com.liferay.portal.upgrade.test.util.UpgradeTestUtil;

import java.util.Arrays;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Gabriel Albuquerque
 */
@RunWith(Arquillian.class)
public class ListTypeEntryPriorityUpgradeProcessTest {

	@ClassRule
	@Rule
	public static final LiferayIntegrationTestRule liferayIntegrationTestRule =
		new LiferayIntegrationTestRule();

	@Test
	public void testUpgrade() throws Exception {
		String key1 = RandomTestUtil.randomString();
		String key2 = RandomTestUtil.randomString();

		ListTypeDefinition listTypeDefinition1 = _addListTypeDefinition(
			key1, key2);
		ListTypeDefinition listTypeDefinition2 = _addListTypeDefinition(
			key1, key2);

		DB db = DBManagerUtil.getDB();

		db.runSQL("update ListTypeEntry set priority = 0");

		UpgradeProcess upgradeProcess = UpgradeTestUtil.getUpgradeStep(
			_upgradeStepRegistrator,
			"com.liferay.list.type.internal.upgrade.v1_7_0." +
				"ListTypeEntryPriorityUpgradeProcess");

		upgradeProcess.upgrade();

		_multiVMPool.clear();

		_assertPriority(1000, key1, listTypeDefinition1);
		_assertPriority(1000, key1, listTypeDefinition2);
		_assertPriority(2000, key2, listTypeDefinition1);
		_assertPriority(2000, key2, listTypeDefinition2);

		_listTypeDefinitionLocalService.deleteListTypeDefinition(
			listTypeDefinition1);
		_listTypeDefinitionLocalService.deleteListTypeDefinition(
			listTypeDefinition2);
	}

	private ListTypeDefinition _addListTypeDefinition(String key1, String key2)
		throws Exception {

		return _listTypeDefinitionLocalService.addListTypeDefinition(
			null, TestPropsValues.getUserId(),
			RandomTestUtil.randomLocaleStringMap(), false,
			Arrays.asList(
				ListTypeEntryUtil.createListTypeEntry(key1),
				ListTypeEntryUtil.createListTypeEntry(key2)),
			new ServiceContext());
	}

	private void _assertPriority(
			int expectedPriority, String key,
			ListTypeDefinition listTypeDefinition)
		throws Exception {

		ListTypeEntry listTypeEntry =
			_listTypeEntryLocalService.getListTypeEntry(
				listTypeDefinition.getListTypeDefinitionId(), key);

		Assert.assertEquals(expectedPriority, listTypeEntry.getPriority());
	}

	@Inject
	private ListTypeDefinitionLocalService _listTypeDefinitionLocalService;

	@Inject
	private ListTypeEntryLocalService _listTypeEntryLocalService;

	@Inject
	private MultiVMPool _multiVMPool;

	@Inject(
		filter = "component.name=com.liferay.list.type.internal.upgrade.registry.ListTypeServiceUpgradeStepRegistrator"
	)
	private UpgradeStepRegistrator _upgradeStepRegistrator;

}