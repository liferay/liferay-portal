/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.layout.markdown.web.internal.display.context;

import com.liferay.configuration.admin.constants.ConfigurationAdminPortletKeys;
import com.liferay.layout.constants.LayoutTypeSettingsConstants;
import com.liferay.petra.function.transform.TransformUtil;
import com.liferay.petra.string.CharPool;
import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.feature.flag.FeatureFlagManagerUtil;
import com.liferay.portal.kernel.language.Language;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.model.LayoutSet;
import com.liferay.portal.kernel.portlet.LiferayPortletRequest;
import com.liferay.portal.kernel.portlet.LiferayPortletResponse;
import com.liferay.portal.kernel.portlet.url.builder.PortletURLBuilder;
import com.liferay.portal.kernel.security.permission.ActionKeys;
import com.liferay.portal.kernel.security.permission.PermissionCheckerFactory;
import com.liferay.portal.kernel.service.UserLocalService;
import com.liferay.portal.kernel.service.permission.LayoutPermission;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.GetterUtil;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.Http;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.MapUtil;
import com.liferay.portal.kernel.util.ParamUtil;
import com.liferay.portal.kernel.util.Portal;
import com.liferay.portal.kernel.util.PrefsProps;
import com.liferay.portal.kernel.util.PropsKeys;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.kernel.util.Validator;
import com.liferay.portal.kernel.util.WebKeys;

import jakarta.portlet.PortletRequest;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * @author Balázs Sáfrány-Kovalik
 */
public class LayoutMarkdownDisplayContext {

	public LayoutMarkdownDisplayContext(
		Language language, Layout layout, LayoutPermission layoutPermission,
		LiferayPortletRequest liferayPortletRequest,
		LiferayPortletResponse liferayPortletResponse,
		PermissionCheckerFactory permissionCheckerFactory, Portal portal,
		PrefsProps prefsProps, UserLocalService userLocalService) {

		_language = language;
		_layout = layout;
		_layoutPermission = layoutPermission;
		_liferayPortletRequest = liferayPortletRequest;
		_liferayPortletResponse = liferayPortletResponse;
		_permissionCheckerFactory = permissionCheckerFactory;
		_portal = portal;
		_prefsProps = prefsProps;
		_userLocalService = userLocalService;
	}

	public String getBackURL() {
		return ParamUtil.getString(_liferayPortletRequest, "backURL");
	}

	public Map<String, Object> getMarkdownSettingsProps() throws Exception {
		ThemeDisplay themeDisplay =
			(ThemeDisplay)_liferayPortletRequest.getAttribute(
				WebKeys.THEME_DISPLAY);

		return HashMapBuilder.<String, Object>put(
			"availableLocales", _getAvailableLocales(themeDisplay)
		).put(
			"defaultLanguageId",
			LocaleUtil.toLanguageId(
				_portal.getSiteDefaultLocale(_layout.getGroupId()))
		).put(
			"guestViewable", _isGuestViewable()
		).put(
			"llmsTxtURL", _getLLMSTxtURL()
		).put(
			"markdownEnabled",
			GetterUtil.getBoolean(
				_layout.getTypeSettingsProperty(
					LayoutTypeSettingsConstants.KEY_MARKDOWN_ENABLED))
		).put(
			"markdownURLs", _getMarkdownURLs(themeDisplay)
		).put(
			"namespace", _liferayPortletResponse.getNamespace()
		).put(
			"published", _layout.isPublished()
		).build();
	}

	public long getPlid() {
		return _layout.getPlid();
	}

	private List<Map<String, Object>> _getAvailableLocales(
		ThemeDisplay themeDisplay) {

		return TransformUtil.transform(
			_language.getAvailableLocales(_layout.getGroupId()),
			locale -> {
				String w3cLanguageId = LocaleUtil.toW3cLanguageId(locale);

				return HashMapBuilder.<String, Object>put(
					"id", LocaleUtil.toLanguageId(locale)
				).put(
					"label", w3cLanguageId
				).put(
					"name", locale.getDisplayName(themeDisplay.getLocale())
				).put(
					"symbol", StringUtil.toLowerCase(w3cLanguageId)
				).build();
			});
	}

