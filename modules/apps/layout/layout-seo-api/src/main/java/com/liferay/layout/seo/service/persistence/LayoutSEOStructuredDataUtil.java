/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.layout.seo.service.persistence;

import com.liferay.layout.seo.model.LayoutSEOStructuredData;
import com.liferay.portal.kernel.dao.orm.DynamicQuery;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.util.OrderByComparator;

import java.io.Serializable;

import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * The persistence utility for the layout seo structured data service. This utility wraps <code>com.liferay.layout.seo.service.persistence.impl.LayoutSEOStructuredDataPersistenceImpl</code> and provides direct access to the database for CRUD operations. This utility should only be used by the service layer, as it must operate within a transaction. Never access this utility in a JSP, controller, model, or other front-end class.
 *
 * <p>
 * Caching information and settings can be found in <code>portal.properties</code>
 * </p>
 *
 * @author Brian Wing Shun Chan
 * @see LayoutSEOStructuredDataPersistence
 * @generated
 */
public class LayoutSEOStructuredDataUtil {

	/*
	 * NOTE FOR DEVELOPERS:
	 *
	 * Never modify this class directly. Modify <code>service.xml</code> and rerun ServiceBuilder to regenerate this class.
	 */

	/**
	 * @see com.liferay.portal.kernel.service.persistence.BasePersistence#cacheResult(List)
	 */
	public static void cacheResult(
		List<LayoutSEOStructuredData> layoutSEOStructuredDatas) {

		getPersistence().cacheResult(layoutSEOStructuredDatas);
	}

