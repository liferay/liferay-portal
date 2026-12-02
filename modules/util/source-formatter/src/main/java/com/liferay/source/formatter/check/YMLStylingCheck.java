/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.source.formatter.check;

import com.liferay.petra.io.unsync.UnsyncBufferedReader;
import com.liferay.petra.io.unsync.UnsyncStringReader;
import com.liferay.petra.string.CharPool;
import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.kernel.util.Validator;
import com.liferay.source.formatter.check.util.SourceUtil;
import com.liferay.source.formatter.check.util.YMLSourceUtil;

import java.io.IOException;

import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * @author Alan Huang
 */
public class YMLStylingCheck extends BaseFileCheck {

	@Override
	protected String doProcess(
			String fileName, String absolutePath, String content)
		throws IOException {

		content = content.trim();

		if (content.endsWith("\n---")) {
			content = content.substring(0, content.length() - 4);
		}

		if (content.startsWith("---\n")) {
			content = content.substring(4);
		}

		content = content.replaceAll(
			"(\\A|\n)( *#)@? ?(review)(\\Z|\n)", "$1$2 @$3$4");
		content = _formatDescription(content);
		content = _formatFlowSequences(content);

		return _formatQuotes(content);
	}

	private boolean _containsLogicalOperator(String s) {
		if (s.contains("!") || s.contains("&&") || s.contains("||")) {
			return true;
		}

		return false;
	}

	private String _fixBooleanValue(String s) {
		if (_isBooleanFalse(s)) {
			return "false";
		}

		if (_isBooleanTrue(s)) {
			return "true";
		}

		return s;
	}

	private String _fixNullValue(String s) {
		if (_isNullValue(s)) {
			return "null";
		}

		return s;
	}

	private String _fixQuotes(String s) {
		if (Validator.isNull(s) || (s.length() == 1)) {
			return s;
		}

		if ((s.charAt(0) == CharPool.APOSTROPHE) &&
			(s.charAt(s.length() - 1) == CharPool.APOSTROPHE)) {

			if (s.length() == 2) {
				return StringPool.QUOTE + StringPool.QUOTE;
			}

			String unquotedValue = s.substring(1, s.length() - 1);

			unquotedValue = StringUtil.replace(unquotedValue, "''", "'");
			unquotedValue = StringUtil.replace(unquotedValue, "\"", "\\\"");

			s = CharPool.QUOTE + unquotedValue + CharPool.QUOTE;
		}

		if ((s.charAt(0) == CharPool.QUOTE) &&
			(s.charAt(s.length() - 1) == CharPool.QUOTE)) {

			if (s.length() == 2) {
				return s;
			}

			String unquotedValue = s.substring(1, s.length() - 1);

			if (unquotedValue.contains(": ") || unquotedValue.contains("\\") ||
				unquotedValue.contains("{{") || unquotedValue.endsWith(":") ||
				unquotedValue.matches("-?\\d+(\\.\\d*)?") ||
				unquotedValue.startsWith("#") ||
				unquotedValue.startsWith("%") ||
				unquotedValue.startsWith("&") ||
				unquotedValue.startsWith("*") ||
				unquotedValue.startsWith("[") ||
				unquotedValue.startsWith("{") ||
				_containsLogicalOperator(unquotedValue) ||
				_isBooleanValue(unquotedValue) || _isNullValue(unquotedValue)) {

				return s;
			}

			return s.substring(1, s.length() - 1);
		}

		return s;
	}

	private String _formatDescription(String content) {
		content = content.replaceAll(
			"(\\A|\n)( *)(description:) (?!\\|-)(.+)(\\Z|\n)",
			"$1$2$3\n    $2$4$5");
		content = content.replaceAll("(\\A|\n) *description:\n +\"\"", "");

		StringBuffer sb = new StringBuffer();

		Matcher matcher = _descriptionPattern.matcher(content);

		while (matcher.find()) {
			String description = matcher.group(3);

			String trimmedDescription = StringUtil.trim(
				description.replaceAll("\n +", StringPool.SPACE));

			if (!trimmedDescription.startsWith("\"") &&
				!trimmedDescription.startsWith("'") &&
				trimmedDescription.contains(": ")) {

				continue;
			}

			String newDescription = StringBundler.concat(
				StringPool.NEW_LINE, matcher.group(2), StringPool.FOUR_SPACES,
				trimmedDescription);

			if (description.equals(newDescription)) {
				continue;
			}

			String replacement = StringUtil.replaceFirst(
				matcher.group(), description, newDescription);

			matcher.appendReplacement(
				sb, Matcher.quoteReplacement(replacement));
		}

		matcher.appendTail(sb);

		return sb.toString();
	}

