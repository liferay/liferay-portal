/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.object.internal.scope.util;

import com.liferay.object.scope.CompanyScoped;
import com.liferay.object.scope.ObjectDefinitionScoped;

/**
 * @author Shuyang Zhou
 */
public class ScopeUtil {

	public static boolean isAllowed(
		long companyId, Object object, String objectDefinitionName) {

		if ((object instanceof CompanyScoped companyScoped) &&
			!companyScoped.isAllowedCompany(companyId)) {

			return false;
		}

		if ((object instanceof ObjectDefinitionScoped objectDefinitionScoped) &&
			!objectDefinitionScoped.isAllowedObjectDefinition(
				objectDefinitionName)) {

			return false;
		}

		return true;
	}

}