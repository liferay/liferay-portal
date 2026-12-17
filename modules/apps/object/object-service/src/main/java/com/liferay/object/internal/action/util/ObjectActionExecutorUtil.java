/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.object.internal.action.util;

import com.liferay.object.action.executor.ObjectActionExecutor;
import com.liferay.object.exception.ObjectActionExecutorKeyException;
import com.liferay.object.model.ObjectDefinition;
import com.liferay.object.scope.CompanyScoped;
import com.liferay.object.scope.ObjectDefinitionScoped;
import com.liferay.petra.string.StringBundler;

/**
 * @author Shuyang Zhou
 */
public class ObjectActionExecutorUtil {

	public static void validateObjectActionExecutor(
			ObjectActionExecutor objectActionExecutor,
			ObjectDefinition objectDefinition)
		throws ObjectActionExecutorKeyException {

		if (!objectActionExecutor.isEnabled(objectDefinition.getCompanyId()) ||
			((objectActionExecutor instanceof CompanyScoped companyScoped) &&
			 !companyScoped.isAllowedCompany(
				 objectDefinition.getCompanyId()))) {

			throw new ObjectActionExecutorKeyException(
				StringBundler.concat(
					"The object action executor key ",
					objectActionExecutor.getKey(),
					" is not allowed for company ",
					objectDefinition.getCompanyId()));
		}

		if ((objectActionExecutor instanceof
				ObjectDefinitionScoped objectDefinitionScoped) &&
			!objectDefinitionScoped.isAllowedObjectDefinition(
				objectDefinition.getName())) {

			throw new ObjectActionExecutorKeyException(
				StringBundler.concat(
					"The object action executor key ",
					objectActionExecutor.getKey(),
					" is not allowed for object definition ",
					objectDefinition.getName()));
		}
	}

}