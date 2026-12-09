/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.kernel.test.util;

import com.liferay.expando.kernel.service.ExpandoTableLocalServiceUtil;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.service.ClassNameLocalServiceUtil;

/**
 * @author Shuyang Zhou
 */
public class ExpandoTableTestUtil {

	public static void deleteTable(
			long companyId, String className, String name)
		throws PortalException {

		ExpandoTableLocalServiceUtil.deleteTable(
			companyId, ClassNameLocalServiceUtil.getClassNameId(className),
			name);
	}

	public static void deleteTables(long companyId, String className)
		throws PortalException {

		ExpandoTableLocalServiceUtil.deleteTables(
			companyId, ClassNameLocalServiceUtil.getClassNameId(className));
	}

}