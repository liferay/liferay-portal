/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.vulcan.internal.batch.engine;

import com.liferay.osgi.service.tracker.collections.map.ScopedServiceTrackerMap;
import com.liferay.osgi.service.tracker.collections.map.ScopedServiceTrackerMapFactory;
import com.liferay.portal.kernel.util.GetterUtil;
import com.liferay.portal.vulcan.batch.engine.VulcanBatchEngineTaskItemDelegate;
import com.liferay.portal.vulcan.batch.engine.VulcanBatchEngineTaskItemDelegateRegistry;

import java.util.Map;
import java.util.Set;

import org.osgi.framework.BundleContext;
import org.osgi.framework.ServiceReference;
import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Deactivate;
import org.osgi.util.tracker.ServiceTrackerCustomizer;

/**
 * @author Javier de Arcos
 */
@Component(service = VulcanBatchEngineTaskItemDelegateRegistry.class)
public class VulcanBatchEngineTaskItemDelegateRegistryImpl
	implements VulcanBatchEngineTaskItemDelegateRegistry {

	@Override
	public Set<String> getEntityClassNames(long companyId) {
		return _scopedServiceTrackerMap.keySet(companyId);
	}

	@Override
	public VulcanBatchEngineTaskItemDelegate<?>
		getVulcanBatchEngineTaskItemDelegate(
			long companyId, String entityClassName) {

		Map.Entry<VulcanBatchEngineTaskItemDelegate<?>, boolean[]> entry =
			_scopedServiceTrackerMap.getService(companyId, entityClassName);

		if (entry == null) {
			return null;
		}

		return entry.getKey();
	}

	@Override
	public boolean isBatchPlannerExportEnabled(
		long companyId, String entityClassName) {

		return _isEnabled(companyId, entityClassName, 0);
	}

	@Override
	public boolean isBatchPlannerImportEnabled(
		long companyId, String entityClassName) {

		return _isEnabled(companyId, entityClassName, 1);
	}

	@Activate
	protected void activate(BundleContext bundleContext) {
		_scopedServiceTrackerMap = ScopedServiceTrackerMapFactory.create(
			bundleContext, null, "batch.engine.entity.class.name",
			"(batch.engine.task.item.delegate=true)",
			new VulcanBatchEngineTaskItemDelegateServiceTrackerCustomizer(
				bundleContext),
			() -> null);
	}

	@Deactivate
	protected void deactivate() {
		_scopedServiceTrackerMap.close();
	}

	private boolean _isEnabled(
		long companyId, String entityClassName, int index) {

		Map.Entry<VulcanBatchEngineTaskItemDelegate<?>, boolean[]> entry =
			_scopedServiceTrackerMap.getService(companyId, entityClassName);

		boolean[] enableds = entry.getValue();

		return enableds[index];
	}

	private ScopedServiceTrackerMap
		<Map.Entry<VulcanBatchEngineTaskItemDelegate<?>, boolean[]>>
			_scopedServiceTrackerMap;

	private class VulcanBatchEngineTaskItemDelegateServiceTrackerCustomizer
		implements ServiceTrackerCustomizer
			<VulcanBatchEngineTaskItemDelegate<?>,
			 Map.Entry<VulcanBatchEngineTaskItemDelegate<?>, boolean[]>> {

		@Override
		public Map.Entry<VulcanBatchEngineTaskItemDelegate<?>, boolean[]>
			addingService(
				ServiceReference<VulcanBatchEngineTaskItemDelegate<?>>
					serviceReference) {

			VulcanBatchEngineTaskItemDelegate<?>
				vulcanBatchEngineTaskItemDelegate = _bundleContext.getService(
					serviceReference);

			if (vulcanBatchEngineTaskItemDelegate == null) {
				return null;
			}

			return Map.entry(
				vulcanBatchEngineTaskItemDelegate,
				new boolean[] {
					GetterUtil.getBoolean(
						serviceReference.getProperty(
							"batch.planner.export.enabled")),
					GetterUtil.getBoolean(
						serviceReference.getProperty(
							"batch.planner.import.enabled"))
				});
		}

		@Override
		public void modifiedService(
			ServiceReference<VulcanBatchEngineTaskItemDelegate<?>>
				serviceReference,
			Map.Entry<VulcanBatchEngineTaskItemDelegate<?>, boolean[]> entry) {

			boolean[] enableds = entry.getValue();

			enableds[0] = GetterUtil.getBoolean(
				serviceReference.getProperty("batch.planner.export.enabled"));
			enableds[1] = GetterUtil.getBoolean(
				serviceReference.getProperty("batch.planner.import.enabled"));
		}

		@Override
		public void removedService(
			ServiceReference<VulcanBatchEngineTaskItemDelegate<?>>
				serviceReference,
			Map.Entry<VulcanBatchEngineTaskItemDelegate<?>, boolean[]> entry) {

			_bundleContext.ungetService(serviceReference);
		}

		private VulcanBatchEngineTaskItemDelegateServiceTrackerCustomizer(
			BundleContext bundleContext) {

			_bundleContext = bundleContext;
		}

		private final BundleContext _bundleContext;

	}

}