/**
 * SPDX-FileCopyrightText: (c) 2025 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.vulcan.internal.fields;

import com.fasterxml.jackson.databind.ObjectMapper;

import com.liferay.osgi.service.tracker.collections.list.ServiceTrackerList;
import com.liferay.osgi.service.tracker.collections.list.ServiceTrackerListFactory;
import com.liferay.petra.lang.HashUtil;
import com.liferay.petra.lang.SafeCloseable;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.log.Log;
import com.liferay.portal.kernel.log.LogFactoryUtil;
import com.liferay.portal.kernel.security.auth.CompanyThreadLocal;
import com.liferay.portal.kernel.util.ListUtil;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.vulcan.fields.NestedField;
import com.liferay.portal.vulcan.fields.NestedFieldId;
import com.liferay.portal.vulcan.fields.NestedFieldsContext;
import com.liferay.portal.vulcan.fields.NestedFieldsContextThreadLocal;
import com.liferay.portal.vulcan.internal.feature.flag.FeatureFlagUtil;
import com.liferay.portal.vulcan.internal.jaxrs.context.ContextDataInjector;
import com.liferay.portal.vulcan.pagination.Page;

import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.MultivaluedMap;

import java.lang.annotation.Annotation;
import java.lang.reflect.Array;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Parameter;

import java.util.AbstractMap;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import org.osgi.framework.Bundle;
import org.osgi.framework.BundleContext;
import org.osgi.framework.FrameworkUtil;
import org.osgi.framework.ServiceObjects;
import org.osgi.framework.ServiceReference;
import org.osgi.util.tracker.ServiceTrackerCustomizer;

/**
 * @author Alejandro Tardín
 * @author Ivica Cardic
 */
public class NestedFieldsSetterUtil {

	public static void setNestedFields(
			Object item, ContextDataInjector contextDataInjector)
		throws Exception {

		setNestedFields(
			item,
			(fieldName, nestedFieldsContext, resource) ->
				() -> contextDataInjector);
	}

	public static void setNestedFields(
			Object item,
			NestedFieldsSetterCustomizer nestedFieldsSetterCustomizer)
		throws Exception {

		NestedFieldsContext nestedFieldsContext =
			NestedFieldsContextThreadLocal.getNestedFieldsContext();

		if ((nestedFieldsContext == null) ||
			(nestedFieldsContext.getCurrentDepth() >=
				nestedFieldsContext.getDepth()) ||
			ListUtil.isEmpty(nestedFieldsContext.getNestedFields())) {

			return;
		}

		List<Object> items = _getItems(item);

		for (String nestedField : nestedFieldsContext.getNestedFields()) {
			_setFieldValues(
				items, nestedField, nestedFieldsContext,
				nestedFieldsSetterCustomizer, Collections.emptyMap());
		}
	}

	public interface NestedFieldsSetterCustomizer {

		public NestedFieldsSetterSafeCloseable
				getNestedFieldsSetterSafeCloseable(
					String fieldName, NestedFieldsContext nestedFieldsContext,
					Object resource)
			throws Exception;

	}

	public interface NestedFieldsSetterSafeCloseable extends SafeCloseable {

		@Override
		public default void close() {
		}

		public ContextDataInjector getContextDataInjector() throws Exception;

	}

	private static Object _adaptToFieldType(Class<?> fieldType, Object value) {
		if (value instanceof Page) {
			Page<?> page = (Page)value;

			value = page.getItems();
		}

		if (fieldType.isArray() && (value instanceof Collection)) {
			Collection<Object> collection = (Collection)value;

			value = Array.newInstance(
				fieldType.getComponentType(), collection.size());

			int i = 0;

			for (Object object : collection) {
				Array.set(value, i++, object);
			}
		}

		return value;
	}

	private static <A extends Annotation> A _getAnnotation(
		Class<A> annotationClass, Parameter parameter,
		Parameter[] parentParameters, int i) {

		A annotation = parameter.getAnnotation(annotationClass);

		if ((annotation == null) && (parentParameters != null)) {
			return parentParameters[i].getAnnotation(annotationClass);
		}

		return annotation;
	}

	private static Field _getField(Class<?> entityClass, String fieldName) {
		Class<?> clazz = entityClass;

		while ((clazz != null) && (clazz != Object.class)) {
			for (Field field : clazz.getDeclaredFields()) {
				if (Objects.equals(field.getName(), fieldName) ||
					Objects.equals(field.getName(), "_" + fieldName)) {

					return field;
				}
			}

			clazz = clazz.getSuperclass();
		}

		return null;
	}

