/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.headless.admin.list.type.internal.jaxrs.exception.mapper;

import com.liferay.list.type.exception.ListTypeEntryPriorityException;
import com.liferay.portal.vulcan.jaxrs.exception.mapper.BaseExceptionMapper;
import com.liferay.portal.vulcan.jaxrs.exception.mapper.Problem;

import jakarta.ws.rs.ext.ExceptionMapper;

import org.osgi.service.component.annotations.Component;

/**
 * @author Gabriel Albuquerque
 */
@Component(
	property = {
		"osgi.jaxrs.application.select=(osgi.jaxrs.name=Liferay.Headless.Admin.List.Type)",
		"osgi.jaxrs.extension=true",
		"osgi.jaxrs.name=Liferay.Headless.Admin.List.Type.ListTypeEntryPriorityExceptionMapper"
	},
	service = ExceptionMapper.class
)
public class ListTypeEntryPriorityExceptionMapper
	extends BaseExceptionMapper<ListTypeEntryPriorityException> {

	@Override
	protected Problem getProblem(
		ListTypeEntryPriorityException listTypeEntryPriorityException) {

		return new Problem(listTypeEntryPriorityException);
	}

}