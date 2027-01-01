/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.kernel.search.highlight;

import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.util.ArrayUtil;
import com.liferay.portal.kernel.util.Validator;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * @author Tibor Lipusz
 */
public class HighlightUtil {

	public static final String HIGHLIGHT_TAG_CLOSE = "</liferay-hl>";

	public static final String HIGHLIGHT_TAG_OPEN = "<liferay-hl>";

	public static final String[] HIGHLIGHTS = {
		"<span class=\"highlight mark\">", "</span>"
	};

	public static String highlight(String s, String[] queryTerms) {
		return highlight(s, queryTerms, HIGHLIGHTS[0], HIGHLIGHTS[1]);
	}

	public static String highlight(
		String s, String[] queryTerms, String highlight1, String highlight2) {

		if (Validator.isBlank(s) || ArrayUtil.isEmpty(queryTerms)) {
			return s;
		}

		StringBundler sb = new StringBundler((3 * queryTerms.length) - 1);

		for (int i = 0; i < queryTerms.length; i++) {
			if (i != 0) {
				sb.append(StringPool.PIPE);
			}

			sb.append(Pattern.quote(queryTerms[i].trim()));

			sb.append(_REGEXP_WORD_BOUNDARY);
		}

		Pattern pattern = Pattern.compile(
			sb.toString(), Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);

		return _highlight(s, pattern, highlight1, highlight2);
	}

	private static String _highlight(
		String s, Pattern pattern, String highlight1, String highlight2) {

		Matcher matcher = pattern.matcher(s);

		return matcher.replaceAll(
			matchResult -> Matcher.quoteReplacement(
				highlight1 + matchResult.group() + highlight2));
	}

	private static final String _REGEXP_WORD_BOUNDARY = "\\b";

}