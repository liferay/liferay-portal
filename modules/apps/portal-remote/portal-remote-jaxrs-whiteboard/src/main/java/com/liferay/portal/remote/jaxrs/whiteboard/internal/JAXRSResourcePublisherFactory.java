/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.remote.jaxrs.whiteboard.internal;

import com.liferay.portal.kernel.log.Log;
import com.liferay.portal.kernel.log.LogFactoryUtil;
import com.liferay.portal.kernel.util.GetterUtil;

import java.lang.reflect.Modifier;

import java.util.Map;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Function;

import org.apache.aries.component.dsl.CachingServiceReference;
import org.apache.aries.component.dsl.OSGi;
import org.apache.aries.component.dsl.OSGiResult;
import org.apache.aries.jax.rs.whiteboard.internal.AriesJaxrsServiceRuntime;
import org.apache.aries.jax.rs.whiteboard.internal.Registry;
import org.apache.aries.jax.rs.whiteboard.internal.cxf.CxfJaxrsServiceRegistrator;
import org.apache.aries.jax.rs.whiteboard.internal.cxf.PrototypeServiceReferenceResourceProvider;
import org.apache.aries.jax.rs.whiteboard.internal.cxf.SingletonServiceReferenceResourceProvider;
import org.apache.aries.jax.rs.whiteboard.internal.utils.ServiceTuple;
import org.apache.cxf.jaxrs.lifecycle.ResourceProvider;

import org.osgi.framework.Bundle;
import org.osgi.framework.BundleContext;
import org.osgi.framework.Constants;
import org.osgi.framework.ServiceObjects;
import org.osgi.framework.ServiceReference;
import org.osgi.service.jaxrs.runtime.JaxrsServiceRuntime;
import org.osgi.service.jaxrs.whiteboard.JaxrsWhiteboardConstants;

/**
 * @author Shuyang Zhou
 */
public class JAXRSResourcePublisherFactory {

	public static Function<CachingServiceReference<Object>, Runnable> create(
		AriesJaxrsServiceRuntime ariesJaxrsServiceRuntime,
		BundleContext bundleContext,
		Registry<CxfJaxrsServiceRegistrator> registry,
		ServiceReference<JaxrsServiceRuntime> serviceReference) {

		return cachingServiceReference -> {
			if (!JAXRSBinding.isValid(cachingServiceReference)) {
				ariesJaxrsServiceRuntime.addInvalidResource(
					cachingServiceReference);

				return () -> ariesJaxrsServiceRuntime.removeInvalidResource(
					cachingServiceReference);
			}

			ariesJaxrsServiceRuntime.addApplicationDependentResource(
				cachingServiceReference);

			OSGi<CxfJaxrsServiceRegistrator> osgi = registry.waitForService(
				GetterUtil.getString(
					cachingServiceReference.getProperty(
						JaxrsWhiteboardConstants.JAX_RS_APPLICATION_SELECT),
					"(osgi.jaxrs.name=.default)"));

			AtomicInteger count = new AtomicInteger();

			OSGiResult osgiResult = osgi.run(
				bundleContext,
				cxfJaxrsServiceRegistrator -> {
					if (count.getAndIncrement() == 0) {
						ariesJaxrsServiceRuntime.
							removeApplicationDependentResource(
								cachingServiceReference);
					}

					ResourceBinding resourceBinding = new ResourceBinding(
						ariesJaxrsServiceRuntime, bundleContext,
						cachingServiceReference, cxfJaxrsServiceRegistrator,
						serviceReference);

					resourceBinding.open();

					return () -> {
						resourceBinding.close();

						if (count.decrementAndGet() == 0) {
							ariesJaxrsServiceRuntime.
								addApplicationDependentResource(
									cachingServiceReference);
						}
					};
				});

			return () -> {
				osgiResult.close();

				ariesJaxrsServiceRuntime.removeApplicationDependentResource(
					cachingServiceReference);
			};
		};
	}

	private static final Log _log = LogFactoryUtil.getLog(
		JAXRSResourcePublisherFactory.class);

	private static class ResourceBinding extends JAXRSBinding {

		@Override
		protected void addDependent() {
			ariesJaxrsServiceRuntime.addDependentService(
				cachingServiceReference);
		}

		@Override
		protected Runnable register() {
			ResourceProvider resourceProvider = _getPrototypeResourceProvider();

			if (resourceProvider != null) {
				return _register(resourceProvider);
			}

			ServiceTuple<Object> serviceTuple = getServiceTuple();

			if (serviceTuple == null) {
				ariesJaxrsServiceRuntime.addNotGettableEndpoint(
					cachingServiceReference);

				return () -> ariesJaxrsServiceRuntime.removeNotGettableEndpoint(
					cachingServiceReference);
			}

			try {
				return _register(serviceTuple);
			}
			catch (Exception exception) {
				serviceTuple.dispose();

				_log.error(
					"Unable to add resource " + cachingServiceReference,
					exception);

				ariesJaxrsServiceRuntime.addErroredEndpoint(
					cachingServiceReference);

				return () -> ariesJaxrsServiceRuntime.removeErroredEndpoint(
					cachingServiceReference);
			}
		}

