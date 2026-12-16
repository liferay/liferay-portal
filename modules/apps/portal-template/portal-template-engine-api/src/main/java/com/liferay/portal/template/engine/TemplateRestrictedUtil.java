/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.template.engine;

import com.liferay.petra.reflect.AnnotationLocator;
import com.liferay.portal.kernel.model.BaseModel;
import com.liferay.portal.kernel.template.TemplateRestricted;
import com.liferay.portal.kernel.util.StringUtil;

import java.lang.reflect.Method;

import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

/**
 * @author Tina Tian
 */
public class TemplateRestrictedUtil {

	public static Set<String> getRestrictedMethodNames(
		Class<?> clazz, Set<String> restrictedMethodNames) {

		Set<String> methodNames = _classValue.get(clazz);

		if ((methodNames == null) || (restrictedMethodNames == null)) {
			return methodNames;
		}

		if (methodNames.isEmpty()) {
			return restrictedMethodNames;
		}

		methodNames = new HashSet<>(methodNames);

		methodNames.addAll(restrictedMethodNames);

		return methodNames;
	}

	public static boolean isRestricted(Class<?> clazz) {
		if (_classValue.get(clazz) == null) {
			return true;
		}

		return false;
	}

	private static Set<String> _getExposedMethodNames(Class<?> clazz) {
		Set<String> exposedMethodNames = new HashSet<>();

		for (Method method : Object.class.getMethods()) {
			exposedMethodNames.add(method.getName());
		}

		while (clazz != null) {
			for (Class<?> interfaceClass : clazz.getInterfaces()) {
				for (Method method : interfaceClass.getMethods()) {
					exposedMethodNames.add(method.getName());
				}
			}

			clazz = clazz.getSuperclass();
		}

		return exposedMethodNames;
	}

	private static final ClassValue<Set<String>> _classValue =
		new ClassValue<>() {

			@Override
			protected Set<String> computeValue(Class<?> clazz) {
				TemplateRestricted templateRestricted =
					AnnotationLocator.locate(clazz, TemplateRestricted.class);

				if (templateRestricted != null) {
					return null;
				}

				Set<String> exposedMethodNames = null;

				if (BaseModel.class.isAssignableFrom(clazz) &&
					!clazz.isInterface()) {

					exposedMethodNames = _getExposedMethodNames(clazz);
				}

				Set<String> methodNames = new HashSet<>();

				for (Method method : clazz.getMethods()) {
					templateRestricted = AnnotationLocator.locate(
						method, clazz, TemplateRestricted.class);

					if ((templateRestricted == null) &&
						((exposedMethodNames == null) ||
						 exposedMethodNames.contains(method.getName()))) {

						continue;
					}

					methodNames.add(StringUtil.toLowerCase(method.getName()));
				}

				if (methodNames.isEmpty()) {
					return Collections.emptySet();
				}

				return Collections.unmodifiableSet(methodNames);
			}

		};

}