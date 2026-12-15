/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.launch.web.internal.display.context;

import com.liferay.frontend.data.set.model.FDSActionDropdownItem;
import com.liferay.frontend.data.set.model.FDSSortItemBuilder;
import com.liferay.frontend.data.set.model.FDSSortItemList;
import com.liferay.frontend.data.set.model.FDSSortItemListBuilder;
import com.liferay.frontend.taglib.clay.servlet.taglib.util.CreationMenu;
import com.liferay.frontend.taglib.clay.servlet.taglib.util.CreationMenuBuilder;
import com.liferay.launch.web.internal.constants.LaunchFDSNames;
import com.liferay.launch.web.internal.constants.LaunchScreenNavigationConstants;
import com.liferay.launch.web.internal.util.LaunchTimeZoneUtil;
import com.liferay.object.constants.ObjectActionKeys;
import com.liferay.object.definition.security.permission.resource.ObjectDefinitionPortletResourcePermissionRegistryUtil;
import com.liferay.object.model.ObjectDefinition;
import com.liferay.object.service.ObjectDefinitionLocalServiceUtil;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.language.LanguageUtil;
import com.liferay.portal.kernel.portlet.LiferayPortletResponse;
import com.liferay.portal.kernel.portlet.url.builder.PortletURLBuilder;
import com.liferay.portal.kernel.security.permission.resource.PortletResourcePermission;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.WebKeys;

import jakarta.servlet.http.HttpServletRequest;

import java.util.List;
import java.util.Map;
import java.util.TimeZone;

/**
 * @author Alejandro Tardín
 */
public class ViewLaunchesDisplayContext {

	public ViewLaunchesDisplayContext(
		HttpServletRequest httpServletRequest,
		LiferayPortletResponse liferayPortletResponse) {

		_httpServletRequest = httpServletRequest;
		_liferayPortletResponse = liferayPortletResponse;
	}

	public String getAPIURL() {
		return "/o/launch-sets";
	}

	public Map<String, Object> getAdditionalProps() {
		ThemeDisplay themeDisplay =
			(ThemeDisplay)_httpServletRequest.getAttribute(
				WebKeys.THEME_DISPLAY);

		return HashMapBuilder.<String, Object>put(
			"portletNamespace", _liferayPortletResponse.getNamespace()
		).put(
			"scheduleLaunchURL", _getScheduleLaunchURL()
		).put(
			"timeZoneId",
			() -> {
				TimeZone timeZone = themeDisplay.getTimeZone();

				return timeZone.getID();
			}
		).put(
			"timeZones",
			() -> LaunchTimeZoneUtil.getTimeZonesJSONArray(
				themeDisplay.getLocale())
		).put(
			"unscheduleLaunchURL", _getUnscheduleLaunchURL()
		).put(
			"viewLaunchURL", _getViewLaunchURL()
		).build();
	}

	public CreationMenu getCreationMenu() throws PortalException {
		ThemeDisplay themeDisplay =
			(ThemeDisplay)_httpServletRequest.getAttribute(
				WebKeys.THEME_DISPLAY);

		ObjectDefinition objectDefinition =
			ObjectDefinitionLocalServiceUtil.
				getObjectDefinitionByExternalReferenceCode(
					"L_LAUNCH_SET", themeDisplay.getCompanyId());

		PortletResourcePermission portletResourcePermission =
			ObjectDefinitionPortletResourcePermissionRegistryUtil.getService(
				objectDefinition.getResourceName());

		if (!portletResourcePermission.contains(
				themeDisplay.getPermissionChecker(), 0,
				ObjectActionKeys.ADD_OBJECT_ENTRY)) {

			return null;
		}

		return CreationMenuBuilder.addPrimaryDropdownItem(
			dropdownItem -> dropdownItem.setLabel(
				LanguageUtil.get(_httpServletRequest, "new-launch"))
		).build();
	}

	public List<FDSActionDropdownItem> getFDSActionDropdownItems() {
		return List.of(
			new FDSActionDropdownItem(
				_getViewLaunchURL(), "view", "view",
				LanguageUtil.get(_httpServletRequest, "view"), "get", null,
				null),
			new FDSActionDropdownItem(
				"#", "calendar", "schedule",
				LanguageUtil.get(_httpServletRequest, "schedule"), "get",
				"update", null),
			new FDSActionDropdownItem(
				"#", "date-time", "unschedule",
				LanguageUtil.get(_httpServletRequest, "unschedule"), "get",
				"update", null),
			new FDSActionDropdownItem(
				_getViewLaunchErrorDetailsURL(), "warning",
				"view-error-details",
				LanguageUtil.get(_httpServletRequest, "view-error-details"),
				"get", null, null));
	}

	public String getFDSName() {
		return LaunchFDSNames.LAUNCH_SETS;
	}

	public FDSSortItemList getFDSSortItemList() {
		return FDSSortItemListBuilder.add(
			FDSSortItemBuilder.setDirection(
				"asc"
			).setKey(
				"name"
			).setLabel(
				LanguageUtil.get(_httpServletRequest, "name")
			).build()
		).add(
			FDSSortItemBuilder.setDirection(
				"desc"
			).setKey(
				"dateModified"
			).setLabel(
				LanguageUtil.get(_httpServletRequest, "last-modified")
			).build()
		).build();
	}

	private String _getScheduleLaunchURL() {
		return PortletURLBuilder.createActionURL(
			_liferayPortletResponse
		).setActionName(
			"/launch/schedule_launch"
		).setParameter(
			"launchSetId", "{id}"
		).buildString();
	}

	private String _getUnscheduleLaunchURL() {
		return PortletURLBuilder.createActionURL(
			_liferayPortletResponse
		).setActionName(
			"/launch/unschedule_launch"
		).setParameter(
			"launchSetId", "{id}"
		).buildString();
	}

	private String _getViewLaunchErrorDetailsURL() {
		return PortletURLBuilder.createRenderURL(
			_liferayPortletResponse
		).setMVCRenderCommandName(
			"/launch/view_launch"
		).setParameter(
			"launchSetId", "{id}"
		).setParameter(
			"launchSetName", "{name}"
		).setParameter(
			"screenNavigationCategoryKey",
			LaunchScreenNavigationConstants.CATEGORY_KEY_ERROR_DETAILS
		).buildString();
	}

	private String _getViewLaunchURL() {
		return PortletURLBuilder.createRenderURL(
			_liferayPortletResponse
		).setMVCRenderCommandName(
			"/launch/view_launch"
		).setParameter(
			"launchSetId", "{id}"
		).setParameter(
			"launchSetName", "{name}"
		).buildString();
	}

	private final HttpServletRequest _httpServletRequest;
	private final LiferayPortletResponse _liferayPortletResponse;

}