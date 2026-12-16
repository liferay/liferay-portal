/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.site.cms.site.initializer.internal.display.context;

import com.liferay.fragment.util.configuration.FragmentEntryMenuDisplayConfiguration;
import com.liferay.headless.asset.library.resource.v1_0.AssetLibraryResource;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.json.JSONArray;
import com.liferay.portal.kernel.json.JSONFactory;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.json.JSONUtil;
import com.liferay.portal.kernel.license.util.EntitlementManagerUtil;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.security.permission.resource.PortletResourcePermission;
import com.liferay.portal.kernel.theme.NavItem;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.ListUtil;
import com.liferay.portal.kernel.util.SessionClicks;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.kernel.util.Validator;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.product.navigation.personal.menu.display.context.PersonalMenuSidebarDisplayContext;
import com.liferay.site.cms.site.initializer.internal.util.CMSSidebarUtil;
import com.liferay.site.navigation.taglib.servlet.taglib.util.NavItemUtil;

import jakarta.servlet.http.HttpServletRequest;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * @author Mario Leandro
 */
public class CMSSidebarDisplayContext {

	public CMSSidebarDisplayContext(
		AssetLibraryResource.Factory assetLibraryResourceFactory,
		HttpServletRequest httpServletRequest, JSONFactory jsonFactory,
		PortletResourcePermission portletResourcePermission, boolean preview,
		String primaryNavigationSource, String secondaryNavigationSource,
		boolean showBanner, boolean showSpaces) {

		_assetLibraryResourceFactory = assetLibraryResourceFactory;
		_httpServletRequest = httpServletRequest;
		_jsonFactory = jsonFactory;
		_portletResourcePermission = portletResourcePermission;
		_preview = preview;
		_primaryNavigationSource = primaryNavigationSource;
		_secondaryNavigationSource = secondaryNavigationSource;
		_showBanner = showBanner;
		_showSpaces = showSpaces;

		_themeDisplay = (ThemeDisplay)httpServletRequest.getAttribute(
			WebKeys.THEME_DISPLAY);
	}

	public Map<String, Object> getProps() throws Exception {
		return HashMapBuilder.<String, Object>put(
			"expandedKeys", _getExpandedKeys()
		).put(
			"expandedKeysSessionKey", _SESSION_KEY_SIDEBAR_EXPANDED_KEYS
		).put(
			"navigationId", "com_liferay_site_cms_site_initializer_sidebar"
		).put(
			"personalMenu",
			() -> {
				PersonalMenuSidebarDisplayContext
					personalMenuSidebarDisplayContext =
						new PersonalMenuSidebarDisplayContext(
							_httpServletRequest);

				return personalMenuSidebarDisplayContext.getProps();
			}
		).put(
			"preview", _preview
		).put(
			"sections", _getSections()
		).put(
			"showBanner", _showBanner && EntitlementManagerUtil.isFreeTier()
		).put(
			"sidebarStateSessionKey", CMSSidebarUtil.SESSION_KEY_SIDEBAR_STATE
		).put(
			"visible", isVisible()
		).build();
	}

	public boolean isVisible() {
		return CMSSidebarUtil.isSidebarOpen(_httpServletRequest);
	}

	private List<String> _getExpandedKeys() {
		String expandedKeysString = SessionClicks.get(
			_httpServletRequest, _SESSION_KEY_SIDEBAR_EXPANDED_KEYS,
			StringPool.BLANK);

		if (Validator.isNull(expandedKeysString)) {
			return null;
		}

		return ListUtil.fromArray(StringUtil.split(expandedKeysString));
	}

	private List<NavItem> _getNavItems(String source) throws Exception {
		FragmentEntryMenuDisplayConfiguration
			fragmentEntryMenuDisplayConfiguration =
				new FragmentEntryMenuDisplayConfiguration(
					_themeDisplay.getCompanyId(), source,
					_themeDisplay.getScopeGroupId());

		long siteNavigationMenuId =
			fragmentEntryMenuDisplayConfiguration.getSiteNavigationMenuId();

		return NavItemUtil.getNavItems(
			NavItemUtil.getBranchNavItems(
				_httpServletRequest, siteNavigationMenuId),
			_httpServletRequest,
			fragmentEntryMenuDisplayConfiguration.getNavigationMenuMode(),
			fragmentEntryMenuDisplayConfiguration.getRootItemId(),
			fragmentEntryMenuDisplayConfiguration.getRootItemLevel(),
			fragmentEntryMenuDisplayConfiguration.getRootItemType(),
			siteNavigationMenuId);
	}

