/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.layout.markdown.converter.internal.servlet.filter;

import com.liferay.layout.constants.LayoutTypeSettingsConstants;
import com.liferay.layout.markdown.converter.LayoutMarkdownConverter;
import com.liferay.layout.renderer.LayoutPreviewRenderer;
import com.liferay.petra.lang.SafeCloseable;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.change.tracking.CTCollectionThreadLocal;
import com.liferay.portal.kernel.feature.flag.FeatureFlagManagerUtil;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.model.LayoutConstants;
import com.liferay.portal.kernel.security.auth.CompanyThreadLocal;
import com.liferay.portal.kernel.security.permission.ActionKeys;
import com.liferay.portal.kernel.security.permission.PermissionCheckerFactoryUtil;
import com.liferay.portal.kernel.service.GroupLocalService;
import com.liferay.portal.kernel.service.LayoutLocalService;
import com.liferay.portal.kernel.service.UserLocalService;
import com.liferay.portal.kernel.service.permission.LayoutPermission;
import com.liferay.portal.kernel.servlet.ServletResponseUtil;
import com.liferay.portal.kernel.util.GetterUtil;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.Portal;
import com.liferay.portal.kernel.util.Validator;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.portal.servlet.filters.BasePortalFilter;
import com.liferay.segments.service.SegmentsExperienceLocalService;

import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.util.Locale;
import java.util.Objects;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Balázs Sáfrány-Kovalik
 */
@Component(
	property = {
		"dispatcher=FORWARD", "dispatcher=REQUEST", "servlet-context-name=",
		"servlet-filter-name=Layout Markdown Filter", "url-pattern=/*"
	},
	service = Filter.class
)
public class LayoutMarkdownFilter extends BasePortalFilter {

	@Override
	protected void processFilter(
			HttpServletRequest httpServletRequest,
			HttpServletResponse httpServletResponse, FilterChain filterChain)
		throws Exception {

		String markdown = _getMarkdown(httpServletRequest);

		if (markdown == null) {
			processFilter(
				LayoutMarkdownFilter.class.getName(), httpServletRequest,
				httpServletResponse, filterChain);

			return;
		}

		httpServletResponse.setContentType("text/markdown; charset=UTF-8");

		ServletResponseUtil.write(httpServletResponse, markdown);
	}

	private Layout _fetchLayout(long companyId, String path) {
		int index = path.indexOf(StringPool.SLASH, 1);

		if (index == -1) {
			return null;
		}

		Group group = _groupLocalService.fetchFriendlyURLGroup(
			companyId, path.substring(0, index));

		if (group == null) {
			return null;
		}

		String friendlyURL = path.substring(index);

		Layout layout = _layoutLocalService.fetchLayoutByFriendlyURL(
			group.getGroupId(), false, friendlyURL);

		if (layout != null) {
			return null;
		}

		return _layoutLocalService.fetchLayoutByFriendlyURL(
			group.getGroupId(), false,
			friendlyURL.substring(0, friendlyURL.length() - 3));
	}

	private Locale _getLocale(
			HttpServletRequest httpServletRequest, Layout layout)
		throws Exception {

		String languageId = (String)httpServletRequest.getAttribute(
			WebKeys.I18N_LANGUAGE_ID);

		if (Validator.isNotNull(languageId)) {
			Locale locale = LocaleUtil.fromLanguageId(languageId, true, false);

			if (locale != null) {
				return locale;
			}
		}

		return _portal.getSiteDefaultLocale(layout.getGroupId());
	}

	private String _getMarkdown(HttpServletRequest httpServletRequest)
		throws Exception {

		String requestURI = httpServletRequest.getRequestURI();

		if (!requestURI.endsWith(".md")) {
			return null;
		}

		long companyId = CompanyThreadLocal.getCompanyId();

		if (!FeatureFlagManagerUtil.isEnabled(companyId, "LPD-100037")) {
			return null;
		}

		String pathFriendlyURLPublic = _portal.getPathFriendlyURLPublic();
		String pathProxy = _portal.getPathProxy();

		String pathFriendlyURL = pathFriendlyURLPublic.substring(
			pathProxy.length());

		if (!requestURI.startsWith(pathFriendlyURL + StringPool.SLASH)) {
			return null;
		}

		try (SafeCloseable safeCloseable =
				CTCollectionThreadLocal.setProductionModeWithSafeCloseable()) {

			Layout layout = _fetchLayout(
				companyId, requestURI.substring(pathFriendlyURL.length()));

			if ((layout == null) || layout.isDraftLayout() ||
				!layout.isPublished() || layout.isSystem() ||
				!Objects.equals(
					layout.getType(), LayoutConstants.TYPE_CONTENT) ||
				!GetterUtil.getBoolean(
					layout.getTypeSettingsProperty(
						LayoutTypeSettingsConstants.KEY_MARKDOWN_ENABLED)) ||
				!_layoutPermission.contains(
					PermissionCheckerFactoryUtil.create(
						_userLocalService.getGuestUser(companyId)),
					layout, ActionKeys.VIEW)) {

				return null;
			}

			return _layoutMarkdownConverter.convert(
				_layoutPreviewRenderer.renderContent(
					_layoutLocalService.getLayout(layout.getPlid()),
					_getLocale(httpServletRequest, layout),
					_segmentsExperienceLocalService.
						fetchDefaultSegmentsExperienceId(layout.getPlid())));
		}
	}

	@Reference
	private GroupLocalService _groupLocalService;

	@Reference
	private LayoutLocalService _layoutLocalService;

	@Reference
	private LayoutMarkdownConverter _layoutMarkdownConverter;

	@Reference
	private LayoutPermission _layoutPermission;

	@Reference
	private LayoutPreviewRenderer _layoutPreviewRenderer;

	@Reference
	private Portal _portal;

	@Reference
	private SegmentsExperienceLocalService _segmentsExperienceLocalService;

	@Reference
	private UserLocalService _userLocalService;

}