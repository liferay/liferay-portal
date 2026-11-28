/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.design.library.web.internal.resource.type;

import com.liferay.depot.model.DepotEntry;
import com.liferay.design.library.resource.type.DesignLibraryResourceTypeContributor;
import com.liferay.design.library.resource.type.DesignLibraryResourceTypeContributorRegistry;
import com.liferay.osgi.service.tracker.collections.list.ServiceTrackerList;
import com.liferay.osgi.service.tracker.collections.list.ServiceTrackerListFactory;
import com.liferay.portal.kernel.security.permission.PermissionChecker;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import org.osgi.framework.BundleContext;
import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Deactivate;

/**
 * @author Lourdes Fernández Besada
 * @author Thiago Buarque
 */
@Component(service = DesignLibraryResourceTypeContributorRegistry.class)
public class DesignLibraryResourceTypeContributorRegistryImpl
	implements DesignLibraryResourceTypeContributorRegistry {

	@Override
	public List<DesignLibraryResourceTypeContributor>
		getDesignLibraryResourceTypeContributors(
			PermissionChecker permissionChecker, DepotEntry depotEntry) {

		List<DesignLibraryResourceTypeContributor>
			designLibraryResourceTypeContributors = new ArrayList<>();

		for (DesignLibraryResourceTypeContributor
				designLibraryResourceTypeContributor :
					_designLibraryResourceTypeContributors) {

			if (!designLibraryResourceTypeContributor.hasViewPermission(
					permissionChecker, depotEntry)) {

				continue;
			}

			designLibraryResourceTypeContributors.add(
				designLibraryResourceTypeContributor);
		}

		return designLibraryResourceTypeContributors;
	}

	@Activate
	protected void activate(BundleContext bundleContext) {
		_designLibraryResourceTypeContributors = ServiceTrackerListFactory.open(
			bundleContext, DesignLibraryResourceTypeContributor.class,
			Comparator.naturalOrder());
	}

	@Deactivate
	protected void deactivate() {
		_designLibraryResourceTypeContributors.close();
	}

	private ServiceTrackerList<DesignLibraryResourceTypeContributor>
		_designLibraryResourceTypeContributors;

}