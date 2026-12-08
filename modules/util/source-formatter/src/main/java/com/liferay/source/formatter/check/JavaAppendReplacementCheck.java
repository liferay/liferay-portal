/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.source.formatter.check;

import com.liferay.petra.string.CharPool;
import com.liferay.petra.string.StringBundler;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.kernel.util.Validator;
import com.liferay.source.formatter.parser.JavaTerm;

import java.io.IOException;

import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * @author Shuyang Zhou
 */
public class JavaAppendReplacementCheck extends BaseJavaTermCheck {

	@Override
	public boolean isLiferaySourceCheck() {
		return true;
	}

	@Override
	protected String doProcess(
			String fileName, String absolutePath, JavaTerm javaTerm,
			String fileContent)
		throws IOException {

		String content = javaTerm.getContent();

		if (!content.contains("appendReplacement(") ||
			_isBelowJava9(absolutePath)) {

			return content;
		}

		String strippedContent = _stripCommentsAndLiterals(content);

		Matcher throwsMatcher = _throwsPattern.matcher(strippedContent);

		if (throwsMatcher.find()) {
			return content;
		}

		Matcher matcher = _whileFindPattern.matcher(strippedContent);

		while (matcher.find()) {
			int bodyEndIndex = _getClosingIndex(
				strippedContent, matcher.end() - 1);

			if (bodyEndIndex == -1) {
				continue;
			}

			String body = strippedContent.substring(
				matcher.end(), bodyEndIndex);
			String matcherName = matcher.group(1);

			int appendReplacementIndex = _getAppendReplacementIndex(
				body, matcherName);

			if (appendReplacementIndex == -1) {
				continue;
			}

			appendReplacementIndex += matcher.end();

			Matcher appendReplacementMatcher =
				_appendReplacementPattern.matcher(strippedContent);

			if (!appendReplacementMatcher.find(appendReplacementIndex) ||
				!_isBuilderUsedOnlyByLoop(
					appendReplacementMatcher.start(2),
					appendReplacementMatcher.group(2), bodyEndIndex,
					matcherName, strippedContent, matcher.start())) {

				continue;
			}

			addMessage(
				fileName,
				"Use Matcher.replaceAll(Function) instead of the " +
					"appendReplacement loop",
				javaTerm.getLineNumber(appendReplacementIndex));
		}

		return content;
	}

	@Override
	protected String[] getCheckableJavaTermNames() {
		return new String[] {JAVA_CONSTRUCTOR, JAVA_METHOD, JAVA_STATIC_BLOCK};
	}

	private int _getAppendReplacementIndex(String body, String matcherName) {
		Matcher matcher = _loopControlPattern.matcher(body);

		if (matcher.find()) {
			return -1;
		}

		Pattern pattern = Pattern.compile(
			StringBundler.concat(
				"(?<![\\w$.])", Pattern.quote(matcherName),
				"\\s*(?:=[^=]|\\.\\s*(appendReplacement|appendTail|find|",
				"region|reset|usePattern)\\s*\\()"));

		matcher = pattern.matcher(body);

		int appendReplacementCount = 0;

		while (matcher.find()) {
			if (!Objects.equals(matcher.group(1), "appendReplacement")) {
				return -1;
			}

			appendReplacementCount++;
		}

		if (appendReplacementCount != 1) {
			return -1;
		}

		int lastStatementEndIndex = body.lastIndexOf(CharPool.SEMICOLON);

		if ((lastStatementEndIndex == -1) ||
			Validator.isNotNull(
				StringUtil.trim(body.substring(lastStatementEndIndex + 1)))) {

			return -1;
		}

		int lastStatementStartIndex = _getLastStatementStartIndex(
			body, lastStatementEndIndex);

		while (Character.isWhitespace(body.charAt(lastStatementStartIndex))) {
			lastStatementStartIndex++;
		}

		matcher = _appendReplacementPattern.matcher(body);

		if (!matcher.find(lastStatementStartIndex) ||
			(matcher.start() != lastStatementStartIndex) ||
			!matcherName.equals(matcher.group(1))) {

			return -1;
		}

		int closingIndex = _getClosingIndex(
			body, body.indexOf(CharPool.OPEN_PARENTHESIS, matcher.start()));

		if ((closingIndex == -1) ||
			Validator.isNotNull(
				StringUtil.trim(
					body.substring(closingIndex + 1, lastStatementEndIndex)))) {

			return -1;
		}

		return lastStatementStartIndex;
	}

