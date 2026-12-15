/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.product.navigation.taglib.internal.display.context;

import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.feature.flag.FeatureFlagManagerUtil;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.security.permission.ActionKeys;
import com.liferay.portal.kernel.service.permission.GroupPermissionUtil;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.product.navigation.personal.menu.display.context.PersonalMenuDisplayContext;

import jakarta.servlet.http.HttpServletRequest;

import java.util.Map;

/**
 * @author Gabriel Lima
 */
public class ProductNavigationPersonalMenuTagDisplayContext {

	public ProductNavigationPersonalMenuTagDisplayContext(
		HttpServletRequest httpServletRequest, String label, String size,
		User user) {

		_httpServletRequest = httpServletRequest;
		_label = label;
		_size = size;
		_user = user;

		_themeDisplay = (ThemeDisplay)httpServletRequest.getAttribute(
			WebKeys.THEME_DISPLAY);
	}

	public String getLabel() {
		return _label;
	}

	public Map<String, Object> getProps() throws PortalException {
		PersonalMenuDisplayContext personalMenuDisplayContext =
			new PersonalMenuDisplayContext(_httpServletRequest);

		return HashMapBuilder.<String, Object>putAll(
			personalMenuDisplayContext.getUserProps(_user)
		).put(
			"itemsURL", personalMenuDisplayContext.getItemsURL()
		).put(
			"label", _label
		).put(
			"showColorSchemeButton",
			FeatureFlagManagerUtil.isEnabled(
				_themeDisplay.getCompanyId(), "LPD-57922") &&
			(_themeDisplay.isShowControlPanelIcon() ||
			 GroupPermissionUtil.contains(
				 _themeDisplay.getPermissionChecker(),
				 _themeDisplay.getScopeGroup(),
				 ActionKeys.VIEW_SITE_ADMINISTRATION))
		).put(
			"size", _size
		).build();
	}

	public String getSize() {
		return _size;
	}

	public User getUser() {
		return _user;
	}

	private final HttpServletRequest _httpServletRequest;
	private final String _label;
	private final String _size;
	private final ThemeDisplay _themeDisplay;
	private final User _user;

}