	private String _formatFlowSequences(String content) throws IOException {
		try (UnsyncBufferedReader unsyncBufferedReader =
				new UnsyncBufferedReader(new UnsyncStringReader(content))) {

			String blockStyleLeadingSpaces = null;
			boolean insideBlockStyle = false;
			String line = null;
			int lineNumber = 0;

			while ((line = unsyncBufferedReader.readLine()) != null) {
				lineNumber++;

				if (insideBlockStyle) {
					String leadingSpaces = SourceUtil.getLeadingSpaces(line);

					if (Validator.isNull(line) ||
						(leadingSpaces.length() >
							blockStyleLeadingSpaces.length())) {

						continue;
					}

					insideBlockStyle = false;
				}

				if (YMLSourceUtil.isBlockStyle(line)) {
					blockStyleLeadingSpaces = SourceUtil.getLeadingSpaces(line);
					insideBlockStyle = true;

					continue;
				}

				Matcher matcher = _flowSequencePattern.matcher(line);

				if (!matcher.matches()) {
					continue;
				}

				String blockSequence = _getBlockSequence(
					matcher.group(1) + StringPool.FOUR_SPACES,
					matcher.group(3));

				if (blockSequence == null) {
					continue;
				}

				return StringUtil.replaceFirst(
					content, line,
					StringBundler.concat(
						matcher.group(1), matcher.group(2), StringPool.COLON,
						blockSequence),
					getLineStartPos(content, lineNumber));
			}
		}

		return content;
	}

	private String _formatQuotes(String content) throws IOException {
		try (UnsyncBufferedReader unsyncBufferedReader =
				new UnsyncBufferedReader(new UnsyncStringReader(content))) {

			String blockStyleLeadingSpaces = null;
			boolean insideBlockStyle = false;
			String leadingSpaces = null;
			String line = null;
			int lineNumber = 0;
			String trimmedLine = null;

			while ((line = unsyncBufferedReader.readLine()) != null) {
				lineNumber++;

				String previousTrimmedLine = trimmedLine;

				trimmedLine = StringUtil.trimLeading(line);

				if (insideBlockStyle) {
					leadingSpaces = SourceUtil.getLeadingSpaces(line);

					if (leadingSpaces.length() >
							blockStyleLeadingSpaces.length()) {

						continue;
					}

					insideBlockStyle = false;
				}

				if (YMLSourceUtil.isBlockStyle(line)) {
					blockStyleLeadingSpaces = SourceUtil.getLeadingSpaces(line);
					insideBlockStyle = true;
				}

				int x = trimmedLine.indexOf(": ");

				if (x == -1) {
					if (!Objects.equals(previousTrimmedLine, "-")) {
						continue;
					}

					String newValue = _fixQuotes(trimmedLine);

					if (trimmedLine.equals(newValue)) {
						continue;
					}

					return StringUtil.replaceFirst(
						content, trimmedLine, newValue,
						getLineStartPos(content, lineNumber));
				}

				String key = trimmedLine.substring(0, x);

				String newKey = _fixQuotes(key);

				if (!key.equals(newKey)) {
					return StringUtil.replaceFirst(
						content, key, newKey,
						getLineStartPos(content, lineNumber));
				}

				String value = trimmedLine.substring(x + 2);

				String newValue = _fixQuotes(value);

				newValue = _fixBooleanValue(newValue);
				newValue = _fixNullValue(newValue);

				if (value.equals(newValue)) {
					continue;
				}

				return StringUtil.replaceFirst(
					content, ": " + value, ": " + newValue,
					getLineStartPos(content, lineNumber));
			}
		}

		return content;
	}

	private String _getBlockSequence(
		String indent, String flowSequenceEntries) {

		if (flowSequenceEntries.contains("[") ||
			flowSequenceEntries.contains("]") ||
			flowSequenceEntries.contains("{")) {

			return null;
		}

		StringBundler sb = new StringBundler();

		for (String value : StringUtil.split(flowSequenceEntries)) {
			value = StringUtil.trim(value);

			if (Validator.isNull(value)) {
				continue;
			}

			char firstChar = value.charAt(0);
			char lastChar = value.charAt(value.length() - 1);

			if (((firstChar == CharPool.APOSTROPHE) ||
				 (firstChar == CharPool.QUOTE) ||
				 (lastChar == CharPool.APOSTROPHE) ||
				 (lastChar == CharPool.QUOTE)) &&
				((value.length() == 1) || (firstChar != lastChar))) {

				return null;
			}

			sb.append(StringPool.NEW_LINE);
			sb.append(indent);
			sb.append(StringPool.DASH);
			sb.append(StringPool.NEW_LINE);
			sb.append(indent);
			sb.append(StringPool.FOUR_SPACES);
			sb.append(value);
		}

		if (sb.index() == 0) {
			return null;
		}

		return sb.toString();
	}

	private boolean _isBooleanFalse(String s) {
		if (StringUtil.equalsIgnoreCase(s, "false") ||
			StringUtil.equalsIgnoreCase(s, "no") ||
			StringUtil.equalsIgnoreCase(s, "off")) {

			return true;
		}

		return false;
	}

	private boolean _isBooleanTrue(String s) {
		if (StringUtil.equalsIgnoreCase(s, "on") ||
			StringUtil.equalsIgnoreCase(s, "true") ||
			StringUtil.equalsIgnoreCase(s, "yes")) {

			return true;
		}

		return false;
	}

	private boolean _isBooleanValue(String s) {
		if (_isBooleanFalse(s) || _isBooleanTrue(s)) {
			return true;
		}

		return false;
	}

	private boolean _isNullValue(String s) {
		if (s.equals("NULL") || s.equals("Null") || s.equals("null") ||
			s.equals("~")) {

			return true;
		}

		return false;
	}

	private static final Pattern _descriptionPattern = Pattern.compile(
		"(\\A|\n)( *)description:((?!\n.+:\n)(\n\\2 +.+)+)");
	private static final Pattern _flowSequencePattern = Pattern.compile(
		"( *)([^#:]+): \\[(.*)\\]");

}