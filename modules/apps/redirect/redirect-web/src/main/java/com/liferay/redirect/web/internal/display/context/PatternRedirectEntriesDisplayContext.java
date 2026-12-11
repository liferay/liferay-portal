/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.redirect.web.internal.display.context;

import com.liferay.frontend.taglib.clay.servlet.taglib.util.DropdownItem;
import com.liferay.frontend.taglib.clay.servlet.taglib.util.DropdownItemList;
import com.liferay.frontend.taglib.clay.servlet.taglib.util.DropdownItemListBuilder;
import com.liferay.petra.function.UnsafeConsumer;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.dao.search.EmptyOnClickRowChecker;
import com.liferay.portal.kernel.dao.search.SearchContainer;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.language.LanguageUtil;
import com.liferay.portal.kernel.portlet.LiferayPortletRequest;
import com.liferay.portal.kernel.portlet.LiferayPortletResponse;
import com.liferay.portal.kernel.portlet.PortletURLUtil;
import com.liferay.portal.kernel.portlet.url.builder.PortletURLBuilder;
import com.liferay.portal.kernel.security.permission.ActionKeys;
import com.liferay.portal.kernel.security.permission.resource.ModelResourcePermission;
import com.liferay.portal.kernel.security.permission.resource.PortletResourcePermission;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.redirect.constants.RedirectEntryConstants;
import com.liferay.redirect.model.RedirectEntry;
import com.liferay.redirect.service.RedirectEntryService;
import com.liferay.staging.StagingGroupHelper;

import jakarta.portlet.PortletException;
import jakarta.portlet.PortletURL;

import jakarta.servlet.http.HttpServletRequest;

import java.text.DateFormat;
import java.text.SimpleDateFormat;

import java.util.Date;

/**
 * @author Jonathan McCann
 */
public class PatternRedirectEntriesDisplayContext {

	public PatternRedirectEntriesDisplayContext(
		HttpServletRequest httpServletRequest,
		LiferayPortletRequest liferayPortletRequest,
		LiferayPortletResponse liferayPortletResponse,
		ModelResourcePermission<RedirectEntry> modelResourcePermission,
		PortletResourcePermission portletResourcePermission,
		RedirectEntryService redirectEntryService,
		StagingGroupHelper stagingGroupHelper) {

		_httpServletRequest = httpServletRequest;
		_liferayPortletRequest = liferayPortletRequest;
		_liferayPortletResponse = liferayPortletResponse;
		_modelResourcePermission = modelResourcePermission;
		_portletResourcePermission = portletResourcePermission;
		_redirectEntryService = redirectEntryService;
		_stagingGroupHelper = stagingGroupHelper;

		_themeDisplay = (ThemeDisplay)httpServletRequest.getAttribute(
			WebKeys.THEME_DISPLAY);

		_expirationDateFormat = DateFormat.getDateInstance(
			SimpleDateFormat.SHORT, _themeDisplay.getLocale());
	}

	public String formatExpirationDate(Date expirationDate) {
		return _expirationDateFormat.format(expirationDate);
	}

	public DropdownItemList getActionDropdownItems(RedirectEntry redirectEntry)
		throws Exception {

		boolean hasUpdatePermission = _modelResourcePermission.contains(
			_themeDisplay.getPermissionChecker(), redirectEntry,
			ActionKeys.UPDATE);

		int priority = redirectEntry.getPriority();

		SearchContainer<RedirectEntry> searchContainer = getSearchContainer();

		int total = searchContainer.getTotal();

		return DropdownItemListBuilder.addGroup(
			() -> hasUpdatePermission,
			dropdownGroupItem -> {
				dropdownGroupItem.setDropdownItems(
					DropdownItemListBuilder.add(
						() -> priority > 1,
						_getUpdateRedirectEntryPriorityActionUnsafeConsumer(
							"order-arrow-up", "move-to-top", 0, redirectEntry)
					).add(
						() -> priority > 0,
						_getUpdateRedirectEntryPriorityActionUnsafeConsumer(
							"angle-up", "move-up", priority - 1, redirectEntry)
					).add(
						() -> priority < (total - 1),
						_getUpdateRedirectEntryPriorityActionUnsafeConsumer(
							"angle-down", "move-down", priority + 1,
							redirectEntry)
					).add(
						() -> priority < (total - 2),
						_getUpdateRedirectEntryPriorityActionUnsafeConsumer(
							"order-arrow-down", "move-to-bottom", total - 1,
							redirectEntry)
					).build());
				dropdownGroupItem.setSeparator(true);
			}
		).addGroup(
			dropdownGroupItem -> {
				dropdownGroupItem.setDropdownItems(
					DropdownItemListBuilder.add(
						() -> hasUpdatePermission,
						dropdownItem -> {
							dropdownItem.setHref(
								PortletURLBuilder.createRenderURL(
									_liferayPortletResponse
								).setMVCRenderCommandName(
									"/redirect/edit_pattern_redirect_entry"
								).setRedirect(
									_getPortletURL()
								).setParameter(
									"redirectEntryId",
									redirectEntry.getRedirectEntryId()
								).buildRenderURL());
							dropdownItem.setIcon("pencil");
							dropdownItem.setLabel(
								LanguageUtil.get(_httpServletRequest, "edit"));
						}
					).add(
						() -> _modelResourcePermission.contains(
							_themeDisplay.getPermissionChecker(), redirectEntry,
							ActionKeys.DELETE),
						dropdownItem -> {
							dropdownItem.setHref(
								PortletURLBuilder.createActionURL(
									_liferayPortletResponse
								).setActionName(
									"/redirect/delete_redirect_entry"
								).setRedirect(
									_getPortletURL()
								).setParameter(
									"redirectEntryId",
									redirectEntry.getRedirectEntryId()
								).buildActionURL());
							dropdownItem.setIcon("trash");
							dropdownItem.setLabel(
								LanguageUtil.get(
									_httpServletRequest, "delete"));
						}
					).build());
				dropdownGroupItem.setSeparator(true);
			}
		).build();
	}