	/**
	 * @see com.liferay.portal.kernel.service.persistence.BasePersistence#cacheResult(com.liferay.portal.kernel.model.BaseModel)
	 */
	public static void cacheResult(
		LayoutSEOStructuredData layoutSEOStructuredData) {

		getPersistence().cacheResult(layoutSEOStructuredData);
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
	public static void clearCache(
		LayoutSEOStructuredData layoutSEOStructuredData) {

		getPersistence().clearCache(layoutSEOStructuredData);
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
	public static Map<Serializable, LayoutSEOStructuredData> fetchByPrimaryKeys(
		Set<Serializable> primaryKeys) {

		return getPersistence().fetchByPrimaryKeys(primaryKeys);
	}

	/**
	 * @see com.liferay.portal.kernel.service.persistence.BasePersistence#findWithDynamicQuery(DynamicQuery)
	 */
	public static List<LayoutSEOStructuredData> findWithDynamicQuery(
		DynamicQuery dynamicQuery) {

		return getPersistence().findWithDynamicQuery(dynamicQuery);
	}

	/**
	 * @see com.liferay.portal.kernel.service.persistence.BasePersistence#findWithDynamicQuery(DynamicQuery, int, int)
	 */
	public static List<LayoutSEOStructuredData> findWithDynamicQuery(
		DynamicQuery dynamicQuery, int start, int end) {

		return getPersistence().findWithDynamicQuery(dynamicQuery, start, end);
	}

	/**
	 * @see com.liferay.portal.kernel.service.persistence.BasePersistence#findWithDynamicQuery(DynamicQuery, int, int, OrderByComparator)
	 */
	public static List<LayoutSEOStructuredData> findWithDynamicQuery(
		DynamicQuery dynamicQuery, int start, int end,
		OrderByComparator<LayoutSEOStructuredData> orderByComparator) {

		return getPersistence().findWithDynamicQuery(
			dynamicQuery, start, end, orderByComparator);
	}

	/**
	 * @see com.liferay.portal.kernel.service.persistence.BasePersistence#update(com.liferay.portal.kernel.model.BaseModel)
	 */
	public static LayoutSEOStructuredData update(
		LayoutSEOStructuredData layoutSEOStructuredData) {

		return getPersistence().update(layoutSEOStructuredData);
	}

	/**
	 * @see com.liferay.portal.kernel.service.persistence.BasePersistence#update(com.liferay.portal.kernel.model.BaseModel, ServiceContext)
	 */
	public static LayoutSEOStructuredData update(
		LayoutSEOStructuredData layoutSEOStructuredData,
		ServiceContext serviceContext) {

		return getPersistence().update(layoutSEOStructuredData, serviceContext);
	}

	/**
	 * Returns the layout seo structured data where companyId = &#63; and classNameId = &#63; and classPK = &#63; or throws a <code>NoSuchStructuredDataException</code> if it could not be found.
	 *
	 * @param companyId the company ID
	 * @param classNameId the class name ID
	 * @param classPK the class pk
	 * @return the matching layout seo structured data
	 * @throws NoSuchStructuredDataException if a matching layout seo structured data could not be found
	 */
	public static LayoutSEOStructuredData findByC_C_C(
			long companyId, long classNameId, long classPK)
		throws com.liferay.layout.seo.exception.NoSuchStructuredDataException {

		return getPersistence().findByC_C_C(companyId, classNameId, classPK);
	}

	/**
	 * Returns the layout seo structured data where companyId = &#63; and classNameId = &#63; and classPK = &#63; or returns <code>null</code> if it could not be found, optionally using the finder cache.
	 *
	 * @param companyId the company ID
	 * @param classNameId the class name ID
	 * @param classPK the class pk
	 * @param useFinderCache whether to use the finder cache
	 * @return the matching layout seo structured data, or <code>null</code> if a matching layout seo structured data could not be found
	 */
	public static LayoutSEOStructuredData fetchByC_C_C(
		long companyId, long classNameId, long classPK,
		boolean useFinderCache) {

		return getPersistence().fetchByC_C_C(
			companyId, classNameId, classPK, useFinderCache);
	}

	/**
	 * Removes the layout seo structured data where companyId = &#63; and classNameId = &#63; and classPK = &#63; from the database.
	 *
	 * @param companyId the company ID
	 * @param classNameId the class name ID
	 * @param classPK the class pk
	 * @return the layout seo structured data that was removed
	 */
	public static LayoutSEOStructuredData removeByC_C_C(
			long companyId, long classNameId, long classPK)
		throws com.liferay.layout.seo.exception.NoSuchStructuredDataException {

		return getPersistence().removeByC_C_C(companyId, classNameId, classPK);
	}

	/**
	 * Returns the number of layout seo structured datas where companyId = &#63; and classNameId = &#63; and classPK = &#63;.
	 *
	 * @param companyId the company ID
	 * @param classNameId the class name ID
	 * @param classPK the class pk
	 * @return the number of matching layout seo structured datas
	 */
	public static int countByC_C_C(
		long companyId, long classNameId, long classPK) {

		return getPersistence().countByC_C_C(companyId, classNameId, classPK);
	}

	/**
	 * Creates a new layout seo structured data with the primary key. Does not add the layout seo structured data to the database.
	 *
	 * @param layoutSEOStructuredDataId the primary key for the new layout seo structured data
	 * @return the new layout seo structured data
	 */
	public static LayoutSEOStructuredData create(
		long layoutSEOStructuredDataId) {

		return getPersistence().create(layoutSEOStructuredDataId);
	}

	/**
	 * Removes the layout seo structured data with the primary key from the database. Also notifies the appropriate model listeners.
	 *
	 * @param layoutSEOStructuredDataId the primary key of the layout seo structured data
	 * @return the layout seo structured data that was removed
	 * @throws NoSuchStructuredDataException if a layout seo structured data with the primary key could not be found
	 */
	public static LayoutSEOStructuredData remove(long layoutSEOStructuredDataId)
		throws com.liferay.layout.seo.exception.NoSuchStructuredDataException {

		return getPersistence().remove(layoutSEOStructuredDataId);
	}

	public static LayoutSEOStructuredData updateImpl(
		LayoutSEOStructuredData layoutSEOStructuredData) {

		return getPersistence().updateImpl(layoutSEOStructuredData);
	}

	/**
	 * Returns the layout seo structured data with the primary key or throws a <code>NoSuchStructuredDataException</code> if it could not be found.
	 *
	 * @param layoutSEOStructuredDataId the primary key of the layout seo structured data
	 * @return the layout seo structured data
	 * @throws NoSuchStructuredDataException if a layout seo structured data with the primary key could not be found
	 */
	public static LayoutSEOStructuredData findByPrimaryKey(
			long layoutSEOStructuredDataId)
		throws com.liferay.layout.seo.exception.NoSuchStructuredDataException {

		return getPersistence().findByPrimaryKey(layoutSEOStructuredDataId);
	}

	/**
	 * Returns the layout seo structured data with the primary key or returns <code>null</code> if it could not be found.
	 *
	 * @param layoutSEOStructuredDataId the primary key of the layout seo structured data
	 * @return the layout seo structured data, or <code>null</code> if a layout seo structured data with the primary key could not be found
	 */
	public static LayoutSEOStructuredData fetchByPrimaryKey(
		long layoutSEOStructuredDataId) {

		return getPersistence().fetchByPrimaryKey(layoutSEOStructuredDataId);
	}

	/**
	 * Returns the layout seo structured data where companyId = &#63; and classNameId = &#63; and classPK = &#63; or returns <code>null</code> if it could not be found. Uses the finder cache.
	 *
	 * @param companyId the company ID
	 * @param classNameId the class name ID
	 * @param classPK the class pk
	 * @return the matching layout seo structured data, or <code>null</code> if a matching layout seo structured data could not be found
	 */
	public static LayoutSEOStructuredData fetchByC_C_C(
		long companyId, long classNameId, long classPK) {

		return getPersistence().fetchByC_C_C(companyId, classNameId, classPK);
	}

	public static LayoutSEOStructuredDataPersistence getPersistence() {
		return _persistence;
	}

	public static void setPersistence(
		LayoutSEOStructuredDataPersistence persistence) {

		_persistence = persistence;
	}

	private static volatile LayoutSEOStructuredDataPersistence _persistence;

}
// LIFERAY-SERVICE-BUILDER-HASH:1113742628