/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.exportimport.web.internal.display.context;

import com.liferay.exportimport.constants.ExportImportPortletKeys;
import com.liferay.exportimport.util.ScopeUtil;
import com.liferay.exportimport.web.internal.util.ExportImportAPIURLUtil;
import com.liferay.frontend.data.set.model.FDSActionDropdownItem;
import com.liferay.frontend.taglib.clay.servlet.taglib.util.CreationMenu;
import com.liferay.frontend.taglib.clay.servlet.taglib.util.CreationMenuBuilder;
import com.liferay.frontend.taglib.clay.servlet.taglib.util.NavigationItem;
import com.liferay.frontend.taglib.clay.servlet.taglib.util.NavigationItemListBuilder;
import com.liferay.petra.string.StringBundler;
import com.liferay.portal.kernel.backgroundtask.constants.BackgroundTaskConstants;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.language.LanguageUtil;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.portlet.LiferayPortletResponse;
import com.liferay.portal.kernel.portlet.LiferayWindowState;
import com.liferay.portal.kernel.portlet.PortletURLFactoryUtil;
import com.liferay.portal.kernel.portlet.url.builder.PortletURLBuilder;
import com.liferay.portal.kernel.security.permission.ActionKeys;
import com.liferay.portal.kernel.service.permission.GroupPermissionUtil;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.ListUtil;
import com.liferay.portal.kernel.util.ParamUtil;
import com.liferay.portal.kernel.util.PortalUtil;
import com.liferay.portal.kernel.util.Validator;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.staging.constants.StagingProcessesFDSNames;

import jakarta.portlet.PortletRequest;

import jakarta.servlet.http.HttpServletRequest;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * @author Jaime Leon
 * @author Daniel Raposo
 */
public class PublishProcessesDisplayContext {

	public PublishProcessesDisplayContext(
		HttpServletRequest httpServletRequest,
		LiferayPortletResponse liferayPortletResponse, Group liveGroup) {

		_httpServletRequest = httpServletRequest;
		_liferayPortletResponse = liferayPortletResponse;
		_liveGroup = liveGroup;

		_themeDisplay = (ThemeDisplay)httpServletRequest.getAttribute(
			WebKeys.THEME_DISPLAY);
	}

	public CreationMenu getCreationMenu() throws PortalException {
		if (!_hasPublishPermission()) {
			return null;
		}

		return CreationMenuBuilder.addPrimaryDropdownItem(
			dropdownItem -> {
				dropdownItem.setHref(_getNewPublishURL());
				dropdownItem.setLabel(
					LanguageUtil.get(_httpServletRequest, "new"));
			}
		).build();
	}

	public List<NavigationItem> getNavigationItems() {
		String tabs1 = _getTabs1();

		return NavigationItemListBuilder.add(
			navigationItem -> {
				navigationItem.setActive(tabs1.equals("processes"));
				navigationItem.setHref(_getTabURL("processes"));
				navigationItem.setLabel(
					LanguageUtil.get(_httpServletRequest, "processes"));
			}
		).add(
			navigationItem -> {
				navigationItem.setActive(tabs1.equals("scheduled"));
				navigationItem.setHref(_getTabURL("scheduled"));
				navigationItem.setLabel(
					LanguageUtil.get(_httpServletRequest, "scheduled"));
			}
		).build();
	}

