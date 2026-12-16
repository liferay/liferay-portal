/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.commerce.catalog.web.internal.frontend.taglib.servlet.taglib;

import com.liferay.commerce.product.model.CommerceCatalog;
import com.liferay.frontend.taglib.servlet.taglib.ScreenNavigationEntry;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.servlet.RequestDispatcherUtil;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

import org.osgi.service.component.annotations.Component;

/**
 * @author Pedro Victor Silvestre
 */
@Component(
	property = "screen.navigation.entry.order:Integer=10",
	service = ScreenNavigationEntry.class
)
public class CommerceCatalogAccountGroupsScreenNavigationEntry
	extends CommerceCatalogAccountGroupsScreenNavigationCategory
	implements ScreenNavigationEntry<CommerceCatalog> {

	@Override
	public boolean isVisible(User user, CommerceCatalog commerceCatalog) {
		return false;
	}

	@Override
	public void render(
			HttpServletRequest httpServletRequest,
			HttpServletResponse httpServletResponse)
		throws IOException {

		RequestDispatcherUtil.include(
			httpServletRequest, httpServletResponse,
			"/commerce_catalog/account_groups.jsp");
	}

}