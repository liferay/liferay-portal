/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.tools.service.builder.test.service.persistence.impl;

import com.liferay.portal.kernel.dao.orm.EntityCache;
import com.liferay.portal.kernel.dao.orm.FinderCache;
import com.liferay.portal.kernel.dao.orm.Session;
import com.liferay.portal.kernel.service.persistence.impl.BasePersistenceImpl;
import com.liferay.portal.spring.extender.service.ServiceReference;
import com.liferay.portal.tools.service.builder.test.exception.NoSuchToStringMaskedEntryException;
import com.liferay.portal.tools.service.builder.test.model.ToStringMaskedEntry;
import com.liferay.portal.tools.service.builder.test.model.ToStringMaskedEntryTable;
import com.liferay.portal.tools.service.builder.test.model.impl.ToStringMaskedEntryImpl;
import com.liferay.portal.tools.service.builder.test.model.impl.ToStringMaskedEntryModelImpl;
import com.liferay.portal.tools.service.builder.test.service.persistence.ToStringMaskedEntryPersistence;
import com.liferay.portal.tools.service.builder.test.service.persistence.ToStringMaskedEntryUtil;

import java.io.Serializable;

import java.util.Map;

/**
 * The persistence implementation for the to string masked entry service.
 *
 * <p>
 * Caching information and settings can be found in <code>portal.properties</code>
 * </p>
 *
 * @author Brian Wing Shun Chan
 * @generated
 */
