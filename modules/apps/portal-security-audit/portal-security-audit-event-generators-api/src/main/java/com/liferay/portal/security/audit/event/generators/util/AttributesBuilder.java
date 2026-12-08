/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.security.audit.event.generators.util;

import com.liferay.petra.reflect.ReflectionUtil;
import com.liferay.petra.string.StringBundler;
import com.liferay.portal.kernel.log.Log;
import com.liferay.portal.kernel.log.LogFactoryUtil;
import com.liferay.portal.kernel.util.StringUtil;

import java.lang.reflect.Method;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * @author Brian Wing Shun Chan
 */
public class AttributesBuilder {

	public AttributesBuilder(Object newBean, Object oldBean) {
		_newBean = newBean;
		_oldBean = oldBean;
	}

	public void add(String name) {
		String newValue = String.valueOf(_getValue(_newBean, name));
		String oldValue = String.valueOf(_getValue(_oldBean, name));

		if (!Objects.equals(newValue, oldValue)) {
			Attribute attribute = new Attribute(name, newValue, oldValue);

			_attributes.add(attribute);
		}
	}

	public List<Attribute> getAttributes() {
		return _attributes;
	}

	private Object _getValue(Object bean, String name) {
		Class<?> clazz = bean.getClass();
		String suffix = StringUtil.upperCaseFirstLetter(name);

		Method method = ReflectionUtil.fetchMethod(clazz, "get" + suffix);

		if (method == null) {
			method = ReflectionUtil.fetchMethod(clazz, "is" + suffix);
		}

		if (method == null) {
			_log.error(
				StringBundler.concat(
					"Unable to find a getter for ", name, " in ",
					clazz.getName()));

			return null;
		}

		try {
			return method.invoke(bean);
		}
		catch (ReflectiveOperationException reflectiveOperationException) {
			_log.error(reflectiveOperationException);
		}

		return null;
	}

	private static final Log _log = LogFactoryUtil.getLog(
		AttributesBuilder.class);

	private final List<Attribute> _attributes = new ArrayList<>();
	private final Object _newBean;
	private final Object _oldBean;

}