/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.saml.opensaml.integration.internal.util;

import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.log.Log;
import com.liferay.portal.kernel.log.LogFactoryUtil;
import com.liferay.portal.kernel.model.User;

import java.util.Map;
import java.util.Objects;
import java.util.function.Function;

/**
 * @author Shuyang Zhou
 */
public class SamlUserAttributeUtil {

	public static String getAttributeValue(User user, String attributeName) {
		if (attributeName.equals("fullName")) {
			return user.getFullName();
		}

		Map<String, Function<User, Object>> attributeGetterFunctions =
			user.getAttributeGetterFunctions();

		Function<User, Object> attributeGetterFunction =
			attributeGetterFunctions.get(attributeName);

		if (attributeGetterFunction == null) {
			_log.error("Unsupported user attribute " + attributeName);

			return null;
		}

		return Objects.toString(
			attributeGetterFunction.apply(user), StringPool.BLANK);
	}

	private static final Log _log = LogFactoryUtil.getLog(
		SamlUserAttributeUtil.class);

}