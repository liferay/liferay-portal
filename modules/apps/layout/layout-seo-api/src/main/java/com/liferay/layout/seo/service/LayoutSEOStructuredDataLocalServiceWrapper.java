/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.layout.seo.service;

import com.liferay.layout.seo.model.LayoutSEOStructuredData;
import com.liferay.petra.function.UnsafeFunction;
import com.liferay.portal.kernel.service.ServiceWrapper;
import com.liferay.portal.kernel.service.persistence.BasePersistence;
import com.liferay.portal.kernel.service.persistence.change.tracking.CTPersistence;

/**
 * Provides a wrapper for {@link LayoutSEOStructuredDataLocalService}.
 *
 * @author Brian Wing Shun Chan
 * @see LayoutSEOStructuredDataLocalService
 * @generated
 */
public class LayoutSEOStructuredDataLocalServiceWrapper
	implements LayoutSEOStructuredDataLocalService,
			   ServiceWrapper<LayoutSEOStructuredDataLocalService> {

	public LayoutSEOStructuredDataLocalServiceWrapper() {
		this(null);
	}

	public LayoutSEOStructuredDataLocalServiceWrapper(
		LayoutSEOStructuredDataLocalService
			layoutSEOStructuredDataLocalService) {

		_layoutSEOStructuredDataLocalService =
			layoutSEOStructuredDataLocalService;
	}

	/**
	 * Adds the layout seo structured data to the database. Also notifies the appropriate model listeners.
	 *
	 * <p>
	 * <strong>Important:</strong> Inspect LayoutSEOStructuredDataLocalServiceImpl for overloaded versions of the method. If provided, use these entry points to the API, as the implementation logic may require the additional parameters defined there.
	 * </p>
	 *
	 * @param layoutSEOStructuredData the layout seo structured data
	 * @return the layout seo structured data that was added
	 */
	@Override
	public LayoutSEOStructuredData addLayoutSEOStructuredData(
		LayoutSEOStructuredData layoutSEOStructuredData) {

		return _layoutSEOStructuredDataLocalService.addLayoutSEOStructuredData(
			layoutSEOStructuredData);
	}

	/**
	 * Creates a new layout seo structured data with the primary key. Does not add the layout seo structured data to the database.
	 *
	 * @param layoutSEOStructuredDataId the primary key for the new layout seo structured data
	 * @return the new layout seo structured data
	 */
	@Override
	public LayoutSEOStructuredData createLayoutSEOStructuredData(
		long layoutSEOStructuredDataId) {

		return _layoutSEOStructuredDataLocalService.
			createLayoutSEOStructuredData(layoutSEOStructuredDataId);
	}

	/**
	 * @throws PortalException
	 */
	@Override
	public com.liferay.portal.kernel.model.PersistedModel createPersistedModel(
			java.io.Serializable primaryKeyObj)
		throws com.liferay.portal.kernel.exception.PortalException {

		return _layoutSEOStructuredDataLocalService.createPersistedModel(
			primaryKeyObj);
	}

	/**
	 * Deletes the layout seo structured data from the database. Also notifies the appropriate model listeners.
	 *
	 * <p>
	 * <strong>Important:</strong> Inspect LayoutSEOStructuredDataLocalServiceImpl for overloaded versions of the method. If provided, use these entry points to the API, as the implementation logic may require the additional parameters defined there.
	 * </p>
	 *
	 * @param layoutSEOStructuredData the layout seo structured data
	 * @return the layout seo structured data that was removed
	 */
	@Override
	public LayoutSEOStructuredData deleteLayoutSEOStructuredData(
		LayoutSEOStructuredData layoutSEOStructuredData) {

		return _layoutSEOStructuredDataLocalService.
			deleteLayoutSEOStructuredData(layoutSEOStructuredData);
	}

	/**
	 * Deletes the layout seo structured data with the primary key from the database. Also notifies the appropriate model listeners.
	 *
	 * <p>
	 * <strong>Important:</strong> Inspect LayoutSEOStructuredDataLocalServiceImpl for overloaded versions of the method. If provided, use these entry points to the API, as the implementation logic may require the additional parameters defined there.
	 * </p>
	 *
	 * @param layoutSEOStructuredDataId the primary key of the layout seo structured data
	 * @return the layout seo structured data that was removed
	 * @throws PortalException if a layout seo structured data with the primary key could not be found
	 */
	@Override
	public LayoutSEOStructuredData deleteLayoutSEOStructuredData(
			long layoutSEOStructuredDataId)
		throws com.liferay.portal.kernel.exception.PortalException {

		return _layoutSEOStructuredDataLocalService.
			deleteLayoutSEOStructuredData(layoutSEOStructuredDataId);
	}

	/**
	 * @throws PortalException
	 */
	@Override
	public com.liferay.portal.kernel.model.PersistedModel deletePersistedModel(
			com.liferay.portal.kernel.model.PersistedModel persistedModel)
		throws com.liferay.portal.kernel.exception.PortalException {

		return _layoutSEOStructuredDataLocalService.deletePersistedModel(
			persistedModel);
	}

	@Override
	public <T> T dslQuery(com.liferay.petra.sql.dsl.query.DSLQuery dslQuery) {
		return _layoutSEOStructuredDataLocalService.dslQuery(dslQuery);
	}

	@Override
	public int dslQueryCount(
		com.liferay.petra.sql.dsl.query.DSLQuery dslQuery) {

		return _layoutSEOStructuredDataLocalService.dslQueryCount(dslQuery);
	}

	@Override
	public com.liferay.portal.kernel.dao.orm.DynamicQuery dynamicQuery() {
		return _layoutSEOStructuredDataLocalService.dynamicQuery();
	}

	/**
	 * Performs a dynamic query on the database and returns the matching rows.
	 *
	 * @param dynamicQuery the dynamic query
	 * @return the matching rows
	 */
	@Override
	public <T> java.util.List<T> dynamicQuery(
		com.liferay.portal.kernel.dao.orm.DynamicQuery dynamicQuery) {

		return _layoutSEOStructuredDataLocalService.dynamicQuery(dynamicQuery);
	}

	/**
	 * Performs a dynamic query on the database and returns a range of the matching rows.
	 *
	 * <p>
	 * Useful when paginating results. Returns a maximum of <code>end - start</code> instances. <code>start</code> and <code>end</code> are not primary keys, they are indexes in the result set. Thus, <code>0</code> refers to the first result in the set. Setting both <code>start</code> and <code>end</code> to <code>com.liferay.portal.kernel.dao.orm.QueryUtil#ALL_POS</code> will return the full result set. If <code>orderByComparator</code> is specified, then the query will include the given ORDER BY logic. If <code>orderByComparator</code> is absent, then the query will include the default ORDER BY logic from <code>com.liferay.layout.seo.model.impl.LayoutSEOStructuredDataModelImpl</code>.
	 * </p>
	 *
	 * @param dynamicQuery the dynamic query
	 * @param start the lower bound of the range of model instances
	 * @param end the upper bound of the range of model instances (not inclusive)
	 * @return the range of matching rows
	 */
	@Override
	public <T> java.util.List<T> dynamicQuery(
		com.liferay.portal.kernel.dao.orm.DynamicQuery dynamicQuery, int start,
		int end) {

		return _layoutSEOStructuredDataLocalService.dynamicQuery(
			dynamicQuery, start, end);
	}

	/**
	 * Performs a dynamic query on the database and returns an ordered range of the matching rows.
	 *
	 * <p>
	 * Useful when paginating results. Returns a maximum of <code>end - start</code> instances. <code>start</code> and <code>end</code> are not primary keys, they are indexes in the result set. Thus, <code>0</code> refers to the first result in the set. Setting both <code>start</code> and <code>end</code> to <code>com.liferay.portal.kernel.dao.orm.QueryUtil#ALL_POS</code> will return the full result set. If <code>orderByComparator</code> is specified, then the query will include the given ORDER BY logic. If <code>orderByComparator</code> is absent, then the query will include the default ORDER BY logic from <code>com.liferay.layout.seo.model.impl.LayoutSEOStructuredDataModelImpl</code>.
	 * </p>
	 *
	 * @param dynamicQuery the dynamic query
	 * @param start the lower bound of the range of model instances
	 * @param end the upper bound of the range of model instances (not inclusive)
	 * @param orderByComparator the comparator to order the results by (optionally <code>null</code>)
	 * @return the ordered range of matching rows
	 */
	@Override
	public <T> java.util.List<T> dynamicQuery(
		com.liferay.portal.kernel.dao.orm.DynamicQuery dynamicQuery, int start,
		int end,
		com.liferay.portal.kernel.util.OrderByComparator<T> orderByComparator) {

		return _layoutSEOStructuredDataLocalService.dynamicQuery(
			dynamicQuery, start, end, orderByComparator);
	}

	/**
	 * Returns the number of rows matching the dynamic query.
	 *
	 * @param dynamicQuery the dynamic query
	 * @return the number of rows matching the dynamic query
	 */
	@Override
	public long dynamicQueryCount(
		com.liferay.portal.kernel.dao.orm.DynamicQuery dynamicQuery) {

		return _layoutSEOStructuredDataLocalService.dynamicQueryCount(
			dynamicQuery);
	}

	/**
	 * Returns the number of rows matching the dynamic query.
	 *
	 * @param dynamicQuery the dynamic query
	 * @param projection the projection to apply to the query
	 * @return the number of rows matching the dynamic query
	 */
	@Override
	public long dynamicQueryCount(
		com.liferay.portal.kernel.dao.orm.DynamicQuery dynamicQuery,
		com.liferay.portal.kernel.dao.orm.Projection projection) {

		return _layoutSEOStructuredDataLocalService.dynamicQueryCount(
			dynamicQuery, projection);
	}

	@Override
	public LayoutSEOStructuredData fetchLayoutSEOStructuredData(
		long layoutSEOStructuredDataId) {

		return _layoutSEOStructuredDataLocalService.
			fetchLayoutSEOStructuredData(layoutSEOStructuredDataId);
	}

	@Override
	public com.liferay.portal.kernel.dao.orm.ActionableDynamicQuery
		getActionableDynamicQuery() {

		return _layoutSEOStructuredDataLocalService.getActionableDynamicQuery();
	}

	@Override
	public com.liferay.portal.kernel.dao.orm.IndexableActionableDynamicQuery
		getIndexableActionableDynamicQuery() {

		return _layoutSEOStructuredDataLocalService.
			getIndexableActionableDynamicQuery();
	}

	/**
	 * Returns the layout seo structured data with the primary key.
	 *
	 * @param layoutSEOStructuredDataId the primary key of the layout seo structured data
	 * @return the layout seo structured data
	 * @throws PortalException if a layout seo structured data with the primary key could not be found
	 */
	@Override
	public LayoutSEOStructuredData getLayoutSEOStructuredData(
			long layoutSEOStructuredDataId)
		throws com.liferay.portal.kernel.exception.PortalException {

		return _layoutSEOStructuredDataLocalService.getLayoutSEOStructuredData(
			layoutSEOStructuredDataId);
	}

	/**
	 * Returns a range of all the layout seo structured datas.
	 *
	 * <p>
	 * Useful when paginating results. Returns a maximum of <code>end - start</code> instances. <code>start</code> and <code>end</code> are not primary keys, they are indexes in the result set. Thus, <code>0</code> refers to the first result in the set. Setting both <code>start</code> and <code>end</code> to <code>com.liferay.portal.kernel.dao.orm.QueryUtil#ALL_POS</code> will return the full result set. If <code>orderByComparator</code> is specified, then the query will include the given ORDER BY logic. If <code>orderByComparator</code> is absent, then the query will include the default ORDER BY logic from <code>com.liferay.layout.seo.model.impl.LayoutSEOStructuredDataModelImpl</code>.
	 * </p>
	 *
	 * @param start the lower bound of the range of layout seo structured datas
	 * @param end the upper bound of the range of layout seo structured datas (not inclusive)
	 * @return the range of layout seo structured datas
	 */
	@Override
	public java.util.List<LayoutSEOStructuredData> getLayoutSEOStructuredDatas(
		int start, int end) {

		return _layoutSEOStructuredDataLocalService.getLayoutSEOStructuredDatas(
			start, end);
	}

	/**
	 * Returns the number of layout seo structured datas.
	 *
	 * @return the number of layout seo structured datas
	 */
	@Override
	public int getLayoutSEOStructuredDatasCount() {
		return _layoutSEOStructuredDataLocalService.
			getLayoutSEOStructuredDatasCount();
	}

	/**
	 * Returns the OSGi service identifier.
	 *
	 * @return the OSGi service identifier
	 */
	@Override
	public String getOSGiServiceIdentifier() {
		return _layoutSEOStructuredDataLocalService.getOSGiServiceIdentifier();
	}

	/**
	 * @throws PortalException
	 */
	@Override
	public com.liferay.portal.kernel.model.PersistedModel getPersistedModel(
			java.io.Serializable primaryKeyObj)
		throws com.liferay.portal.kernel.exception.PortalException {

		return _layoutSEOStructuredDataLocalService.getPersistedModel(
			primaryKeyObj);
	}

	/**
	 * Updates the layout seo structured data in the database or adds it if it does not yet exist. Also notifies the appropriate model listeners.
	 *
	 * <p>
	 * <strong>Important:</strong> Inspect LayoutSEOStructuredDataLocalServiceImpl for overloaded versions of the method. If provided, use these entry points to the API, as the implementation logic may require the additional parameters defined there.
	 * </p>
	 *
	 * @param layoutSEOStructuredData the layout seo structured data
	 * @return the layout seo structured data that was updated
	 */
	@Override
	public LayoutSEOStructuredData updateLayoutSEOStructuredData(
		LayoutSEOStructuredData layoutSEOStructuredData) {

		return _layoutSEOStructuredDataLocalService.
			updateLayoutSEOStructuredData(layoutSEOStructuredData);
	}

	@Override
	public BasePersistence<?> getBasePersistence() {
		return _layoutSEOStructuredDataLocalService.getBasePersistence();
	}

	@Override
	public CTPersistence<LayoutSEOStructuredData> getCTPersistence() {
		return _layoutSEOStructuredDataLocalService.getCTPersistence();
	}

	@Override
	public Class<LayoutSEOStructuredData> getModelClass() {
		return _layoutSEOStructuredDataLocalService.getModelClass();
	}

	@Override
	public <R, E extends Throwable> R updateWithUnsafeFunction(
			UnsafeFunction<CTPersistence<LayoutSEOStructuredData>, R, E>
				updateUnsafeFunction)
		throws E {

		return _layoutSEOStructuredDataLocalService.updateWithUnsafeFunction(
			updateUnsafeFunction);
	}

	@Override
	public LayoutSEOStructuredDataLocalService getWrappedService() {
		return _layoutSEOStructuredDataLocalService;
	}

	@Override
	public void setWrappedService(
		LayoutSEOStructuredDataLocalService
			layoutSEOStructuredDataLocalService) {

		_layoutSEOStructuredDataLocalService =
			layoutSEOStructuredDataLocalService;
	}

	private LayoutSEOStructuredDataLocalService
		_layoutSEOStructuredDataLocalService;

}
// LIFERAY-SERVICE-BUILDER-HASH:985885885