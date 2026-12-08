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

		int bracketColumn = -1;
		int conditionColumn = -1;

		for (String line : lines) {
			if (conditionColumn != -1) {
				int column = conditionColumn;

				if (bracketColumn != -1) {
					column = bracketColumn;
				}

				line =
					_getExpectedIndent(column) + StringUtil.trimLeading(line);
			}

			sb.append(line);
			sb.append(StringPool.NEW_LINE);

			Matcher matcher = _conditionContinuationPattern.matcher(line);

			if (!matcher.find()) {
				bracketColumn = -1;
				conditionColumn = -1;

				continue;
			}

			if (conditionColumn == -1) {
				matcher = _conditionKeywordPattern.matcher(line);

				if (!matcher.find()) {
					continue;
				}

				conditionColumn = _getColumn(line, matcher.end());
			}

			matcher = _doubleBracketPattern.matcher(line);

			while (matcher.find()) {
				if (matcher.group(1) == null) {
					bracketColumn = -1;
				}
				else {
					bracketColumn = _getColumn(line, matcher.end());
				}
			}
		}

		if (sb.index() > 0) {
			sb.setIndex(sb.index() - 1);
		}

		return sb.toString();
	}

	private int _getColumn(String line, int index) {
		int column = 0;

		for (int i = 0; i < index; i++) {
			if (line.charAt(i) == CharPool.TAB) {
				column = ((column / 4) + 1) * 4;
			}
			else {
				column++;
			}
		}

		return column;
	}

	private String _getExpectedIndent(int column) {
		StringBundler sb = new StringBundler((column / 4) + (column % 4));

		for (int i = 0; i < (column / 4); i++) {
			sb.append(CharPool.TAB);
		}

		for (int i = 0; i < (column % 4); i++) {
			sb.append(CharPool.SPACE);
		}

		return sb.toString();
	}

	private static final Pattern _conditionContinuationPattern =
		Pattern.compile("(&&|\\|\\|)( \\\\)?$");
	private static final Pattern _conditionKeywordPattern = Pattern.compile(
		"^\t*(elif|if|until|while) ");
	private static final Pattern _doubleBracketPattern = Pattern.compile(
		"(\\[\\[ )|\\]\\]");

}