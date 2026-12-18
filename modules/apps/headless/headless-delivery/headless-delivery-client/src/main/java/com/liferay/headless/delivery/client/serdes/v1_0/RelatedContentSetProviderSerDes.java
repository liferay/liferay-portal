/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.headless.delivery.client.serdes.v1_0;

import com.liferay.headless.delivery.client.dto.v1_0.RelatedContentSetProvider;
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
public class RelatedContentSetProviderSerDes {

	public static RelatedContentSetProvider toDTO(String json) {
		RelatedContentSetProviderJSONParser
			relatedContentSetProviderJSONParser =
				new RelatedContentSetProviderJSONParser();

		return relatedContentSetProviderJSONParser.parseToDTO(json);
	}

	public static RelatedContentSetProvider[] toDTOs(String json) {
		RelatedContentSetProviderJSONParser
			relatedContentSetProviderJSONParser =
				new RelatedContentSetProviderJSONParser();

		return relatedContentSetProviderJSONParser.parseToDTOs(json);
	}

	public static String toJSON(
		RelatedContentSetProvider relatedContentSetProvider) {

		if (relatedContentSetProvider == null) {
			return "null";
		}

		StringBuilder sb = new StringBuilder();

		sb.append("{");

		if (relatedContentSetProvider.getItemSubtype() != null) {
			if (sb.length() > 1) {
				sb.append(", ");
			}

			sb.append("\"itemSubtype\": ");

			sb.append("\"");

			sb.append(_escape(relatedContentSetProvider.getItemSubtype()));

			sb.append("\"");
		}

		if (relatedContentSetProvider.getItemType() != null) {
			if (sb.length() > 1) {
				sb.append(", ");
			}

			sb.append("\"itemType\": ");

			sb.append("\"");

			sb.append(_escape(relatedContentSetProvider.getItemType()));

			sb.append("\"");
		}

		if (relatedContentSetProvider.getSourceItemType() != null) {
			if (sb.length() > 1) {
				sb.append(", ");
			}

			sb.append("\"sourceItemType\": ");

			sb.append("\"");

			sb.append(_escape(relatedContentSetProvider.getSourceItemType()));

			sb.append("\"");
		}

		if (relatedContentSetProvider.getKey() != null) {
			if (sb.length() > 1) {
				sb.append(", ");
			}

			sb.append("\"key\": ");

			sb.append("\"");

			sb.append(_escape(relatedContentSetProvider.getKey()));

			sb.append("\"");
		}

		if (relatedContentSetProvider.getTitle() != null) {
			if (sb.length() > 1) {
				sb.append(", ");
			}

			sb.append("\"title\": ");

			sb.append("\"");

			sb.append(_escape(relatedContentSetProvider.getTitle()));

			sb.append("\"");
		}

		if (relatedContentSetProvider.getType() != null) {
			if (sb.length() > 1) {
				sb.append(", ");
			}

			sb.append("\"type\": ");

			sb.append("\"");
			sb.append(relatedContentSetProvider.getType());
			sb.append("\"");
		}

		sb.append("}");

		return sb.toString();
	}

	public static Map<String, Object> toMap(String json) {
		RelatedContentSetProviderJSONParser
			relatedContentSetProviderJSONParser =
				new RelatedContentSetProviderJSONParser();

		return relatedContentSetProviderJSONParser.parseToMap(json);
	}

	public static Map<String, String> toMap(
		RelatedContentSetProvider relatedContentSetProvider) {

		if (relatedContentSetProvider == null) {
			return null;
		}

		Map<String, String> map = new TreeMap<>();

		if (relatedContentSetProvider.getItemSubtype() == null) {
			map.put("itemSubtype", null);
		}
		else {
			map.put(
				"itemSubtype",
				String.valueOf(relatedContentSetProvider.getItemSubtype()));
		}

		if (relatedContentSetProvider.getItemType() == null) {
			map.put("itemType", null);
		}
		else {
			map.put(
				"itemType",
				String.valueOf(relatedContentSetProvider.getItemType()));
		}

		if (relatedContentSetProvider.getSourceItemType() == null) {
			map.put("sourceItemType", null);
		}
		else {
			map.put(
				"sourceItemType",
				String.valueOf(relatedContentSetProvider.getSourceItemType()));
		}

		if (relatedContentSetProvider.getKey() == null) {
			map.put("key", null);
		}
		else {
			map.put("key", String.valueOf(relatedContentSetProvider.getKey()));
		}

		if (relatedContentSetProvider.getTitle() == null) {
			map.put("title", null);
		}
		else {
			map.put(
				"title", String.valueOf(relatedContentSetProvider.getTitle()));
		}

		if (relatedContentSetProvider.getType() == null) {
			map.put("type", null);
		}
		else {
			map.put(
				"type", String.valueOf(relatedContentSetProvider.getType()));
		}

		return map;
	}

	public static class RelatedContentSetProviderJSONParser
		extends BaseJSONParser<RelatedContentSetProvider> {

		@Override
		protected RelatedContentSetProvider createDTO() {
			return new RelatedContentSetProvider();
		}

		@Override
		protected RelatedContentSetProvider[] createDTOArray(int size) {
			return new RelatedContentSetProvider[size];
		}

		@Override
		protected boolean parseMaps(String jsonParserFieldName) {
			if (Objects.equals(jsonParserFieldName, "itemSubtype")) {
				return false;
			}
			else if (Objects.equals(jsonParserFieldName, "itemType")) {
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
			RelatedContentSetProvider relatedContentSetProvider,
			String jsonParserFieldName, Object jsonParserFieldValue) {

			if (Objects.equals(jsonParserFieldName, "itemSubtype")) {
				if (jsonParserFieldValue != null) {
					relatedContentSetProvider.setItemSubtype(
						(String)jsonParserFieldValue);
				}
			}
			else if (Objects.equals(jsonParserFieldName, "itemType")) {
				if (jsonParserFieldValue != null) {
					relatedContentSetProvider.setItemType(
						(String)jsonParserFieldValue);
				}
			}
			else if (Objects.equals(jsonParserFieldName, "sourceItemType")) {
				if (jsonParserFieldValue != null) {
					relatedContentSetProvider.setSourceItemType(
						(String)jsonParserFieldValue);
				}
			}
			else if (Objects.equals(jsonParserFieldName, "key")) {
				if (jsonParserFieldValue != null) {
					relatedContentSetProvider.setKey(
						(String)jsonParserFieldValue);
				}
			}
			else if (Objects.equals(jsonParserFieldName, "title")) {
				if (jsonParserFieldValue != null) {
					relatedContentSetProvider.setTitle(
						(String)jsonParserFieldValue);
				}
			}
			else if (Objects.equals(jsonParserFieldName, "type")) {
				if (jsonParserFieldValue != null) {
					relatedContentSetProvider.setType(
						RelatedContentSetProvider.Type.create(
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
// LIFERAY-REST-BUILDER-HASH:-556566806