/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.osb.faro.web.internal.servlet.filter;

import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.feature.flag.FeatureFlagManagerUtil;
import com.liferay.portal.kernel.log.Log;
import com.liferay.portal.kernel.log.LogFactoryUtil;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.security.auth.CompanyThreadLocal;
import com.liferay.portal.kernel.service.GroupLocalService;
import com.liferay.portal.kernel.servlet.BaseFilter;
import com.liferay.portal.kernel.util.GetterUtil;
import com.liferay.portal.kernel.util.HttpComponentsUtil;
import com.liferay.portal.kernel.util.Portal;
import com.liferay.portal.kernel.util.URLCodec;
import com.liferay.portal.kernel.util.Validator;

import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Eudaldo Alonso
 */
@Component(
	property = {
		"before-filter=Virtual Host Filter", "dispatcher=REQUEST",
		"servlet-context-name=", "servlet-filter-name=Workspace URL Filter",
		"url-pattern=/workspace/*"
	},
	service = Filter.class
)
public class WorkspaceURLServletFilter extends BaseFilter {

	@Override
	public boolean isFilterEnabled(
		HttpServletRequest httpServletRequest,
		HttpServletResponse httpServletResponse) {

		return FeatureFlagManagerUtil.isEnabled(
			CompanyThreadLocal.getCompanyId(), "LPD-114293");
	}

	@Override
	protected Log getLog() {
		return _log;
	}

	@Override
	protected void processFilter(
			HttpServletRequest httpServletRequest,
			HttpServletResponse httpServletResponse, FilterChain filterChain)
		throws Exception {

		httpServletResponse.sendRedirect(
			_portal.getPathContext() + _getRedirectURL(httpServletRequest));
	}

	private Group _fetchGroup(String groupKey) {
		long companyId = CompanyThreadLocal.getCompanyId();

		Group group = _groupLocalService.fetchFriendlyURLGroup(
			companyId, StringPool.SLASH + groupKey);

		if (group == null) {
			group = _groupLocalService.fetchGroup(GetterUtil.getLong(groupKey));
		}

		if ((group == null) || (group.getCompanyId() != companyId)) {
			return null;
		}

		return group;
	}

	private String _getRedirectURL(HttpServletRequest httpServletRequest) {
		String pathContext = _portal.getPathContext();
		String requestURI = httpServletRequest.getRequestURI();

		String path = requestURI.substring(
			pathContext.length() + "/workspace".length());

		if (path.endsWith(StringPool.SLASH)) {
			path = path.substring(0, path.length() - 1);
		}

		String url = _getURL(path, "/web/guest", _guestRules);

		if (url == null) {
			url = _getWorkspaceURL(path);
		}

		String queryString = httpServletRequest.getQueryString();

		if (Validator.isNull(queryString)) {
			return url;
		}

		if (url.contains(StringPool.QUESTION)) {
			return url + StringPool.AMPERSAND + queryString;
		}

		return url + StringPool.QUESTION + queryString;
	}

	private String _getURL(String path, String prefix, Rule[] rules) {
		for (Rule rule : rules) {
			Pattern pattern = rule.getPattern();

			Matcher matcher = pattern.matcher(path);

			if (!matcher.matches()) {
				continue;
			}

			String url = prefix + rule.getPage();

			String[] parameterNames = rule.getParameterNames();

			for (int i = 0; i < parameterNames.length; i++) {
				String value = matcher.group(i + 1);

				if (value == null) {
					continue;
				}

				url = HttpComponentsUtil.addParameter(
					url, parameterNames[i], URLCodec.decodeURL(value));
			}

			return url;
		}

		return null;
	}

	private String _getWorkspaceURL(String path) {
		Matcher matcher = _workspacePattern.matcher(path);

		if (!matcher.matches()) {
			return "/web/guest/workspaces";
		}

		Group group = _fetchGroup(matcher.group(1));

		if (group == null) {
			return "/web/guest/workspaces";
		}

		String url = "/web" + group.getFriendlyURL();

		String channelId = matcher.group(2);

		if (channelId == null) {
			return url;
		}

		return HttpComponentsUtil.addParameter(url, "channelId", channelId);
	}

	private static final Log _log = LogFactoryUtil.getLog(
		WorkspaceURLServletFilter.class);

	private static final Rule[] _guestRules = {
		new Rule("/select-account", "/add"),
		new Rule("/add-workspace", "/add/trial"),
		new Rule("/select-account", "/select-account"),
		new Rule("/add-workspace", "/([^/]+)/add", "corpProjectUuid")
	};
	private static final Pattern _workspacePattern = Pattern.compile(
		"/([^/]+)(?:/(\\d+))?(/.*)?");

	@Reference
	private GroupLocalService _groupLocalService;

	@Reference
	private Portal _portal;

	private static class Rule {

		public String getPage() {
			return _page;
		}

		public String[] getParameterNames() {
			return _parameterNames;
		}

		public Pattern getPattern() {
			return _pattern;
		}

		private Rule(String page, String regex, String... parameterNames) {
			_page = page;
			_parameterNames = parameterNames;

			_pattern = Pattern.compile(regex);
		}

		private final String _page;
		private final String[] _parameterNames;
		private final Pattern _pattern;

	}

}