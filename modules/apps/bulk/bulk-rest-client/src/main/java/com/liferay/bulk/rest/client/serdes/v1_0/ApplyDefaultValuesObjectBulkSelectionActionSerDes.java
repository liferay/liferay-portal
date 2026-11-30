/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.bulk.rest.client.serdes.v1_0;

import com.liferay.bulk.rest.client.dto.v1_0.ApplyDefaultValuesObjectBulkSelectionAction;
import com.liferay.bulk.rest.client.dto.v1_0.BulkActionItem;
import com.liferay.bulk.rest.client.json.BaseJSONParser;

import jakarta.annotation.Generated;

import java.util.Collection;
import java.util.Iterator;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;

/**
 * @author Alejandro Tardín
 * @generated
 */
@Generated("")
public class ApplyDefaultValuesObjectBulkSelectionActionSerDes {

	public static ApplyDefaultValuesObjectBulkSelectionAction toDTO(
		String json) {

		ApplyDefaultValuesObjectBulkSelectionActionJSONParser
			applyDefaultValuesObjectBulkSelectionActionJSONParser =
				new ApplyDefaultValuesObjectBulkSelectionActionJSONParser();

		return applyDefaultValuesObjectBulkSelectionActionJSONParser.parseToDTO(
			json);
	}

	public static ApplyDefaultValuesObjectBulkSelectionAction[] toDTOs(
		String json) {

		ApplyDefaultValuesObjectBulkSelectionActionJSONParser
			applyDefaultValuesObjectBulkSelectionActionJSONParser =
				new ApplyDefaultValuesObjectBulkSelectionActionJSONParser();

		return applyDefaultValuesObjectBulkSelectionActionJSONParser.
			parseToDTOs(json);
	}

	public static String toJSON(
		ApplyDefaultValuesObjectBulkSelectionAction
			applyDefaultValuesObjectBulkSelectionAction) {

		if (applyDefaultValuesObjectBulkSelectionAction == null) {
			return "null";
		}

		StringBuilder sb = new StringBuilder();

		sb.append("{");

		if (applyDefaultValuesObjectBulkSelectionAction.getOverrideAll() !=
				null) {

			if (sb.length() > 1) {
				sb.append(", ");
			}

			sb.append("\"overrideAll\": ");

			sb.append(
				applyDefaultValuesObjectBulkSelectionAction.getOverrideAll());
		}

		if (applyDefaultValuesObjectBulkSelectionAction.
				getPreviousDefaultValues() != null) {

			if (sb.length() > 1) {
				sb.append(", ");
			}

			sb.append("\"previousDefaultValues\": ");

			sb.append("\"");

			sb.append(
				_escape(
					applyDefaultValuesObjectBulkSelectionAction.
						getPreviousDefaultValues()));

			sb.append("\"");
		}

		if (applyDefaultValuesObjectBulkSelectionAction.getBulkActionItems() !=
				null) {

			if (sb.length() > 1) {
				sb.append(", ");
			}

			sb.append("\"bulkActionItems\": ");

			sb.append("[");

			for (int i = 0;
				 i < applyDefaultValuesObjectBulkSelectionAction.
					 getBulkActionItems().length;
				 i++) {

				sb.append(
					String.valueOf(
						applyDefaultValuesObjectBulkSelectionAction.
							getBulkActionItems()[i]));

				if ((i + 1) < applyDefaultValuesObjectBulkSelectionAction.
						getBulkActionItems().length) {

					sb.append(", ");
				}
			}

			sb.append("]");
		}

		if (applyDefaultValuesObjectBulkSelectionAction.getSelectionScope() !=
				null) {

			if (sb.length() > 1) {
				sb.append(", ");
			}

			sb.append("\"selectionScope\": ");

			sb.append(
				String.valueOf(
					applyDefaultValuesObjectBulkSelectionAction.
						getSelectionScope()));
		}

		if (applyDefaultValuesObjectBulkSelectionAction.getType() != null) {
			if (sb.length() > 1) {
				sb.append(", ");
			}

			sb.append("\"type\": ");

			sb.append("\"");
			sb.append(applyDefaultValuesObjectBulkSelectionAction.getType());
			sb.append("\"");
		}

		sb.append("}");

		return sb.toString();
	}

	public static Map<String, Object> toMap(String json) {
		ApplyDefaultValuesObjectBulkSelectionActionJSONParser
			applyDefaultValuesObjectBulkSelectionActionJSONParser =
				new ApplyDefaultValuesObjectBulkSelectionActionJSONParser();

		return applyDefaultValuesObjectBulkSelectionActionJSONParser.parseToMap(
			json);
	}

	public static Map<String, String> toMap(
		ApplyDefaultValuesObjectBulkSelectionAction
			applyDefaultValuesObjectBulkSelectionAction) {

		if (applyDefaultValuesObjectBulkSelectionAction == null) {
			return null;
		}

		Map<String, String> map = new TreeMap<>();

		if (applyDefaultValuesObjectBulkSelectionAction.getOverrideAll() ==
				null) {

			map.put("overrideAll", null);
		}
		else {
			map.put(
				"overrideAll",
				String.valueOf(
					applyDefaultValuesObjectBulkSelectionAction.
						getOverrideAll()));
		}

		if (applyDefaultValuesObjectBulkSelectionAction.
				getPreviousDefaultValues() == null) {

			map.put("previousDefaultValues", null);
		}
		else {
			map.put(
				"previousDefaultValues",
				String.valueOf(
					applyDefaultValuesObjectBulkSelectionAction.
						getPreviousDefaultValues()));
		}

		if (applyDefaultValuesObjectBulkSelectionAction.getBulkActionItems() ==
				null) {

			map.put("bulkActionItems", null);
		}
		else {
			map.put(
				"bulkActionItems",
				String.valueOf(
					applyDefaultValuesObjectBulkSelectionAction.
						getBulkActionItems()));
		}

		if (applyDefaultValuesObjectBulkSelectionAction.getSelectionScope() ==
				null) {

			map.put("selectionScope", null);
		}
		else {
			map.put(
				"selectionScope",
				String.valueOf(
					applyDefaultValuesObjectBulkSelectionAction.
						getSelectionScope()));
		}

		if (applyDefaultValuesObjectBulkSelectionAction.getType() == null) {
			map.put("type", null);
		}
		else {
			map.put(
				"type",
				String.valueOf(
					applyDefaultValuesObjectBulkSelectionAction.getType()));
		}

		return map;
	}

