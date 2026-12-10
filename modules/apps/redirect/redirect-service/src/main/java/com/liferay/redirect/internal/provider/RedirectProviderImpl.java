/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.redirect.internal.provider;

import com.google.re2j.Matcher;
import com.google.re2j.Pattern;

import com.liferay.petra.function.transform.TransformUtil;
import com.liferay.portal.kernel.dao.orm.QueryUtil;
import com.liferay.portal.kernel.util.DateUtil;
import com.liferay.portal.kernel.util.Validator;
import com.liferay.redirect.constants.RedirectEntryConstants;
import com.liferay.redirect.matcher.UserAgentMatcher;
import com.liferay.redirect.model.RedirectEntry;
import com.liferay.redirect.model.RedirectPatternEntry;
import com.liferay.redirect.provider.RedirectProvider;
import com.liferay.redirect.service.RedirectEntryLocalService;

import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Adolfo Pérez
 */
@Component(service = RedirectProvider.class)
public class RedirectProviderImpl implements RedirectProvider {

	@Override
	public Redirect getRedirect(
		long groupId, String friendlyURL, String fullURL, String userAgent) {

		if (friendlyURL.contains("/control_panel/manage")) {
			return null;
		}

		RedirectEntry redirectEntry =
			_redirectEntryLocalService.fetchRedirectEntry(
				groupId, fullURL, false);

		if (redirectEntry == null) {
			redirectEntry = _redirectEntryLocalService.fetchRedirectEntry(
				groupId, friendlyURL, true);
		}

		if (redirectEntry != null) {
			return new RedirectImpl(
				redirectEntry.getDestinationURL(), redirectEntry.isPermanent());
		}

		for (RedirectEntry patternRedirectEntry :
				_redirectEntryLocalService.getRedirectEntries(
					groupId, RedirectEntryConstants.TYPE_PATTERN,
					QueryUtil.ALL_POS, QueryUtil.ALL_POS)) {

			if (_isExpired(patternRedirectEntry) ||
				!_isUserAgentMatch(patternRedirectEntry, userAgent)) {

				continue;
			}

			Pattern pattern = _patterns.computeIfAbsent(
				patternRedirectEntry.getSourceURL(), Pattern::compile);

			Matcher matcher = pattern.matcher(friendlyURL);

			if (matcher.matches()) {
				return new RedirectImpl(
					matcher.replaceFirst(
						patternRedirectEntry.getDestinationURL()),
					patternRedirectEntry.isPermanent());
			}
		}

		return null;
	}

	@Override
	public List<RedirectPatternEntry> getRedirectPatternEntries(long groupId) {
		return TransformUtil.transform(
			_redirectEntryLocalService.getRedirectEntries(
				groupId, RedirectEntryConstants.TYPE_PATTERN, QueryUtil.ALL_POS,
				QueryUtil.ALL_POS),
			redirectEntry -> new RedirectPatternEntry(
				_patterns.computeIfAbsent(
					redirectEntry.getSourceURL(), Pattern::compile),
				redirectEntry.getDestinationURL(),
				redirectEntry.getUserAgent()));
	}

	protected void setCrawlerUserAgentsMatcher(
		UserAgentMatcher userAgentMatcher) {

		_userAgentMatcher = userAgentMatcher;
	}

	protected void setRedirectEntryLocalService(
		RedirectEntryLocalService redirectEntryLocalService) {

		_redirectEntryLocalService = redirectEntryLocalService;
	}

	private boolean _isExpired(RedirectEntry redirectEntry) {
		Date expirationDate = redirectEntry.getExpirationDate();

		if ((expirationDate != null) &&
			(DateUtil.compareTo(expirationDate, DateUtil.newDate()) <= 0)) {

			return true;
		}

		return false;
	}

	private boolean _isUserAgentMatch(
		RedirectEntry redirectEntry, String userAgent) {

		if (Validator.isNull(redirectEntry.getUserAgent()) ||
			Validator.isNull(userAgent) ||
			Objects.equals(
				RedirectEntryConstants.USER_AGENT_ALL,
				redirectEntry.getUserAgent())) {

			return true;
		}

		boolean crawlerUserAgent = _userAgentMatcher.isCrawlerUserAgent(
			userAgent);

		if (crawlerUserAgent &&
			Objects.equals(
				RedirectEntryConstants.USER_AGENT_BOT,
				redirectEntry.getUserAgent())) {

			return true;
		}

		if (!crawlerUserAgent &&
			Objects.equals(
				RedirectEntryConstants.USER_AGENT_HUMAN,
				redirectEntry.getUserAgent())) {

			return true;
		}

		return false;
	}

	private final Map<String, Pattern> _patterns = new ConcurrentHashMap<>();

	@Reference
	private RedirectEntryLocalService _redirectEntryLocalService;

	@Reference
	private UserAgentMatcher _userAgentMatcher;

	private static class RedirectImpl implements Redirect {

		public RedirectImpl(String destinationURL, boolean permanent) {
			_destinationURL = destinationURL;
			_permanent = permanent;
		}

		@Override
		public String getDestinationURL() {
			return _destinationURL;
		}

		@Override
		public boolean isPermanent() {
			return _permanent;
		}

		private final String _destinationURL;
		private final boolean _permanent;

	}

}