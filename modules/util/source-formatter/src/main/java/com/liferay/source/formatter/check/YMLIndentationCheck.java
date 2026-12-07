/**
 * SPDX-FileCopyrightText: (c) 2025 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.source.formatter.check;

import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.source.formatter.check.util.SourceUtil;
import com.liferay.source.formatter.check.util.YMLSourceUtil;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * @author Alan Huang
 */
public class YMLIndentationCheck extends BaseFileCheck {

	@Override
	protected String doProcess(
		String fileName, String absolutePath, String content) {

		_checkTemplateDirectiveIndentation(fileName, content);

		return _fixIndentation(content);
	}

	private void _checkTemplateDirectiveIndentation(
		String fileName, String content) {

		String[] lines = content.split("\n");

		List<String> openTemplateDirectiveLeadingSpacesList = new ArrayList<>();

		for (int i = 0; i < lines.length; i++) {
			String line = lines[i];

			String trimmedLine = StringUtil.trim(line);

			if (trimmedLine.isEmpty()) {
				continue;
			}

			Matcher matcher = _templateDirectivePattern.matcher(trimmedLine);

			if (!matcher.matches()) {
				continue;
			}

			String leadingSpaces = SourceUtil.getLeadingSpaces(line);

			if (matcher.group(1) == null) {
				if (openTemplateDirectiveLeadingSpacesList.isEmpty()) {
					continue;
				}

				String openTemplateDirectiveLeadingSpaces =
					openTemplateDirectiveLeadingSpacesList.get(
						openTemplateDirectiveLeadingSpacesList.size() - 1);

				if (!leadingSpaces.equals(openTemplateDirectiveLeadingSpaces)) {
					addMessage(
						fileName,
						"Template directive should be aligned with its " +
							"opening directive",
						i + 1);
				}

				if (matcher.group(2) != null) {
					openTemplateDirectiveLeadingSpacesList.remove(
						openTemplateDirectiveLeadingSpacesList.size() - 1);
				}

				continue;
			}

			openTemplateDirectiveLeadingSpacesList.add(leadingSpaces);

			String nextContentLeadingSpaces = _getNextContentLeadingSpaces(
				lines, i);

			if ((nextContentLeadingSpaces == null) ||
				leadingSpaces.equals(nextContentLeadingSpaces)) {

				continue;
			}

			addMessage(
				fileName,
				"Template directive should be aligned with the content it " +
					"wraps",
				i + 1);
		}
	}

	private String _fixIndentation(String content) {
		String[] lines = content.split("\n");

		if (lines.length == 1) {
			return StringUtil.trimLeading(lines[0]);
		}

		List<String> definitions = new ArrayList<>();

		StringBundler sb1 = new StringBundler();

		String leadingSpaces = StringPool.BLANK;
		int leadingSpacesLength = 0;

		for (int i = 0; i < lines.length; i++) {
			String line = lines[i];

			if (i == 0) {
				leadingSpaces = SourceUtil.getLeadingSpaces(line);

				leadingSpacesLength = leadingSpaces.length();

				sb1.append(line);
				sb1.append("\n");

				continue;
			}

			if ((line.length() == 0) || line.matches(" +")) {
				sb1.append(line);
				sb1.append("\n");

				continue;
			}

			if (line.charAt(leadingSpacesLength) != ' ') {
				if (sb1.index() > 0) {
					sb1.setIndex(sb1.index() - 1);
				}

				definitions.add(sb1.toString());

				sb1.setIndex(0);
			}

			sb1.append(line);
			sb1.append("\n");
		}

		if (sb1.index() > 0) {
			sb1.setIndex(sb1.index() - 1);

			definitions.add(sb1.toString());
		}

		sb1.setIndex(0);

		for (String definition : definitions) {
			lines = definition.split("\n");

			if (lines.length == 1) {
				sb1.append(StringUtil.trimLeading(definition));
				sb1.append("\n");

				continue;
			}

			String firstLine = lines[0];

			if (YMLSourceUtil.isBlockStyle(firstLine)) {
				sb1.append(StringUtil.trimLeading(firstLine));
				sb1.append("\n");

				leadingSpacesLength = -1;

				for (int i = 1; i < lines.length; i++) {
					String line = lines[i];

					if ((line.length() > 0) && !line.matches(" +")) {
						leadingSpaces = SourceUtil.getLeadingSpaces(line);

						leadingSpacesLength = leadingSpaces.length();

						break;
					}
				}

				for (int i = 1; i < lines.length; i++) {
					String line = lines[i];

					if ((line.length() == 0) || line.matches(" +")) {
						sb1.append("\n");

						continue;
					}

					sb1.append(StringPool.FOUR_SPACES);

					if (leadingSpacesLength != -1) {
						sb1.append(line.substring(leadingSpacesLength));
					}
					else {
						sb1.append(StringUtil.trimLeading(line));
					}

					sb1.append("\n");
				}

				continue;
			}

			String subdefinition = definition.substring(firstLine.length() + 1);

			subdefinition = _fixIndentation(subdefinition);

			lines = subdefinition.split("\n");

			StringBundler sb2 = new StringBundler();

			sb2.append(firstLine.trim());
			sb2.append("\n");

			for (String line : lines) {
				if (line.length() == 0) {
					sb2.append(StringPool.BLANK);
				}
				else {
					sb2.append(StringPool.FOUR_SPACES + line);
				}

				sb2.append("\n");
			}

			if (sb2.index() > 0) {
				sb2.setIndex(sb2.index() - 1);
			}

			sb1.append(sb2.toString());
			sb1.append("\n");
		}

		if (sb1.index() > 0) {
			sb1.setIndex(sb1.index() - 1);
		}

		return sb1.toString();
	}

	private String _getNextContentLeadingSpaces(String[] lines, int index) {
		boolean insideTemplateAction = false;
		int level = 0;

		for (int i = index + 1; i < lines.length; i++) {
			String trimmedLine = StringUtil.trim(lines[i]);

			if (trimmedLine.isEmpty()) {
				continue;
			}

			if (insideTemplateAction) {
				if (trimmedLine.contains("}}")) {
					insideTemplateAction = false;
				}

				continue;
			}

			Matcher matcher = _templateDirectivePattern.matcher(trimmedLine);

			if (!matcher.matches()) {
				if (trimmedLine.startsWith("{{-")) {
					if (!trimmedLine.contains("}}")) {
						insideTemplateAction = true;
					}

					continue;
				}

				return SourceUtil.getLeadingSpaces(lines[i]);
			}

			if (matcher.group(1) != null) {
				level++;
			}
			else if (matcher.group(2) != null) {
				level--;

				if (level < 0) {
					return null;
				}
			}
		}

		return null;
	}

	private static final Pattern _templateDirectivePattern = Pattern.compile(
		"\\{\\{- *(?:(block|define|if|range|with)|else|(end))\\b" +
			"(?:(?!\\}\\}).)*\\}\\}");

}