	public static class ApplyDefaultValuesObjectBulkSelectionActionJSONParser
		extends BaseJSONParser<ApplyDefaultValuesObjectBulkSelectionAction> {

		@Override
		protected ApplyDefaultValuesObjectBulkSelectionAction createDTO() {
			return new ApplyDefaultValuesObjectBulkSelectionAction();
		}

		@Override
		protected ApplyDefaultValuesObjectBulkSelectionAction[] createDTOArray(
			int size) {

			return new ApplyDefaultValuesObjectBulkSelectionAction[size];
		}

		@Override
		protected boolean parseMaps(String jsonParserFieldName) {
			if (Objects.equals(jsonParserFieldName, "overrideAll")) {
				return false;
			}
			else if (Objects.equals(
						jsonParserFieldName, "previousDefaultValues")) {

				return false;
			}
			else if (Objects.equals(jsonParserFieldName, "bulkActionItems")) {
				return false;
			}
			else if (Objects.equals(jsonParserFieldName, "selectionScope")) {
				return false;
			}
			else if (Objects.equals(jsonParserFieldName, "type")) {
				return false;
			}

			return false;
		}

		@Override
		protected void setField(
			ApplyDefaultValuesObjectBulkSelectionAction
				applyDefaultValuesObjectBulkSelectionAction,
			String jsonParserFieldName, Object jsonParserFieldValue) {

			if (Objects.equals(jsonParserFieldName, "overrideAll")) {
				if (jsonParserFieldValue != null) {
					applyDefaultValuesObjectBulkSelectionAction.setOverrideAll(
						(Boolean)jsonParserFieldValue);
				}
			}
			else if (Objects.equals(
						jsonParserFieldName, "previousDefaultValues")) {

				if (jsonParserFieldValue != null) {
					applyDefaultValuesObjectBulkSelectionAction.
						setPreviousDefaultValues((String)jsonParserFieldValue);
				}
			}
			else if (Objects.equals(jsonParserFieldName, "bulkActionItems")) {
				if (jsonParserFieldValue != null) {
					Object[] jsonParserFieldValues =
						(Object[])jsonParserFieldValue;

					BulkActionItem[] bulkActionItemsArray =
						new BulkActionItem[jsonParserFieldValues.length];

					for (int i = 0; i < bulkActionItemsArray.length; i++) {
						bulkActionItemsArray[i] = BulkActionItemSerDes.toDTO(
							(String)jsonParserFieldValues[i]);
					}

					applyDefaultValuesObjectBulkSelectionAction.
						setBulkActionItems(bulkActionItemsArray);
				}
			}
			else if (Objects.equals(jsonParserFieldName, "selectionScope")) {
				if (jsonParserFieldValue != null) {
					applyDefaultValuesObjectBulkSelectionAction.
						setSelectionScope(
							SelectionScopeSerDes.toDTO(
								(String)jsonParserFieldValue));
				}
			}
			else if (Objects.equals(jsonParserFieldName, "type")) {
				if (jsonParserFieldValue != null) {
					applyDefaultValuesObjectBulkSelectionAction.setType(
						ApplyDefaultValuesObjectBulkSelectionAction.Type.create(
							(String)jsonParserFieldValue));
				}
			}
		}

	}

	private static String _escape(Object object) {
		String string = String.valueOf(object);

		for (String[] strings : BaseJSONParser.JSON_ESCAPE_STRINGS) {
			string = string.replace(strings[0], strings[1]);
		}

		return string;
	}

	private static String _toJSON(Map<String, ?> map) {
		StringBuilder sb = new StringBuilder("{");

		@SuppressWarnings("unchecked")
		Set set = map.entrySet();

		@SuppressWarnings("unchecked")
		Iterator<Map.Entry<String, ?>> iterator = set.iterator();

		while (iterator.hasNext()) {
			Map.Entry<String, ?> entry = iterator.next();

			sb.append("\"");
			sb.append(entry.getKey());
			sb.append("\": ");

			Object value = entry.getValue();

			sb.append(_toJSON(value));

			if (iterator.hasNext()) {
				sb.append(", ");
			}
		}

		sb.append("}");

		return sb.toString();
	}

	private static String _toJSON(Object value) {
		if (value == null) {
			return "null";
		}

		if (value instanceof Collection) {
			Collection<?> collection = (Collection<?>)value;

			return _toJSON(collection.toArray());
		}

		if (value instanceof Map) {
			return _toJSON((Map)value);
		}

		Class<?> clazz = value.getClass();

		if (clazz.isArray()) {
			StringBuilder sb = new StringBuilder("[");

			Object[] values = (Object[])value;

			for (int i = 0; i < values.length; i++) {
				sb.append(_toJSON(values[i]));

				if ((i + 1) < values.length) {
					sb.append(", ");
				}
			}

			sb.append("]");

			return sb.toString();
		}

		if (value instanceof String) {
			return "\"" + _escape(value) + "\"";
		}

		return String.valueOf(value);
	}

}
// LIFERAY-REST-BUILDER-HASH:1688449653