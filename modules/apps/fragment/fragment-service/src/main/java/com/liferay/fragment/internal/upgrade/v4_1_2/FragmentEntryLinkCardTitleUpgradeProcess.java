/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.fragment.internal.upgrade.v4_1_2;

import com.liferay.fragment.entry.processor.constants.FragmentEntryProcessorConstants;
import com.liferay.petra.string.CharPool;
import com.liferay.petra.string.StringBundler;
import com.liferay.portal.dao.orm.common.SQLTransformer;
import com.liferay.portal.kernel.json.JSONFactory;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.log.Log;
import com.liferay.portal.kernel.log.LogFactoryUtil;
import com.liferay.portal.kernel.upgrade.UpgradeProcess;
import com.liferay.portal.kernel.util.GetterUtil;
import com.liferay.portal.kernel.util.HtmlParserUtil;
import com.liferay.portal.kernel.util.HtmlUtil;
import com.liferay.portal.kernel.util.LoggingTimer;

/**
 * @author Alvaro Fernandez
 */
public class FragmentEntryLinkCardTitleUpgradeProcess extends UpgradeProcess {

	public FragmentEntryLinkCardTitleUpgradeProcess(JSONFactory jsonFactory) {
		_jsonFactory = jsonFactory;
	}

	@Override
	protected void doUpgrade() throws Exception {
		try (LoggingTimer loggingTimer = new LoggingTimer()) {
			processConcurrently(
				SQLTransformer.transform(
					StringBundler.concat(
						"select ctCollectionId, fragmentEntryLinkId, ",
						"editableValues from FragmentEntryLink where ",
						"rendererKey = 'BASIC_COMPONENT-card' and ",
						"editableValues like '%<%'")),
				"update FragmentEntryLink set editableValues = ? where " +
					"ctCollectionId = ? and fragmentEntryLinkId = ?",
				resultSet -> new Object[] {
					resultSet.getLong("ctCollectionId"),
					resultSet.getLong("fragmentEntryLinkId"),
					GetterUtil.getString(resultSet.getString("editableValues"))
				},
				(values, preparedStatement) -> {
					try {
						String editableValuesJSON = (String)values[2];

						JSONObject editableValuesJSONObject =
							_jsonFactory.createJSONObject(editableValuesJSON);

						if (!_isTitleConvertedToPlainText(
								editableValuesJSONObject)) {

							return;
						}

						long ctCollectionId = (Long)values[0];
						long fragmentEntryLinkId = (Long)values[1];

						preparedStatement.setString(
							1, editableValuesJSONObject.toString());
						preparedStatement.setLong(2, ctCollectionId);
						preparedStatement.setLong(3, fragmentEntryLinkId);

						preparedStatement.addBatch();
					}
					catch (Exception exception) {
						if (_log.isWarnEnabled()) {
							_log.warn(exception);
						}
					}
				},
				null);
		}
	}

	private boolean _isTitleConvertedToPlainText(
		JSONObject editableValuesJSONObject) {

		JSONObject editableFragmentEntryProcessorJSONObject =
			editableValuesJSONObject.getJSONObject(
				FragmentEntryProcessorConstants.
					KEY_EDITABLE_FRAGMENT_ENTRY_PROCESSOR);

		if (editableFragmentEntryProcessorJSONObject == null) {
			return false;
		}

		JSONObject titleJSONObject =
			editableFragmentEntryProcessorJSONObject.getJSONObject("02-title");

		if (titleJSONObject == null) {
			return false;
		}

		boolean modified = false;

		for (String key : titleJSONObject.keySet()) {
			if (key.equals("config") || key.equals("defaultValue")) {
				continue;
			}

			String value = titleJSONObject.getString(key);

			if (value.indexOf(CharPool.LESS_THAN) == -1) {
				continue;
			}

			titleJSONObject.put(
				key, HtmlUtil.escape(HtmlParserUtil.extractText(value)));

			modified = true;
		}

		return modified;
	}

	private static final Log _log = LogFactoryUtil.getLog(
		FragmentEntryLinkCardTitleUpgradeProcess.class);

	private final JSONFactory _jsonFactory;

}