/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.remote.jaxrs.whiteboard.internal;

import com.liferay.portal.kernel.log.Log;
import com.liferay.portal.kernel.log.LogFactoryUtil;
import com.liferay.portal.kernel.util.ArrayUtil;
import com.liferay.portal.kernel.util.GetterUtil;

import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Function;

import org.apache.aries.component.dsl.CachingServiceReference;
import org.apache.aries.component.dsl.OSGi;
import org.apache.aries.component.dsl.OSGiResult;
import org.apache.aries.jax.rs.whiteboard.internal.AriesJaxrsServiceRuntime;
import org.apache.aries.jax.rs.whiteboard.internal.Registry;
import org.apache.aries.jax.rs.whiteboard.internal.Whiteboard;
import org.apache.aries.jax.rs.whiteboard.internal.cxf.CxfJaxrsServiceRegistrator;
import org.apache.aries.jax.rs.whiteboard.internal.utils.ServiceTuple;

import org.osgi.framework.BundleContext;
import org.osgi.framework.Constants;
import org.osgi.framework.ServiceReference;
import org.osgi.service.jaxrs.runtime.JaxrsServiceRuntime;
import org.osgi.service.jaxrs.whiteboard.JaxrsWhiteboardConstants;

/**
 * @author Shuyang Zhou
 */
public class JAXRSExtensionPublisherFactory {

	public static Function<CachingServiceReference<Object>, Runnable> create(
		AriesJaxrsServiceRuntime ariesJaxrsServiceRuntime,
		BundleContext bundleContext,
		Registry<CxfJaxrsServiceRegistrator> registry,
		ServiceReference<JaxrsServiceRuntime> serviceReference) {

		return cachingServiceReference -> {
			if (!_isValid(cachingServiceReference)) {
				ariesJaxrsServiceRuntime.addInvalidExtension(
					cachingServiceReference);

				return () -> ariesJaxrsServiceRuntime.removeInvalidExtension(
					cachingServiceReference);
			}

			ariesJaxrsServiceRuntime.addApplicationDependentExtension(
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
							removeApplicationDependentExtension(
								cachingServiceReference);
					}

					ExtensionBinding extensionBinding = new ExtensionBinding(
						ariesJaxrsServiceRuntime, bundleContext,
						cachingServiceReference, cxfJaxrsServiceRegistrator,
						serviceReference);

					extensionBinding.open();

					return () -> {
						extensionBinding.close();

						if (count.decrementAndGet() == 0) {
							ariesJaxrsServiceRuntime.
								addApplicationDependentExtension(
									cachingServiceReference);
						}
					};
				});

			return () -> {
				osgiResult.close();

				ariesJaxrsServiceRuntime.removeApplicationDependentExtension(
					cachingServiceReference);
			};
		};
	}

	private static boolean _isValid(
		CachingServiceReference<Object> cachingServiceReference) {

		if (!ArrayUtil.exists(
				(String[])cachingServiceReference.getProperty(
					Constants.OBJECTCLASS),
				Whiteboard.SUPPORTED_EXTENSION_INTERFACES::containsKey)) {

			if (_log.isWarnEnabled()) {
				_log.warn(
					Constants.OBJECTCLASS + " is invalid in " +
						cachingServiceReference);
			}

			return false;
		}

		return JAXRSBinding.isValid(cachingServiceReference);
	}

	private static final Log _log = LogFactoryUtil.getLog(
		JAXRSExtensionPublisherFactory.class);

	private static class ExtensionBinding extends JAXRSBinding {

		@Override
		protected void addDependent() {
			ariesJaxrsServiceRuntime.addDependentExtensionInApplication(
				cxfJaxrsServiceRegistrator.getProperties(),
				cachingServiceReference);
		}

		@Override
		protected Runnable register() {
			ServiceTuple<Object> serviceTuple = getServiceTuple();

			if (serviceTuple == null) {
				ariesJaxrsServiceRuntime.addNotGettableExtension(
					cachingServiceReference);

				return () ->
					ariesJaxrsServiceRuntime.removeNotGettableExtension(
						cachingServiceReference);
			}

			try {
				cxfJaxrsServiceRegistrator.addProvider(serviceTuple);
			}
			catch (Exception exception) {
				serviceTuple.dispose();

				_log.error(
					"Unable to add extension " + cachingServiceReference,
					exception);

				ariesJaxrsServiceRuntime.addErroredExtension(
					cachingServiceReference);

				return () -> ariesJaxrsServiceRuntime.removeErroredExtension(
					cachingServiceReference);
			}

			Map<String, ?> properties =
				cxfJaxrsServiceRegistrator.getProperties();
			Object service = serviceTuple.getService();

			ariesJaxrsServiceRuntime.addApplicationExtension(
				properties::get, cachingServiceReference, service.getClass());

			cxfJaxrsServiceRegistrator.registerExtension(
				cachingServiceReference);

			return () -> {
				cxfJaxrsServiceRegistrator.unregisterExtension(
					cachingServiceReference);

				ariesJaxrsServiceRuntime.removeApplicationExtension(
					properties::get, cachingServiceReference);

				try {
					cxfJaxrsServiceRegistrator.removeProvider(serviceTuple);
				}
				catch (Exception exception) {
					_log.error(
						"Unable to remove extension " + cachingServiceReference,
						exception);
				}

				serviceTuple.dispose();
			};
		}

		@Override
		protected void removeDependent() {
			ariesJaxrsServiceRuntime.removeDependentExtensionFromApplication(
				cxfJaxrsServiceRegistrator.getProperties(),
				cachingServiceReference);
		}

		private ExtensionBinding(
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

	}

}