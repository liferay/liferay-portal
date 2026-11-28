/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.spring.hibernate;

import java.sql.Connection;
import java.sql.SQLException;

import javax.sql.DataSource;

import org.hibernate.FlushMode;
import org.hibernate.HibernateException;
import org.hibernate.Session;
import org.hibernate.SessionBuilder;
import org.hibernate.context.spi.CurrentSessionContext;
import org.hibernate.engine.jdbc.connections.spi.ConnectionProvider;
import org.hibernate.engine.spi.SessionFactoryImplementor;
import org.hibernate.service.spi.ServiceRegistryImplementor;

import org.springframework.jdbc.datasource.ConnectionHolder;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/**
 * @author Shuyang Zhou
 */
public class PortalCurrentSessionContext implements CurrentSessionContext {

	public PortalCurrentSessionContext(
		SessionFactoryImplementor sessionFactoryImplementor) {

		_sessionFactoryImplementor = sessionFactoryImplementor;

		ServiceRegistryImplementor serviceRegistryImplementor =
			sessionFactoryImplementor.getServiceRegistry();

		ConnectionProvider connectionProvider =
			serviceRegistryImplementor.getService(ConnectionProvider.class);

		_dataSource = connectionProvider.unwrap(DataSource.class);
	}

	@Override
	public Session currentSession() throws HibernateException {
		Object value = TransactionSynchronizationManager.getResource(
			_sessionFactoryImplementor);

		if (value instanceof Session) {
			return (Session)value;
		}
		else if (value instanceof SessionHolder) {
			SessionHolder sessionHolder = (SessionHolder)value;

			Session session = sessionHolder.getSession();

			if (!sessionHolder.isSynchronizedWithTransaction() &&
				TransactionSynchronizationManager.isSynchronizationActive()) {

				TransactionSynchronizationManager.registerSynchronization(
					new SpringSessionSynchronization(
						sessionHolder, _sessionFactoryImplementor, false));

				sessionHolder.setSynchronizedWithTransaction(true);

				FlushMode flushMode = session.getHibernateFlushMode();

				if (flushMode.equals(FlushMode.MANUAL) &&
					!TransactionSynchronizationManager.
						isCurrentTransactionReadOnly()) {

					session.setHibernateFlushMode(FlushMode.AUTO);

					sessionHolder.setPreviousFlushMode(flushMode);
				}
			}

			return session;
		}

		if (TransactionSynchronizationManager.isSynchronizationActive()) {
			Session session = _openSession();

			if (TransactionSynchronizationManager.
					isCurrentTransactionReadOnly()) {

				session.setHibernateFlushMode(FlushMode.MANUAL);
			}

			SessionHolder sessionHolder = new SessionHolder(session);

			TransactionSynchronizationManager.registerSynchronization(
				new SpringSessionSynchronization(
					sessionHolder, _sessionFactoryImplementor, true));

			TransactionSynchronizationManager.bindResource(
				_sessionFactoryImplementor, sessionHolder);

			sessionHolder.setSynchronizedWithTransaction(true);

			return session;
		}

		throw new HibernateException(
			"Unable to get current session for current thread");
	}

	private Connection _getConnection() {
		ConnectionHolder connectionHolder =
			(ConnectionHolder)TransactionSynchronizationManager.getResource(
				_dataSource);

		if (connectionHolder != null) {
			return connectionHolder.getConnection();
		}

		try {
			connectionHolder = new ConnectionHolder(
				_dataSource.getConnection());
		}
		catch (SQLException sqlException) {
			throw new HibernateException(sqlException);
		}

		TransactionSynchronizationManager.registerSynchronization(
			new ConnectionSynchronization(connectionHolder, _dataSource));

		TransactionSynchronizationManager.bindResource(
			_dataSource, connectionHolder);

		return connectionHolder.getConnection();
	}

	private Session _openSession() {
		if (TransactionSynchronizationManager.isActualTransactionActive()) {
			return _sessionFactoryImplementor.openSession();
		}

		SessionBuilder<?> sessionBuilder =
			_sessionFactoryImplementor.withOptions();

		sessionBuilder = sessionBuilder.connection(_getConnection());

		return sessionBuilder.openSession();
	}

	private final DataSource _dataSource;
	private final SessionFactoryImplementor _sessionFactoryImplementor;

}