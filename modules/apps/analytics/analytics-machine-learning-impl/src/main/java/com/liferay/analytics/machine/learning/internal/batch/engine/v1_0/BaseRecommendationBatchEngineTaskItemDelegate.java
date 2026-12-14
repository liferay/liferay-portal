/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.analytics.machine.learning.internal.batch.engine.v1_0;

import com.liferay.batch.engine.BaseBatchEngineTaskItemDelegate;
import com.liferay.batch.engine.pagination.Page;
import com.liferay.batch.engine.pagination.Pagination;
import com.liferay.portal.kernel.model.Company;
import com.liferay.portal.kernel.model.role.RoleConstants;
import com.liferay.portal.kernel.search.Sort;
import com.liferay.portal.kernel.search.filter.Filter;
import com.liferay.portal.kernel.security.auth.PrincipalException;
import com.liferay.portal.kernel.security.permission.ActionKeys;
import com.liferay.portal.kernel.security.permission.PermissionChecker;
import com.liferay.portal.kernel.security.permission.PermissionThreadLocal;
import com.liferay.portal.kernel.service.RoleLocalService;

import java.io.Serializable;

import java.util.Map;

import org.osgi.service.component.annotations.Reference;

/**
 * @author Adriano Interaminense
 */
public abstract class BaseRecommendationBatchEngineTaskItemDelegate<T>
	extends BaseBatchEngineTaskItemDelegate<T> {

	@Override
	public final T createItem(T item, Map<String, Serializable> parameters)
		throws Exception {

		_checkPermission();

		doCreateItem(item);

		return null;
	}

	@Override
	public final Page<T> read(
			Filter filter, Pagination pagination, Sort[] sorts,
			Map<String, Serializable> parameters, String search)
		throws Exception {

		return null;
	}

	protected abstract void doCreateItem(T item) throws Exception;

	@Reference
	protected RoleLocalService roleLocalService;

	private void _checkPermission() throws Exception {
		PermissionChecker permissionChecker =
			PermissionThreadLocal.getPermissionChecker();

		if (permissionChecker == null) {
			throw new PrincipalException(
				"Unable to create analytics content recommendations without " +
					"a permission checker");
		}

		long companyId = contextCompany.getCompanyId();

		if (permissionChecker.isCompanyAdmin(companyId) ||
			roleLocalService.hasUserRole(
				permissionChecker.getUserId(), companyId,
				RoleConstants.ANALYTICS_ADMINISTRATOR, true)) {

			return;
		}

		throw new PrincipalException.MustHavePermission(
			permissionChecker.getUserId(), Company.class.getName(), companyId,
			ActionKeys.UPDATE);
	}

}