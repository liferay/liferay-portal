/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.source.formatter.check;

import com.liferay.petra.string.CharPool;
import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.tools.ToolsUtil;
import com.liferay.source.formatter.check.util.JSPSourceUtil;
import com.liferay.source.formatter.check.util.JavaSourceUtil;

import java.io.File;
import java.io.IOException;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * @author Shuyang Zhou
 */
public class BlankPropertyToStringCheck extends BaseJSPTermsCheck {

	@Override
	protected String doProcess(
			String fileName, String absolutePath, String content)
		throws IOException {

		if (!content.contains("Util.toString(")) {
			return content;
		}

		List<String> importNames = null;
		boolean javaFile = fileName.endsWith(".java");
		String packageName = StringPool.BLANK;

		if (javaFile) {
			importNames = JavaSourceUtil.getImportNames(content);
			packageName = JavaSourceUtil.getPackageName(content);
		}
		else {
			importNames = _getJSPImportNames(fileName, content);
		}

		String stringUtilClassName = _getStringUtilClassName(
			absolutePath, importNames, javaFile, packageName);

		if (stringUtilClassName == null) {
			return content;
		}

		boolean petraStringUtil = stringUtilClassName.equals(
			_CLASS_NAME_PETRA_STRING_UTIL);

		if (petraStringUtil && !javaFile &&
			!_hasStringPool(importNames, packageName)) {

			return content;
		}

		boolean converted = false;
		boolean defaultDelimiterAdded = false;
		int x = 0;

		while (true) {
			Matcher matcher = _toStringPattern.matcher(content);

			if (!matcher.find(x)) {
				break;
			}

			x = matcher.start() + 1;

			if (fileName.endsWith("/" + matcher.group(1) + "Test.java") ||
				!_isKernelUtilClass(
					matcher.group(1), importNames, packageName) ||
				!isJavaSource(content, matcher.start(), true) ||
				_isComment(content, matcher.start()) ||
				(javaFile &&
				 ToolsUtil.isInsideQuotes(content, matcher.start()))) {

				continue;
			}

			int openParenthesisPosition = matcher.end() - 1;

			List<Integer> argumentEndPositions = _getArgumentEndPositions(
				content, openParenthesisPosition);

			if ((argumentEndPositions == null) ||
				((argumentEndPositions.size() != 2) &&
				 (argumentEndPositions.size() != 3))) {

				continue;
			}

			String property = content.substring(
				argumentEndPositions.get(0) + 1, argumentEndPositions.get(1));

			Matcher whitespaceMatcher = _whitespacePattern.matcher(property);

			if (!_blankProperties.contains(whitespaceMatcher.replaceAll(""))) {
				continue;
			}

			StringBundler sb = new StringBundler(4);

			sb.append("StringUtil.merge(");
			sb.append(
				content.substring(
					openParenthesisPosition + 1, argumentEndPositions.get(0)));

			if (argumentEndPositions.size() == 3) {
				String delimiter = content.substring(
					argumentEndPositions.get(1) + 1,
					argumentEndPositions.get(2));

				delimiter = StringUtil.trim(delimiter);

				if (petraStringUtil || !delimiter.equals("StringPool.COMMA")) {
					sb.append(
						content.substring(
							argumentEndPositions.get(1),
							argumentEndPositions.get(2)));
				}
			}
			else if (petraStringUtil) {
				sb.append(", StringPool.COMMA");

				defaultDelimiterAdded = true;
			}

			sb.append(StringPool.CLOSE_PARENTHESIS);

			int lastPosition = argumentEndPositions.get(
				argumentEndPositions.size() - 1);

			content =
				content.substring(0, matcher.start()) + sb +
					content.substring(lastPosition + 1);

			converted = true;
		}

		if (!converted || !javaFile) {
			return content;
		}

		if (!petraStringUtil &&
			!packageName.equals(_PACKAGE_NAME_KERNEL_UTIL)) {

			content = JavaSourceUtil.addImports(
				content, _CLASS_NAME_KERNEL_STRING_UTIL);
		}

		if (defaultDelimiterAdded &&
			!_hasStringPool(importNames, packageName)) {

			content = JavaSourceUtil.addImports(
				content, "com.liferay.petra.string.StringPool");
		}

		return content;
	}

	private List<Integer> _getArgumentEndPositions(
		String content, int openParenthesisPosition) {

		int level = 0;
		List<Integer> positions = new ArrayList<>();

		for (int i = openParenthesisPosition + 1; i < content.length(); i++) {
			char c = content.charAt(i);

			if ((c == CharPool.APOSTROPHE) || (c == CharPool.QUOTE)) {
				i = _getClosingQuotePosition(content, i);

				if (i == -1) {
					return null;
				}

				continue;
			}

			if ((c == CharPool.SLASH) && ((i + 1) < content.length())) {
				char nextChar = content.charAt(i + 1);

				if ((nextChar == CharPool.SLASH) ||
					(nextChar == CharPool.STAR)) {

					return null;
				}
			}

			if ((c == CharPool.OPEN_CURLY_BRACE) ||
				(c == CharPool.OPEN_BRACKET) ||
				(c == CharPool.OPEN_PARENTHESIS)) {

				level++;
			}
			else if ((c == CharPool.CLOSE_CURLY_BRACE) ||
					 (c == CharPool.CLOSE_BRACKET) ||
					 (c == CharPool.CLOSE_PARENTHESIS)) {

				if (level > 0) {
					level--;

					continue;
				}

				if (c != CharPool.CLOSE_PARENTHESIS) {
					return null;
				}

				positions.add(i);

				return positions;
			}
			else if ((c == CharPool.COMMA) && (level == 0)) {
				positions.add(i);
			}
		}

		return null;
	}