	public List<FDSActionDropdownItem> getPublishFDSActionDropdownItems()
		throws PortalException {

		if (!_hasPublishPermission()) {
			if (_liveGroup.isStagedRemotely()) {
				return Collections.emptyList();
			}

			return ListUtil.fromArray(
				_getViewReportEntriesFDSActionDropdownItem());
		}

		FDSActionDropdownItem deleteFDSActionDropdownItem =
			new FDSActionDropdownItem(
				ScopeUtil.getAPIURL("/publish-processes/{id}"), "trash",
				"delete", LanguageUtil.get(_httpServletRequest, "delete"),
				"delete", null, "async",
				HashMapBuilder.<String, Object>put(
					"status.code",
					Arrays.asList(
						BackgroundTaskConstants.STATUS_IN_PROGRESS,
						BackgroundTaskConstants.STATUS_NEW,
						BackgroundTaskConstants.STATUS_QUEUED)
				).build());

		deleteFDSActionDropdownItem.setConfirmationMessage(
			LanguageUtil.get(
				_httpServletRequest, "are-you-sure-you-want-to-delete-this"));

		FDSActionDropdownItem clearFDSActionDropdownItem =
			new FDSActionDropdownItem(
				ScopeUtil.getAPIURL("/publish-processes/{id}"), "trash",
				"clear", LanguageUtil.get(_httpServletRequest, "clear"),
				"delete", null, "async",
				HashMapBuilder.<String, Object>put(
					"status.code",
					Arrays.asList(
						BackgroundTaskConstants.STATUS_CANCELLED,
						BackgroundTaskConstants.STATUS_COMPLETED_WITH_ERRORS,
						BackgroundTaskConstants.STATUS_FAILED,
						BackgroundTaskConstants.STATUS_SUCCESSFUL)
				).build());

		clearFDSActionDropdownItem.setConfirmationMessage(
			LanguageUtil.get(
				_httpServletRequest, "are-you-sure-you-want-to-delete-this"));

		FDSActionDropdownItem relaunchFDSActionDropdownItem =
			new FDSActionDropdownItem(
				ScopeUtil.getAPIURL("/publish-processes/{id}/relaunch"),
				"reload", "relaunch",
				LanguageUtil.get(_httpServletRequest, "relaunch"), "post", null,
				"async",
				HashMapBuilder.<String, Object>put(
					"status.code",
					Arrays.asList(
						BackgroundTaskConstants.STATUS_CANCELLED,
						BackgroundTaskConstants.STATUS_COMPLETED_WITH_ERRORS,
						BackgroundTaskConstants.STATUS_FAILED,
						BackgroundTaskConstants.STATUS_SUCCESSFUL)
				).build());

		if (_liveGroup.isStagedRemotely()) {
			return ListUtil.fromArray(
				relaunchFDSActionDropdownItem, deleteFDSActionDropdownItem,
				clearFDSActionDropdownItem);
		}

		return ListUtil.fromArray(
			relaunchFDSActionDropdownItem,
			_getViewReportEntriesFDSActionDropdownItem(),
			deleteFDSActionDropdownItem, clearFDSActionDropdownItem);
	}

	public String getPublishFDSName() {
		return StagingProcessesFDSNames.PUBLISH_PROCESSES;
	}

	public String getPublishProcessesAPIURL() {
		return ExportImportAPIURLUtil.getPublishAPIURL(
			"/publish-processes", _liveGroup, _themeDisplay.getPlid(),
			_getPortletId());
	}

	public List<FDSActionDropdownItem>
			getScheduledPublishFDSActionDropdownItems()
		throws PortalException {

		if (!_hasPublishPermission()) {
			return Collections.emptyList();
		}

		FDSActionDropdownItem unscheduleFDSActionDropdownItem =
			new FDSActionDropdownItem(
				ScopeUtil.getAPIURL(
					_liveGroup, "/scheduled-publish-processes/{id}"),
				"trash", "unschedule",
				LanguageUtil.get(_httpServletRequest, "unschedule"), "delete",
				null, "async");

		unscheduleFDSActionDropdownItem.setConfirmationMessage(
			LanguageUtil.get(
				_httpServletRequest,
				"are-you-sure-you-want-to-unschedule-this-publication"));

		return ListUtil.fromArray(
			new FDSActionDropdownItem(
				PortletURLBuilder.createRenderURL(
					_liferayPortletResponse
				).setMVCRenderCommandName(
					"/staging_processes/view_new_publish"
				).setBackURL(
					_themeDisplay.getURLCurrent()
				).setParameter(
					"groupId", _liveGroup.getGroupId()
				).setParameter(
					"scheduledPublishProcessId", "{id}"
				).buildString(),
				"pencil", "edit", LanguageUtil.get(_httpServletRequest, "edit"),
				"get", null, "link"),
			unscheduleFDSActionDropdownItem);
	}

