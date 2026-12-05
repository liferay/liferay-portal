/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.cdn.internal.osgi.util.tracker;

import com.liferay.cdn.cache.tag.contributor.CDNCacheTagsContributor;
import com.liferay.cdn.internal.model.listener.CDNPurgeModelListener;
import com.liferay.cdn.manager.CDNPurgeManager;
import com.liferay.osgi.util.ServiceTrackerFactory;
import com.liferay.petra.string.StringBundler;
import com.liferay.portal.kernel.log.Log;
import com.liferay.portal.kernel.log.LogFactoryUtil;
import com.liferay.portal.kernel.model.BaseModel;
import com.liferay.portal.kernel.model.ModelListener;

import java.util.HashMap;
import java.util.Map;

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
 * @author Gianmarco Brunialti Masera
 */
@Component(service = {})
public class CDNCacheTagsContributorServiceTrackerCustomizer
	implements ServiceTrackerCustomizer<CDNCacheTagsContributor<?>, String> {

	@Override
	public synchronized String addingService(
		ServiceReference<CDNCacheTagsContributor<?>> serviceReference) {

		CDNCacheTagsContributor<?> cdnCacheTagsContributor =
			_bundleContext.getService(serviceReference);

		Class<?> modelClass = cdnCacheTagsContributor.getModelClass();

		if ((modelClass == null) ||
			!BaseModel.class.isAssignableFrom(modelClass)) {

			if (_log.isWarnEnabled()) {
				_log.warn(
					StringBundler.concat(
						"Skipping CDN cache tags contributor ",
						cdnCacheTagsContributor, " because ", modelClass,
						" is not a base model"));
			}

			_bundleContext.ungetService(serviceReference);

			return null;
		}

		String modelClassName = modelClass.getName();

		int count = _counts.merge(modelClassName, 1, Integer::sum);

		if (count == 1) {
			_serviceRegistrations.put(
				modelClassName,
				_bundleContext.registerService(
					ModelListener.class.getName(),
					_createCDNPurgeModelListener(cdnCacheTagsContributor),
					null));
		}

		return modelClassName;
	}

	@Override
	public void modifiedService(
		ServiceReference<CDNCacheTagsContributor<?>> serviceReference,
		String modelClassName) {
	}

	@Override
	public synchronized void removedService(
		ServiceReference<CDNCacheTagsContributor<?>> serviceReference,
		String modelClassName) {

		int count = _counts.merge(modelClassName, -1, Integer::sum);

		if (count == 0) {
			_counts.remove(modelClassName);

			ServiceRegistration<?> serviceRegistration =
				_serviceRegistrations.remove(modelClassName);

			serviceRegistration.unregister();
		}

		_bundleContext.ungetService(serviceReference);
	}

	@Activate
	protected void activate(BundleContext bundleContext) {
		_bundleContext = bundleContext;

		_serviceTracker = ServiceTrackerFactory.open(
			bundleContext, CDNCacheTagsContributor.class, this);
	}

	@Deactivate
	protected void deactivate() {
		_serviceTracker.close();
	}

	private <T extends BaseModel<T>> CDNPurgeModelListener<T>
		_createCDNPurgeModelListener(
			CDNCacheTagsContributor<T> cdnCacheTagsContributor) {

		return new CDNPurgeModelListener<>(
			_cdnPurgeManager, cdnCacheTagsContributor.getModelClass());
	}

	private static final Log _log = LogFactoryUtil.getLog(
		CDNCacheTagsContributorServiceTrackerCustomizer.class);

	private BundleContext _bundleContext;

	@Reference
	private CDNPurgeManager _cdnPurgeManager;

	private final Map<String, Integer> _counts = new HashMap<>();
	private final Map<String, ServiceRegistration<?>> _serviceRegistrations =
		new HashMap<>();
	private ServiceTracker<CDNCacheTagsContributor<?>, String> _serviceTracker;

}