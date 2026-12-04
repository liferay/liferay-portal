/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.layout.seo.service.persistence.impl;

import com.liferay.layout.seo.exception.NoSuchStructuredDataException;
import com.liferay.layout.seo.model.LayoutSEOStructuredData;
import com.liferay.layout.seo.model.LayoutSEOStructuredDataTable;
import com.liferay.layout.seo.model.impl.LayoutSEOStructuredDataImpl;
import com.liferay.layout.seo.model.impl.LayoutSEOStructuredDataModelImpl;
import com.liferay.layout.seo.service.persistence.LayoutSEOStructuredDataPersistence;
import com.liferay.layout.seo.service.persistence.LayoutSEOStructuredDataUtil;
import com.liferay.layout.seo.service.persistence.impl.constants.LayoutSEOPersistenceConstants;
import com.liferay.portal.kernel.change.tracking.CTColumnResolutionType;
import com.liferay.portal.kernel.configuration.Configuration;
import com.liferay.portal.kernel.dao.orm.EntityCache;
import com.liferay.portal.kernel.dao.orm.FinderCache;
import com.liferay.portal.kernel.dao.orm.Session;
import com.liferay.portal.kernel.dao.orm.SessionFactory;
import com.liferay.portal.kernel.security.auth.CompanyThreadLocal;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.service.ServiceContextThreadLocal;
import com.liferay.portal.kernel.service.persistence.change.tracking.helper.CTPersistenceHelper;
import com.liferay.portal.kernel.service.persistence.impl.BasePersistenceImpl;
import com.liferay.portal.kernel.service.persistence.impl.FinderColumn;
import com.liferay.portal.kernel.service.persistence.impl.UniquePersistenceFinder;
import com.liferay.portal.kernel.util.ProxyUtil;
import com.liferay.portal.kernel.util.SetUtil;

import java.io.Serializable;

import java.lang.reflect.InvocationHandler;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import javax.sql.DataSource;

import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Deactivate;
import org.osgi.service.component.annotations.Reference;

/**
 * The persistence implementation for the layout seo structured data service.
 *
 * <p>
 * Caching information and settings can be found in <code>portal.properties</code>
 * </p>
 *
 * @author Brian Wing Shun Chan
 * @generated
 */
