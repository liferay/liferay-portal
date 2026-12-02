/**
 * SPDX-FileCopyrightText: (c) 2024 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.tools.db.migration.importer.jdbc;

import com.liferay.portal.kernel.util.StringUtil;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;

import javax.sql.DataSource;

/**
 * @author Mariano Álvaro Sáiz
 */
public class DataSourceFactoryUtil {

	public static DataSource initDataSource(
			String jdbcURL, String password, String userName)
		throws Exception {

		return initDataSource(jdbcURL, password, userName, null);
	}

	public static DataSource initDataSource(
			String jdbcURL, String password, String userName,
			String partitionName)
		throws Exception {

		String driverClassName = "com.mysql.cj.jdbc.Driver";

		if (jdbcURL.startsWith("jdbc:db2")) {
			driverClassName = "com.ibm.db2.jcc.DB2Driver";
		}
		else if (jdbcURL.startsWith("jdbc:mariadb")) {
			driverClassName = "org.mariadb.jdbc.Driver";
		}
		else if (jdbcURL.startsWith("jdbc:oracle")) {
			driverClassName = "oracle.jdbc.OracleDriver";
		}
		else if (jdbcURL.startsWith("jdbc:postgresql")) {
			driverClassName = "org.postgresql.Driver";
		}
		else if (jdbcURL.startsWith("jdbc:sqlserver")) {
			driverClassName = "com.microsoft.sqlserver.jdbc.SQLServerDriver";
		}

		Class.forName(driverClassName);

		HikariConfig hikariConfig = new HikariConfig();

		hikariConfig.setConnectionTimeout(30000);
		hikariConfig.setDriverClassName(driverClassName);
		hikariConfig.setIdleTimeout(600000);
		hikariConfig.setJdbcUrl(jdbcURL);
		hikariConfig.setMaxLifetime(0);
		hikariConfig.setMaximumPoolSize(10);
		hikariConfig.setMinimumIdle(10);
		hikariConfig.setPassword(password);

		if (jdbcURL.startsWith("jdbc:oracle")) {
			hikariConfig.setTransactionIsolation("TRANSACTION_READ_COMMITTED");
		}
		else {
			hikariConfig.setTransactionIsolation(
				"TRANSACTION_READ_UNCOMMITTED");
		}

		hikariConfig.setUsername(userName);

		if (partitionName != null) {
			if (StringUtil.equals(driverClassName, "org.postgresql.Driver")) {
				hikariConfig.setSchema(partitionName);
			}
			else {
				hikariConfig.setCatalog(partitionName);
			}
		}

		return new HikariDataSource(hikariConfig);
	}

	public static boolean isValidSourceDatabase(String jdbcURL) {
		if (jdbcURL.startsWith("jdbc:db2") ||
			jdbcURL.startsWith("jdbc:mariadb") ||
			jdbcURL.startsWith("jdbc:mysql") ||
			jdbcURL.startsWith("jdbc:oracle") ||
			jdbcURL.startsWith("jdbc:sqlserver")) {

			return true;
		}

		return false;
	}

	public static boolean isValidTargetDatabase(String jdbcURL) {
		return jdbcURL.startsWith("jdbc:postgresql");
	}

}