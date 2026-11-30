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
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.HttpComponentsUtil;
import com.liferay.portal.kernel.util.Portal;
import com.liferay.portal.kernel.util.URLCodec;
import com.liferay.portal.kernel.util.Validator;

import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.util.Collections;
import java.util.Map;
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

			Map<String, String> parameters = rule.getParameters();

			for (Map.Entry<String, String> entry : parameters.entrySet()) {
				url = HttpComponentsUtil.addParameter(
					url, entry.getKey(), entry.getValue());
			}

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

		String sectionPath = matcher.group(3);

		if (sectionPath == null) {
			sectionPath = StringPool.BLANK;
		}

		String prefix = "/web" + group.getFriendlyURL();

		String url = _getURL(sectionPath, prefix, _workspaceRules);

		if (url == null) {
			url = prefix;
		}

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
	private static final Rule[] _workspaceRules = {
		new Rule("/assets", "/assets(?:/[^/]+)?"),
		new Rule(
			"/asset-accounts",
			"/assets/([^/]+)/([^/]+)/accounts/([^/]+)(?:/([^/]+))?" +
				"(?:/([^/]+))?",
			"assetType", "assetId", "touchpoint", "title", "type"),
		new Rule(
			"/asset-known-individuals",
			"/assets/([^/]+)/([^/]+)/known-individuals/([^/]+)(?:/([^/]+))?" +
				"(?:/([^/]+))?",
			"assetType", "assetId", "touchpoint", "title", "type"),
		new Rule(
			"/asset",
			"/assets/([^/]+)/([^/]+)/[^/]+/([^/]+)(?:/([^/]+))?(?:/([^/]+))?",
			"assetType", "assetId", "touchpoint", "title", "type"),
		new Rule("/campaigns", "/campaigns"),
		new Rule("/campaign", "/campaigns/([^/]+)", "id"),
		new Rule("/accounts", "/contacts(?:/accounts)?"),
		new Rule(
			"/account-activities", "/contacts/accounts/([^/]+)/activities",
			"id"),
		new Rule(
			"/account-profile", "/contacts/accounts/([^/]+)/profile", "id"),
		new Rule("/account", "/contacts/accounts/([^/]+)(?:/.*)?", "id"),
		new Rule("/individuals", "/contacts/individuals"),
		new Rule(
			"/individuals-distribution", "/contacts/individuals/distribution"),
		new Rule("/individuals-interests", "/contacts/individuals/interests"),
		new Rule(
			"/individuals-interest", "/contacts/individuals/interests/([^/]+)",
			"interestId"),
		new Rule(
			"/known-individuals", "/contacts/individuals/known-individuals"),
		new Rule(
			"/individual-details",
			"/contacts/individuals/known-individuals/([^/]+)/details", "id"),
		new Rule(
			"/individual-interests",
			"/contacts/individuals/known-individuals/([^/]+)/interests", "id"),
		new Rule(
			"/individual-interest",
			"/contacts/individuals/known-individuals/([^/]+)/interests/([^/]+)",
			"id", "interestId"),
		new Rule(
			"/individual-segments",
			"/contacts/individuals/known-individuals/([^/]+)/segments", "id"),
		new Rule(
			"/individual",
			"/contacts/individuals/known-individuals/([^/]+)(?:/.*)?", "id"),
		new Rule("/segments", "/contacts/segments"),
		new Rule("/edit-segment", "/contacts/segments/create"),
		new Rule(
			"/segment-distribution", "/contacts/segments/([^/]+)/distribution",
			"id"),
		new Rule("/edit-segment", "/contacts/segments/([^/]+)/edit", "id"),
		new Rule(
			"/segment-interests", "/contacts/segments/([^/]+)/interests", "id"),
		new Rule(
			"/segment-interest",
			"/contacts/segments/([^/]+)/interests/([^/]+)(?:/([^/]+))?", "id",
			"interestId", "tabId"),
		new Rule(
			"/segment-membership", "/contacts/segments/([^/]+)/membership",
			"id"),
		new Rule("/segment", "/contacts/segments/([^/]+)(?:/.*)?", "id"),
		new Rule("/events", "/event-analysis"),
		new Rule("/edit-event-analysis", "/event-analysis/create"),
		new Rule("/edit-event-analysis", "/event-analysis/([^/]+)", "id"),
		new Rule("/lifecycles", "/lifecycle"),
		new Rule("/edit-lifecycle", "/lifecycle/new"),
		new Rule(
			"/edit-lifecycle", "/lifecycle/([^/]+)/duplicate",
			"sourceLifecycleId"),
		new Rule("/edit-lifecycle", "/lifecycle/([^/]+)/edit", "lifecycleId"),
		new Rule("/lifecycle", "/lifecycle/([^/]+)", "lifecycleId"),
		new Rule("/settings", "/settings"),
		new Rule("/tokens", "/settings/apis(?:/tokens)?"),
		new Rule("/data-privacy", "/settings/data-privacy"),
		new Rule(
			"/data-privacy",
			HashMapBuilder.put(
				"view", "request-log"
			).build(),
			"/settings/data-privacy/request-log"),
		new Rule(
			"/data-privacy",
			HashMapBuilder.put(
				"view", "suppressed-users"
			).build(),
			"/settings/data-privacy/suppressed-users"),
		new Rule("/data-sources", "/settings/data-source"),
		new Rule("/configure-csv", "/settings/data-source/csv"),
		new Rule(
			"/configure-csv", "/settings/data-source/csv/([^/]+)",
			"fileVersionId"),
		new Rule(
			"/delete-data-source", "/settings/data-source/([^/]+)/delete",
			"id"),
		new Rule(
			"/edit-data-source", "/settings/data-source/([^/]+)/edit", "id"),
		new Rule(
			"/data-source-onboarding",
			"/settings/data-source/([^/]+)/onboarding", "id"),
		new Rule("/data-source", "/settings/data-source/([^/]+)(?:/.*)?", "id"),
		new Rule("/definitions", "/settings/definitions"),
		new Rule("/behaviors", "/settings/definitions/behaviors"),
		new Rule(
			"/event-attributes",
			"/settings/definitions/event-attributes(?:/global)?"),
		new Rule(
			"/event-attributes",
			HashMapBuilder.put(
				"tab", "local"
			).build(),
			"/settings/definitions/event-attributes/local"),
		new Rule(
			"/event-attribute",
			"/settings/definitions/event-attributes/([^/]+)", "attributeId"),
		new Rule(
			"/event-definitions", "/settings/definitions/events(?:/default)?"),
		new Rule(
			"/event-definitions",
			HashMapBuilder.put(
				"tab", "block-list"
			).build(),
			"/settings/definitions/events/block-list"),
		new Rule(
			"/event-definitions",
			HashMapBuilder.put(
				"tab", "custom"
			).build(),
			"/settings/definitions/events/custom"),
		new Rule(
			"/event-definition", "/settings/definitions/events/([^/]+)",
			"eventId"),
		new Rule(
			"/individual-attributes",
			"/settings/definitions/individual-attributes"),
		new Rule("/interest-topics", "/settings/definitions/interest-topics"),
		new Rule("/definitions-search", "/settings/definitions/search"),
		new Rule("/feature-flags", "/settings/feature-flags"),
		new Rule("/properties", "/settings/properties"),
		new Rule("/property", "/settings/properties/([^/]+)", "id"),
		new Rule("/recommendations", "/settings/recommendations"),
		new Rule(
			"/edit-recommendation",
			"/settings/recommendations/create-item-similarity-model"),
		new Rule(
			"/edit-recommendation", "/settings/recommendations/([^/]+)/edit",
			"jobId"),
		new Rule(
			"/recommendation", "/settings/recommendations/([^/]+)", "jobId"),
		new Rule("/usage", "/settings/usage"),
		new Rule("/users", "/settings/users"),
		new Rule("/access-requests", "/settings/users/requests"),
		new Rule("/workspace-settings", "/settings/workspace"),
		new Rule("/sites", "/sites"),
		new Rule("/site-interests", "/sites/interests"),
		new Rule("/site-interest", "/sites/interests/([^/]+)", "interestId"),
		new Rule("/pages", "/sites/pages"),
		new Rule(
			"/page-accounts", "/sites/pages/accounts/([^/]+)(?:/([^/]+))?",
			"touchpoint", "title"),
		new Rule(
			"/page-known-individuals",
			"/sites/pages/known-individuals/([^/]+)(?:/([^/]+))?", "touchpoint",
			"title"),
		new Rule(
			"/page-path", "/sites/pages/path/([^/]+)(?:/([^/]+))?",
			"touchpoint", "title"),
		new Rule(
			"/page-overview", "/sites/pages/[^/]+/([^/]+)(?:/([^/]+))?",
			"touchpoint", "title"),
		new Rule("/search-terms", "/sites/search-terms"),
		new Rule("/tests", "/tests"),
		new Rule("/test", "/tests/overview/([^/]+)", "id")
	};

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

		public Map<String, String> getParameters() {
			return _parameters;
		}

		public Pattern getPattern() {
			return _pattern;
		}

		private Rule(
			String page, Map<String, String> parameters, String regex,
			String... parameterNames) {

			_page = page;
			_parameters = parameters;
			_parameterNames = parameterNames;

			_pattern = Pattern.compile(regex);
		}

		private Rule(String page, String regex, String... parameterNames) {
			this(page, Collections.emptyMap(), regex, parameterNames);
		}

		private final String _page;
		private final String[] _parameterNames;
		private final Map<String, String> _parameters;
		private final Pattern _pattern;

	}

}