/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.frontend.data.set.url;

import com.liferay.portal.kernel.util.Validator;

import java.util.HashSet;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * @author Juanjo Fernandez
 */
public class FDSAPIURLUtil {

	public static Set<String> getTokenNames(String apiURL) {
		Set<String> tokenNames = new HashSet<>();

		if (Validator.isNull(apiURL)) {
			return tokenNames;
		}

		Matcher matcher = _pattern.matcher(apiURL);

		while (matcher.find()) {
			tokenNames.add(matcher.group(1));
		}

		return tokenNames;
	}

	public static boolean hasTokens(String apiURL) {
		if (Validator.isNull(apiURL)) {
			return false;
		}

		Matcher matcher = _pattern.matcher(apiURL);

		return matcher.find();
	}

	private static final Pattern _pattern = Pattern.compile("\\{(.*?)\\}");

}