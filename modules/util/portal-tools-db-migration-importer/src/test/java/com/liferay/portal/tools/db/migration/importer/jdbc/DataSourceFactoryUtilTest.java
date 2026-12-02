/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.tools.db.migration.importer.jdbc;

import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.util.RandomTestUtil;

import org.junit.Assert;
import org.junit.Test;

/**
 * @author István András Dézsi
 */
public class DataSourceFactoryUtilTest {

	@Test
	@TestInfo("LPD-118479")
	public void testInitDataSource() throws Exception {
		_testInitDataSource("db2_archive");
		_testInitDataSource("mariadb_import");
		_testInitDataSource("oracle_import");
		_testInitDataSource("sqlserver_import");
	}

	@Test
	@TestInfo("LPD-118479")
	public void testIsValidSourceDatabase() {
		Assert.assertTrue(
			DataSourceFactoryUtil.isValidSourceDatabase(
				"jdbc:mysql+srv://localhost/lportal"));
		Assert.assertFalse(
			DataSourceFactoryUtil.isValidSourceDatabase(
				"jdbc:postgresql://localhost/mysql_import"));
	}

	@Test
	@TestInfo("LPD-118479")
	public void testIsValidTargetDatabase() {
		Assert.assertFalse(
			DataSourceFactoryUtil.isValidTargetDatabase(
				"jdbc:mysql://localhost/postgresql_archive"));
	}

	private void _testInitDataSource(String databaseName) throws Exception {
		String jdbcURL = "jdbc:postgresql://localhost:0/" + databaseName;

		try {
			DataSourceFactoryUtil.initDataSource(
				jdbcURL, RandomTestUtil.randomString(),
				RandomTestUtil.randomString());

			Assert.fail();
		}
		catch (RuntimeException runtimeException) {
			Assert.assertEquals(
				"Driver org.postgresql.Driver claims to not accept jdbcUrl, " +
					jdbcURL,
				runtimeException.getMessage());
		}
	}

}