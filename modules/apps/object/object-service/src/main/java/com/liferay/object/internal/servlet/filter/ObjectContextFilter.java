/**
 * SPDX-FileCopyrightText: (c) 2024 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.object.internal.servlet.filter;

import com.liferay.object.util.HttpServletRequestThreadLocal;
import com.liferay.portal.kernel.servlet.BaseFilter;

import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.osgi.service.component.annotations.Component;

/**
 * @author Pedro Tavares
 */
@Component(
	property = {
		"servlet-context-name=", "servlet-filter-name=Object Context Filter",
		"url-pattern=/c/cms/*", "url-pattern=/c/portal/edit_info_item",
		"url-pattern=/o/c/*", "url-pattern=/o/cmp/*"
	},
	service = Filter.class
)
public class ObjectContextFilter extends BaseFilter {

	@Override
	protected void processFilter(
			HttpServletRequest httpServletRequest,
			HttpServletResponse httpServletResponse, FilterChain filterChain)
		throws Exception {

		HttpServletRequestThreadLocal.setHttpServletRequest(httpServletRequest);

		try {
			filterChain.doFilter(httpServletRequest, httpServletResponse);
		}
		finally {
			HttpServletRequestThreadLocal.setHttpServletRequest(null);
		}
	}

}