	private static List<Object> _getItems(Object entity) {
		List<Object> items = new ArrayList<>();

		if (entity instanceof Collection) {
			items.addAll((Collection)entity);
		}
		else if (entity instanceof Page) {
			Page<?> page = (Page)entity;

			items.addAll(page.getItems());
		}
		else if (_isArray(entity)) {
			Collections.addAll(items, (Object[])entity);
		}
		else {
			items.add(entity);
		}

		return items;
	}

	private static NestedFieldGetter _getNestedFieldGetter(
		String fieldName, Class<?> itemClass,
		NestedFieldsContext nestedFieldsContext) {

		List<Class<?>> parentClasses = ListUtil.fromArray(Void.class);

		Class<?> clazz = itemClass;

		while ((clazz != null) && (clazz != Object.class)) {
			parentClasses.add(clazz);

			clazz = clazz.getSuperclass();
		}

		for (Class<?> parentClass : parentClasses) {
			FactoryKey factoryKey = new FactoryKey(
				fieldName, parentClass,
				nestedFieldsContext.getResourceVersion());

			for (Map<FactoryKey, NestedFieldGetter> nestedFieldGetters :
					_serviceTrackerList) {

				NestedFieldGetter nestedFieldGetter = nestedFieldGetters.get(
					factoryKey);

				if (nestedFieldGetter != null) {
					return nestedFieldGetter;
				}
			}
		}

		return null;
	}

	private static boolean _isArray(Object object) {
		Class<?> objectClass = object.getClass();

		return objectClass.isArray();
	}

	private static void _setFieldValues(
			List<Object> items, String nestedField,
			NestedFieldsContext nestedFieldsContext,
			NestedFieldsSetterCustomizer nestedFieldsSetterCustomizer,
			Map<String, Object> parentPathParameters)
		throws Exception {

		String childNestedField = null;

		int index = nestedField.indexOf(".");

		if (index != -1) {
			childNestedField = nestedField.substring(index + 1);

			nestedField = nestedField.substring(0, index);
		}

		for (Object item : items) {
			Class<?> itemClass = item.getClass();

			Field field = _getField(itemClass, nestedField);

			if (field == null) {
				continue;
			}

			field.setAccessible(true);

			NestedFieldGetter nestedFieldGetter = _getNestedFieldGetter(
				nestedField, itemClass, nestedFieldsContext);

			if (nestedFieldGetter == null) {
				continue;
			}

			NestedFieldValue nestedFieldValue = nestedFieldGetter.getValue(
				nestedField, item, nestedFieldsContext,
				nestedFieldsSetterCustomizer, parentPathParameters);

			Object value = _adaptToFieldType(
				field.getType(), nestedFieldValue.getValue());

			field.set(item, value);

			if ((childNestedField == null) || (value == null)) {
				continue;
			}

			_setFieldValues(
				_getItems(value), childNestedField, nestedFieldsContext,
				nestedFieldsSetterCustomizer,
				nestedFieldValue.getPathParameters());
		}
	}

	private static final Log _log = LogFactoryUtil.getLog(
		NestedFieldsSetterUtil.class);

	private static final ServiceTrackerList<Map<FactoryKey, NestedFieldGetter>>
		_serviceTrackerList;

	private static class FactoryKey {

		@Override
		public boolean equals(Object object) {
			FactoryKey factoryKey = (FactoryKey)object;

			if (Objects.equals(factoryKey._nestedFieldName, _nestedFieldName) &&
				Objects.equals(factoryKey._parentClass, _parentClass) &&
				Objects.equals(factoryKey._resourceVersion, _resourceVersion)) {

				return true;
			}

			return false;
		}

		@Override
		public int hashCode() {
			int hashCode = HashUtil.hash(0, _nestedFieldName);

			hashCode = HashUtil.hash(hashCode, _parentClass);
			hashCode = HashUtil.hash(hashCode, _resourceVersion);

			return hashCode;
		}

		private FactoryKey(
			String nestedFieldName, Class<?> parentClass,
			String resourceVersion) {

			_nestedFieldName = nestedFieldName;
			_parentClass = parentClass;
			_resourceVersion = resourceVersion;
		}

