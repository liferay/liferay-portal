/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.source.formatter.check;

import com.liferay.petra.string.CharPool;
import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.util.StringUtil;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * @author Alan Huang
 */
public class SHMultilineConditionIndentationCheck extends BaseFileCheck {

	@Override
	protected String doProcess(
		String fileName, String absolutePath, String content) {

		String[] lines = content.split(StringPool.NEW_LINE);

		StringBundler sb = new StringBundler(lines.length * 3);

		String expectedIndent = null;

		for (String line : lines) {
			if (expectedIndent != null) {
				sb.append(expectedIndent);
				sb.append(StringUtil.trimLeading(line));
				sb.append(StringPool.NEW_LINE);

				Matcher matcher = _conditionContinuationPattern.matcher(line);

				if (!matcher.find()) {
					expectedIndent = null;
				}

				continue;
			}

			sb.append(line);
			sb.append(StringPool.NEW_LINE);

			Matcher matcher = _conditionContinuationPattern.matcher(line);

			if (!matcher.find()) {
				continue;
			}

			matcher = _conditionKeywordPattern.matcher(line);

			if (!matcher.find()) {
				continue;
			}

			String keyword = matcher.group(2);

			expectedIndent = _getExpectedIndent(
				matcher.group(1), keyword.length() + 1);
		}

		if (sb.index() > 0) {
			sb.setIndex(sb.index() - 1);
		}

		return sb.toString();
	}

	private String _getExpectedIndent(String tabs, int width) {
		StringBundler sb = new StringBundler(tabs);

		for (int i = 0; i < (width / 4); i++) {
			sb.append(CharPool.TAB);
		}

		for (int i = 0; i < (width % 4); i++) {
			sb.append(CharPool.SPACE);
		}

		return sb.toString();
	}

	private static final Pattern _conditionContinuationPattern =
		Pattern.compile("(&&|\\|\\|)( \\\\)?$");
	private static final Pattern _conditionKeywordPattern = Pattern.compile(
		"^(\t*)(elif|if|until|while) ");

}