/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.site.admin.web.internal.helper;

import com.liferay.portal.configuration.module.configuration.ConfigurationProvider;
import com.liferay.portal.kernel.exception.NoSuchLayoutSetPrototypeException;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.language.Language;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.LayoutSet;
import com.liferay.portal.kernel.model.LayoutSetPrototype;
import com.liferay.portal.kernel.security.permission.ActionKeys;
import com.liferay.portal.kernel.security.permission.PermissionChecker;
import com.liferay.portal.kernel.security.permission.PermissionThreadLocal;
import com.liferay.portal.kernel.service.LayoutSetLocalService;
import com.liferay.portal.kernel.service.LayoutSetPrototypeLocalService;
import com.liferay.portal.kernel.service.permission.LayoutSetPrototypePermissionUtil;
import com.liferay.portal.kernel.service.permission.PortalPermissionUtil;
import com.liferay.portal.kernel.util.Validator;
import com.liferay.site.admin.web.internal.configuration.SiteAdminConfiguration;
import com.liferay.sites.kernel.util.Sites;

/**
 * @author Adolfo Pérez
 */
public class LayoutSetPrototypeLinkHelper {

	public LayoutSetPrototypeLinkHelper(
		ConfigurationProvider configurationProvider, Language language,
		LayoutSetLocalService layoutSetLocalService,
		LayoutSetPrototypeLocalService layoutSetPrototypeLocalService,
		Sites sites) {

		_configurationProvider = configurationProvider;
		_language = language;
		_layoutSetLocalService = layoutSetLocalService;
		_layoutSetPrototypeLocalService = layoutSetPrototypeLocalService;
		_sites = sites;
	}

	public boolean isDefaultLayoutSetPrototypeLinkEnabled(Group group) {
		return !group.isStaged();
	}

	public boolean isInheritLocalesRequired(Group group)
		throws PortalException {

		if (_language.isInheritLocales(group)) {
			return false;
		}

		SiteAdminConfiguration siteAdminConfiguration =
			_configurationProvider.getSystemConfiguration(
				SiteAdminConfiguration.class);

		return !siteAdminConfiguration.
			enableCustomLanguagesWithTemplatePropagation();
	}

	public boolean isLayoutSetPrototypeLinkEnabledUpdateable(
		Group group, PermissionChecker permissionChecker) {

		if (group.isStaged()) {
			return false;
		}

		return PortalPermissionUtil.contains(
			permissionChecker, ActionKeys.UNLINK_LAYOUT_SET_PROTOTYPE);
	}

	public boolean isLayoutSetPrototypeLinkUpdateable(
			Group group, boolean privateLayout)
		throws PortalException {

		LayoutSetPrototype layoutSetPrototype = _fetchLayoutSetPrototype(
			_layoutSetLocalService.getLayoutSet(
				group.getGroupId(), privateLayout));

		if (layoutSetPrototype != null) {
			return false;
		}

		if (privateLayout) {
			if (group.getPrivateLayoutsPageCount() == 0) {
				return true;
			}

			return false;
		}

		if (group.getPublicLayoutsPageCount() == 0) {
			return true;
		}

		return false;
	}

	public void updateLayoutSetPrototypesLinks(
			Group liveGroup, long publicLayoutSetPrototypeId,
			long privateLayoutSetPrototypeId,
			boolean publicLayoutSetPrototypeLinkEnabled,
			boolean privateLayoutSetPrototypeLinkEnabled)
		throws Exception {

		Group group = liveGroup;

		if (liveGroup.isStaged() && !liveGroup.isStagedRemotely()) {
			group = liveGroup.getStagingGroup();
		}

		LayoutSet privateLayoutSet = _layoutSetLocalService.getLayoutSet(
			group.getGroupId(), true);

		LayoutSetPrototype privateLayoutSetPrototype = _fetchLayoutSetPrototype(
			privateLayoutSet);

		if ((privateLayoutSetPrototypeId == 0) &&
			(privateLayoutSetPrototype != null)) {

			privateLayoutSetPrototypeId =
				privateLayoutSetPrototype.getLayoutSetPrototypeId();
		}

		LayoutSet publicLayoutSet = _layoutSetLocalService.getLayoutSet(
			group.getGroupId(), false);

		LayoutSetPrototype publicLayoutSetPrototype = _fetchLayoutSetPrototype(
			publicLayoutSet);

		if ((publicLayoutSetPrototypeId == 0) &&
			(publicLayoutSetPrototype != null)) {

			publicLayoutSetPrototypeId =
				publicLayoutSetPrototype.getLayoutSetPrototypeId();
		}

		boolean privateLayoutSetPrototypeLinkUpdated =
			_isLayoutSetPrototypeLinkUpdated(
				privateLayoutSet, privateLayoutSetPrototype,
				privateLayoutSetPrototypeId,
				privateLayoutSetPrototypeLinkEnabled);
		boolean publicLayoutSetPrototypeLinkUpdated =
			_isLayoutSetPrototypeLinkUpdated(
				publicLayoutSet, publicLayoutSetPrototype,
				publicLayoutSetPrototypeId,
				publicLayoutSetPrototypeLinkEnabled);

		if (!privateLayoutSetPrototypeLinkUpdated &&
			!publicLayoutSetPrototypeLinkUpdated) {

			return;
		}

		if (privateLayoutSetPrototypeLinkUpdated) {
			_validateLayoutSetPrototypeLink(
				group, privateLayoutSetPrototype, privateLayoutSetPrototypeId,
				privateLayoutSetPrototypeLinkEnabled, true);
		}

		if (publicLayoutSetPrototypeLinkUpdated) {
			_validateLayoutSetPrototypeLink(
				group, publicLayoutSetPrototype, publicLayoutSetPrototypeId,
				publicLayoutSetPrototypeLinkEnabled, false);
		}

		_sites.updateLayoutSetPrototypesLinks(
			group, false, publicLayoutSetPrototypeId,
			privateLayoutSetPrototypeId, publicLayoutSetPrototypeLinkEnabled,
			privateLayoutSetPrototypeLinkEnabled);
	}

