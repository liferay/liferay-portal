/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.headless.delivery.client.serdes.v1_0;

import com.liferay.headless.delivery.client.dto.v1_0.DefaultContentSetProvider;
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
public class DefaultContentSetProviderSerDes {

	public static DefaultContentSetProvider toDTO(String json) {
		DefaultContentSetProviderJSONParser
			defaultContentSetProviderJSONParser =
				new DefaultContentSetProviderJSONParser();

		return defaultContentSetProviderJSONParser.parseToDTO(json);
	}

	public static DefaultContentSetProvider[] toDTOs(String json) {
		DefaultContentSetProviderJSONParser
			defaultContentSetProviderJSONParser =
				new DefaultContentSetProviderJSONParser();

		return defaultContentSetProviderJSONParser.parseToDTOs(json);
	}

	public static String toJSON(
		DefaultContentSetProvider defaultContentSetProvider) {

		if (defaultContentSetProvider == null) {
			return "null";
		}

		StringBuilder sb = new StringBuilder();

		sb.append("{");

		if (defaultContentSetProvider.getItemSubtype() != null) {
			if (sb.length() > 1) {
				sb.append(", ");
			}

			sb.append("\"itemSubtype\": ");

			sb.append("\"");

			sb.append(_escape(defaultContentSetProvider.getItemSubtype()));

			sb.append("\"");
		}

		if (defaultContentSetProvider.getItemType() != null) {
			if (sb.length() > 1) {
				sb.append(", ");
			}

			sb.append("\"itemType\": ");

			sb.append("\"");

			sb.append(_escape(defaultContentSetProvider.getItemType()));

			sb.append("\"");
		}

		if (defaultContentSetProvider.getKey() != null) {
			if (sb.length() > 1) {
				sb.append(", ");
			}

			sb.append("\"key\": ");

			sb.append("\"");

			sb.append(_escape(defaultContentSetProvider.getKey()));

			sb.append("\"");
		}

		if (defaultContentSetProvider.getTitle() != null) {
			if (sb.length() > 1) {
				sb.append(", ");
			}

			sb.append("\"title\": ");

			sb.append("\"");

			sb.append(_escape(defaultContentSetProvider.getTitle()));

			sb.append("\"");
		}

		if (defaultContentSetProvider.getType() != null) {
			if (sb.length() > 1) {
				sb.append(", ");
			}

			sb.append("\"type\": ");

			sb.append("\"");
			sb.append(defaultContentSetProvider.getType());
			sb.append("\"");
		}

		sb.append("}");

		return sb.toString();
	}

	public static Map<String, Object> toMap(String json) {
		DefaultContentSetProviderJSONParser
			defaultContentSetProviderJSONParser =
				new DefaultContentSetProviderJSONParser();

		return defaultContentSetProviderJSONParser.parseToMap(json);
	}

	public static Map<String, String> toMap(
		DefaultContentSetProvider defaultContentSetProvider) {

		if (defaultContentSetProvider == null) {
			return null;
		}

		Map<String, String> map = new TreeMap<>();

		if (defaultContentSetProvider.getItemSubtype() == null) {
			map.put("itemSubtype", null);
		}
		else {
			map.put(
				"itemSubtype",
				String.valueOf(defaultContentSetProvider.getItemSubtype()));
		}

		if (defaultContentSetProvider.getItemType() == null) {
			map.put("itemType", null);
		}
		else {
			map.put(
				"itemType",
				String.valueOf(defaultContentSetProvider.getItemType()));
		}

		if (defaultContentSetProvider.getKey() == null) {
			map.put("key", null);
		}
		else {
			map.put("key", String.valueOf(defaultContentSetProvider.getKey()));
		}

		if (defaultContentSetProvider.getTitle() == null) {
			map.put("title", null);
		}
		else {
			map.put(
				"title", String.valueOf(defaultContentSetProvider.getTitle()));
		}

		if (defaultContentSetProvider.getType() == null) {
			map.put("type", null);
		}
		else {
			map.put(
				"type", String.valueOf(defaultContentSetProvider.getType()));
		}

		return map;
	}

	public static class DefaultContentSetProviderJSONParser
		extends BaseJSONParser<DefaultContentSetProvider> {

		@Override
		protected DefaultContentSetProvider createDTO() {
			return new DefaultContentSetProvider();
		}

		@Override
		protected DefaultContentSetProvider[] createDTOArray(int size) {
			return new DefaultContentSetProvider[size];
		}

		@Override
		protected boolean parseMaps(String jsonParserFieldName) {
			if (Objects.equals(jsonParserFieldName, "itemSubtype")) {
				return false;
			}
			else if (Objects.equals(jsonParserFieldName, "itemType")) {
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
			DefaultContentSetProvider defaultContentSetProvider,
			String jsonParserFieldName, Object jsonParserFieldValue) {

			if (Objects.equals(jsonParserFieldName, "itemSubtype")) {
				if (jsonParserFieldValue != null) {
					defaultContentSetProvider.setItemSubtype(
						(String)jsonParserFieldValue);
				}
			}
			else if (Objects.equals(jsonParserFieldName, "itemType")) {
				if (jsonParserFieldValue != null) {
					defaultContentSetProvider.setItemType(
						(String)jsonParserFieldValue);
				}
			}
			else if (Objects.equals(jsonParserFieldName, "key")) {
				if (jsonParserFieldValue != null) {
					defaultContentSetProvider.setKey(
						(String)jsonParserFieldValue);
				}
			}
			else if (Objects.equals(jsonParserFieldName, "title")) {
				if (jsonParserFieldValue != null) {
					defaultContentSetProvider.setTitle(
						(String)jsonParserFieldValue);
				}
			}
			else if (Objects.equals(jsonParserFieldName, "type")) {
				if (jsonParserFieldValue != null) {
					defaultContentSetProvider.setType(
						DefaultContentSetProvider.Type.create(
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
// LIFERAY-REST-BUILDER-HASH:-1278083649