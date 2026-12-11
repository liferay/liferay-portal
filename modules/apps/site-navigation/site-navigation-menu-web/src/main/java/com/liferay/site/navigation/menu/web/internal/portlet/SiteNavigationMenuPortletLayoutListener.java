/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.site.navigation.menu.web.internal.portlet;

import com.liferay.layout.model.LayoutClassedModelUsage;
import com.liferay.layout.service.LayoutClassedModelUsageLocalService;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.model.Portlet;
import com.liferay.portal.kernel.portlet.PortletLayoutListener;
import com.liferay.portal.kernel.portlet.PortletLayoutListenerException;
import com.liferay.portal.kernel.portlet.PortletPreferencesFactoryUtil;
import com.liferay.portal.kernel.service.GroupLocalService;
import com.liferay.portal.kernel.service.LayoutLocalService;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.service.ServiceContextThreadLocal;
import com.liferay.portal.kernel.util.Portal;
import com.liferay.portal.kernel.util.UnicodeProperties;
import com.liferay.portal.kernel.util.Validator;
import com.liferay.site.navigation.constants.SiteNavigationMenuPortletKeys;
import com.liferay.site.navigation.model.SiteNavigationMenu;
import com.liferay.site.navigation.service.SiteNavigationMenuLocalService;

import jakarta.portlet.PortletPreferences;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Lourdes Fernández Besada
 */
@Component(
	property = "jakarta.portlet.name=" + SiteNavigationMenuPortletKeys.SITE_NAVIGATION_MENU,
	service = PortletLayoutListener.class
)
public class SiteNavigationMenuPortletLayoutListener
	implements PortletLayoutListener {

	@Override
	public void onAddToLayout(String portletId, long plid)
		throws PortletLayoutListenerException {

		try {
			Layout layout = _layoutLocalService.getLayout(plid);

			SiteNavigationMenu siteNavigationMenu = _getSiteNavigationMenu(
				layout, portletId);

			if (siteNavigationMenu == null) {
				return;
			}

			_addLayoutClassedModelUsage(layout, portletId, siteNavigationMenu);
		}
		catch (Exception exception) {
			throw new PortletLayoutListenerException(exception);
		}
	}

	@Override
	public void onMoveInLayout(String portletId, long plid) {
	}

	@Override
	public void onRemoveFromLayout(String portletId, long plid) {
		_layoutClassedModelUsageLocalService.deleteLayoutClassedModelUsages(
			portletId, _portal.getClassNameId(Portlet.class), plid);
	}

	@Override
	public void onSetup(String portletId, long plid)
		throws PortletLayoutListenerException {

		try {
			Layout layout = _layoutLocalService.getLayout(plid);

			_layoutClassedModelUsageLocalService.deleteLayoutClassedModelUsages(
				portletId, _portal.getClassNameId(Portlet.class), plid);

			SiteNavigationMenu siteNavigationMenu = _getSiteNavigationMenu(
				layout, portletId);

			if (siteNavigationMenu == null) {
				return;
			}

			_addLayoutClassedModelUsage(layout, portletId, siteNavigationMenu);
		}
		catch (Exception exception) {
			throw new PortletLayoutListenerException(exception);
		}
	}

	@Override
	public void updatePropertiesOnRemoveFromLayout(
		String portletId, UnicodeProperties typeSettingsUnicodeProperties) {
	}

	private void _addLayoutClassedModelUsage(
		Layout layout, String portletId,
		SiteNavigationMenu siteNavigationMenu) {

		LayoutClassedModelUsage layoutClassedModelUsage =
			_layoutClassedModelUsageLocalService.fetchLayoutClassedModelUsage(
				layout.getGroupId(), StringPool.BLANK,
				_portal.getClassNameId(SiteNavigationMenu.class),
				siteNavigationMenu.getSiteNavigationMenuId(), portletId,
				_portal.getClassNameId(Portlet.class), layout.getPlid());

		if (layoutClassedModelUsage != null) {
			return;
		}

		ServiceContext serviceContext =
			ServiceContextThreadLocal.getServiceContext();

		if (serviceContext == null) {
			serviceContext = new ServiceContext();
		}

		_layoutClassedModelUsageLocalService.addLayoutClassedModelUsage(
			layout.getGroupId(), StringPool.BLANK,
			_portal.getClassNameId(SiteNavigationMenu.class),
			siteNavigationMenu.getSiteNavigationMenuId(), portletId,
			_portal.getClassNameId(Portlet.class), layout.getPlid(),
			serviceContext);
	}

	private SiteNavigationMenu _getSiteNavigationMenu(
		Layout layout, String portletId) {

		PortletPreferences portletPreferences =
			PortletPreferencesFactoryUtil.getLayoutPortletSetup(
				layout, portletId);

		if (portletPreferences == null) {
			return null;
		}

		String externalReferenceCode = portletPreferences.getValue(
			"siteNavigationMenuExternalReferenceCode", null);

		if (Validator.isNull(externalReferenceCode)) {
			return null;
		}

		long groupId = layout.getGroupId();

		String groupExternalReferenceCode = portletPreferences.getValue(
			"siteNavigationMenuGroupExternalReferenceCode", null);

		if (Validator.isNotNull(groupExternalReferenceCode)) {
			Group group = _groupLocalService.fetchGroupByExternalReferenceCode(
				groupExternalReferenceCode, layout.getCompanyId());

			if (group == null) {
				return null;
			}

			groupId = group.getGroupId();
		}

		return _siteNavigationMenuLocalService.
			fetchSiteNavigationMenuByExternalReferenceCode(
				externalReferenceCode, groupId);
	}

	@Reference
	private GroupLocalService _groupLocalService;

	@Reference
	private LayoutClassedModelUsageLocalService
		_layoutClassedModelUsageLocalService;

	@Reference
	private LayoutLocalService _layoutLocalService;

	@Reference
	private Portal _portal;

	@Reference
	private SiteNavigationMenuLocalService _siteNavigationMenuLocalService;

}