/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.launch.internal.osgi.util.tracker;

import com.liferay.launch.entry.manager.LaunchEntryManager;
import com.liferay.launch.internal.util.LaunchUtil;
import com.liferay.object.model.ObjectDefinition;
import com.liferay.object.model.ObjectEntry;
import com.liferay.object.petra.sql.dsl.DynamicObjectDefinitionTable;
import com.liferay.object.service.ObjectDefinitionLocalService;
import com.liferay.object.service.ObjectEntryLocalService;
import com.liferay.object.service.ObjectFieldLocalService;
import com.liferay.osgi.util.ServiceTrackerFactory;
import com.liferay.petra.sql.dsl.Column;
import com.liferay.petra.sql.dsl.DSLQueryFactoryUtil;
import com.liferay.petra.sql.dsl.expression.Predicate;
import com.liferay.portal.kernel.exception.ModelListenerException;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.model.BaseModel;
import com.liferay.portal.kernel.model.BaseModelListener;
import com.liferay.portal.kernel.model.ModelListener;
import com.liferay.portal.kernel.model.ResourcedModel;
import com.liferay.portal.kernel.model.ShardedModel;
import com.liferay.portal.kernel.security.auth.CompanyThreadLocal;
import com.liferay.portal.kernel.util.GetterUtil;

import java.util.List;

import org.osgi.framework.BundleContext;
import org.osgi.framework.ServiceReference;
import org.osgi.framework.ServiceRegistration;
import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Deactivate;
import org.osgi.service.component.annotations.Reference;
import org.osgi.util.tracker.ServiceTracker;
import org.osgi.util.tracker.ServiceTrackerCustomizer;

/**
 * @author Alejandro Tardín
 */
@Component(service = {})
public class LaunchEntryManagerServiceTrackerCustomizer
	implements ServiceTrackerCustomizer
		<LaunchEntryManager, ServiceRegistration<?>> {

	@Override
	public ServiceRegistration<?> addingService(
		ServiceReference<LaunchEntryManager> serviceReference) {

		return _bundleContext.registerService(
			ModelListener.class,
			new LaunchEntryModelListener<>(
				GetterUtil.getString(
					serviceReference.getProperty(
						"launch.entry.manager.class.name")),
				_bundleContext.getService(serviceReference)),
			null);
	}

	@Override
	public void modifiedService(
		ServiceReference<LaunchEntryManager> serviceReference,
		ServiceRegistration<?> serviceRegistration) {
	}

	@Override
	public void removedService(
		ServiceReference<LaunchEntryManager> serviceReference,
		ServiceRegistration<?> serviceRegistration) {

		serviceRegistration.unregister();

		_bundleContext.ungetService(serviceReference);
	}

	@Activate
	protected void activate(BundleContext bundleContext) {
		_bundleContext = bundleContext;

		_serviceTracker = ServiceTrackerFactory.open(
			bundleContext, LaunchEntryManager.class, this);
	}

	@Deactivate
	protected void deactivate() {
		_serviceTracker.close();
	}

	private void _deleteLaunchEntries(
			String className, long classPK, long companyId)
		throws PortalException {

		ObjectDefinition objectDefinition =
			_objectDefinitionLocalService.fetchObjectDefinition(
				companyId, "LaunchEntry");

		if (objectDefinition == null) {
			return;
		}

		Column<?, ?> classNameColumn = _objectFieldLocalService.getColumn(
			objectDefinition.getObjectDefinitionId(), "className");

		DynamicObjectDefinitionTable dynamicObjectDefinitionTable =
			(DynamicObjectDefinitionTable)classNameColumn.getTable();

		Predicate predicate = LaunchUtil.getEqualsPredicate(
			"className", objectDefinition.getObjectDefinitionId(), className);

		List<Long> objectEntryIds = _objectEntryLocalService.dslQuery(
			DSLQueryFactoryUtil.select(
				dynamicObjectDefinitionTable.getPrimaryKeyColumn()
			).from(
				dynamicObjectDefinitionTable
			).where(
				predicate.and(
					LaunchUtil.getEqualsPredicate(
						"classPK", objectDefinition.getObjectDefinitionId(),
						classPK))
			));

		for (long objectEntryId : objectEntryIds) {
			_objectEntryLocalService.deleteObjectEntry(objectEntryId);
		}
	}

	private BundleContext _bundleContext;

	@Reference
	private ObjectDefinitionLocalService _objectDefinitionLocalService;

	@Reference
	private ObjectEntryLocalService _objectEntryLocalService;

	@Reference
	private ObjectFieldLocalService _objectFieldLocalService;

	private ServiceTracker<LaunchEntryManager, ServiceRegistration<?>>
		_serviceTracker;

	private class LaunchEntryModelListener<T extends BaseModel<T>>
		extends BaseModelListener<T> {

		@Override
		public Class<?> getModelClass() {
			return _launchEntryManager.getModelClass();
		}

		@Override
		public void onAfterRemove(T baseModel) throws ModelListenerException {
			if ((baseModel == null) ||
				((baseModel instanceof ObjectEntry) &&
				 !_className.equals(baseModel.getModelClassName()))) {

				return;
			}

			long classPK = GetterUtil.getLong(baseModel.getPrimaryKeyObj());

			if (baseModel instanceof ResourcedModel) {
				ResourcedModel resourcedModel = (ResourcedModel)baseModel;

				classPK = resourcedModel.getResourcePrimKey();
			}

			if (_launchEntryManager.fetchItem(classPK) != null) {
				return;
			}

			long companyId = CompanyThreadLocal.getCompanyId();

			if (baseModel instanceof ShardedModel) {
				ShardedModel shardedModel = (ShardedModel)baseModel;

				companyId = shardedModel.getCompanyId();
			}

			try {
				_deleteLaunchEntries(_className, classPK, companyId);
			}
			catch (PortalException portalException) {
				throw new ModelListenerException(portalException);
			}
		}

		private LaunchEntryModelListener(
			String className, LaunchEntryManager launchEntryManager) {

			_className = className;
			_launchEntryManager = launchEntryManager;
		}

		private final String _className;
		private final LaunchEntryManager _launchEntryManager;

	}

}