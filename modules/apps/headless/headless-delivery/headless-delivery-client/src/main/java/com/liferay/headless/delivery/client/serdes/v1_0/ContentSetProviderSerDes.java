/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.headless.delivery.client.serdes.v1_0;

import com.liferay.headless.delivery.client.dto.v1_0.ContentSetProvider;
import com.liferay.headless.delivery.client.dto.v1_0.DefaultContentSetProvider;
import com.liferay.headless.delivery.client.dto.v1_0.RelatedContentSetProvider;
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
public class ContentSetProviderSerDes {

	public static ContentSetProvider toDTO(String json) {
		ContentSetProviderJSONParser contentSetProviderJSONParser =
			new ContentSetProviderJSONParser();

		return contentSetProviderJSONParser.parseToDTO(json);
	}

	public static ContentSetProvider[] toDTOs(String json) {
		ContentSetProviderJSONParser contentSetProviderJSONParser =
			new ContentSetProviderJSONParser();

		return contentSetProviderJSONParser.parseToDTOs(json);
	}

	public static String toJSON(ContentSetProvider contentSetProvider) {
		if (contentSetProvider == null) {
			return "null";
		}

		ContentSetProvider.Type type = contentSetProvider.getType();

		if (type != null) {
			String typeString = type.toString();

			if (typeString.equals("DefaultContentSetProvider")) {
				return DefaultContentSetProviderSerDes.toJSON(
					(DefaultContentSetProvider)contentSetProvider);
			}

			if (typeString.equals("RelatedContentSetProvider")) {
				return RelatedContentSetProviderSerDes.toJSON(
					(RelatedContentSetProvider)contentSetProvider);
			}

			if (typeString.equals("RepeatableFieldContentSetProvider")) {
				return RepeatableFieldContentSetProviderSerDes.toJSON(
					(RepeatableFieldContentSetProvider)contentSetProvider);
			}

			throw new IllegalArgumentException("Unknown type " + typeString);
		}
		else {
			throw new IllegalArgumentException("Missing type parameter");
		}
	}

	public static Map<String, Object> toMap(String json) {
		ContentSetProviderJSONParser contentSetProviderJSONParser =
			new ContentSetProviderJSONParser();

		return contentSetProviderJSONParser.parseToMap(json);
	}

	public static Map<String, String> toMap(
		ContentSetProvider contentSetProvider) {

		if (contentSetProvider == null) {
			return null;
		}

		Map<String, String> map = new TreeMap<>();

		if (contentSetProvider.getKey() == null) {
			map.put("key", null);
		}
		else {
			map.put("key", String.valueOf(contentSetProvider.getKey()));
		}

		if (contentSetProvider.getTitle() == null) {
			map.put("title", null);
		}
		else {
			map.put("title", String.valueOf(contentSetProvider.getTitle()));
		}

		if (contentSetProvider.getType() == null) {
			map.put("type", null);
		}
		else {
			map.put("type", String.valueOf(contentSetProvider.getType()));
		}

		return map;
	}

	public static class ContentSetProviderJSONParser
		extends BaseJSONParser<ContentSetProvider> {

		@Override
		protected ContentSetProvider createDTO() {
			return null;
		}

		@Override
		protected ContentSetProvider[] createDTOArray(int size) {
			return new ContentSetProvider[size];
		}

		@Override
		protected boolean parseMaps(String jsonParserFieldName) {
			if (Objects.equals(jsonParserFieldName, "key")) {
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
		public ContentSetProvider parseToDTO(String json) {
			Map<String, Object> jsonMap = parseToMap(json);

			Object type = jsonMap.get("type");

			if (type != null) {
				String typeString = type.toString();

				if (typeString.equals("DefaultContentSetProvider")) {
					return DefaultContentSetProvider.toDTO(json);
				}

				if (typeString.equals("RelatedContentSetProvider")) {
					return RelatedContentSetProvider.toDTO(json);
				}

				if (typeString.equals("RepeatableFieldContentSetProvider")) {
					return RepeatableFieldContentSetProvider.toDTO(json);
				}

				throw new IllegalArgumentException(
					"Unknown type " + typeString);
			}
			else {
				throw new IllegalArgumentException("Missing type parameter");
			}
		}

		@Override
		protected void setField(
			ContentSetProvider contentSetProvider, String jsonParserFieldName,
			Object jsonParserFieldValue) {

			if (Objects.equals(jsonParserFieldName, "key")) {
				if (jsonParserFieldValue != null) {
					contentSetProvider.setKey((String)jsonParserFieldValue);
				}
			}
			else if (Objects.equals(jsonParserFieldName, "title")) {
				if (jsonParserFieldValue != null) {
					contentSetProvider.setTitle((String)jsonParserFieldValue);
				}
			}
			else if (Objects.equals(jsonParserFieldName, "type")) {
				if (jsonParserFieldValue != null) {
					contentSetProvider.setType(
						ContentSetProvider.Type.create(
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
// LIFERAY-REST-BUILDER-HASH:848808234