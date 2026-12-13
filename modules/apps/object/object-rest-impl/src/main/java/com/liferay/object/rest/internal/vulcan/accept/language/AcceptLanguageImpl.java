/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.object.rest.internal.vulcan.accept.language;

import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.portal.vulcan.accept.language.AcceptLanguage;

import jakarta.servlet.http.HttpServletRequest;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/**
 * @author Shuyang Zhou
 */
public class AcceptLanguageImpl implements AcceptLanguage {

	public AcceptLanguageImpl(
		HttpServletRequest httpServletRequest, Locale preferredLocale,
		User user) {

		_httpServletRequest = httpServletRequest;
		_preferredLocale = preferredLocale;
		_user = user;
	}

	@Override
	public List<Locale> getLocales() {
		return Arrays.asList(getPreferredLocale());
	}

	@Override
	public String getPreferredLanguageId() {
		return LocaleUtil.toLanguageId(getPreferredLocale());
	}

	@Override
	public Locale getPreferredLocale() {
		if (_preferredLocale != null) {
			return _preferredLocale;
		}

		if (_httpServletRequest != null) {
			Locale locale = (Locale)_httpServletRequest.getAttribute(
				WebKeys.LOCALE);

			if (locale != null) {
				return locale;
			}
		}

		return _user.getLocale();
	}

	@Override
	public boolean isAcceptAllLanguages() {
		return false;
	}

	private final HttpServletRequest _httpServletRequest;
	private final Locale _preferredLocale;
	private final User _user;

}