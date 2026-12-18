/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.headless.delivery.client.serdes.v1_0;

import com.liferay.headless.delivery.client.dto.v1_0.RepeatableFieldContentSetProvider;
import com.liferay.headless.delivery.client.json.BaseJSONParser;

import jakarta.annotation.Generated;

import java.util.Collection;
import java.util.Iterator;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;

/**
 * @author Javier Gamarra
 * @generated
 */
@Generated("")
public class RepeatableFieldContentSetProviderSerDes {

	public static RepeatableFieldContentSetProvider toDTO(String json) {
		RepeatableFieldContentSetProviderJSONParser
			repeatableFieldContentSetProviderJSONParser =
				new RepeatableFieldContentSetProviderJSONParser();

		return repeatableFieldContentSetProviderJSONParser.parseToDTO(json);
	}

	public static RepeatableFieldContentSetProvider[] toDTOs(String json) {
		RepeatableFieldContentSetProviderJSONParser
			repeatableFieldContentSetProviderJSONParser =
				new RepeatableFieldContentSetProviderJSONParser();

		return repeatableFieldContentSetProviderJSONParser.parseToDTOs(json);
	}

	public static String toJSON(
		RepeatableFieldContentSetProvider repeatableFieldContentSetProvider) {

		if (repeatableFieldContentSetProvider == null) {
			return "null";
		}

		StringBuilder sb = new StringBuilder();

		sb.append("{");

		if (repeatableFieldContentSetProvider.getFieldName() != null) {
			if (sb.length() > 1) {
				sb.append(", ");
			}

			sb.append("\"fieldName\": ");

			sb.append("\"");

			sb.append(
				_escape(repeatableFieldContentSetProvider.getFieldName()));

			sb.append("\"");
		}

		if (repeatableFieldContentSetProvider.getSourceItemSubtype() != null) {
			if (sb.length() > 1) {
				sb.append(", ");
			}

			sb.append("\"sourceItemSubtype\": ");

			sb.append("\"");

			sb.append(
				_escape(
					repeatableFieldContentSetProvider.getSourceItemSubtype()));

			sb.append("\"");
		}

		if (repeatableFieldContentSetProvider.getSourceItemType() != null) {
			if (sb.length() > 1) {
				sb.append(", ");
			}

			sb.append("\"sourceItemType\": ");

			sb.append("\"");

			sb.append(
				_escape(repeatableFieldContentSetProvider.getSourceItemType()));

			sb.append("\"");
		}

		if (repeatableFieldContentSetProvider.getKey() != null) {
			if (sb.length() > 1) {
				sb.append(", ");
			}

			sb.append("\"key\": ");

			sb.append("\"");

			sb.append(_escape(repeatableFieldContentSetProvider.getKey()));

			sb.append("\"");
		}

		if (repeatableFieldContentSetProvider.getTitle() != null) {
			if (sb.length() > 1) {
				sb.append(", ");
			}

			sb.append("\"title\": ");

			sb.append("\"");

			sb.append(_escape(repeatableFieldContentSetProvider.getTitle()));

			sb.append("\"");
		}

		if (repeatableFieldContentSetProvider.getType() != null) {
			if (sb.length() > 1) {
				sb.append(", ");
			}

			sb.append("\"type\": ");

			sb.append("\"");
			sb.append(repeatableFieldContentSetProvider.getType());
			sb.append("\"");
		}

		sb.append("}");

		return sb.toString();
	}

	public static Map<String, Object> toMap(String json) {
		RepeatableFieldContentSetProviderJSONParser
			repeatableFieldContentSetProviderJSONParser =
				new RepeatableFieldContentSetProviderJSONParser();

		return repeatableFieldContentSetProviderJSONParser.parseToMap(json);
	}

