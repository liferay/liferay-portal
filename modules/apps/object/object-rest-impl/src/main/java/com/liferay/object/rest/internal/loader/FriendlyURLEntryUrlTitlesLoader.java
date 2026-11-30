/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.object.rest.internal.loader;

import com.liferay.friendly.url.model.FriendlyURLEntryUrlTitles;
import com.liferay.friendly.url.service.FriendlyURLEntryLocalService;
import com.liferay.portal.kernel.util.LocaleUtil;

import java.util.Locale;
import java.util.Map;

/**
 * @author Shuyang Zhou
 */
public class FriendlyURLEntryUrlTitlesLoader {

	public FriendlyURLEntryUrlTitlesLoader(
		long classNameId,
		FriendlyURLEntryLocalService friendlyURLEntryLocalService,
		long[] objectEntryIds) {

		_classNameId = classNameId;
		_friendlyURLEntryLocalService = friendlyURLEntryLocalService;
		_objectEntryIds = objectEntryIds;
	}

	public String getURLTitle(long objectEntryId, Locale locale) {
		FriendlyURLEntryUrlTitles friendlyURLEntryUrlTitles =
			_getFriendlyURLEntryUrlTitles(objectEntryId);

		if (friendlyURLEntryUrlTitles == null) {
			return null;
		}

		return friendlyURLEntryUrlTitles.getUrlTitle(
			LocaleUtil.toLanguageId(locale));
	}

	public Map<String, String> getURLTitleMap(long objectEntryId) {
		FriendlyURLEntryUrlTitles friendlyURLEntryUrlTitles =
			_getFriendlyURLEntryUrlTitles(objectEntryId);

		if (friendlyURLEntryUrlTitles == null) {
			return null;
		}

		return friendlyURLEntryUrlTitles.getLanguageIdToUrlTitleMap();
	}

	private FriendlyURLEntryUrlTitles _getFriendlyURLEntryUrlTitles(
		long objectEntryId) {

		if (_friendlyURLEntryUrlTitlesMap == null) {
			_friendlyURLEntryUrlTitlesMap =
				_friendlyURLEntryLocalService.
					getMainFriendlyURLEntryUrlTitlesMap(
						_classNameId, _objectEntryIds);
		}

		return _friendlyURLEntryUrlTitlesMap.get(objectEntryId);
	}

	private final long _classNameId;
	private final FriendlyURLEntryLocalService _friendlyURLEntryLocalService;
	private Map<Long, FriendlyURLEntryUrlTitles> _friendlyURLEntryUrlTitlesMap;
	private final long[] _objectEntryIds;

}