/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.spring.hibernate.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.portal.kernel.dao.jdbc.CurrentConnectionUtil;
import com.liferay.portal.kernel.dao.orm.Session;
import com.liferay.portal.kernel.service.persistence.ClassNamePersistence;
import com.liferay.portal.kernel.transaction.Propagation;
import com.liferay.portal.kernel.transaction.TransactionConfig;
import com.liferay.portal.kernel.transaction.TransactionInvokerUtil;
import com.liferay.portal.kernel.util.InfrastructureUtil;
import com.liferay.portal.lock.service.persistence.LockPersistence;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;

import java.sql.Connection;

import java.util.Map;
import java.util.concurrent.Callable;

import javax.sql.DataSource;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Shuyang Zhou
 */
@RunWith(Arquillian.class)
public class PortalCurrentSessionContextTest {

	@ClassRule
	@Rule
	public static final LiferayIntegrationTestRule liferayIntegrationTestRule =
		new LiferayIntegrationTestRule();

	@Test
	public void testCurrentSessionWithoutActualTransaction() throws Throwable {
		DataSource dataSource = InfrastructureUtil.getDataSource();

		TransactionInvokerUtil.invoke(
			_supportsTransactionConfig,
			() -> {
				Assert.assertNull(
					CurrentConnectionUtil.getConnection(dataSource));

				Connection connection = _getConnection(
					_classNamePersistence.getCurrentSession());

				Assert.assertSame(
					connection,
					CurrentConnectionUtil.getConnection(dataSource));
				Assert.assertSame(
					connection,
					_getConnection(_lockPersistence.getCurrentSession()));

				Map.Entry<Connection, Boolean> entry =
					_invokeRequiredTransaction(
						() -> {
							Connection currentConnection =
								CurrentConnectionUtil.getConnection(dataSource);

							return Map.entry(
								currentConnection,
								currentConnection.getAutoCommit());
						});

				Assert.assertSame(connection, entry.getKey());
				Assert.assertFalse(entry.getValue());

				Assert.assertTrue(connection.getAutoCommit());
				Assert.assertSame(
					connection,
					CurrentConnectionUtil.getConnection(dataSource));

				return null;
			});

		Assert.assertNull(CurrentConnectionUtil.getConnection(dataSource));
	}

	private Connection _getConnection(Session session) {
		org.hibernate.Session hibernateSession =
			(org.hibernate.Session)session.getWrappedSession();

		return hibernateSession.doReturningWork(connection -> connection);
	}

	private <T> T _invokeRequiredTransaction(Callable<T> callable)
		throws Exception {

		try {
			return TransactionInvokerUtil.invoke(
				TransactionConfig.Factory.create(
					Propagation.REQUIRED, new Class<?>[] {Exception.class}),
				callable);
		}
		catch (Throwable throwable) {
			throw new Exception(throwable);
		}
	}

	private static final TransactionConfig _supportsTransactionConfig =
		TransactionConfig.Factory.create(
			Propagation.SUPPORTS, new Class<?>[] {Exception.class});

	@Inject
	private ClassNamePersistence _classNamePersistence;

	@Inject
	private LockPersistence _lockPersistence;

}