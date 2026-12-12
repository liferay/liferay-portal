/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.remote.jaxrs.whiteboard.internal;

import com.liferay.petra.reflect.ReflectionUtil;
import com.liferay.portal.kernel.log.Log;
import com.liferay.portal.kernel.log.LogFactoryUtil;
import com.liferay.portal.kernel.util.ArrayUtil;
import com.liferay.portal.kernel.util.GetterUtil;
import com.liferay.portal.kernel.util.StringUtil;

import java.lang.reflect.Constructor;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import org.apache.aries.component.dsl.CachingServiceReference;
import org.apache.aries.component.dsl.OSGi;
import org.apache.aries.component.dsl.OSGiResult;
import org.apache.aries.jax.rs.whiteboard.internal.AriesJaxrsServiceRuntime;
import org.apache.aries.jax.rs.whiteboard.internal.cxf.CxfJaxrsServiceRegistrator;
import org.apache.aries.jax.rs.whiteboard.internal.utils.ServiceTuple;

import org.osgi.framework.Bundle;
import org.osgi.framework.BundleContext;
import org.osgi.framework.Constants;
import org.osgi.framework.Filter;
import org.osgi.framework.FrameworkUtil;
import org.osgi.framework.InvalidSyntaxException;
import org.osgi.framework.ServiceObjects;
import org.osgi.framework.ServiceReference;
import org.osgi.service.jaxrs.runtime.JaxrsServiceRuntime;
import org.osgi.service.jaxrs.whiteboard.JaxrsWhiteboardConstants;

/**
 * @author Shuyang Zhou
 */
public abstract class JAXRSBinding {

	public JAXRSBinding(
		AriesJaxrsServiceRuntime ariesJaxrsServiceRuntime,
		BundleContext bundleContext,
		CachingServiceReference<Object> cachingServiceReference,
		CxfJaxrsServiceRegistrator cxfJaxrsServiceRegistrator,
		ServiceReference<JaxrsServiceRuntime> serviceReference) {

		this.ariesJaxrsServiceRuntime = ariesJaxrsServiceRuntime;
		_bundleContext = bundleContext;
		this.cachingServiceReference = cachingServiceReference;
		this.cxfJaxrsServiceRegistrator = cxfJaxrsServiceRegistrator;
		_serviceReference = serviceReference;
	}

	public void close() {
		for (OSGiResult osgiResult : _osgiResults) {
			osgiResult.close();
		}

		_unregister();

		removeDependent();
	}

	public void open() {
		String[] filterStrings = _toStrings(
			cachingServiceReference.getProperty(
				JaxrsWhiteboardConstants.JAX_RS_EXTENSION_SELECT));

		List<String> unsatisfiedFilterStrings = new ArrayList<>();

		for (String filterString : filterStrings) {
			if (_isSatisfied(filterString)) {
				continue;
			}

			unsatisfiedFilterStrings.add(filterString);
		}

		if (unsatisfiedFilterStrings.isEmpty()) {
			_runnableReference.set(register());

			return;
		}

		addDependent();

		for (String filterString : unsatisfiedFilterStrings) {
			OSGi<CachingServiceReference<?>> osgi =
				cxfJaxrsServiceRegistrator.waitForExtension(filterString);

			AtomicInteger count = new AtomicInteger();

			_osgiResults.add(
				osgi.run(
					_bundleContext,
					extensionCachingServiceReference -> {
						if ((count.getAndIncrement() == 0) &&
							(_openGatesCount.incrementAndGet() ==
								unsatisfiedFilterStrings.size())) {

							removeDependent();

							_runnableReference.set(register());
						}

						return () -> {
							if ((count.decrementAndGet() == 0) &&
								(_openGatesCount.getAndDecrement() ==
									unsatisfiedFilterStrings.size())) {

								_unregister();

								addDependent();
							}
						};
					}));
		}
	}

