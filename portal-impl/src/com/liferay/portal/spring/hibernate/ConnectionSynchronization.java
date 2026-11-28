/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.spring.hibernate;

import com.liferay.portal.kernel.log.Log;
import com.liferay.portal.kernel.log.LogFactoryUtil;

import java.sql.Connection;

import javax.sql.DataSource;

import org.springframework.jdbc.datasource.ConnectionHolder;
import org.springframework.jdbc.datasource.DataSourceUtils;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/**
 * @author Shuyang Zhou
 */
public class ConnectionSynchronization implements TransactionSynchronization {

	public ConnectionSynchronization(
		ConnectionHolder connectionHolder, DataSource dataSource) {

		_connectionHolder = connectionHolder;
		_dataSource = dataSource;
	}

	@Override
	public void afterCompletion(int status) {
		TransactionSynchronizationManager.unbindResource(_dataSource);

		try {
			Connection connection = _connectionHolder.getConnection();

			connection.close();
		}
		catch (Throwable throwable) {
			_log.error("Unable to release JDBC connection", throwable);
		}
	}

	@Override
	public int getOrder() {
		return DataSourceUtils.CONNECTION_SYNCHRONIZATION_ORDER;
	}

	@Override
	public void resume() {
		TransactionSynchronizationManager.bindResource(
			_dataSource, _connectionHolder);
	}

	@Override
	public void suspend() {
		TransactionSynchronizationManager.unbindResource(_dataSource);
	}

	private static final Log _log = LogFactoryUtil.getLog(
		ConnectionSynchronization.class);

	private final ConnectionHolder _connectionHolder;
	private final DataSource _dataSource;

}