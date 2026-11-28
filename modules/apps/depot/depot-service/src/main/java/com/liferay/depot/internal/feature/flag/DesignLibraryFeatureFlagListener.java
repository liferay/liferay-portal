/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.depot.internal.feature.flag;

import com.liferay.depot.internal.roles.DepotDesignLibraryRolesUtil;
import com.liferay.depot.security.permission.contributor.DepotRolePermissionsContributor;
import com.liferay.osgi.service.tracker.collections.list.ServiceTrackerList;
import com.liferay.osgi.service.tracker.collections.list.ServiceTrackerListFactory;
import com.liferay.petra.lang.SafeCloseable;
import com.liferay.portal.kernel.change.tracking.CTCollectionThreadLocal;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.feature.flag.FeatureFlagListener;
import com.liferay.portal.kernel.language.Language;
import com.liferay.portal.kernel.log.Log;
import com.liferay.portal.kernel.log.LogFactoryUtil;
import com.liferay.portal.kernel.service.ResourceLocalService;
import com.liferay.portal.kernel.service.ResourcePermissionLocalService;
import com.liferay.portal.kernel.service.RoleLocalService;
import com.liferay.portal.kernel.service.UserLocalService;

import org.osgi.framework.BundleContext;
import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Deactivate;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Gabriel Prates
 */
@Component(
	property = "feature.flag.key=LPD-57283", service = FeatureFlagListener.class
)
public class DesignLibraryFeatureFlagListener implements FeatureFlagListener {

	@Override
	public void onValue(
		long companyId, String featureFlagKey, boolean enabled) {

		if (!enabled) {
			return;
		}

		try (SafeCloseable safeCloseable =
				CTCollectionThreadLocal.setProductionModeWithSafeCloseable()) {

			DepotDesignLibraryRolesUtil.setUpDesignLibraryRoles(
				companyId, _language, _resourceLocalService,
				_resourcePermissionLocalService, _roleLocalService,
				_userLocalService);

			DepotDesignLibraryRolesUtil.setUpResourcePermissions(
				companyId, _depotRolePermissionsContributors,
				_resourcePermissionLocalService, _roleLocalService);
		}
		catch (PortalException portalException) {
			_log.error(portalException);
		}
	}

	@Activate
	protected void activate(BundleContext bundleContext) {
		_depotRolePermissionsContributors = ServiceTrackerListFactory.open(
			bundleContext, DepotRolePermissionsContributor.class);
	}

	@Deactivate
	protected void deactivate() {
		_depotRolePermissionsContributors.close();
	}

	private static final Log _log = LogFactoryUtil.getLog(
		DesignLibraryFeatureFlagListener.class);

	private ServiceTrackerList<DepotRolePermissionsContributor>
		_depotRolePermissionsContributors;

	@Reference
	private Language _language;

	@Reference
	private ResourceLocalService _resourceLocalService;

	@Reference
	private ResourcePermissionLocalService _resourcePermissionLocalService;

	@Reference
	private RoleLocalService _roleLocalService;

	@Reference
	private UserLocalService _userLocalService;

}