	private void _checkLayoutSetPrototypeLinkEnabledUpdateable(
			Group group, PermissionChecker permissionChecker)
		throws Exception {

		if (group.isStaged()) {
			throw new PortalException(
				"The layout set prototype link cannot be enabled or disabled " +
					"for a staged group");
		}

		PortalPermissionUtil.check(
			permissionChecker, ActionKeys.UNLINK_LAYOUT_SET_PROTOTYPE);
	}

	private LayoutSetPrototype _fetchLayoutSetPrototype(LayoutSet layoutSet) {
		if (Validator.isNull(layoutSet.getLayoutSetPrototypeUuid())) {
			return null;
		}

		return _layoutSetPrototypeLocalService.
			fetchLayoutSetPrototypeByUuidAndCompanyId(
				layoutSet.getLayoutSetPrototypeUuid(),
				layoutSet.getCompanyId());
	}

	private boolean _isLayoutSetPrototypeLinkUpdated(
		LayoutSet layoutSet, LayoutSetPrototype layoutSetPrototype,
		long layoutSetPrototypeId, boolean layoutSetPrototypeLinkEnabled) {

		if ((layoutSetPrototype == null) && (layoutSetPrototypeId == 0) &&
			!layoutSetPrototypeLinkEnabled) {

			return false;
		}

		if ((layoutSetPrototype == null) ||
			(layoutSetPrototype.getLayoutSetPrototypeId() !=
				layoutSetPrototypeId) ||
			(layoutSet.isLayoutSetPrototypeLinkEnabled() !=
				layoutSetPrototypeLinkEnabled)) {

			return true;
		}

		return false;
	}

	private void _validateLayoutSetPrototypeLink(
			Group group, LayoutSetPrototype layoutSetPrototype,
			long layoutSetPrototypeId, boolean layoutSetPrototypeLinkEnabled,
			boolean privateLayout)
		throws Exception {

		PermissionChecker permissionChecker =
			PermissionThreadLocal.getPermissionChecker();

		if ((layoutSetPrototype != null) &&
			(layoutSetPrototype.getLayoutSetPrototypeId() ==
				layoutSetPrototypeId)) {

			_checkLayoutSetPrototypeLinkEnabledUpdateable(
				group, permissionChecker);

			if (layoutSetPrototypeLinkEnabled &&
				isInheritLocalesRequired(group)) {

				throw new PortalException(
					"The layout set prototype link cannot be enabled for a " +
						"group with custom locales");
			}

			return;
		}

		if (layoutSetPrototypeId == 0) {
			throw new PortalException(
				"The layout set prototype link cannot be enabled without a " +
					"layout set prototype");
		}

		if (!isLayoutSetPrototypeLinkUpdateable(group, privateLayout)) {
			throw new PortalException(
				"A layout set prototype cannot be linked to a layout set " +
					"that has layouts or is linked to another layout set " +
						"prototype");
		}

		if (isInheritLocalesRequired(group)) {
			throw new PortalException(
				"A layout set prototype cannot be linked to a group with " +
					"custom locales");
		}

		LayoutSetPrototype newLayoutSetPrototype =
			_layoutSetPrototypeLocalService.fetchLayoutSetPrototype(
				layoutSetPrototypeId);

		if ((newLayoutSetPrototype == null) ||
			(newLayoutSetPrototype.getCompanyId() != group.getCompanyId())) {

			throw new NoSuchLayoutSetPrototypeException(
				"No layout set prototype exists with ID " +
					layoutSetPrototypeId);
		}

		if (!newLayoutSetPrototype.isActive()) {
			throw new PortalException(
				"The layout set prototype with ID " + layoutSetPrototypeId +
					" is inactive");
		}

		LayoutSetPrototypePermissionUtil.check(
			permissionChecker, layoutSetPrototypeId, ActionKeys.VIEW);

		if (layoutSetPrototypeLinkEnabled !=
				isDefaultLayoutSetPrototypeLinkEnabled(group)) {

			_checkLayoutSetPrototypeLinkEnabledUpdateable(
				group, permissionChecker);
		}
	}

	private final ConfigurationProvider _configurationProvider;
	private final Language _language;
	private final LayoutSetLocalService _layoutSetLocalService;
	private final LayoutSetPrototypeLocalService
		_layoutSetPrototypeLocalService;
	private final Sites _sites;

}