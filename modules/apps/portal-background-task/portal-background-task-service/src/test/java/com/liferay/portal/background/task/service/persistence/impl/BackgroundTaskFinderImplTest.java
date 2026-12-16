/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.background.task.service.persistence.impl;

import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.test.rule.LiferayUnitTestRule;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

/**
 * @author Shuyang Zhou
 */
public class BackgroundTaskFinderImplTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Test
	public void testReplaceWhereConditionsWithCompleted() {
		Assert.assertEquals(
			"WHERE (BackgroundTask.completed = ?)",
			_replaceWhereConditions(new long[0], new String[0]));
		Assert.assertEquals(
			"WHERE ((BackgroundTask.taskExecutorClassName = ?)) AND " +
				"(BackgroundTask.completed = ?)",
			_replaceWhereConditions(
				new long[0], new String[] {RandomTestUtil.randomString()}));
		Assert.assertEquals(
			"WHERE ((BackgroundTask.groupId = ?)) AND " +
				"(BackgroundTask.completed = ?)",
			_replaceWhereConditions(
				new long[] {RandomTestUtil.randomLong()}, new String[0]));
		Assert.assertEquals(
			"WHERE ((BackgroundTask.groupId = ?)) AND " +
				"((BackgroundTask.taskExecutorClassName = ?)) AND " +
					"(BackgroundTask.completed = ?)",
			_replaceWhereConditions(
				new long[] {RandomTestUtil.randomLong()},
				new String[] {RandomTestUtil.randomString()}));
	}

	private String _replaceWhereConditions(
		long[] groupIds, String[] taskExecutorClassNames) {

		return ReflectionTestUtil.invoke(
			new BackgroundTaskFinderImpl(), "_replaceWhereConditions",
			new Class<?>[] {
				long[].class, String[].class, String.class, Boolean.class
			},
			groupIds, taskExecutorClassNames, "[$WHERE_CONDITIONS$]",
			Boolean.TRUE);
	}

}