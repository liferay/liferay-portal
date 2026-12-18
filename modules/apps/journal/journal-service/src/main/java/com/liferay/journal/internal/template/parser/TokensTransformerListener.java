/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.journal.internal.template.parser;

import com.liferay.journal.constants.JournalPortletKeys;
import com.liferay.journal.constants.JournalTransformerListenerKeys;
import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.log.Log;
import com.liferay.portal.kernel.log.LogFactoryUtil;
import com.liferay.portal.kernel.templateparser.BaseTransformerListener;
import com.liferay.portal.kernel.templateparser.TransformerListener;
import com.liferay.portal.kernel.util.GetterUtil;
import com.liferay.portal.kernel.util.SetUtil;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.kernel.util.Validator;
import com.liferay.portal.kernel.xml.Document;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.osgi.service.component.annotations.Component;

/**
 * @author Brian Wing Shun Chan
 */
@Component(
	property = "jakarta.portlet.name=" + JournalPortletKeys.JOURNAL,
	service = TransformerListener.class
)
public class TokensTransformerListener extends BaseTransformerListener {

	@Override
	public String onOutput(
		String output, String languageId, Map<String, String> tokens) {

		if (_log.isDebugEnabled()) {
			_log.debug("onOutput");
		}

		return replace(output, tokens);
	}

	@Override
	public String onScript(
		String script, Document document, String languageId,
		Map<String, String> tokens) {

		if (_log.isDebugEnabled()) {
			_log.debug("onScript");
		}

		Map<String, String> scriptTokens = new HashMap<>(tokens);

		scriptTokens.replaceAll(
			(key, value) -> {
				if (!key.startsWith("reserved_article_") ||
					_reservedNames.contains(key)) {

					return value;
				}

				return StringBundler.concat("${", key, ".getData()}");
			});

		return replace(script, scriptTokens);
	}

	/**
	 * Replace the standard tokens in a given string with their values.
	 *
	 * @return the processed string
	 */
	protected String replace(String s, Map<String, String> tokens) {
		if (tokens.isEmpty()) {
			return s;
		}

		List<String> escapedKeysList = null;
		List<String> escapedValuesList = null;

		List<String> keysList = null;
		List<String> valuesList = null;

		List<String> tempEscapedKeysList = null;
		List<String> tempEscapedValuesList = null;

		boolean hasKey = false;

		for (Map.Entry<String, String> entry : tokens.entrySet()) {
			String key = entry.getKey();

			if (Validator.isNull(key) || !s.contains(key)) {
				continue;
			}

			if (!hasKey) {
				escapedKeysList = new ArrayList<>();
				escapedValuesList = new ArrayList<>();
				keysList = new ArrayList<>();
				valuesList = new ArrayList<>();
				tempEscapedKeysList = new ArrayList<>();
				tempEscapedValuesList = new ArrayList<>();

				hasKey = true;
			}

			String actualKey = StringBundler.concat(
				StringPool.AT, key, StringPool.AT);

			String escapedKey = StringBundler.concat(
				StringPool.AT, actualKey, StringPool.AT);

			String tempEscapedKey = StringBundler.concat(
				JournalTransformerListenerKeys.TEMP_ESCAPED_AT_OPEN, key,
				JournalTransformerListenerKeys.TEMP_ESCAPED_AT_CLOSE);

			escapedKeysList.add(escapedKey);
			escapedValuesList.add(tempEscapedKey);

			keysList.add(actualKey);
			valuesList.add(GetterUtil.getString(entry.getValue()));

			tempEscapedKeysList.add(tempEscapedKey);
			tempEscapedValuesList.add(actualKey);
		}

		if (!hasKey) {
			return s;
		}

		s = StringUtil.replace(
			s, escapedKeysList.toArray(new String[0]),
			escapedValuesList.toArray(new String[0]));

		s = StringUtil.replace(
			s, keysList.toArray(new String[0]),
			valuesList.toArray(new String[0]));

		s = StringUtil.replace(
			s, tempEscapedKeysList.toArray(new String[0]),
			tempEscapedValuesList.toArray(new String[0]));

		return s;
	}

	private static final Log _log = LogFactoryUtil.getLog(
		TokensTransformerListener.class);

	private static final Set<String> _reservedNames = SetUtil.fromArray(
		"reserved_article_author_id", "reserved_article_create_date",
		"reserved_article_display_date", "reserved_article_id_",
		"reserved_article_modified_date", "reserved_article_resource_prim_key",
		"reserved_article_version");

}