@Component(service = LayoutSEOStructuredDataPersistence.class)
public class LayoutSEOStructuredDataPersistenceImpl
	extends BasePersistenceImpl
		<LayoutSEOStructuredData, NoSuchStructuredDataException>
	implements LayoutSEOStructuredDataPersistence {

	/*
	 * NOTE FOR DEVELOPERS:
	 *
	 * Never modify or reference this class directly. Always use <code>LayoutSEOStructuredDataUtil</code> to access the layout seo structured data persistence. Modify <code>service.xml</code> and rerun ServiceBuilder to regenerate this class.
	 */
	public static final String FINDER_CLASS_NAME_ENTITY =
		LayoutSEOStructuredDataImpl.class.getName();

	public static final String FINDER_CLASS_NAME_LIST_WITH_PAGINATION =
		FINDER_CLASS_NAME_ENTITY + ".List1";

	public static final String FINDER_CLASS_NAME_LIST_WITHOUT_PAGINATION =
		FINDER_CLASS_NAME_ENTITY + ".List2";

	private UniquePersistenceFinder
		<LayoutSEOStructuredData, NoSuchStructuredDataException>
			_uniquePersistenceFinderByC_C_C;

	/**
	 * Returns the layout seo structured data where companyId = &#63; and classNameId = &#63; and classPK = &#63; or throws a <code>NoSuchStructuredDataException</code> if it could not be found.
	 *
	 * @param companyId the company ID
	 * @param classNameId the class name ID
	 * @param classPK the class pk
	 * @return the matching layout seo structured data
	 * @throws NoSuchStructuredDataException if a matching layout seo structured data could not be found
	 */
	@Override
	public LayoutSEOStructuredData findByC_C_C(
			long companyId, long classNameId, long classPK)
		throws NoSuchStructuredDataException {

		return _uniquePersistenceFinderByC_C_C.find(
			finderCache, new Object[] {companyId, classNameId, classPK});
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
	@Override
	public LayoutSEOStructuredData fetchByC_C_C(
		long companyId, long classNameId, long classPK,
		boolean useFinderCache) {

		return _uniquePersistenceFinderByC_C_C.fetch(
			finderCache, new Object[] {companyId, classNameId, classPK},
			useFinderCache);
	}

	/**
	 * Removes the layout seo structured data where companyId = &#63; and classNameId = &#63; and classPK = &#63; from the database.
	 *
	 * @param companyId the company ID
	 * @param classNameId the class name ID
	 * @param classPK the class pk
	 * @return the layout seo structured data that was removed
	 */
	@Override
	public LayoutSEOStructuredData removeByC_C_C(
			long companyId, long classNameId, long classPK)
		throws NoSuchStructuredDataException {

		LayoutSEOStructuredData layoutSEOStructuredData = findByC_C_C(
			companyId, classNameId, classPK);

		return remove(layoutSEOStructuredData);
	}

	/**
	 * Returns the number of layout seo structured datas where companyId = &#63; and classNameId = &#63; and classPK = &#63;.
	 *
	 * @param companyId the company ID
	 * @param classNameId the class name ID
	 * @param classPK the class pk
	 * @return the number of matching layout seo structured datas
	 */
	@Override
	public int countByC_C_C(long companyId, long classNameId, long classPK) {
		return _uniquePersistenceFinderByC_C_C.count(
			finderCache, new Object[] {companyId, classNameId, classPK});
	}

	public LayoutSEOStructuredDataPersistenceImpl() {
		Map<String, String> dbColumnNames = new HashMap<String, String>();

		dbColumnNames.put("data", "data_");

		setDBColumnNames(dbColumnNames);

		setModelClass(LayoutSEOStructuredData.class);

		setModelImplClass(LayoutSEOStructuredDataImpl.class);
		setModelPKClass(long.class);

		setTable(LayoutSEOStructuredDataTable.INSTANCE);
	}

	/**
	 * Creates a new layout seo structured data with the primary key. Does not add the layout seo structured data to the database.
	 *
	 * @param layoutSEOStructuredDataId the primary key for the new layout seo structured data
	 * @return the new layout seo structured data
	 */
	@Override
	public LayoutSEOStructuredData create(long layoutSEOStructuredDataId) {
		LayoutSEOStructuredData layoutSEOStructuredData =
			new LayoutSEOStructuredDataImpl();

		layoutSEOStructuredData.setNew(true);
		layoutSEOStructuredData.setPrimaryKey(layoutSEOStructuredDataId);

		layoutSEOStructuredData.setCompanyId(CompanyThreadLocal.getCompanyId());

		return layoutSEOStructuredData;
	}

	/**
	 * Removes the layout seo structured data with the primary key from the database. Also notifies the appropriate model listeners.
	 *
	 * @param layoutSEOStructuredDataId the primary key of the layout seo structured data
	 * @return the layout seo structured data that was removed
	 * @throws NoSuchStructuredDataException if a layout seo structured data with the primary key could not be found
	 */
	@Override
	public LayoutSEOStructuredData remove(long layoutSEOStructuredDataId)
		throws NoSuchStructuredDataException {

		return remove((Serializable)layoutSEOStructuredDataId);
	}

	@Override
	protected LayoutSEOStructuredData removeImpl(
		LayoutSEOStructuredData layoutSEOStructuredData) {

		Session session = null;

		try {
			session = openSession();

			if (!session.contains(layoutSEOStructuredData)) {
				layoutSEOStructuredData = (LayoutSEOStructuredData)session.get(
					LayoutSEOStructuredDataImpl.class,
					layoutSEOStructuredData.getPrimaryKeyObj());
			}

			if ((layoutSEOStructuredData != null) &&
				ctPersistenceHelper.isRemove(layoutSEOStructuredData)) {

				session.delete(layoutSEOStructuredData);
			}
		}
		catch (Exception exception) {
			throw processException(exception);
		}
		finally {
			closeSession(session);
		}

		if (layoutSEOStructuredData != null) {
			clearCache(layoutSEOStructuredData);
		}

		return layoutSEOStructuredData;
	}

	@Override
	public LayoutSEOStructuredData updateImpl(
		LayoutSEOStructuredData layoutSEOStructuredData) {

		boolean isNew = layoutSEOStructuredData.isNew();

		if (!(layoutSEOStructuredData instanceof
				LayoutSEOStructuredDataModelImpl)) {

			InvocationHandler invocationHandler = null;

			if (ProxyUtil.isProxyClass(layoutSEOStructuredData.getClass())) {
				invocationHandler = ProxyUtil.getInvocationHandler(
					layoutSEOStructuredData);

				throw new IllegalArgumentException(
					"Implement ModelWrapper in layoutSEOStructuredData proxy " +
						invocationHandler.getClass());
			}

			throw new IllegalArgumentException(
				"Implement ModelWrapper in custom LayoutSEOStructuredData implementation " +
					layoutSEOStructuredData.getClass());
		}

		LayoutSEOStructuredDataModelImpl layoutSEOStructuredDataModelImpl =
			(LayoutSEOStructuredDataModelImpl)layoutSEOStructuredData;

		ServiceContext serviceContext =
			ServiceContextThreadLocal.getServiceContext();

		Date date = new Date();

		if (isNew && (layoutSEOStructuredData.getCreateDate() == null)) {
			if (serviceContext == null) {
				layoutSEOStructuredData.setCreateDate(date);
			}
			else {
				layoutSEOStructuredData.setCreateDate(
					serviceContext.getCreateDate(date));
			}
		}

		if (!layoutSEOStructuredDataModelImpl.hasSetModifiedDate()) {
			if (serviceContext == null) {
				layoutSEOStructuredData.setModifiedDate(date);
			}
			else {
				layoutSEOStructuredData.setModifiedDate(
					serviceContext.getModifiedDate(date));
			}
		}

		Session session = null;

		try {
			session = openSession();

			if (ctPersistenceHelper.isInsert(layoutSEOStructuredData)) {
				if (!isNew) {
					session.evict(
						LayoutSEOStructuredDataImpl.class,
						layoutSEOStructuredData.getPrimaryKeyObj());
				}

				session.save(layoutSEOStructuredData);
			}
			else {
				layoutSEOStructuredData =
					(LayoutSEOStructuredData)session.merge(
						layoutSEOStructuredData);
			}
		}
		catch (Exception exception) {
			throw processException(exception);
		}
		finally {
			closeSession(session);
		}

		cacheUniqueFindersResult(layoutSEOStructuredData, false);

		if (isNew) {
			layoutSEOStructuredData.setNew(false);
		}

		layoutSEOStructuredData.resetOriginalValues();

		return layoutSEOStructuredData;
	}

	/**
	 * Returns the layout seo structured data with the primary key or throws a <code>NoSuchStructuredDataException</code> if it could not be found.
	 *
	 * @param layoutSEOStructuredDataId the primary key of the layout seo structured data
	 * @return the layout seo structured data
	 * @throws NoSuchStructuredDataException if a layout seo structured data with the primary key could not be found
	 */
	@Override
	public LayoutSEOStructuredData findByPrimaryKey(
			long layoutSEOStructuredDataId)
		throws NoSuchStructuredDataException {

		return findByPrimaryKey((Serializable)layoutSEOStructuredDataId);
	}

	@Override
	protected CTPersistenceHelper getCTPersistenceHelper() {
		return ctPersistenceHelper;
	}

	/**
	 * Returns the layout seo structured data with the primary key or returns <code>null</code> if it could not be found.
	 *
	 * @param layoutSEOStructuredDataId the primary key of the layout seo structured data
	 * @return the layout seo structured data, or <code>null</code> if a layout seo structured data with the primary key could not be found
	 */
	@Override
	public LayoutSEOStructuredData fetchByPrimaryKey(
		long layoutSEOStructuredDataId) {

		return fetchByPrimaryKey((Serializable)layoutSEOStructuredDataId);
	}

	@Override
	public Set<String> getBadColumnNames() {
		return _badColumnNames;
	}

	@Override
	protected EntityCache getEntityCache() {
		return entityCache;
	}

	@Override
	protected String getPKDBName() {
		return "layoutSEOStructuredDataId";
	}

	@Override
	protected String getSelectSQL() {
		return _SQL_SELECT_LAYOUTSEOSTRUCTUREDDATA;
	}

	@Override
	public Set<String> getCTColumnNames(
		CTColumnResolutionType ctColumnResolutionType) {

		return _ctColumnNamesMap.getOrDefault(
			ctColumnResolutionType, Collections.emptySet());
	}

	@Override
	public List<String> getMappingTableNames() {
		return _mappingTableNames;
	}

	@Override
	public Map<String, Integer> getTableColumnsMap() {
		return LayoutSEOStructuredDataModelImpl.TABLE_COLUMNS_MAP;
	}

	@Override
	public String getTableName() {
		return "LayoutSEOStructuredData";
	}

	@Override
	public List<String[]> getUniqueIndexColumnNames() {
		return _uniqueIndexColumnNames;
	}

	private static final Map<CTColumnResolutionType, Set<String>>
		_ctColumnNamesMap = new EnumMap<CTColumnResolutionType, Set<String>>(
			CTColumnResolutionType.class);
	private static final List<String> _mappingTableNames =
		new ArrayList<String>();
	private static final List<String[]> _uniqueIndexColumnNames =
		new ArrayList<String[]>();

	static {
		Set<String> ctControlColumnNames = new HashSet<String>();
		Set<String> ctIgnoreColumnNames = new HashSet<String>();
		Set<String> ctMergeColumnNames = new HashSet<String>();
		Set<String> ctStrictColumnNames = new HashSet<String>();

		ctControlColumnNames.add("mvccVersion");
		ctControlColumnNames.add("ctCollectionId");
		ctStrictColumnNames.add("groupId");
		ctStrictColumnNames.add("companyId");
		ctStrictColumnNames.add("userId");
		ctStrictColumnNames.add("userName");
		ctStrictColumnNames.add("createDate");
		ctIgnoreColumnNames.add("modifiedDate");
		ctStrictColumnNames.add("classNameId");
		ctStrictColumnNames.add("classPK");
		ctMergeColumnNames.add("data_");

		_ctColumnNamesMap.put(
			CTColumnResolutionType.CONTROL, ctControlColumnNames);
		_ctColumnNamesMap.put(
			CTColumnResolutionType.IGNORE, ctIgnoreColumnNames);
		_ctColumnNamesMap.put(CTColumnResolutionType.MERGE, ctMergeColumnNames);
		_ctColumnNamesMap.put(
			CTColumnResolutionType.PK,
			Collections.singleton("layoutSEOStructuredDataId"));
		_ctColumnNamesMap.put(
			CTColumnResolutionType.STRICT, ctStrictColumnNames);

		_uniqueIndexColumnNames.add(
			new String[] {"companyId", "classNameId", "classPK"});
	}

	/**
	 * Initializes the layout seo structured data persistence.
	 */
	@Activate
	public void activate() {
		_uniquePersistenceFinderByC_C_C = new UniquePersistenceFinder<>(
			this,
			createUniqueFinderPath(
				FINDER_CLASS_NAME_ENTITY, "fetchByC_C_C",
				new String[] {
					Long.class.getName(), Long.class.getName(),
					Long.class.getName()
				},
				new String[] {"companyId", "classNameId", "classPK"}, 0, 0,
				false, LayoutSEOStructuredData::getCompanyId,
				LayoutSEOStructuredData::getClassNameId,
				LayoutSEOStructuredData::getClassPK),
			_SQL_SELECT_LAYOUTSEOSTRUCTUREDDATA_WHERE, "",
			new FinderColumn<>(
				"layoutSEOStructuredData.", "companyId", FinderColumn.Type.LONG,
				"=", true, true, LayoutSEOStructuredData::getCompanyId),
			new FinderColumn<>(
				"layoutSEOStructuredData.", "classNameId",
				FinderColumn.Type.LONG, "=", true, true,
				LayoutSEOStructuredData::getClassNameId),
			new FinderColumn<>(
				"layoutSEOStructuredData.", "classPK", FinderColumn.Type.LONG,
				"=", true, true, LayoutSEOStructuredData::getClassPK));

		LayoutSEOStructuredDataUtil.setPersistence(this);
	}

	@Deactivate
	public void deactivate() {
		LayoutSEOStructuredDataUtil.setPersistence(null);

		entityCache.removeCache(LayoutSEOStructuredDataImpl.class.getName());
	}

	@Override
	@Reference(
		target = LayoutSEOPersistenceConstants.SERVICE_CONFIGURATION_FILTER,
		unbind = "-"
	)
	public void setConfiguration(Configuration configuration) {
	}

	@Override
	@Reference(
		target = LayoutSEOPersistenceConstants.ORIGIN_BUNDLE_SYMBOLIC_NAME_FILTER,
		unbind = "-"
	)
	public void setDataSource(DataSource dataSource) {
		super.setDataSource(dataSource);
	}

	@Override
	@Reference(
		target = LayoutSEOPersistenceConstants.ORIGIN_BUNDLE_SYMBOLIC_NAME_FILTER,
		unbind = "-"
	)
	public void setSessionFactory(SessionFactory sessionFactory) {
		super.setSessionFactory(sessionFactory);
	}

	@Reference
	protected CTPersistenceHelper ctPersistenceHelper;

	@Reference
	protected EntityCache entityCache;

	@Reference
	protected FinderCache finderCache;

	private static final String _SQL_SELECT_LAYOUTSEOSTRUCTUREDDATA =
		"SELECT layoutSEOStructuredData FROM LayoutSEOStructuredData layoutSEOStructuredData";

	private static final String _SQL_SELECT_LAYOUTSEOSTRUCTUREDDATA_WHERE =
		"SELECT layoutSEOStructuredData FROM LayoutSEOStructuredData layoutSEOStructuredData WHERE ";

	private static final Set<String> _badColumnNames = SetUtil.fromArray(
		new String[] {"data"});

	@Override
	protected FinderCache getFinderCache() {
		return finderCache;
	}

}
// LIFERAY-SERVICE-BUILDER-HASH:-341594131