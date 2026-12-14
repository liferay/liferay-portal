/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.frontend.taglib.form.navigator;

import com.liferay.portal.kernel.servlet.RequestDispatcherUtil;
import com.liferay.portal.kernel.servlet.ServletContextUtil;

import jakarta.servlet.ServletContext;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/**
 * @author Julio Camarero
 */
public abstract class BaseJSPFormNavigatorEntry<T>
	extends BaseFormNavigatorEntry<T> implements FormNavigatorEntry<T> {

	@Override
	public ServletContext getServletContext() {
		return ServletContextUtil.getServletContext(getClass());
	}

	@Override
	public void include(
			HttpServletRequest httpServletRequest,
			HttpServletResponse httpServletResponse)
		throws IOException {

		ServletContext servletContext = getServletContext();

		if (servletContext == null) {
			servletContext = getServletContext(httpServletRequest);
		}

		RequestDispatcherUtil.include(
			httpServletRequest, httpServletResponse, getJspPath(),
			servletContext);
	}

	protected abstract String getJspPath();

	protected ServletContext getServletContext(
		HttpServletRequest httpServletRequest) {

		return ServletContextUtil.getServletContext(httpServletRequest);
	}

}