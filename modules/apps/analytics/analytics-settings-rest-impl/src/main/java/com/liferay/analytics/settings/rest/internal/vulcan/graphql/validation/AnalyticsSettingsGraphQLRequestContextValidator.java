/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.analytics.settings.rest.internal.vulcan.graphql.validation;

import com.liferay.analytics.settings.rest.internal.security.permission.AnalyticsSettingsPermissionUtil;
import com.liferay.portal.kernel.security.permission.PermissionThreadLocal;
import com.liferay.portal.kernel.service.RoleLocalService;
import com.liferay.portal.vulcan.graphql.validation.GraphQLRequestContext;
import com.liferay.portal.vulcan.graphql.validation.GraphQLRequestContextValidator;

import jakarta.ws.rs.ForbiddenException;

import java.util.Objects;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Nilton Vieira
 */
@Component(service = GraphQLRequestContextValidator.class)
public class AnalyticsSettingsGraphQLRequestContextValidator
	implements GraphQLRequestContextValidator {

	@Override
	public void validate(GraphQLRequestContext graphQLRequestContext) {
		if (!Objects.equals(
				graphQLRequestContext.getApplicationName(),
				"Liferay.Analytyics.Settings.REST")) {

			return;
		}

		if (!AnalyticsSettingsPermissionUtil.hasPermission(
				PermissionThreadLocal.getPermissionChecker(),
				_roleLocalService)) {

			throw new ForbiddenException();
		}
	}

	@Reference
	private RoleLocalService _roleLocalService;

}