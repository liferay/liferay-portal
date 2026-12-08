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

		StringBundler sb = new StringBundler(lines.length * 2);

		int bracketIndentWidth = -1;
		int conditionIndentWidth = -1;

		for (String line : lines) {
			if (conditionIndentWidth != -1) {
				int indentWidth = conditionIndentWidth;

				if (bracketIndentWidth != -1) {
					indentWidth = bracketIndentWidth;
				}

				line =
					_getExpectedIndent(indentWidth) +
						StringUtil.trimLeading(line);
			}

			sb.append(line);
			sb.append(StringPool.NEW_LINE);

			Matcher matcher = _conditionContinuationPattern.matcher(line);

			if (!matcher.find()) {
				bracketIndentWidth = -1;
				conditionIndentWidth = -1;

				continue;
			}

			if (conditionIndentWidth == -1) {
				matcher = _conditionKeywordPattern.matcher(line);

				if (!matcher.find()) {
					continue;
				}

				conditionIndentWidth = _getWidth(matcher.end(), line);
			}

			matcher = _doubleBracketPattern.matcher(line);

			while (matcher.find()) {
				if (matcher.group(1) == null) {
					bracketIndentWidth = -1;
				}
				else {
					bracketIndentWidth = _getWidth(matcher.end(), line);
				}
			}
		}

		if (sb.index() > 0) {
			sb.setIndex(sb.index() - 1);
		}

		return sb.toString();
	}

	private String _getExpectedIndent(int width) {
		StringBundler sb = new StringBundler((width / 4) + (width % 4));

		for (int i = 0; i < (width / 4); i++) {
			sb.append(CharPool.TAB);
		}

		for (int i = 0; i < (width % 4); i++) {
			sb.append(CharPool.SPACE);
		}

		return sb.toString();
	}

	private int _getWidth(int index, String line) {
		int width = 0;

		for (int i = 0; i < index; i++) {
			if (line.charAt(i) == CharPool.TAB) {
				width = ((width / 4) + 1) * 4;
			}
			else {
				width++;
			}
		}

		return width;
	}

	private static final Pattern _conditionContinuationPattern =
		Pattern.compile("(&&|\\|\\|)( \\\\)?$");
	private static final Pattern _conditionKeywordPattern = Pattern.compile(
		"^\t*(elif|if|until|while) ");
	private static final Pattern _doubleBracketPattern = Pattern.compile(
		"(\\[\\[ )|\\]\\]");

}