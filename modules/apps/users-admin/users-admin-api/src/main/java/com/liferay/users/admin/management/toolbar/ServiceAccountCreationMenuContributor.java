/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.users.admin.management.toolbar;

import com.liferay.frontend.taglib.clay.servlet.taglib.util.DropdownItem;

import jakarta.servlet.http.HttpServletRequest;

import java.util.List;

/**
 * @author Stefano Motta
 */
public interface ServiceAccountCreationMenuContributor {

	public List<DropdownItem> getDropdownItems(
		HttpServletRequest httpServletRequest);

}