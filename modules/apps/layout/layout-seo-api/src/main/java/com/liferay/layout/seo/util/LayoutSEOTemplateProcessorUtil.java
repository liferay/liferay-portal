/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.layout.seo.util;

import com.liferay.info.field.InfoFieldValue;
import com.liferay.info.item.InfoItemFieldValues;
import com.liferay.portal.kernel.util.Validator;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * @author Adolfo Pérez
 */
public class LayoutSEOTemplateProcessorUtil {

	public static String processTemplate(
		String template, InfoItemFieldValues infoItemFieldValues,
		Locale locale) {

		if ((infoItemFieldValues == null) || Validator.isNull(template)) {
			return null;
		}

		Matcher matcher = _pattern.matcher(template);

		return matcher.replaceAll(
			matchResult -> {
				String variableName = matchResult.group(1);

				InfoFieldValue<Object> infoFieldValue =
					infoItemFieldValues.getInfoFieldValue(variableName);

				if (infoFieldValue == null) {
					return Matcher.quoteReplacement(variableName);
				}

				return Matcher.quoteReplacement(
					String.valueOf(infoFieldValue.getValue(locale)));
			});
	}

	private static final Pattern _pattern = Pattern.compile(
		"\\$\\{([^:}]+)(?::[^}]*)?\\}");

}