		@Override
		protected void removeDependent() {
			ariesJaxrsServiceRuntime.removeDependentService(
				cachingServiceReference);
		}

		private ResourceBinding(
			AriesJaxrsServiceRuntime ariesJaxrsServiceRuntime,
			BundleContext bundleContext,
			CachingServiceReference<Object> cachingServiceReference,
			CxfJaxrsServiceRegistrator cxfJaxrsServiceRegistrator,
			ServiceReference<JaxrsServiceRuntime> serviceReference) {

			super(
				ariesJaxrsServiceRuntime, bundleContext,
				cachingServiceReference, cxfJaxrsServiceRegistrator,
				serviceReference);
		}

		private ResourceProvider _getPrototypeResourceProvider() {
			if (!_isPrototype() || _isApplicationScoped()) {
				return null;
			}

			ServiceReference<Object> serviceReference =
				cachingServiceReference.getServiceReference();

			Bundle bundle = serviceReference.getBundle();

			if (bundle == null) {
				return null;
			}

			Class<?> resourceClass = _loadResourceClass(
				bundle, "implementation.class.name");

			if (resourceClass == null) {
				resourceClass = _loadResourceClass(bundle, "component.name");
			}

			if (resourceClass == null) {
				return null;
			}

			ServiceObjects<Object> serviceObjects = getServiceObjects();

			if (serviceObjects == null) {
				return null;
			}

			return new PrototypeServiceReferenceResourceProvider(
				cachingServiceReference, resourceClass, serviceObjects);
		}

		private boolean _isApplicationScoped() {
			return GetterUtil.getBoolean(
				cachingServiceReference.getProperty(
					"org.apache.aries.jax.rs.whiteboard.application.scoped"));
		}

		private boolean _isPrototype() {
			return Objects.equals(
				cachingServiceReference.getProperty(Constants.SERVICE_SCOPE),
				Constants.SCOPE_PROTOTYPE);
		}

		private Class<?> _loadResourceClass(Bundle bundle, String key) {
			if (!(cachingServiceReference.getProperty(key) instanceof
					String className)) {

				return null;
			}

			try {
				Class<?> resourceClass = bundle.loadClass(className);

				if (Modifier.isAbstract(resourceClass.getModifiers())) {
					return null;
				}

				for (String objectClassName :
						(String[])cachingServiceReference.getProperty(
							Constants.OBJECTCLASS)) {

					Class<?> objectClass = bundle.loadClass(objectClassName);

					if (!objectClass.isAssignableFrom(resourceClass)) {
						return null;
					}
				}

				return resourceClass;
			}
			catch (Exception | LinkageError exception) {
				if (_log.isDebugEnabled()) {
					_log.debug(exception);
				}

				return null;
			}
		}

		private Runnable _register(ResourceProvider resourceProvider) {
			Map<String, ?> properties =
				cxfJaxrsServiceRegistrator.getProperties();

			ariesJaxrsServiceRuntime.addApplicationEndpoint(
				properties::get, cachingServiceReference,
				cxfJaxrsServiceRegistrator.getBus(),
				resourceProvider.getResourceClass());

			try {
				cxfJaxrsServiceRegistrator.add(resourceProvider);
			}
			catch (Exception exception) {
				ariesJaxrsServiceRuntime.removeApplicationEndpoint(
					properties::get, cachingServiceReference);

				throw exception;
			}

			return () -> {
				try {
					cxfJaxrsServiceRegistrator.remove(resourceProvider);
				}
				catch (Exception exception) {
					_log.error(
						"Unable to remove resource " + cachingServiceReference,
						exception);
				}

				ariesJaxrsServiceRuntime.removeApplicationEndpoint(
					properties::get, cachingServiceReference);
			};
		}

		private Runnable _register(ServiceTuple<Object> serviceTuple) {
			if (!_isPrototype()) {
				Runnable runnable = _register(
					new SingletonServiceReferenceResourceProvider(
						cachingServiceReference, serviceTuple.getService()));

				return () -> {
					runnable.run();

					serviceTuple.dispose();
				};
			}

			ServiceObjects<Object> serviceObjects =
				serviceTuple.getServiceObjects();

			if (_isApplicationScoped()) {
				Object service = serviceObjects.getService();

				try {
					Runnable runnable = _register(
						new SingletonServiceReferenceResourceProvider(
							cachingServiceReference, service));

					return () -> {
						runnable.run();

						serviceObjects.ungetService(service);

						serviceTuple.dispose();
					};
				}
				catch (Exception exception) {
					serviceObjects.ungetService(service);

					throw exception;
				}
			}

			Object service = serviceTuple.getService();

			Runnable runnable = _register(
				new PrototypeServiceReferenceResourceProvider(
					cachingServiceReference, service.getClass(),
					serviceObjects));

			serviceTuple.dispose();

			return runnable;
		}

	}

}