	private int _getClosingQuotePosition(String content, int quotePosition) {
		if (content.startsWith("\"\"\"", quotePosition)) {
			return -1;
		}

		char quote = content.charAt(quotePosition);

		for (int i = quotePosition + 1; i < content.length(); i++) {
			char c = content.charAt(i);

			if (c == CharPool.BACK_SLASH) {
				i++;
			}
			else if (c == quote) {
				return i;
			}
			else if (c == CharPool.NEW_LINE) {
				return -1;
			}
		}

		return -1;
	}

	private List<String> _getJSPImportNames(String fileName, String content)
		throws IOException {

		populateContentsMap(fileName, content);

		List<String> fileNames = new ArrayList<>();

		fileNames.add(fileName);

		Map<String, String> contentsMap = getContentsMap();

		fileNames = JSPSourceUtil.addIncludedAndReferencedFileNames(
			fileNames, new HashSet<String>(), contentsMap, ".*\\.jspf");

		List<String> importNames = new ArrayList<>();

		for (String curFileName : fileNames) {
			curFileName = StringUtil.replace(
				curFileName, CharPool.BACK_SLASH, CharPool.SLASH);

			String curContent = contentsMap.get(curFileName);

			if (curContent == null) {
				if (!curFileName.equals(fileName)) {
					continue;
				}

				curContent = content;
			}

			Matcher matcher = _jspImportPattern.matcher(curContent);

			while (matcher.find()) {
				importNames.add(matcher.group(1));
			}
		}

		return importNames;
	}

	private String _getStringUtilClassName(
		String absolutePath, List<String> importNames, boolean javaFile,
		String packageName) {

		if (packageName.equals(_PACKAGE_NAME_KERNEL_UTIL)) {
			return _CLASS_NAME_KERNEL_STRING_UTIL;
		}

		if (packageName.equals(_PACKAGE_NAME_PETRA_STRING)) {
			return _CLASS_NAME_PETRA_STRING_UTIL;
		}

		String stringUtilClassName = null;

		for (String importName : importNames) {
			if (!importName.endsWith(".StringUtil")) {
				continue;
			}

			if ((stringUtilClassName != null) &&
				!stringUtilClassName.equals(importName)) {

				return null;
			}

			stringUtilClassName = importName;
		}

		if (stringUtilClassName == null) {
			if (!javaFile) {
				return null;
			}

			File file = new File(absolutePath);

			File stringUtilFile = new File(
				file.getParentFile(), "StringUtil.java");

			if (stringUtilFile.exists()) {
				return null;
			}

			return _CLASS_NAME_KERNEL_STRING_UTIL;
		}

		if (stringUtilClassName.equals(_CLASS_NAME_KERNEL_STRING_UTIL) ||
			stringUtilClassName.equals(_CLASS_NAME_PETRA_STRING_UTIL)) {

			return stringUtilClassName;
		}

		return null;
	}

	private boolean _hasStringPool(
		List<String> importNames, String packageName) {

		if (packageName.equals(_PACKAGE_NAME_PETRA_STRING)) {
			return true;
		}

		for (String importName : importNames) {
			if (importName.endsWith(".StringPool")) {
				return true;
			}
		}

		return false;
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

	private boolean _isKernelUtilClass(
		String className, List<String> importNames, String packageName) {

		if (packageName.equals(_PACKAGE_NAME_KERNEL_UTIL) ||
			importNames.contains(_PACKAGE_NAME_KERNEL_UTIL + "." + className)) {

			return true;
		}

		return false;
	}

	private static final String _CLASS_NAME_KERNEL_STRING_UTIL =
		"com.liferay.portal.kernel.util.StringUtil";

	private static final String _CLASS_NAME_PETRA_STRING_UTIL =
		"com.liferay.petra.string.StringUtil";

	private static final String _PACKAGE_NAME_KERNEL_UTIL =
		"com.liferay.portal.kernel.util";

	private static final String _PACKAGE_NAME_PETRA_STRING =
		"com.liferay.petra.string";

	private static final List<String> _blankProperties = Arrays.asList(
		"\"\"", "(String)null", "StringPool.BLANK", "StringPool.NULL");
	private static final Pattern _jspImportPattern = Pattern.compile(
		"import=\"([\\w.]+)\"");
	private static final Pattern _toStringPattern = Pattern.compile(
		"(?<![\\w.])(ArrayUtil|ListUtil)\\.toString\\(");
	private static final Pattern _whitespacePattern = Pattern.compile("\\s+");

}