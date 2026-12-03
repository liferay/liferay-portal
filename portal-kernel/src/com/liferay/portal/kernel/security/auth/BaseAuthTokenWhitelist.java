/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.kernel.security.auth;

import com.liferay.osgi.service.tracker.collections.map.PropertyServiceReferenceMapper;
import com.liferay.osgi.service.tracker.collections.map.ServiceReferenceMapper;
import com.liferay.osgi.service.tracker.collections.map.ServiceTrackerMap;
import com.liferay.osgi.service.tracker.collections.map.ServiceTrackerMapFactory;
import com.liferay.portal.kernel.model.Portlet;
import com.liferay.portal.kernel.module.util.SystemBundleUtil;
import com.liferay.portal.kernel.portlet.LiferayPortletURL;
import com.liferay.portal.kernel.util.MapUtil;
import com.liferay.portal.kernel.util.PropsUtil;

import jakarta.servlet.http.HttpServletRequest;

import java.util.AbstractSet;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Set;

import org.osgi.framework.BundleContext;
import org.osgi.framework.ServiceReference;
import org.osgi.framework.ServiceRegistration;
import org.osgi.util.tracker.ServiceTrackerCustomizer;

/**
 * @author Tomas Polesovsky
 */
public abstract class BaseAuthTokenWhitelist implements AuthTokenWhitelist {

	@Override
	public boolean isOriginCSRFWhitelisted(long companyId, String origin) {
		return false;
	}

	@Override
	public boolean isPortletCSRFWhitelisted(
		HttpServletRequest httpServletRequest, Portlet portlet) {

		return false;
	}

	@Override
	public boolean isPortletInvocationWhitelisted(
		HttpServletRequest httpServletRequest, Portlet portlet) {

		return false;
	}

	@Override
	public boolean isPortletURLCSRFWhitelisted(
		LiferayPortletURL liferayPortletURL) {

		return false;
	}

	@Override
	public boolean isPortletURLPortletInvocationWhitelisted(
		LiferayPortletURL liferayPortletURL) {

		return false;
	}

	@Override
	public boolean isValidSharedSecret(String sharedSecret) {
		return false;
	}

	protected void destroy() {
		serviceRegistrations.forEach(ServiceRegistration::unregister);

		for (ServiceTrackerMap<?, ?> serviceTrackerMap : _serviceTrackerMaps) {
			serviceTrackerMap.close();
		}
	}

	protected Set<String> openWhitelist(String whitelistName) {
		return openWhitelist(
			"(" + whitelistName + "=*)",
			new PropertyServiceReferenceMapper<>(whitelistName));
	}

	protected Set<String> openWhitelist(
		String filterString,
		ServiceReferenceMapper<String, Object> serviceReferenceMapper) {

		ServiceTrackerMap<String, List<ServiceReference<Object>>>
			serviceTrackerMap = ServiceTrackerMapFactory.openMultiValueMap(
				_bundleContext, null, filterString, serviceReferenceMapper,
				new ServiceReferenceServiceTrackerCustomizer());

		_serviceTrackerMaps.add(serviceTrackerMap);

		return new AbstractSet<String>() {

			@Override
			public boolean contains(Object object) {
				Set<String> keySet = serviceTrackerMap.keySet();

				return keySet.contains(object);
			}

			@Override
			public Iterator<String> iterator() {
				Set<String> keySet = serviceTrackerMap.keySet();

				return keySet.iterator();
			}

			@Override
			public int size() {
				Set<String> keySet = serviceTrackerMap.keySet();

				return keySet.size();
			}

		};
	}

	protected void registerPortalProperty(String key) {
		String[] values = PropsUtil.getArray(key);

		if (values.length > 0) {
			serviceRegistrations.add(
				_bundleContext.registerService(
					Object.class, new Object(),
					MapUtil.singletonDictionary(key, values)));
		}
	}

	protected final List<ServiceRegistration<?>> serviceRegistrations =
		new ArrayList<>();

	private final BundleContext _bundleContext =
		SystemBundleUtil.getBundleContext();
	private final List<ServiceTrackerMap<?, ?>> _serviceTrackerMaps =
		new ArrayList<>();

	private static class ServiceReferenceServiceTrackerCustomizer
		implements ServiceTrackerCustomizer<Object, ServiceReference<Object>> {

		@Override
		public ServiceReference<Object> addingService(
			ServiceReference<Object> serviceReference) {

			return serviceReference;
		}

		@Override
		public void modifiedService(
			ServiceReference<Object> serviceReference,
			ServiceReference<Object> trackedServiceReference) {
		}

		@Override
		public void removedService(
			ServiceReference<Object> serviceReference,
			ServiceReference<Object> trackedServiceReference) {
		}

	}

}