	public String getScheduledPublishFDSName() {
		return StagingProcessesFDSNames.SCHEDULED_PUBLISH_PROCESSES;
	}

	public String getScheduledPublishProcessesAPIURL() {
		return ScopeUtil.getAPIURL(_liveGroup, "/scheduled-publish-processes");
	}

	public String getTitle() {
		String portletId = _getPortletId();

		if (Validator.isBlank(portletId)) {
			return null;
		}

		return StringBundler.concat(
			LanguageUtil.get(_httpServletRequest, "staging"), " - ",
			PortalUtil.getPortletTitle(portletId, _themeDisplay.getLocale()));
	}

	private String _getNewPublishURL() {
		String portletId = _getPortletId();

		if (Validator.isBlank(portletId)) {
			return PortletURLBuilder.createRenderURL(
				_liferayPortletResponse
			).setMVCRenderCommandName(
				"/staging_processes/view_new_publish"
			).setBackURL(
				_themeDisplay.getURLCurrent()
			).setParameter(
				"groupId", _liveGroup.getGroupId()
			).setParameter(
				"scheduled", () -> Objects.equals(_getTabs1(), "scheduled")
			).buildString();
		}

		return PortletURLBuilder.createRenderURL(
			_liferayPortletResponse
		).setMVCPath(
			"/revamp/publish/new_publish.jsp"
		).setBackURL(
			_themeDisplay.getURLCurrent()
		).setParameter(
			"plid", _themeDisplay.getPlid()
		).setParameter(
			"portletId", portletId
		).buildString();
	}

	private String _getPortletId() {
		return ParamUtil.getString(
			_httpServletRequest, "portletId",
			ParamUtil.getString(_httpServletRequest, "portletResource"));
	}

	private String _getTabURL(String tabs1) {
		return PortletURLBuilder.createRenderURL(
			_liferayPortletResponse
		).setTabs1(
			tabs1
		).buildString();
	}

	private String _getTabs1() {
		return ParamUtil.getString(_httpServletRequest, "tabs1", "processes");
	}

	private FDSActionDropdownItem _getViewReportEntriesFDSActionDropdownItem() {
		return new FDSActionDropdownItem(
			PortletURLBuilder.create(
				PortletURLFactoryUtil.create(
					_httpServletRequest, ExportImportPortletKeys.EXPORT_IMPORT,
					PortletRequest.RENDER_PHASE)
			).setMVCRenderCommandName(
				"/export_import/view_publish_report_entries"
			).setBackURL(
				_themeDisplay.getURLCurrent()
			).setParameter(
				"backgroundTaskId", "{id}"
			).setParameter(
				"groupId", _liveGroup.getGroupId()
			).setWindowState(
				LiferayWindowState.MAXIMIZED
			).buildString(),
			"list-ul", "view-report-entries",
			LanguageUtil.get(_httpServletRequest, "view-report-entries"), "get",
			null, "link",
			HashMapBuilder.<String, Object>put(
				"status.code",
				Arrays.asList(
					BackgroundTaskConstants.STATUS_COMPLETED_WITH_ERRORS,
					BackgroundTaskConstants.STATUS_FAILED)
			).build());
	}

	private boolean _hasPublishPermission() throws PortalException {
		String actionId = ActionKeys.PUBLISH_STAGING;

		if (!Validator.isBlank(_getPortletId())) {
			actionId = ActionKeys.PUBLISH_PORTLET_INFO;
		}

		return GroupPermissionUtil.contains(
			_themeDisplay.getPermissionChecker(),
			_themeDisplay.getScopeGroupId(), actionId);
	}

	private final HttpServletRequest _httpServletRequest;
	private final LiferayPortletResponse _liferayPortletResponse;
	private final Group _liveGroup;
	private final ThemeDisplay _themeDisplay;

}