/**
 * SPDX-FileCopyrightText: (c) 2025 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.site.cms.site.initializer.internal.display.context;

import com.liferay.asset.kernel.model.AssetVocabulary;
import com.liferay.frontend.data.set.model.FDSActionDropdownItem;
import com.liferay.frontend.data.set.model.FDSActionDropdownItemBuilder;
import com.liferay.frontend.data.set.model.FDSActionDropdownItemList;
import com.liferay.frontend.taglib.clay.servlet.taglib.util.CreationMenu;
import com.liferay.frontend.taglib.clay.servlet.taglib.util.CreationMenuBuilder;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.language.LanguageUtil;
import com.liferay.portal.kernel.license.util.App;
import com.liferay.portal.kernel.license.util.EntitlementManagerUtil;
import com.liferay.portal.kernel.log.Log;
import com.liferay.portal.kernel.log.LogFactoryUtil;
import com.liferay.portal.kernel.model.GroupConstants;
import com.liferay.portal.kernel.portlet.LiferayWindowState;
import com.liferay.portal.kernel.service.LayoutLocalServiceUtil;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.HttpComponentsUtil;
import com.liferay.portal.kernel.util.PortalUtil;
import com.liferay.site.cms.site.initializer.internal.util.ExportImportUtil;
import com.liferay.taglib.security.PermissionsURLTag;

import jakarta.servlet.http.HttpServletRequest;

import java.util.List;
import java.util.Map;

/**
 * @author Noor Najjar
 */
public class ViewVocabulariesDisplayContext {

	public ViewVocabulariesDisplayContext(
		HttpServletRequest httpServletRequest, ThemeDisplay themeDisplay) {

		_httpServletRequest = httpServletRequest;
		_themeDisplay = themeDisplay;
	}

	public String getAPIURL() {
		return "/o/headless-admin-taxonomy/v1.0/sites/" +
			_themeDisplay.getScopeGroupId() + "/taxonomy-vocabularies";
	}

	public Map<String, Object> getAdditionalProps() {
		return HashMapBuilder.<String, Object>put(
			"cmpEnabled", EntitlementManagerUtil.isAppEnabled(App.CMP)
		).build();
	}

	public CreationMenu getCreationMenu() {
		return CreationMenuBuilder.addDropdownItem(
			dropdownItem -> {
				dropdownItem.setHref(
					PortalUtil.getLayoutFullURL(
						LayoutLocalServiceUtil.getLayoutByFriendlyURL(
							_themeDisplay.getScopeGroupId(), false,
							"/categorization/new-vocabulary"),
						_themeDisplay));
				dropdownItem.setLabel(
					LanguageUtil.get(_httpServletRequest, "new-vocabulary"));
			}
		).build();
	}

	public Map<String, Object> getEmptyState() {
		return HashMapBuilder.<String, Object>put(
			"description",
			LanguageUtil.get(
				_httpServletRequest,
				"vocabularies-are-needed-to-create-categories")
		).put(
			"image", "/states/cms_empty_state_categorization.svg"
		).put(
			"title",
			LanguageUtil.get(_httpServletRequest, "no-vocabularies-yet")
		).build();
	}

	public List<FDSActionDropdownItem> getFDSActionDropdownItems()
		throws PortalException {

		String fullLayoutURL = PortalUtil.getLayoutFullURL(
			LayoutLocalServiceUtil.getLayoutByFriendlyURL(
				_themeDisplay.getScopeGroupId(), false,
				"/categorization/edit-vocabulary"),
			_themeDisplay);

		return FDSActionDropdownItemList.of(
			FDSActionDropdownItemBuilder.setFDSActionDropdownItems(
				FDSActionDropdownItemList.of(
					new FDSActionDropdownItem(
						fullLayoutURL + "?vocabularyId={id}", "pencil", "edit",
						LanguageUtil.get(_httpServletRequest, "edit"), "get",
						"update", null),
					new FDSActionDropdownItem(
						HttpComponentsUtil.addParameter(
							PortalUtil.getLayoutFullURL(
								LayoutLocalServiceUtil.getLayoutByFriendlyURL(
									_themeDisplay.getScopeGroupId(), false,
									"/categorization/new-category"),
								_themeDisplay),
							"vocabularyId", "{id}"),
						null, "add-category",
						LanguageUtil.get(_httpServletRequest, "add-category"),
						"get", "update", null),
					new FDSActionDropdownItem(
						HttpComponentsUtil.addParameter(
							PortalUtil.getLayoutFullURL(
								LayoutLocalServiceUtil.getLayoutByFriendlyURL(
									_themeDisplay.getScopeGroupId(), false,
									"/categorization/view-categories"),
								_themeDisplay),
							"vocabularyId", "{id}"),
						null, "view-categories",
						LanguageUtil.get(
							_httpServletRequest, "view-categories"),
						"get", null, null))
			).setSeparator(
				true
			).setType(
				"group"
			).build(
				"view-edit"
			),
			FDSActionDropdownItemBuilder.setFDSActionDropdownItems(
				FDSActionDropdownItemList.of(
					new FDSActionDropdownItem(
						_getEditPermissionsURL(), "password-policies",
						"permissions",
						LanguageUtil.get(_httpServletRequest, "permissions"),
						"get", null, "modal-permissions"),
					new FDSActionDropdownItem(
						null, "trash", "delete",
						LanguageUtil.get(_httpServletRequest, "delete"), null,
						"delete", null))
			).setSeparator(
				true
			).setType(
				"group"
			).build(
				"delete-permissions"
			));
	}

	public Map<String, Object> getReactData() throws Exception {
		return HashMapBuilder.<String, Object>put(
			"actionItems",
			ExportImportUtil.getCategorizationActionItemsJSONArray(
				_httpServletRequest, _themeDisplay)
		).put(
			"activeTab", "vocabularies"
		).put(
			"tagsURL",
			PortalUtil.getLayoutFullURL(
				LayoutLocalServiceUtil.getLayoutByFriendlyURL(
					_themeDisplay.getScopeGroupId(), false,
					"/categorization/view-tags"),
				_themeDisplay)
		).put(
			"vocabulariesURL",
			PortalUtil.getLayoutFullURL(
				LayoutLocalServiceUtil.getLayoutByFriendlyURL(
					_themeDisplay.getScopeGroupId(), false,
					"/categorization/view-vocabularies"),
				_themeDisplay)
		).build();
	}

	private String _getEditPermissionsURL() {
		String url = StringPool.BLANK;

		try {
			url = PermissionsURLTag.doTag(
				_themeDisplay.getURLCurrent(), AssetVocabulary.class.getName(),
				"{name}", GroupConstants.DEFAULT_LIVE_GROUP_ID, "{id}",
				LiferayWindowState.POP_UP.toString(), null,
				_httpServletRequest);
		}
		catch (Exception exception) {
			if (_log.isDebugEnabled()) {
				_log.debug(exception);
			}
		}

		return url;
	}

	private static final Log _log = LogFactoryUtil.getLog(
		ViewVocabulariesDisplayContext.class);

	private final HttpServletRequest _httpServletRequest;
	private final ThemeDisplay _themeDisplay;

}