	private String _getLLMSTxtURL() {
		Group group = _layout.getGroup();

		if (!FeatureFlagManagerUtil.isEnabled(
				group.getCompanyId(), "LPD-80518")) {

			return null;
		}

		LayoutSet layoutSet = group.getPublicLayoutSet();

		if ((layoutSet == null) ||
			MapUtil.isEmpty(layoutSet.getVirtualHostnames())) {

			return null;
		}

		return PortletURLBuilder.create(
			_portal.getControlPanelPortletURL(
				_liferayPortletRequest, group,
				ConfigurationAdminPortletKeys.SITE_SETTINGS, 0, 0,
				PortletRequest.RENDER_PHASE)
		).setMVCRenderCommandName(
			"/configuration_admin/view_configuration_screen"
		).setParameter(
			"configurationScreenKey", "llms-group-configuration"
		).buildString();
	}

	private String _getMarkdownURL(
		String canonicalURL, Locale locale, int localePrependFriendlyURLStyle,
		Locale siteDefaultLocale) {

		if ((localePrependFriendlyURLStyle == 0) ||
			((localePrependFriendlyURLStyle != 2) &&
			 siteDefaultLocale.equals(locale))) {

			return canonicalURL + ".md";
		}

		int index = canonicalURL.indexOf(Http.PROTOCOL_DELIMITER);

		index = canonicalURL.indexOf(
			CharPool.SLASH, index + Http.PROTOCOL_DELIMITER.length());

		String pathContext = _portal.getPathContext();

		if ((index != -1) && Validator.isNotNull(pathContext) &&
			canonicalURL.startsWith(pathContext, index)) {

			index += pathContext.length();
		}

		if (index == -1) {
			return null;
		}

		return StringBundler.concat(
			canonicalURL.substring(0, index), StringPool.SLASH,
			_portal.getI18nPathLanguageId(
				locale, LocaleUtil.toLanguageId(locale)),
			canonicalURL.substring(index), ".md");
	}

	private Map<String, String> _getMarkdownURLs(ThemeDisplay themeDisplay)
		throws Exception {

		Map<String, String> markdownURLs = new HashMap<>();

		String canonicalURL = _portal.getCanonicalURL(
			_portal.getLayoutFullURL(_layout, themeDisplay), themeDisplay,
			_layout, true, false);

		int localePrependFriendlyURLStyle = _prefsProps.getInteger(
			themeDisplay.getCompanyId(),
			PropsKeys.LOCALE_PREPEND_FRIENDLY_URL_STYLE);

		Locale siteDefaultLocale = _portal.getSiteDefaultLocale(
			_layout.getGroupId());

		String siteDefaultFriendlyURL = _layout.getFriendlyURL(
			siteDefaultLocale);

		String groupURL = canonicalURL;

		if (canonicalURL.endsWith(siteDefaultFriendlyURL)) {
			groupURL = canonicalURL.substring(
				0, canonicalURL.length() - siteDefaultFriendlyURL.length());
		}

		for (Locale locale :
				_language.getAvailableLocales(_layout.getGroupId())) {

			String markdownURL = _getMarkdownURL(
				groupURL.concat(_layout.getFriendlyURL(locale)), locale,
				localePrependFriendlyURLStyle, siteDefaultLocale);

			if (markdownURL == null) {
				continue;
			}

			markdownURLs.put(LocaleUtil.toLanguageId(locale), markdownURL);
		}

		return markdownURLs;
	}

	private boolean _isGuestViewable() throws Exception {
		return _layoutPermission.contains(
			_permissionCheckerFactory.create(
				_userLocalService.getGuestUser(_layout.getCompanyId())),
			_layout, ActionKeys.VIEW);
	}

	private final Language _language;
	private final Layout _layout;
	private final LayoutPermission _layoutPermission;
	private final LiferayPortletRequest _liferayPortletRequest;
	private final LiferayPortletResponse _liferayPortletResponse;
	private final PermissionCheckerFactory _permissionCheckerFactory;
	private final Portal _portal;
	private final PrefsProps _prefsProps;
	private final UserLocalService _userLocalService;

}