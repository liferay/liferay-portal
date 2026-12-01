/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.users.admin.web.internal.display.context;

import com.liferay.frontend.taglib.clay.servlet.taglib.util.CreationMenu;
import com.liferay.frontend.taglib.clay.servlet.taglib.util.DropdownItem;
import com.liferay.portal.kernel.dao.search.SearchContainer;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.portlet.LiferayPortletRequest;
import com.liferay.portal.kernel.portlet.LiferayPortletResponse;
import com.liferay.portal.kernel.util.ArrayUtil;
import com.liferay.users.admin.management.toolbar.FilterContributor;
import com.liferay.users.admin.management.toolbar.ServiceAccountCreationMenuContributor;

/**
 * @author Pei-Jung Lan
 */
public class ViewServiceAccountUsersManagementToolbarDisplayContext
	extends ViewFlatUsersManagementToolbarDisplayContext {

	public ViewServiceAccountUsersManagementToolbarDisplayContext(
		FilterContributor[] filterContributors,
		LiferayPortletRequest liferayPortletRequest,
		LiferayPortletResponse liferayPortletResponse,
		SearchContainer<User> searchContainer,
		ServiceAccountCreationMenuContributor[]
			serviceAccountCreationMenuContributors,
		boolean showDeleteButton, boolean showRestoreButton) {

		super(
			filterContributors, liferayPortletRequest, liferayPortletResponse,
			searchContainer, showDeleteButton, showRestoreButton);

		_serviceAccountCreationMenuContributors =
			serviceAccountCreationMenuContributors;
	}

	@Override
	public CreationMenu getCreationMenu() {
		if (_creationMenu != null) {
			return _creationMenu;
		}

		_creationMenu = new CreationMenu();

		if (ArrayUtil.isEmpty(_serviceAccountCreationMenuContributors)) {
			return _creationMenu;
		}

		for (ServiceAccountCreationMenuContributor
				serviceAccountCreationMenuContributor :
					_serviceAccountCreationMenuContributors) {

			for (DropdownItem dropdownItem :
					serviceAccountCreationMenuContributor.getDropdownItems(
						httpServletRequest)) {

				_creationMenu.addPrimaryDropdownItem(dropdownItem);
			}
		}

		return _creationMenu;
	}

	@Override
	public Boolean isShowCreationMenu() {
		CreationMenu creationMenu = getCreationMenu();

		return !creationMenu.isEmpty();
	}

	private CreationMenu _creationMenu;
	private final ServiceAccountCreationMenuContributor[]
		_serviceAccountCreationMenuContributors;

}