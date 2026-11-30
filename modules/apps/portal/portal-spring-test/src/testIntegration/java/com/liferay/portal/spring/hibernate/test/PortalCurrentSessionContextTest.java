/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.spring.hibernate.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.counter.kernel.service.CounterLocalService;
import com.liferay.petra.reflect.ReflectionUtil;
import com.liferay.portal.kernel.dao.jdbc.CurrentConnectionUtil;
import com.liferay.portal.kernel.dao.orm.Session;
import com.liferay.portal.kernel.model.ClassName;
import com.liferay.portal.kernel.service.persistence.ClassNamePersistence;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.transaction.Propagation;
import com.liferay.portal.kernel.transaction.TransactionConfig;
import com.liferay.portal.kernel.transaction.TransactionInvokerUtil;
import com.liferay.portal.kernel.util.InfrastructureUtil;
import com.liferay.portal.lock.service.persistence.LockPersistence;
import com.liferay.portal.spring.hibernate.PortalTransactionManager;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;

import java.util.concurrent.Callable;

import javax.sql.DataSource;

import org.hibernate.SessionFactory;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.TransactionSystemException;
import org.springframework.transaction.support.DefaultTransactionStatus;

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
	public void testCurrentSessionWithFailedCommit() throws Throwable {
		long classNameId = _counterLocalService.increment();

		TransactionInvokerUtil.invoke(
			_supportsTransactionConfig,
			() -> {
				Connection scopeConnection = _getConnection(
					_classNamePersistence.getCurrentSession());

				DataSource dataSource = InfrastructureUtil.getDataSource();
				TransactionSystemException transactionSystemException1 =
					new TransactionSystemException(
						RandomTestUtil.randomString());

				PortalTransactionManager portalTransactionManager =
					new PortalTransactionManager(
						dataSource,
						(SessionFactory)
							InfrastructureUtil.getSessionFactory()) {

						@Override
						protected void doCommit(
							DefaultTransactionStatus defaultTransactionStatus) {

							throw transactionSystemException1;
						}

					};

				TransactionStatus transactionStatus =
					portalTransactionManager.getTransaction(
						TransactionDefinition.withDefaults());

				Assert.assertTrue(transactionStatus.isNewTransaction());

				Assert.assertSame(
					scopeConnection,
					CurrentConnectionUtil.getConnection(dataSource));
				Assert.assertFalse(scopeConnection.getAutoCommit());

				ClassName className = _classNamePersistence.create(classNameId);

				className.setValue(RandomTestUtil.randomString());

				className = _classNamePersistence.update(className);

				_classNamePersistence.flush();

				try {
					portalTransactionManager.commit(transactionStatus);

					Assert.fail();
				}
				catch (TransactionSystemException transactionSystemException2) {
					Assert.assertSame(
						transactionSystemException1,
						transactionSystemException2);
				}

				_classNamePersistence.clearCache(className);

				Assert.assertEquals(
					0, _getClassNamesCount(classNameId, scopeConnection));
				Assert.assertTrue(scopeConnection.getAutoCommit());

				return null;
			});
	}

	@Test
	public void testCurrentSessionWithReadWriteDataSource() throws Throwable {
		TransactionInvokerUtil.invoke(
			_supportsTransactionConfig,
			() -> {
				Connection scopeConnection = _getConnection(
					_classNamePersistence.getCurrentSession());

				DataSource dataSource = InfrastructureUtil.getDataSource();
				boolean readWriteDataSource =
					InfrastructureUtil.isReadWriteDataSource();

				InfrastructureUtil.setReadWriteDataSource(true);

				try {
					Connection transactionConnection =
						_invokeRequiredTransaction(
							() -> CurrentConnectionUtil.getConnection(
								dataSource));

					Assert.assertNotNull(transactionConnection);
					Assert.assertNotSame(
						scopeConnection, transactionConnection);
				}
				finally {
					InfrastructureUtil.setReadWriteDataSource(
						readWriteDataSource);
				}

				Assert.assertSame(
					scopeConnection,
					CurrentConnectionUtil.getConnection(dataSource));

				return null;
			});
	}

	@Test
	public void testCurrentSessionWithoutActualTransaction() throws Throwable {
		long classNameId = _counterLocalService.increment();
		DataSource dataSource = InfrastructureUtil.getDataSource();

		Connection connection = TransactionInvokerUtil.invoke(
			_supportsTransactionConfig,
			() -> {
				Assert.assertNull(
					CurrentConnectionUtil.getConnection(dataSource));

				Connection scopeConnection = _getConnection(
					_classNamePersistence.getCurrentSession());

				Assert.assertSame(
					scopeConnection,
					CurrentConnectionUtil.getConnection(dataSource));
				Assert.assertSame(
					scopeConnection,
					_getConnection(_lockPersistence.getCurrentSession()));
				Assert.assertTrue(scopeConnection.getAutoCommit());

				Exception exception1 = new Exception();

				try {
					_invokeRequiredTransaction(
						() -> {
							Connection transactionConnection =
								CurrentConnectionUtil.getConnection(dataSource);

							Assert.assertSame(
								scopeConnection, transactionConnection);
							Assert.assertFalse(
								transactionConnection.getAutoCommit());

							ClassName className = _classNamePersistence.create(
								classNameId);

							className.setValue(RandomTestUtil.randomString());

							_classNamePersistence.update(className);

							_classNamePersistence.flush();

							Assert.assertEquals(
								1,
								_getClassNamesCount(
									classNameId, transactionConnection));

							throw exception1;
						});

					Assert.fail();
				}
				catch (Exception exception2) {
					Assert.assertSame(exception1, exception2);
				}

				Assert.assertEquals(
					0, _getClassNamesCount(classNameId, scopeConnection));
				Assert.assertTrue(scopeConnection.getAutoCommit());

				Assert.assertFalse(
					_invokeRequiredTransaction(
						() -> {
							Connection transactionConnection =
								CurrentConnectionUtil.getConnection(dataSource);

							Assert.assertSame(
								scopeConnection, transactionConnection);

							return transactionConnection.getAutoCommit();
						}));

				Assert.assertSame(
					scopeConnection,
					CurrentConnectionUtil.getConnection(dataSource));
				Assert.assertTrue(scopeConnection.getAutoCommit());
				Assert.assertFalse(scopeConnection.isClosed());

				return scopeConnection;
			});

		Assert.assertTrue(connection.isClosed());

		Assert.assertNull(CurrentConnectionUtil.getConnection(dataSource));
	}

	private long _getClassNamesCount(long classNameId, Connection connection)
		throws Exception {

		try (PreparedStatement preparedStatement = connection.prepareStatement(
				"select count(*) as count from ClassName_ where classNameId " +
					"= ?")) {

			preparedStatement.setLong(1, classNameId);

			try (ResultSet resultSet = preparedStatement.executeQuery()) {
				if (resultSet.next()) {
					return resultSet.getLong("count");
				}
			}
		}

		return 0;
	}

	private Connection _getConnection(Session session) {
		org.hibernate.Session hibernateSession =
			(org.hibernate.Session)session.getWrappedSession();

		return hibernateSession.doReturningWork(connection -> connection);
	}

	private <T> T _invokeRequiredTransaction(Callable<T> callable) {
		try {
			return TransactionInvokerUtil.invoke(
				TransactionConfig.Factory.create(
					Propagation.REQUIRED, new Class<?>[] {Exception.class}),
				callable);
		}
		catch (Throwable throwable) {
			return ReflectionUtil.throwException(throwable);
		}
	}

	private static final TransactionConfig _supportsTransactionConfig =
		TransactionConfig.Factory.create(
			Propagation.SUPPORTS, new Class<?>[] {Exception.class});

	@Inject
	private ClassNamePersistence _classNamePersistence;

	@Inject
	private CounterLocalService _counterLocalService;

	@Inject
	private LockPersistence _lockPersistence;

}