	private int _getAppendTailIndex(
		String builderName, int bodyEndIndex, String matcherName,
		String content) {

		int statementEndIndex = bodyEndIndex + 1;
		int level = 0;

		while (statementEndIndex < content.length()) {
			char c = content.charAt(statementEndIndex);

			if ((c == CharPool.OPEN_CURLY_BRACE) ||
				(c == CharPool.OPEN_PARENTHESIS)) {

				level++;
			}
			else if ((c == CharPool.CLOSE_CURLY_BRACE) ||
					 (c == CharPool.CLOSE_PARENTHESIS)) {

				level--;

				if (level < 0) {
					return -1;
				}
			}
			else if ((level == 0) && (c == CharPool.SEMICOLON)) {
				break;
			}

			statementEndIndex++;
		}

		Pattern pattern = Pattern.compile(
			StringBundler.concat(
				"(?<![\\w$.])", Pattern.quote(matcherName),
				"\\s*\\.\\s*appendTail\\(\\s*(", Pattern.quote(builderName),
				")\\s*\\)"));

		Matcher matcher = pattern.matcher(
			content.substring(bodyEndIndex + 1, statementEndIndex));

		if (matcher.find()) {
			return bodyEndIndex + 1 + matcher.start(1);
		}

		return -1;
	}

	private int _getClosingIndex(String content, int openingIndex) {
		int level = 0;

		for (int i = openingIndex; i < content.length(); i++) {
			char c = content.charAt(i);

			if ((c == CharPool.OPEN_CURLY_BRACE) ||
				(c == CharPool.OPEN_PARENTHESIS)) {

				level++;
			}
			else if ((c == CharPool.CLOSE_CURLY_BRACE) ||
					 (c == CharPool.CLOSE_PARENTHESIS)) {

				level--;

				if (level == 0) {
					return i;
				}
			}
		}

		return -1;
	}

	private int _getLastStatementStartIndex(
		String body, int lastStatementEndIndex) {

		int level = 0;
		int startIndex = 0;

		for (int i = 0; i < lastStatementEndIndex; i++) {
			char c = body.charAt(i);

			if ((c == CharPool.OPEN_CURLY_BRACE) ||
				(c == CharPool.OPEN_PARENTHESIS)) {

				level++;
			}
			else if ((c == CharPool.CLOSE_CURLY_BRACE) ||
					 (c == CharPool.CLOSE_PARENTHESIS)) {

				level--;

				if ((level == 0) && (c == CharPool.CLOSE_CURLY_BRACE)) {
					startIndex = i + 1;
				}
			}
			else if ((level == 0) && (c == CharPool.SEMICOLON)) {
				startIndex = i + 1;
			}
		}

		return startIndex;
	}

	private boolean _isBelowJava9(String absolutePath) throws IOException {
		String buildGradleContent = getBuildGradleContent(absolutePath);

		if (buildGradleContent == null) {
			return false;
		}

		Matcher matcher = _sourceCompatibilityPattern.matcher(
			buildGradleContent);

		return matcher.find();
	}

	private boolean _isBuilderDeclaration(
		String content, int index, String builderName, int whileIndex) {

		Matcher matcher = _builderDeclarationPattern.matcher(
			content.substring(0, index + builderName.length()));

		if (!matcher.find()) {
			return false;
		}

		matcher = _builderInitializerPattern.matcher(
			content.substring(index + builderName.length()));

		if (!matcher.lookingAt()) {
			return false;
		}

		int level = 0;

		for (int i = index; i < whileIndex; i++) {
			char c = content.charAt(i);

			if (c == CharPool.OPEN_CURLY_BRACE) {
				level++;
			}
			else if (c == CharPool.CLOSE_CURLY_BRACE) {
				level--;

				if (level < 0) {
					return false;
				}
			}
		}

		if (level == 0) {
			return true;
		}

		return false;
	}

	private boolean _isBuilderRead(String content, int index, int endIndex) {
		String after = content.substring(endIndex);

		Matcher matcher = _toStringPattern.matcher(after);

		if (matcher.lookingAt()) {
			return true;
		}

		String before = content.substring(0, index);

		matcher = _returnPattern.matcher(before);

		if (matcher.find() && after.matches("(?s)\\s*;.*")) {
			return true;
		}

		matcher = _argumentPattern.matcher(before);

		if (matcher.find() && after.matches("(?s)\\s*[),].*")) {
			matcher = _appendCallPattern.matcher(before);

			return !matcher.find();
		}

		return false;
	}

