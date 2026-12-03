/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.kernel.upgrade;

import com.liferay.portal.kernel.test.util.RandomTestUtil;

import org.junit.Assert;
import org.junit.Test;

/**
 * @author Luis Ortiz
 */
public class UpgradeProcessTest {

	@Test
	public void testGetSourceStackTraceElement() {
		_assertSourceStackTraceElement(
			TestFactory.class, "create", TestFactory.create());
		_assertSourceStackTraceElement(
			UpgradeProcessTest.class, "testGetSourceStackTraceElement",
			TestTable.create());
		_assertSourceStackTraceElement(
			UpgradeProcessTest.class, "testGetSourceStackTraceElement",
			UpgradeProcessFactory.runSQL(RandomTestUtil.randomString()));
		_assertSourceStackTraceElement(
			UpgradeProcessTest.class, "testGetSourceStackTraceElement",
			new UpgradeProcess() {

				@Override
				protected void doUpgrade() {
				}

			});

		TestUpgradeProcess testUpgradeProcess = new TestUpgradeProcess();

		_assertSourceStackTraceElement(
			UpgradeProcessTest.class, "testGetSourceStackTraceElement",
			testUpgradeProcess);

		UpgradeStep[] upgradeSteps = testUpgradeProcess.getUpgradeSteps();

		_assertSourceStackTraceElement(
			TestUpgradeProcess.class, "getPostUpgradeSteps", upgradeSteps[1]);
	}

	private void _assertSourceStackTraceElement(
		Class<?> expectedClass, String expectedMethodName,
		UpgradeStep upgradeStep) {

		UpgradeProcess upgradeProcess = (UpgradeProcess)upgradeStep;

		StackTraceElement stackTraceElement =
			upgradeProcess.getSourceStackTraceElement();

		Assert.assertEquals(
			expectedClass.getName(), stackTraceElement.getClassName());
		Assert.assertTrue(stackTraceElement.getLineNumber() > 0);
		Assert.assertEquals(
			expectedMethodName, stackTraceElement.getMethodName());
	}

	private static class TestFactory {

		public static UpgradeProcess create() {
			return _create();
		}

		private static UpgradeProcess _create() {
			return new UpgradeProcess() {

				@Override
				protected void doUpgrade() {
				}

			};
		}

	}

	private static class TestTable {

		public static UpgradeProcess create() {
			return create(RandomTestUtil.randomString());
		}

		public static UpgradeProcess create(String tableName) {
			return new UpgradeProcess() {

				@Override
				protected void doUpgrade() throws Exception {
					runSQL("drop table " + tableName);
				}

			};
		}

	}

	private static class TestUpgradeProcess extends UpgradeProcess {

		@Override
		protected void doUpgrade() {
		}

		@Override
		protected UpgradeStep[] getPostUpgradeSteps() {
			return new UpgradeStep[] {
				UpgradeProcessFactory.dropTables(RandomTestUtil.randomString())
			};
		}

	}

}