	public String getActionURL() throws Exception {
		SearchContainer<RedirectEntry> searchContainer = getSearchContainer();

		return String.valueOf(searchContainer.getIteratorURL());
	}

	public String getAvailableActions(RedirectEntry redirectEntry)
		throws PortalException {

		if (_modelResourcePermission.contains(
				_themeDisplay.getPermissionChecker(), redirectEntry,
				ActionKeys.DELETE)) {

			return "deleteSelectedRedirectEntries";
		}

		return StringPool.BLANK;
	}

	public PatternRedirectEntriesManagementToolbarDisplayContext
			getPatternRedirectEntriesManagementToolbarDisplayContext()
		throws Exception {

		return new PatternRedirectEntriesManagementToolbarDisplayContext(
			_httpServletRequest, _liferayPortletRequest,
			_liferayPortletResponse, _portletResourcePermission,
			getSearchContainer());
	}

	public SearchContainer<RedirectEntry> getSearchContainer()
		throws Exception {

		if (_searchContainer != null) {
			return _searchContainer;
		}

		SearchContainer<RedirectEntry> searchContainer = new SearchContainer<>(
			_liferayPortletRequest, _getPortletURL(), null,
			"no-patterns-were-found");

		searchContainer.setId(getSearchContainerId());
		searchContainer.setResultsAndTotal(
			() -> _redirectEntryService.getRedirectEntries(
				_themeDisplay.getScopeGroupId(),
				RedirectEntryConstants.TYPE_PATTERN, searchContainer.getStart(),
				searchContainer.getEnd(), null),
			_redirectEntryService.getRedirectEntriesCount(
				_themeDisplay.getScopeGroupId(),
				RedirectEntryConstants.TYPE_PATTERN));
		searchContainer.setRowChecker(
			new EmptyOnClickRowChecker(_liferayPortletResponse));

		_searchContainer = searchContainer;

		return _searchContainer;
	}

	public String getSearchContainerId() {
		return "patternRedirectEntries";
	}

	public boolean isLiveGroup() {
		if (_liveGroup != null) {
			return _liveGroup;
		}

		boolean liveGroup = false;

		if (_stagingGroupHelper.isLiveGroup(_themeDisplay.getScopeGroupId())) {
			liveGroup = true;
		}

		_liveGroup = liveGroup;

		return _liveGroup;
	}

	public boolean isStagingGroup() {
		if (_stagingGroup != null) {
			return _stagingGroup;
		}

		boolean stagingGroup = false;

		if (_stagingGroupHelper.isLocalStagingGroup(
				_themeDisplay.getScopeGroup()) ||
			_stagingGroupHelper.isRemoteStagingGroup(
				_themeDisplay.getScopeGroup())) {

			stagingGroup = true;
		}

		_stagingGroup = stagingGroup;

		return _stagingGroup;
	}

	private PortletURL _getPortletURL() throws PortletException {
		return PortletURLUtil.clone(
			PortletURLUtil.getCurrent(
				_liferayPortletRequest, _liferayPortletResponse),
			_liferayPortletResponse);
	}

	private UnsafeConsumer<DropdownItem, Exception>
		_getUpdateRedirectEntryPriorityActionUnsafeConsumer(
			String icon, String key, int priority,
			RedirectEntry redirectEntry) {

		return dropdownItem -> {
			dropdownItem.setHref(
				PortletURLBuilder.createActionURL(
					_liferayPortletResponse
				).setActionName(
					"/redirect/update_redirect_entry_priority"
				).setRedirect(
					_getPortletURL()
				).setParameter(
					"priority", priority
				).setParameter(
					"redirectEntryId", redirectEntry.getRedirectEntryId()
				).buildActionURL());
			dropdownItem.setIcon(icon);
			dropdownItem.setLabel(LanguageUtil.get(_httpServletRequest, key));
		};
	}

	private final DateFormat _expirationDateFormat;
	private final HttpServletRequest _httpServletRequest;
	private final LiferayPortletRequest _liferayPortletRequest;
	private final LiferayPortletResponse _liferayPortletResponse;
	private Boolean _liveGroup;
	private final ModelResourcePermission<RedirectEntry>
		_modelResourcePermission;
	private final PortletResourcePermission _portletResourcePermission;
	private final RedirectEntryService _redirectEntryService;
	private SearchContainer<RedirectEntry> _searchContainer;
	private Boolean _stagingGroup;
	private final StagingGroupHelper _stagingGroupHelper;
	private final ThemeDisplay _themeDisplay;

}