	private boolean _isBuilderUsedOnlyByLoop(
		int appendReplacementBuilderIndex, String builderName, int bodyEndIndex,
		String matcherName, String content, int whileIndex) {

		int appendTailIndex = _getAppendTailIndex(
			builderName, bodyEndIndex, matcherName, content);

		if (appendTailIndex == -1) {
			return false;
		}

		Pattern pattern = Pattern.compile(
			"(?<![\\w$.])" + Pattern.quote(builderName) + "(?![\\w$])");

		Matcher matcher = pattern.matcher(content);

		int declarationCount = 0;

		while (matcher.find()) {
			int index = matcher.start();

			if ((index == appendReplacementBuilderIndex) ||
				(index == appendTailIndex)) {

				continue;
			}

			if (index < whileIndex) {
				if (!_isBuilderDeclaration(
						content, index, builderName, whileIndex)) {

					return false;
				}

				declarationCount++;

				continue;
			}

			if ((index < bodyEndIndex) ||
				!_isBuilderRead(content, index, matcher.end())) {

				return false;
			}
		}

		if (declarationCount == 1) {
			return true;
		}

		return false;
	}

	private void _strip(char[] chars, int index) {
		if (chars[index] != CharPool.NEW_LINE) {
			chars[index] = CharPool.SPACE;
		}
	}

	private String _stripCommentsAndLiterals(String content) {
		char[] chars = content.toCharArray();

		int i = 0;

		while (i < chars.length) {
			char c = chars[i];

			if ((c == CharPool.SLASH) && ((i + 1) < chars.length) &&
				(chars[i + 1] == CharPool.SLASH)) {

				while ((i < chars.length) && (chars[i] != CharPool.NEW_LINE)) {
					chars[i++] = CharPool.SPACE;
				}
			}
			else if ((c == CharPool.SLASH) && ((i + 1) < chars.length) &&
					 (chars[i + 1] == CharPool.STAR)) {

				chars[i++] = CharPool.SPACE;
				chars[i++] = CharPool.SPACE;

				while ((i < chars.length) &&
					   !((chars[i] == CharPool.STAR) &&
						 ((i + 1) < chars.length) &&
						 (chars[i + 1] == CharPool.SLASH))) {

					_strip(chars, i++);
				}

				if (i < chars.length) {
					chars[i++] = CharPool.SPACE;
					chars[i++] = CharPool.SPACE;
				}
			}
			else if (content.startsWith("\"\"\"", i)) {
				i += 3;

				while ((i < chars.length) && !content.startsWith("\"\"\"", i)) {
					if ((chars[i] == CharPool.BACK_SLASH) &&
						((i + 1) < chars.length)) {

						_strip(chars, i++);
					}

					_strip(chars, i++);
				}

				i += 3;
			}
			else if ((c == CharPool.APOSTROPHE) || (c == CharPool.QUOTE)) {
				i++;

				while ((i < chars.length) && (chars[i] != c) &&
					   (chars[i] != CharPool.NEW_LINE)) {

					if ((chars[i] == CharPool.BACK_SLASH) &&
						((i + 1) < chars.length)) {

						_strip(chars, i++);
					}

					_strip(chars, i++);
				}

				i++;
			}
			else {
				i++;
			}
		}

		return new String(chars);
	}

	private static final Pattern _appendCallPattern = Pattern.compile(
		"\\.\\s*append(?:Replacement|Tail)\\s*\\(\\s*$");
	private static final Pattern _appendReplacementPattern = Pattern.compile(
		"(?<![\\w$.])([\\w$]+)\\s*\\.\\s*appendReplacement\\s*\\(\\s*" +
			"([\\w$]+)\\s*,");
	private static final Pattern _argumentPattern = Pattern.compile(
		"[(,]\\s*$");
	private static final Pattern _builderDeclarationPattern = Pattern.compile(
		"(?<![\\w$.])(?:final\\s+)?(?:StringBuffer|StringBuilder|var)\\s+" +
			"[\\w$]+$");
	private static final Pattern _builderInitializerPattern = Pattern.compile(
		"\\s*=\\s*new\\s+(?:StringBuffer|StringBuilder)\\s*\\(\\s*" +
			"(?:\\d+|[\\w$.]+\\.length\\(\\s*\\))?\\s*\\)\\s*;");
	private static final Pattern _loopControlPattern = Pattern.compile(
		"(?<![\\w$.])(?:break|continue|return|throw)(?![\\w$])");
	private static final Pattern _returnPattern = Pattern.compile(
		"(?<![\\w$.])return\\s+$");
	private static final Pattern _sourceCompatibilityPattern = Pattern.compile(
		"sourceCompatibility\\s*=\\s*(?:[\"']1\\.\\d+[\"']|" +
			"JavaVersion\\.VERSION_1_\\d+\\b)");
	private static final Pattern _throwsPattern = Pattern.compile(
		"(?<![\\w$.])throws(?![\\w$])");
	private static final Pattern _toStringPattern = Pattern.compile(
		"\\s*\\.\\s*toString\\(\\s*\\)");
	private static final Pattern _whileFindPattern = Pattern.compile(
		"(?<![\\w$.])while\\s*\\(\\s*([\\w$]+)\\s*\\.\\s*find\\(\\s*\\)\\s*" +
			"\\)\\s*\\{");

}