		private final String _nestedFieldName;
		private final Class<?> _parentClass;
		private final String _resourceVersion;

	}

	private static class NestedFieldServiceTrackerCustomizer
		implements ServiceTrackerCustomizer
			<Object, Map<FactoryKey, NestedFieldGetter>> {

		@Override
		public Map<FactoryKey, NestedFieldGetter> addingService(
			ServiceReference<Object> serviceReference) {

			Map<FactoryKey, NestedFieldGetter> nestedFieldGetters =
				new HashMap<>();

			Object resource = _bundleContext.getService(serviceReference);

			Class<?> resourceClass = resource.getClass();

			for (Method resourceMethod : resourceClass.getDeclaredMethods()) {
				NestedField nestedField = resourceMethod.getAnnotation(
					NestedField.class);

				if (nestedField == null) {
					continue;
				}

				Class<?> parentClass = nestedField.parentClass();

				FactoryKey factoryKey = new FactoryKey(
					nestedField.value(), parentClass,
					_getAPIVersion(resourceClass.getSuperclass()));

				Map.Entry<String, Class<?>>[]
					resourceMethodArgumentNameTypeEntries =
						_getResourceMethodArgumentNameTypeEntries(
							resourceClass, resourceMethod);
				String[] resourceMethodPathParameterNames =
					_getResourceMethodPathParameterNames(
						resourceClass, resourceMethod);

				ServiceObjects<Object> serviceObjects =
					_bundleContext.getServiceObjects(serviceReference);

				nestedFieldGetters.put(
					factoryKey,
					(fieldName, item, nestedFieldsContext,
					 nestedFieldsSetterCustomizer, parentPathParameters) ->
						_getNestedFieldValue(
							fieldName, item, nestedFieldsContext,
							nestedFieldsSetterCustomizer, parentPathParameters,
							resourceMethod,
							resourceMethodArgumentNameTypeEntries,
							resourceMethodPathParameterNames, serviceObjects));
			}

			if (nestedFieldGetters.isEmpty()) {
				_bundleContext.ungetService(serviceReference);

				return null;
			}

			return nestedFieldGetters;
		}

		@Override
		public void modifiedService(
			ServiceReference<Object> serviceReference,
			Map<FactoryKey, NestedFieldGetter> nestedFieldGetters) {
		}

		@Override
		public void removedService(
			ServiceReference<Object> serviceReference,
			Map<FactoryKey, NestedFieldGetter> nestedFieldGetters) {

			_bundleContext.ungetService(serviceReference);
		}

		private NestedFieldServiceTrackerCustomizer(
			BundleContext bundleContext) {

			_bundleContext = bundleContext;
		}

		private Object _convert(Class<?> type, Object value) {
			if (value == null) {
				return null;
			}

			return _objectMapper.convertValue(value, type);
		}

		private String _getAPIVersion(Class<?> resourceBaseClass) {
			Annotation[] annotations = resourceBaseClass.getAnnotations();

			for (Annotation annotation : annotations) {
				if (annotation instanceof Path) {
					Path path = (Path)annotation;

					String resourceVersion = path.value();

					return resourceVersion.substring(1);
				}
			}

			return null;
		}

		private Object _getMethodArgumentValueFromItem(
				Object item,
				Map.Entry<String, Class<?>> resourceMethodArgumentNameTypeEntry)
			throws Exception {

			String argumentName = resourceMethodArgumentNameTypeEntry.getKey();

			String methodName =
				"get" + StringUtil.upperCaseFirstLetter(argumentName);

			List<Class<?>> itemClasses = new ArrayList<>();

			Class<?> itemClass = item.getClass();

			itemClasses.add(itemClass);

			itemClasses.add(itemClass.getSuperclass());

			for (Class<?> curItemClass : itemClasses) {
				for (Method method : curItemClass.getMethods()) {
					if (StringUtil.equals(method.getName(), methodName) &&
						Objects.equals(
							method.getReturnType(),
							resourceMethodArgumentNameTypeEntry.getValue()) &&
						(method.getParameterCount() == 0)) {

						return method.invoke(item);
					}
				}
			}

			return null;
		}

		private Object _getMethodArgumentValueFromRequest(
			ContextDataInjector contextDataInjector, String fieldName,
			NestedFieldsContext nestedFieldsContext,
			Map<String, Object> parentPathParameters,
			Map.Entry<String, Class<?>> resourceMethodArgumentNameTypeEntry) {

			Object argumentValue = null;

			Class<?> resourceMethodArgumentType =
				resourceMethodArgumentNameTypeEntry.getValue();

			Object context = contextDataInjector.getValue(
				resourceMethodArgumentType);

			if (context != null) {
				argumentValue = context;
			}
			else if (parentPathParameters.containsKey(
						resourceMethodArgumentNameTypeEntry.getKey())) {

				argumentValue = _convert(
					resourceMethodArgumentType,
					parentPathParameters.get(
						resourceMethodArgumentNameTypeEntry.getKey()));
			}
			else {
				MultivaluedMap<String, String> pathParameters =
					nestedFieldsContext.getPathParameters();

				argumentValue = _convert(
					resourceMethodArgumentType,
					pathParameters.getFirst(
						resourceMethodArgumentNameTypeEntry.getKey()));

				if (argumentValue == null) {
					MultivaluedMap<String, String> queryParameters =
						nestedFieldsContext.getQueryParameters();

					argumentValue = _convert(
						resourceMethodArgumentType,
						queryParameters.getFirst(
							fieldName + StringPool.PERIOD +
								resourceMethodArgumentNameTypeEntry.getKey()));
				}
			}

			return argumentValue;
		}

		private Object[] _getMethodArguments(
				ContextDataInjector contextDataInjector, String fieldName,
				Object item, NestedFieldsContext nestedFieldsContext,
				Map<String, Object> parentPathParameters, Method resourceMethod,
				Map.Entry<String, Class<?>>[]
					resourceMethodArgumentNameTypeEntries)
			throws Exception {

			Object[] arguments = new Object[resourceMethod.getParameterCount()];

			for (int i = 0; i < resourceMethod.getParameterCount(); i++) {
				if (resourceMethodArgumentNameTypeEntries[i] == null) {
					continue;
				}

				arguments[i] = _getMethodArgumentValueFromItem(
					item, resourceMethodArgumentNameTypeEntries[i]);

				if (arguments[i] != null) {
					continue;
				}

				arguments[i] = _getMethodArgumentValueFromRequest(
					contextDataInjector, fieldName, nestedFieldsContext,
					parentPathParameters,
					resourceMethodArgumentNameTypeEntries[i]);
			}

			return arguments;
		}

		private NestedFieldValue _getNestedFieldValue(
				String fieldName, Object item,
				NestedFieldsContext nestedFieldsContext,
				NestedFieldsSetterCustomizer nestedFieldsSetterCustomizer,
				Map<String, Object> parentPathParameters, Method resourceMethod,
				Map.Entry<String, Class<?>>[]
					resourceMethodArgumentNameTypeEntries,
				String[] resourceMethodPathParameterNames,
				ServiceObjects<Object> serviceObjects)
			throws Exception {

			if (!FeatureFlagUtil.isEnabled(
					CompanyThreadLocal.getCompanyId(), resourceMethod)) {

				return new NestedFieldValue(parentPathParameters, null);
			}

			Object resource = serviceObjects.getService();

			try (NestedFieldsSetterSafeCloseable
					nestedFieldsSetterSafeCloseable =
						nestedFieldsSetterCustomizer.
							getNestedFieldsSetterSafeCloseable(
								fieldName, nestedFieldsContext, resource)) {

				ContextDataInjector contextDataInjector =
					nestedFieldsSetterSafeCloseable.getContextDataInjector();

				contextDataInjector.inject(resource);

				Object[] arguments = _getMethodArguments(
					contextDataInjector, fieldName, item, nestedFieldsContext,
					parentPathParameters, resourceMethod,
					resourceMethodArgumentNameTypeEntries);

				Map<String, Object> childPathParameters = new HashMap<>(
					parentPathParameters);

				for (int i = 0; i < arguments.length; i++) {
					if ((resourceMethodPathParameterNames[i] == null) ||
						(arguments[i] == null)) {

						continue;
					}

					childPathParameters.put(
						resourceMethodPathParameterNames[i], arguments[i]);
				}

				return new NestedFieldValue(
					childPathParameters,
					resourceMethod.invoke(resource, arguments));
			}
			finally {
				serviceObjects.ungetService(resource);
			}
		}

		private Parameter[] _getParentParameters(
			Class<?> resourceClass, Method resourceMethod) {

			try {
				Class<?> parentResourceClass = resourceClass.getSuperclass();

				Method parentResourceMethod = parentResourceClass.getMethod(
					resourceMethod.getName(),
					resourceMethod.getParameterTypes());

				return parentResourceMethod.getParameters();
			}
			catch (NoSuchMethodException noSuchMethodException) {
				if (_log.isDebugEnabled()) {
					_log.debug(noSuchMethodException);
				}
			}

			return null;
		}

		private Map.Entry<String, Class<?>>[]
			_getResourceMethodArgumentNameTypeEntries(
				Class<?> resourceClass, Method resourceMethod) {

			Parameter[] resourceMethodParameters =
				resourceMethod.getParameters();

			Map.Entry<String, Class<?>>[]
				resourceMethodArgumentNameTypeEntries =
					new Map.Entry[resourceMethodParameters.length];

			Parameter[] parentParameters = _getParentParameters(
				resourceClass, resourceMethod);

			for (int i = 0; i < resourceMethodParameters.length; i++) {
				Parameter parameter = resourceMethodParameters[i];

				NestedFieldId nestedFieldId = _getAnnotation(
					NestedFieldId.class, parameter, parentParameters, i);

				Class<?> parameterType = parameter.getType();

				if (nestedFieldId == null) {
					Context context = _getAnnotation(
						Context.class, parameter, parentParameters, i);

					if (context != null) {
						resourceMethodArgumentNameTypeEntries[i] =
							new AbstractMap.SimpleImmutableEntry<>(
								parameter.getName(), parameterType);
					}

					PathParam pathParam = _getAnnotation(
						PathParam.class, parameter, parentParameters, i);

					if (pathParam != null) {
						resourceMethodArgumentNameTypeEntries[i] =
							new AbstractMap.SimpleImmutableEntry<>(
								pathParam.value(), parameterType);
					}

					QueryParam queryParam = _getAnnotation(
						QueryParam.class, parameter, parentParameters, i);

					if (queryParam != null) {
						resourceMethodArgumentNameTypeEntries[i] =
							new AbstractMap.SimpleImmutableEntry<>(
								queryParam.value(), parameterType);
					}
				}
				else {
					resourceMethodArgumentNameTypeEntries[i] =
						new AbstractMap.SimpleImmutableEntry<>(
							nestedFieldId.value(), parameterType);
				}
			}

			return resourceMethodArgumentNameTypeEntries;
		}

		private String[] _getResourceMethodPathParameterNames(
			Class<?> resourceClass, Method resourceMethod) {

			Parameter[] resourceMethodParameters =
				resourceMethod.getParameters();

			String[] resourceMethodPathParameterNames =
				new String[resourceMethodParameters.length];

			Parameter[] parentParameters = _getParentParameters(
				resourceClass, resourceMethod);

			for (int i = 0; i < resourceMethodParameters.length; i++) {
				PathParam pathParam = _getAnnotation(
					PathParam.class, resourceMethodParameters[i],
					parentParameters, i);

				if (pathParam == null) {
					continue;
				}

				resourceMethodPathParameterNames[i] = pathParam.value();
			}

			return resourceMethodPathParameterNames;
		}

		private static final ObjectMapper _objectMapper = new ObjectMapper();

		private final BundleContext _bundleContext;

	}

	private static class NestedFieldValue {

		public Map<String, Object> getPathParameters() {
			return _pathParameters;
		}

		public Object getValue() {
			return _value;
		}

		private NestedFieldValue(
			Map<String, Object> pathParameters, Object value) {

			_pathParameters = pathParameters;
			_value = value;
		}

		private final Map<String, Object> _pathParameters;
		private final Object _value;

	}

	static {
		Bundle bundle = FrameworkUtil.getBundle(NestedFieldsSetterUtil.class);

		BundleContext bundleContext = bundle.getBundleContext();

		_serviceTrackerList = ServiceTrackerListFactory.open(
			bundleContext, null, "(nested.field.support=true)",
			new NestedFieldServiceTrackerCustomizer(bundleContext));
	}

	private interface NestedFieldGetter {

		public NestedFieldValue getValue(
				String fieldName, Object item,
				NestedFieldsContext nestedFieldsContext,
				NestedFieldsSetterCustomizer nestedFieldsSetterCustomizer,
				Map<String, Object> parentPathParameters)
			throws Exception;

	}

}