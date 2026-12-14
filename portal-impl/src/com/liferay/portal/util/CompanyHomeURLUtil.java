/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.util;

import com.liferay.petra.string.CharPool;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.util.HttpComponentsUtil;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.kernel.util.Validator;

/**
 * @author Mariano Álvaro Sáiz
 */
public class CompanyHomeURLUtil {

	public static boolean isValidHomeURL(String homeURL) {
		if (Validator.isNull(homeURL)) {
			return true;
		}

		String path = HttpComponentsUtil.decodePath(homeURL);

		if (!homeURL.startsWith(StringPool.SLASH) || Validator.isNull(path) ||
			(path.indexOf(CharPool.BACK_SLASH) != -1) ||
			(path.indexOf(CharPool.SEMICOLON) != -1)) {

			return false;
		}

		for (String segment : StringUtil.split(path, CharPool.SLASH)) {
			if (segment.equals(StringPool.DOUBLE_PERIOD) ||
				StringUtil.equalsIgnoreCase(segment, "META-INF") ||
				StringUtil.equalsIgnoreCase(segment, "WEB-INF")) {

				return false;
			}
		}

		return true;
	}

}