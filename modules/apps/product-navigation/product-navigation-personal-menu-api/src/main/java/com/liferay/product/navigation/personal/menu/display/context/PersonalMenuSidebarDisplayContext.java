/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.product.navigation.personal.menu.display.context;

import com.liferay.portal.kernel.feature.flag.FeatureFlagManagerUtil;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.WebKeys;

import jakarta.servlet.http.HttpServletRequest;

import java.util.Map;

/**
 * @author Gabriel Lima
 */
public class PersonalMenuSidebarDisplayContext {

	public PersonalMenuSidebarDisplayContext(
		HttpServletRequest httpServletRequest) {

		_httpServletRequest = httpServletRequest;
	}

	public Map<String, Object> getProps() {
		ThemeDisplay themeDisplay =
			(ThemeDisplay)_httpServletRequest.getAttribute(
				WebKeys.THEME_DISPLAY);

		User user = themeDisplay.getUser();

		if (!FeatureFlagManagerUtil.isEnabled(
				themeDisplay.getCompanyId(), "LPD-88120") ||
			user.isOnDemandUser()) {

			return null;
		}

		PersonalMenuDisplayContext personalMenuDisplayContext =
			new PersonalMenuDisplayContext(_httpServletRequest);

		return HashMapBuilder.<String, Object>putAll(
			personalMenuDisplayContext.getUserProps(user)
		).put(
			"itemsURL", personalMenuDisplayContext::getItemsURL
		).put(
			"notificationsCount",
			personalMenuDisplayContext::getNotificationsCount
		).put(
			"notificationsURL", personalMenuDisplayContext::getNotificationsURL
		).put(
			"showColorSchemeButton",
			FeatureFlagManagerUtil.isEnabled(
				themeDisplay.getCompanyId(), "LPD-57922")
		).build();
	}

	private final HttpServletRequest _httpServletRequest;

}