public class ToStringMaskedEntryPersistenceImpl
	extends BasePersistenceImpl
		<ToStringMaskedEntry, NoSuchToStringMaskedEntryException>
	implements ToStringMaskedEntryPersistence {

	/*
	 * NOTE FOR DEVELOPERS:
	 *
	 * Never modify or reference this class directly. Always use <code>ToStringMaskedEntryUtil</code> to access the to string masked entry persistence. Modify <code>service.xml</code> and rerun ServiceBuilder to regenerate this class.
	 */
	public static final String FINDER_CLASS_NAME_ENTITY =
		ToStringMaskedEntryImpl.class.getName();

	public static final String FINDER_CLASS_NAME_LIST_WITH_PAGINATION =
		FINDER_CLASS_NAME_ENTITY + ".List1";

	public static final String FINDER_CLASS_NAME_LIST_WITHOUT_PAGINATION =
		FINDER_CLASS_NAME_ENTITY + ".List2";

	public ToStringMaskedEntryPersistenceImpl() {
		setModelClass(ToStringMaskedEntry.class);

		setModelImplClass(ToStringMaskedEntryImpl.class);
		setModelPKClass(long.class);

		setTable(ToStringMaskedEntryTable.INSTANCE);
	}

	/**
	 * Creates a new to string masked entry with the primary key. Does not add the to string masked entry to the database.
	 *
	 * @param toStringMaskedEntryId the primary key for the new to string masked entry
	 * @return the new to string masked entry
	 */
	@Override
	public ToStringMaskedEntry create(long toStringMaskedEntryId) {
		ToStringMaskedEntry toStringMaskedEntry = new ToStringMaskedEntryImpl();

		toStringMaskedEntry.setNew(true);
		toStringMaskedEntry.setPrimaryKey(toStringMaskedEntryId);

		return toStringMaskedEntry;
	}

	/**
	 * Removes the to string masked entry with the primary key from the database. Also notifies the appropriate model listeners.
	 *
	 * @param toStringMaskedEntryId the primary key of the to string masked entry
	 * @return the to string masked entry that was removed
	 * @throws NoSuchToStringMaskedEntryException if a to string masked entry with the primary key could not be found
	 */
	@Override
	public ToStringMaskedEntry remove(long toStringMaskedEntryId)
		throws NoSuchToStringMaskedEntryException {

		return remove((Serializable)toStringMaskedEntryId);
	}

	@Override
	protected ToStringMaskedEntry removeImpl(
		ToStringMaskedEntry toStringMaskedEntry) {

		Session session = null;

		try {
			session = openSession();

			if (!session.contains(toStringMaskedEntry)) {
				toStringMaskedEntry = (ToStringMaskedEntry)session.get(
					ToStringMaskedEntryImpl.class,
					toStringMaskedEntry.getPrimaryKeyObj());
			}

			if (toStringMaskedEntry != null) {
				session.delete(toStringMaskedEntry);
			}
		}
		catch (Exception exception) {
			throw processException(exception);
		}
		finally {
			closeSession(session);
		}

		if (toStringMaskedEntry != null) {
			clearCache(toStringMaskedEntry);
		}

		return toStringMaskedEntry;
	}

	@Override
	public ToStringMaskedEntry updateImpl(
		ToStringMaskedEntry toStringMaskedEntry) {

		boolean isNew = toStringMaskedEntry.isNew();

		Session session = null;

		try {
			session = openSession();

			if (isNew) {
				session.save(toStringMaskedEntry);
			}
			else {
				toStringMaskedEntry = (ToStringMaskedEntry)session.merge(
					toStringMaskedEntry);
			}
		}
		catch (Exception exception) {
			throw processException(exception);
		}
		finally {
			closeSession(session);
		}

		cacheUniqueFindersResult(toStringMaskedEntry, false);

		if (isNew) {
			toStringMaskedEntry.setNew(false);
		}

		toStringMaskedEntry.resetOriginalValues();

		return toStringMaskedEntry;
	}

	/**
	 * Returns the to string masked entry with the primary key or throws a <code>NoSuchToStringMaskedEntryException</code> if it could not be found.
	 *
	 * @param toStringMaskedEntryId the primary key of the to string masked entry
	 * @return the to string masked entry
	 * @throws NoSuchToStringMaskedEntryException if a to string masked entry with the primary key could not be found
	 */
	@Override
	public ToStringMaskedEntry findByPrimaryKey(long toStringMaskedEntryId)
		throws NoSuchToStringMaskedEntryException {

		return findByPrimaryKey((Serializable)toStringMaskedEntryId);
	}

	/**
	 * Returns the to string masked entry with the primary key or returns <code>null</code> if it could not be found.
	 *
	 * @param toStringMaskedEntryId the primary key of the to string masked entry
	 * @return the to string masked entry, or <code>null</code> if a to string masked entry with the primary key could not be found
	 */
	@Override
	public ToStringMaskedEntry fetchByPrimaryKey(long toStringMaskedEntryId) {
		return fetchByPrimaryKey((Serializable)toStringMaskedEntryId);
	}

	@Override
	protected EntityCache getEntityCache() {
		return entityCache;
	}

	@Override
	protected String getPKDBName() {
		return "toStringMaskedEntryId";
	}

	@Override
	protected String getSelectSQL() {
		return _SQL_SELECT_TOSTRINGMASKEDENTRY;
	}

	@Override
	protected Map<String, Integer> getTableColumnsMap() {
		return ToStringMaskedEntryModelImpl.TABLE_COLUMNS_MAP;
	}

	/**
	 * Initializes the to string masked entry persistence.
	 */
	public void afterPropertiesSet() {
		ToStringMaskedEntryUtil.setPersistence(this);
	}

	public void destroy() {
		ToStringMaskedEntryUtil.setPersistence(null);

		entityCache.removeCache(ToStringMaskedEntryImpl.class.getName());
	}

	@ServiceReference(type = EntityCache.class)
	protected EntityCache entityCache;

	@ServiceReference(type = FinderCache.class)
	protected FinderCache finderCache;

	private static final String _SQL_SELECT_TOSTRINGMASKEDENTRY =
		"SELECT toStringMaskedEntry FROM ToStringMaskedEntry toStringMaskedEntry";

	@Override
	protected FinderCache getFinderCache() {
		return finderCache;
	}

}
// LIFERAY-SERVICE-BUILDER-HASH:-463203436