	private JSONArray _getNavItemsJSONArray(int level, List<NavItem> navItems)
		throws Exception {

		if (level > 2) {
			return JSONUtil.putAll();
		}

		Layout layout = _themeDisplay.getLayout();

		return JSONUtil.toJSONArray(
			navItems,
			navItem -> {
				Layout navLayout = navItem.getLayout();

				if ((navLayout != null) && navLayout.isHidden()) {
					return null;
				}

				JSONObject jsonObject = JSONUtil.put(
					"icon", navItem.getDisplayIcon()
				).put(
					"id", String.valueOf(navItem.getLayoutId())
				).put(
					"label", navItem.getUnescapedName()
				).put(
					"selected",
					navItem.isChildSelected() || navItem.isSelected() ||
					((navLayout != null) &&
					 navLayout.isChildSelected(true, layout))
				);

				if (navItem.isBrowsable()) {
					return jsonObject.put("href", navItem.getRegularURL());
				}

				JSONArray itemsJSONArray = _getNavItemsJSONArray(
					level + 1, navItem.getChildren());

				if (itemsJSONArray.length() == 0) {
					return null;
				}

				return jsonObject.put("items", itemsJSONArray);
			});
	}

	private String _getNavigationActiveKey(JSONArray navItemsJSONArray) {
		String activeKey = StringPool.BLANK;

		for (int i = 0; i < navItemsJSONArray.length(); i++) {
			JSONObject navItemJSONObject = navItemsJSONArray.getJSONObject(i);

			if (navItemJSONObject.getBoolean("selected")) {
				activeKey = navItemJSONObject.getString("id");
			}

			JSONArray itemsJSONArray = navItemJSONObject.getJSONArray("items");

			if (itemsJSONArray == null) {
				continue;
			}

			String childActiveKey = _getNavigationActiveKey(itemsJSONArray);

			if (Validator.isNull(childActiveKey)) {
				continue;
			}

			activeKey = childActiveKey;
		}

		return activeKey;
	}

	private List<String> _getNavigationExpandedKeys(
		JSONArray navItemsJSONArray) {

		List<String> expandedKeys = new ArrayList<>();

		for (int i = 0; i < navItemsJSONArray.length(); i++) {
			JSONObject navItemJSONObject = navItemsJSONArray.getJSONObject(i);

			JSONArray itemsJSONArray = navItemJSONObject.getJSONArray("items");

			if (itemsJSONArray == null) {
				continue;
			}

			expandedKeys.add(navItemJSONObject.getString("id"));

			expandedKeys.addAll(_getNavigationExpandedKeys(itemsJSONArray));
		}

		return expandedKeys;
	}

	private Map<String, Object> _getNavigationSection(
		String key, JSONArray navItemsJSONArray) {

		return HashMapBuilder.<String, Object>put(
			"key", key
		).put(
			"props",
			HashMapBuilder.<String, Object>put(
				"active", _getNavigationActiveKey(navItemsJSONArray)
			).put(
				"expandedKeys", _getNavigationExpandedKeys(navItemsJSONArray)
			).put(
				"navItems", navItemsJSONArray
			).build()
		).put(
			"type", "navigation"
		).build();
	}

	private List<Map<String, Object>> _getSections() throws Exception {
		List<Map<String, Object>> sections = new ArrayList<>();

		if (Validator.isNotNull(_primaryNavigationSource)) {
			sections.add(
				_getNavigationSection(
					"primary",
					_getNavItemsJSONArray(
						1, _getNavItems(_primaryNavigationSource))));
		}

		if (_showSpaces) {
			sections.add(
				HashMapBuilder.<String, Object>put(
					"key", "spaces"
				).put(
					"props",
					() -> {
						ViewSpacesDisplayContext viewSpacesDisplayContext =
							new ViewSpacesDisplayContext(
								_assetLibraryResourceFactory,
								_httpServletRequest, _jsonFactory,
								_portletResourcePermission);

						return viewSpacesDisplayContext.getProps();
					}
				).put(
					"type", "spaces"
				).build());
		}

		if (Validator.isNotNull(_secondaryNavigationSource)) {
			sections.add(
				_getNavigationSection(
					"secondary",
					_getNavItemsJSONArray(
						1, _getNavItems(_secondaryNavigationSource))));
		}

		return sections;
	}

	private static final String _SESSION_KEY_SIDEBAR_EXPANDED_KEYS =
		"com.liferay.site.cms.site.initializer_sidebarExpandedKeys";

	private final AssetLibraryResource.Factory _assetLibraryResourceFactory;
	private final HttpServletRequest _httpServletRequest;
	private final JSONFactory _jsonFactory;
	private final PortletResourcePermission _portletResourcePermission;
	private final boolean _preview;
	private final String _primaryNavigationSource;
	private final String _secondaryNavigationSource;
	private final boolean _showBanner;
	private final boolean _showSpaces;
	private final ThemeDisplay _themeDisplay;

}