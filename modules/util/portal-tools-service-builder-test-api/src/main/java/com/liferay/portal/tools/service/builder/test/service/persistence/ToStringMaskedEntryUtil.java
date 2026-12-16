/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.tools.service.builder.test.service.persistence;

import com.liferay.portal.kernel.dao.orm.DynamicQuery;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.util.OrderByComparator;
import com.liferay.portal.tools.service.builder.test.model.ToStringMaskedEntry;

import java.io.Serializable;

import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * The persistence utility for the to string masked entry service. This utility wraps <code>com.liferay.portal.tools.service.builder.test.service.persistence.impl.ToStringMaskedEntryPersistenceImpl</code> and provides direct access to the database for CRUD operations. This utility should only be used by the service layer, as it must operate within a transaction. Never access this utility in a JSP, controller, model, or other front-end class.
 *
 * <p>
 * Caching information and settings can be found in <code>portal.properties</code>
 * </p>
 *
 * @author Brian Wing Shun Chan
 * @see ToStringMaskedEntryPersistence
 * @generated
 */
public class ToStringMaskedEntryUtil {

	/*
	 * NOTE FOR DEVELOPERS:
	 *
	 * Never modify this class directly. Modify <code>service.xml</code> and rerun ServiceBuilder to regenerate this class.
	 */

	/**
	 * @see com.liferay.portal.kernel.service.persistence.BasePersistence#cacheResult(List)
	 */
	public static void cacheResult(
		List<ToStringMaskedEntry> toStringMaskedEntries) {

		getPersistence().cacheResult(toStringMaskedEntries);
	}

	/**
	 * @see com.liferay.portal.kernel.service.persistence.BasePersistence#cacheResult(com.liferay.portal.kernel.model.BaseModel)
	 */
	public static void cacheResult(ToStringMaskedEntry toStringMaskedEntry) {
		getPersistence().cacheResult(toStringMaskedEntry);
	}

	/**
	 * @see com.liferay.portal.kernel.service.persistence.BasePersistence#clearCache()
	 */
	public static void clearCache() {
		getPersistence().clearCache();
	}

	/**
	 * @see com.liferay.portal.kernel.service.persistence.BasePersistence#clearCache(com.liferay.portal.kernel.model.BaseModel)
	 */
	public static void clearCache(ToStringMaskedEntry toStringMaskedEntry) {
		getPersistence().clearCache(toStringMaskedEntry);
	}

	/**
	 * @see com.liferay.portal.kernel.service.persistence.BasePersistence#countWithDynamicQuery(DynamicQuery)
	 */
	public static long countWithDynamicQuery(DynamicQuery dynamicQuery) {
		return getPersistence().countWithDynamicQuery(dynamicQuery);
	}

	/**
	 * @see com.liferay.portal.kernel.service.persistence.BasePersistence#fetchByPrimaryKeys(Set)
	 */
	public static Map<Serializable, ToStringMaskedEntry> fetchByPrimaryKeys(
		Set<Serializable> primaryKeys) {

		return getPersistence().fetchByPrimaryKeys(primaryKeys);
	}

	/**
	 * @see com.liferay.portal.kernel.service.persistence.BasePersistence#findWithDynamicQuery(DynamicQuery)
	 */
	public static List<ToStringMaskedEntry> findWithDynamicQuery(
		DynamicQuery dynamicQuery) {

		return getPersistence().findWithDynamicQuery(dynamicQuery);
	}

	/**
	 * @see com.liferay.portal.kernel.service.persistence.BasePersistence#findWithDynamicQuery(DynamicQuery, int, int)
	 */
	public static List<ToStringMaskedEntry> findWithDynamicQuery(
		DynamicQuery dynamicQuery, int start, int end) {

		return getPersistence().findWithDynamicQuery(dynamicQuery, start, end);
	}

	/**
	 * @see com.liferay.portal.kernel.service.persistence.BasePersistence#findWithDynamicQuery(DynamicQuery, int, int, OrderByComparator)
	 */
	public static List<ToStringMaskedEntry> findWithDynamicQuery(
		DynamicQuery dynamicQuery, int start, int end,
		OrderByComparator<ToStringMaskedEntry> orderByComparator) {

		return getPersistence().findWithDynamicQuery(
			dynamicQuery, start, end, orderByComparator);
	}

	/**
	 * @see com.liferay.portal.kernel.service.persistence.BasePersistence#update(com.liferay.portal.kernel.model.BaseModel)
	 */
	public static ToStringMaskedEntry update(
		ToStringMaskedEntry toStringMaskedEntry) {

		return getPersistence().update(toStringMaskedEntry);
	}

	/**
	 * @see com.liferay.portal.kernel.service.persistence.BasePersistence#update(com.liferay.portal.kernel.model.BaseModel, ServiceContext)
	 */
	public static ToStringMaskedEntry update(
		ToStringMaskedEntry toStringMaskedEntry,
		ServiceContext serviceContext) {

		return getPersistence().update(toStringMaskedEntry, serviceContext);
	}

	/**
	 * Creates a new to string masked entry with the primary key. Does not add the to string masked entry to the database.
	 *
	 * @param toStringMaskedEntryId the primary key for the new to string masked entry
	 * @return the new to string masked entry
	 */
	public static ToStringMaskedEntry create(long toStringMaskedEntryId) {
		return getPersistence().create(toStringMaskedEntryId);
	}

	/**
	 * Removes the to string masked entry with the primary key from the database. Also notifies the appropriate model listeners.
	 *
	 * @param toStringMaskedEntryId the primary key of the to string masked entry
	 * @return the to string masked entry that was removed
	 * @throws NoSuchToStringMaskedEntryException if a to string masked entry with the primary key could not be found
	 */
	public static ToStringMaskedEntry remove(long toStringMaskedEntryId)
		throws com.liferay.portal.tools.service.builder.test.exception.
			NoSuchToStringMaskedEntryException {

		return getPersistence().remove(toStringMaskedEntryId);
	}

	public static ToStringMaskedEntry updateImpl(
		ToStringMaskedEntry toStringMaskedEntry) {

		return getPersistence().updateImpl(toStringMaskedEntry);
	}

	/**
	 * Returns the to string masked entry with the primary key or throws a <code>NoSuchToStringMaskedEntryException</code> if it could not be found.
	 *
	 * @param toStringMaskedEntryId the primary key of the to string masked entry
	 * @return the to string masked entry
	 * @throws NoSuchToStringMaskedEntryException if a to string masked entry with the primary key could not be found
	 */
	public static ToStringMaskedEntry findByPrimaryKey(
			long toStringMaskedEntryId)
		throws com.liferay.portal.tools.service.builder.test.exception.
			NoSuchToStringMaskedEntryException {

		return getPersistence().findByPrimaryKey(toStringMaskedEntryId);
	}

	/**
	 * Returns the to string masked entry with the primary key or returns <code>null</code> if it could not be found.
	 *
	 * @param toStringMaskedEntryId the primary key of the to string masked entry
	 * @return the to string masked entry, or <code>null</code> if a to string masked entry with the primary key could not be found
	 */
	public static ToStringMaskedEntry fetchByPrimaryKey(
		long toStringMaskedEntryId) {

		return getPersistence().fetchByPrimaryKey(toStringMaskedEntryId);
	}

	public static ToStringMaskedEntryPersistence getPersistence() {
		return _persistence;
	}

	public static void setPersistence(
		ToStringMaskedEntryPersistence persistence) {

		_persistence = persistence;
	}

	private static volatile ToStringMaskedEntryPersistence _persistence;

}
// LIFERAY-SERVICE-BUILDER-HASH:229217970