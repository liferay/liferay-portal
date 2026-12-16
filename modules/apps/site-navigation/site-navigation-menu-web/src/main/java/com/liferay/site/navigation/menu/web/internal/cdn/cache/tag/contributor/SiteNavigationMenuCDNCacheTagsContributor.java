/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.site.navigation.menu.web.internal.cdn.cache.tag.contributor;

import com.liferay.cdn.cache.tag.CDNCacheTagBuilder;
import com.liferay.cdn.cache.tag.contributor.BaseCDNCacheTagsContributor;
import com.liferay.cdn.cache.tag.contributor.CDNCacheTagsContributor;
import com.liferay.cdn.manager.CDNPurgeMode;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.model.Group;
import com.liferay.site.navigation.constants.SiteNavigationConstants;
import com.liferay.site.navigation.model.SiteNavigationMenu;

import org.osgi.service.component.annotations.Component;

/**
 * @author Lourdes Fernández Besada
 */
@Component(service = CDNCacheTagsContributor.class)
public class SiteNavigationMenuCDNCacheTagsContributor
	extends BaseCDNCacheTagsContributor<SiteNavigationMenu> {

	@Override
	public void contribute(
			CDNCacheTagBuilder cdnCacheTagBuilder,
			SiteNavigationMenu siteNavigationMenu,
			SiteNavigationMenu originalSiteNavigationMenu)
		throws PortalException {

		super.contribute(
			cdnCacheTagBuilder, siteNavigationMenu, originalSiteNavigationMenu);

		if (_isTypeDefault(siteNavigationMenu) &&
			_isTypeDefault(originalSiteNavigationMenu)) {

			return;
		}

		SiteNavigationMenu currentSiteNavigationMenu =
			(siteNavigationMenu != null) ? siteNavigationMenu :
				originalSiteNavigationMenu;

		cdnCacheTagBuilder.add(
			Group.class.getName(), currentSiteNavigationMenu.getGroupId());
	}

	@Override
	public CDNPurgeMode getCDNPurgeMode(
		SiteNavigationMenu siteNavigationMenu,
		SiteNavigationMenu originalSiteNavigationMenu) {

		if ((originalSiteNavigationMenu == null) &&
			_isTypeDefault(siteNavigationMenu)) {

			return CDNPurgeMode.SKIP;
		}

		return super.getCDNPurgeMode(
			siteNavigationMenu, originalSiteNavigationMenu);
	}

	@Override
	public Class<SiteNavigationMenu> getModelClass() {
		return SiteNavigationMenu.class;
	}

	private boolean _isTypeDefault(SiteNavigationMenu siteNavigationMenu) {
		if ((siteNavigationMenu == null) ||
			(siteNavigationMenu.getType() ==
				SiteNavigationConstants.TYPE_DEFAULT)) {

			return true;
		}

		return false;
	}

}