	protected static boolean isValid(
		CachingServiceReference<Object> cachingServiceReference) {

		String name = GetterUtil.getString(
			cachingServiceReference.getProperty(
				JaxrsWhiteboardConstants.JAX_RS_NAME));

		if (name.startsWith(".")) {
			if (_log.isWarnEnabled()) {
				_log.warn(
					JaxrsWhiteboardConstants.JAX_RS_NAME + " is invalid in " +
						cachingServiceReference);
			}

			return false;
		}

		Object applicationSelect = cachingServiceReference.getProperty(
			JaxrsWhiteboardConstants.JAX_RS_APPLICATION_SELECT);

		if ((applicationSelect != null) && !_isFilter(applicationSelect)) {
			if (_log.isWarnEnabled()) {
				_log.warn(
					JaxrsWhiteboardConstants.JAX_RS_APPLICATION_SELECT +
						" is invalid in " + cachingServiceReference);
			}

			return false;
		}

		for (String filterString :
				_toStrings(
					cachingServiceReference.getProperty(
						JaxrsWhiteboardConstants.JAX_RS_EXTENSION_SELECT))) {

			if (!_isFilter(filterString)) {
				if (_log.isWarnEnabled()) {
					_log.warn(
						JaxrsWhiteboardConstants.JAX_RS_EXTENSION_SELECT +
							" is invalid in " + cachingServiceReference);
				}

				return false;
			}
		}

		return true;
	}

	protected abstract void addDependent();

	protected ServiceObjects<Object> getServiceObjects() {
		Map<String, ?> properties = cxfJaxrsServiceRegistrator.getProperties();

		Bundle bundle = _bundleContext.getBundle(
			GetterUtil.getLong(properties.get(Constants.SERVICE_BUNDLEID)));

		BundleContext bundleContext = bundle.getBundleContext();

		return bundleContext.getServiceObjects(
			cachingServiceReference.getServiceReference());
	}

	protected ServiceTuple<Object> getServiceTuple() {
		ServiceObjects<Object> serviceObjects = getServiceObjects();

		Object service = serviceObjects.getService();

		if (service == null) {
			return null;
		}

		try {
			return (ServiceTuple<Object>)_serviceTupleConstructor.newInstance(
				cachingServiceReference, serviceObjects, service);
		}
		catch (ReflectiveOperationException reflectiveOperationException) {
			return ReflectionUtil.throwException(reflectiveOperationException);
		}
	}

	protected abstract Runnable register();

	protected abstract void removeDependent();

	protected final AriesJaxrsServiceRuntime ariesJaxrsServiceRuntime;
	protected final CachingServiceReference<Object> cachingServiceReference;
	protected final CxfJaxrsServiceRegistrator cxfJaxrsServiceRegistrator;

	private static boolean _isFilter(Object value) {
		if (!(value instanceof String filterString)) {
			return false;
		}

		try {
			FrameworkUtil.createFilter(filterString);

			return true;
		}
		catch (InvalidSyntaxException invalidSyntaxException) {
			if (_log.isDebugEnabled()) {
				_log.debug(invalidSyntaxException);
			}
		}

		return false;
	}

	private static String[] _toStrings(Object value) {
		if (value == null) {
			return new String[0];
		}

		if (value instanceof Collection<?> collection) {
			return ArrayUtil.toStringArray(collection);
		}

		if (value instanceof String[] strings) {
			return strings;
		}

		return new String[] {value.toString()};
	}

	private boolean _isSatisfied(String filterString) {
		try {
			Filter filter = FrameworkUtil.createFilter(
				StringUtil.replace(
					filterString, "(objectClass=", "(original.objectClass="));

			if (filter.match(_serviceReference) ||
				filter.matches(cxfJaxrsServiceRegistrator.getProperties())) {

				return true;
			}

			return false;
		}
		catch (InvalidSyntaxException invalidSyntaxException) {
			if (_log.isDebugEnabled()) {
				_log.debug(invalidSyntaxException);
			}
		}

		return true;
	}

	private void _unregister() {
		Runnable runnable = _runnableReference.getAndSet(null);

		if (runnable != null) {
			runnable.run();
		}
	}

	private static final Log _log = LogFactoryUtil.getLog(JAXRSBinding.class);

	private static final Constructor<?> _serviceTupleConstructor;

	static {
		try {
			_serviceTupleConstructor =
				ServiceTuple.class.getDeclaredConstructor(
					CachingServiceReference.class, ServiceObjects.class,
					Object.class);

			_serviceTupleConstructor.setAccessible(true);
		}
		catch (NoSuchMethodException noSuchMethodException) {
			throw new ExceptionInInitializerError(noSuchMethodException);
		}
	}

	private final BundleContext _bundleContext;
	private final AtomicInteger _openGatesCount = new AtomicInteger();
	private final List<OSGiResult> _osgiResults = new ArrayList<>();
	private final AtomicReference<Runnable> _runnableReference =
		new AtomicReference<>();
	private final ServiceReference<JaxrsServiceRuntime> _serviceReference;

}