/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.depot.util;

import com.liferay.depot.group.provider.SiteConnectedGroupGroupProvider;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.module.service.Snapshot;

/**
 * @author Adolfo Pérez
 */
public class SiteConnectedGroupGroupProviderUtil {

	public static long[] getAncestorSiteAndDepotGroupIds(long groupId)
		throws PortalException {

		SiteConnectedGroupGroupProvider siteConnectedGroupGroupProvider =
			_siteConnectedGroupGroupProviderSnapshot.get();

		return siteConnectedGroupGroupProvider.getAncestorSiteAndDepotGroupIds(
			groupId);
	}

	public static long[] getAncestorSiteAndDepotGroupIds(
			long groupId, boolean ddmStructuresAvailable)
		throws PortalException {

		SiteConnectedGroupGroupProvider siteConnectedGroupGroupProvider =
			_siteConnectedGroupGroupProviderSnapshot.get();

		return siteConnectedGroupGroupProvider.getAncestorSiteAndDepotGroupIds(
			groupId, ddmStructuresAvailable);
	}

	public static long[] getCurrentAndAncestorSiteAndDepotGroupIds(long groupId)
		throws PortalException {

		SiteConnectedGroupGroupProvider siteConnectedGroupGroupProvider =
			_siteConnectedGroupGroupProviderSnapshot.get();

		return siteConnectedGroupGroupProvider.
			getCurrentAndAncestorSiteAndDepotGroupIds(groupId);
	}

	public static long[] getCurrentAndAncestorSiteAndDepotGroupIds(
			long groupId, boolean checkContentSharingWithChildrenEnabled)
		throws PortalException {

		SiteConnectedGroupGroupProvider siteConnectedGroupGroupProvider =
			_siteConnectedGroupGroupProviderSnapshot.get();

		return siteConnectedGroupGroupProvider.
			getCurrentAndAncestorSiteAndDepotGroupIds(
				groupId, checkContentSharingWithChildrenEnabled);
	}

	public static long[] getCurrentAndAncestorSiteAndDepotGroupIds(
			long groupId, boolean checkContentSharingWithChildrenEnabled,
			boolean ddmStructuresAvailable)
		throws PortalException {

		SiteConnectedGroupGroupProvider siteConnectedGroupGroupProvider =
			_siteConnectedGroupGroupProviderSnapshot.get();

		return siteConnectedGroupGroupProvider.
			getCurrentAndAncestorSiteAndDepotGroupIds(
				groupId, checkContentSharingWithChildrenEnabled,
				ddmStructuresAvailable);
	}

	public static long[] getCurrentAndAncestorSiteAndDepotGroupIds(
			long[] groupIds)
		throws PortalException {

		SiteConnectedGroupGroupProvider siteConnectedGroupGroupProvider =
			_siteConnectedGroupGroupProviderSnapshot.get();

		return siteConnectedGroupGroupProvider.
			getCurrentAndAncestorSiteAndDepotGroupIds(groupIds);
	}

	public static long[] getCurrentAndAncestorSiteAndDepotGroupIds(
			long[] groupIds, boolean checkContentSharingWithChildrenEnabled)
		throws PortalException {

		SiteConnectedGroupGroupProvider siteConnectedGroupGroupProvider =
			_siteConnectedGroupGroupProviderSnapshot.get();

		return siteConnectedGroupGroupProvider.
			getCurrentAndAncestorSiteAndDepotGroupIds(
				groupIds, checkContentSharingWithChildrenEnabled);
	}

	private SiteConnectedGroupGroupProviderUtil() {
	}

	private static final Snapshot<SiteConnectedGroupGroupProvider>
		_siteConnectedGroupGroupProviderSnapshot = new Snapshot<>(
			SiteConnectedGroupGroupProviderUtil.class,
			SiteConnectedGroupGroupProvider.class);

}