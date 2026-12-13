/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.source.formatter.check;

import com.liferay.petra.string.CharPool;
import com.liferay.petra.string.StringBundler;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.tools.ToolsUtil;
import com.liferay.source.formatter.check.util.JavaSourceUtil;

import java.util.Arrays;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * @author Shuyang Zhou
 */
public class BlankPropertyToStringCheck extends BaseFileCheck {

	@Override
	protected String doProcess(
		String fileName, String absolutePath, String content) {

		if (fileName.endsWith("/ArrayUtilTest.java") ||
			fileName.endsWith("/ListUtilTest.java") ||
			(!content.contains("ArrayUtil.toString(") &&
			 !content.contains("ListUtil.toString("))) {

			return content;
		}

		Matcher matcher = _toStringPattern.matcher(content);

		while (matcher.find()) {
			if (!isJavaSource(content, matcher.start(), true) ||
				_isComment(content, matcher.start())) {

				continue;
			}

			if (fileName.endsWith(".java") &&
				(ToolsUtil.isInsideQuotes(content, matcher.start()) ||
				 ((matcher.group(1) == null) &&
				  !content.contains(
					  "import com.liferay.portal.kernel.util." +
						  matcher.group(2) + ";") &&
				  !content.contains(
					  "package com.liferay.portal.kernel.util;")))) {

				continue;
			}

			String methodCall = JavaSourceUtil.getMethodCall(
				content.substring(matcher.start()), 0);

			if (methodCall.isEmpty() || methodCall.contains("\"\"\"") ||
				methodCall.contains("//") || methodCall.contains("/*")) {

				continue;
			}

			List<String> parameters = JavaSourceUtil.splitParameters(
				JavaSourceUtil.getParameters(methodCall));

			if ((parameters.size() != 2) && (parameters.size() != 3)) {
				continue;
			}

			Matcher whitespaceMatcher = _whitespacePattern.matcher(
				parameters.get(1));

			if (!_blankProperties.contains(whitespaceMatcher.replaceAll(""))) {
				continue;
			}

			addMessage(
				fileName,
				StringBundler.concat(
					"Use StringUtil.merge instead of ", matcher.group(2),
					".toString with a blank property"),
				getLineNumber(content, matcher.start()));
		}

		return content;
	}

	private boolean _isComment(String content, int position) {
		int index = content.lastIndexOf(CharPool.NEW_LINE, position);

		String linePrefix = StringUtil.trim(
			content.substring(index + 1, position));

		if (linePrefix.startsWith("*") || linePrefix.startsWith("/*") ||
			linePrefix.contains("//")) {

			return true;
		}

		return false;
	}

	private static final List<String> _blankProperties = Arrays.asList(
		"\"\"", "(String)null", "StringPool.BLANK", "StringPool.NULL");
	private static final Pattern _toStringPattern = Pattern.compile(
		"(?<![\\w.])(com\\.liferay\\.portal\\.kernel\\.util\\.)?" +
			"(ArrayUtil|ListUtil)\\.toString\\(");
	private static final Pattern _whitespacePattern = Pattern.compile("\\s+");

}