	public static Map<String, String> toMap(
		RepeatableFieldContentSetProvider repeatableFieldContentSetProvider) {

		if (repeatableFieldContentSetProvider == null) {
			return null;
		}

		Map<String, String> map = new TreeMap<>();

		if (repeatableFieldContentSetProvider.getFieldName() == null) {
			map.put("fieldName", null);
		}
		else {
			map.put(
				"fieldName",
				String.valueOf(
					repeatableFieldContentSetProvider.getFieldName()));
		}

		if (repeatableFieldContentSetProvider.getSourceItemSubtype() == null) {
			map.put("sourceItemSubtype", null);
		}
		else {
			map.put(
				"sourceItemSubtype",
				String.valueOf(
					repeatableFieldContentSetProvider.getSourceItemSubtype()));
		}

		if (repeatableFieldContentSetProvider.getSourceItemType() == null) {
			map.put("sourceItemType", null);
		}
		else {
			map.put(
				"sourceItemType",
				String.valueOf(
					repeatableFieldContentSetProvider.getSourceItemType()));
		}

		if (repeatableFieldContentSetProvider.getKey() == null) {
			map.put("key", null);
		}
		else {
			map.put(
				"key",
				String.valueOf(repeatableFieldContentSetProvider.getKey()));
		}

		if (repeatableFieldContentSetProvider.getTitle() == null) {
			map.put("title", null);
		}
		else {
			map.put(
				"title",
				String.valueOf(repeatableFieldContentSetProvider.getTitle()));
		}

		if (repeatableFieldContentSetProvider.getType() == null) {
			map.put("type", null);
		}
		else {
			map.put(
				"type",
				String.valueOf(repeatableFieldContentSetProvider.getType()));
		}

		return map;
	}

	public static class RepeatableFieldContentSetProviderJSONParser
		extends BaseJSONParser<RepeatableFieldContentSetProvider> {

		@Override
		protected RepeatableFieldContentSetProvider createDTO() {
			return new RepeatableFieldContentSetProvider();
		}

		@Override
		protected RepeatableFieldContentSetProvider[] createDTOArray(int size) {
			return new RepeatableFieldContentSetProvider[size];
		}

		@Override
		protected boolean parseMaps(String jsonParserFieldName) {
			if (Objects.equals(jsonParserFieldName, "fieldName")) {
				return false;
			}
			else if (Objects.equals(jsonParserFieldName, "sourceItemSubtype")) {
				return false;
			}
			else if (Objects.equals(jsonParserFieldName, "sourceItemType")) {
				return false;
			}
			else if (Objects.equals(jsonParserFieldName, "key")) {
				return false;
			}
			else if (Objects.equals(jsonParserFieldName, "title")) {
				return false;
			}
			else if (Objects.equals(jsonParserFieldName, "type")) {
				return false;
			}

			return false;
		}

		@Override
		protected void setField(
			RepeatableFieldContentSetProvider repeatableFieldContentSetProvider,
			String jsonParserFieldName, Object jsonParserFieldValue) {

			if (Objects.equals(jsonParserFieldName, "fieldName")) {
				if (jsonParserFieldValue != null) {
					repeatableFieldContentSetProvider.setFieldName(
						(String)jsonParserFieldValue);
				}
			}
			else if (Objects.equals(jsonParserFieldName, "sourceItemSubtype")) {
				if (jsonParserFieldValue != null) {
					repeatableFieldContentSetProvider.setSourceItemSubtype(
						(String)jsonParserFieldValue);
				}
			}
			else if (Objects.equals(jsonParserFieldName, "sourceItemType")) {
				if (jsonParserFieldValue != null) {
					repeatableFieldContentSetProvider.setSourceItemType(
						(String)jsonParserFieldValue);
				}
			}
			else if (Objects.equals(jsonParserFieldName, "key")) {
				if (jsonParserFieldValue != null) {
					repeatableFieldContentSetProvider.setKey(
						(String)jsonParserFieldValue);
				}
			}
			else if (Objects.equals(jsonParserFieldName, "title")) {
				if (jsonParserFieldValue != null) {
					repeatableFieldContentSetProvider.setTitle(
						(String)jsonParserFieldValue);
				}
			}
			else if (Objects.equals(jsonParserFieldName, "type")) {
				if (jsonParserFieldValue != null) {
					repeatableFieldContentSetProvider.setType(
						RepeatableFieldContentSetProvider.Type.create(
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
// LIFERAY-REST-BUILDER-HASH:-483837730