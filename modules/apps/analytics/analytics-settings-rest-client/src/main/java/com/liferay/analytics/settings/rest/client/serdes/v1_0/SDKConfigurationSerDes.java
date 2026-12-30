/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.analytics.settings.rest.client.serdes.v1_0;

import com.liferay.analytics.settings.rest.client.dto.v1_0.SDKConfiguration;
import com.liferay.analytics.settings.rest.client.json.BaseJSONParser;

import jakarta.annotation.Generated;

import java.util.Collection;
import java.util.Iterator;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;

/**
 * @author Riccardo Ferrari
 * @generated
 */
@Generated("")
public class SDKConfigurationSerDes {

	public static SDKConfiguration toDTO(String json) {
		SDKConfigurationJSONParser sdkConfigurationJSONParser =
			new SDKConfigurationJSONParser();

		return sdkConfigurationJSONParser.parseToDTO(json);
	}

	public static SDKConfiguration[] toDTOs(String json) {
		SDKConfigurationJSONParser sdkConfigurationJSONParser =
			new SDKConfigurationJSONParser();

		return sdkConfigurationJSONParser.parseToDTOs(json);
	}

	public static String toJSON(SDKConfiguration sdkConfiguration) {
		if (sdkConfiguration == null) {
			return "null";
		}

		StringBuilder sb = new StringBuilder();

		sb.append("{");

		if (sdkConfiguration.getAvailableSDKVersions() != null) {
			if (sb.length() > 1) {
				sb.append(", ");
			}

			sb.append("\"availableSDKVersions\": ");

			sb.append("[");

			for (int i = 0;
				 i < sdkConfiguration.getAvailableSDKVersions().length; i++) {

				sb.append(
					_toJSON(sdkConfiguration.getAvailableSDKVersions()[i]));

				if ((i + 1) <
						sdkConfiguration.getAvailableSDKVersions().length) {

					sb.append(", ");
				}
			}

			sb.append("]");
		}

		if (sdkConfiguration.getSelectedSDKVersion() != null) {
			if (sb.length() > 1) {
				sb.append(", ");
			}

			sb.append("\"selectedSDKVersion\": ");

			sb.append("\"");

			sb.append(_escape(sdkConfiguration.getSelectedSDKVersion()));

			sb.append("\"");
		}

		sb.append("}");

		return sb.toString();
	}

	public static Map<String, Object> toMap(String json) {
		SDKConfigurationJSONParser sdkConfigurationJSONParser =
			new SDKConfigurationJSONParser();

		return sdkConfigurationJSONParser.parseToMap(json);
	}

	public static Map<String, String> toMap(SDKConfiguration sdkConfiguration) {
		if (sdkConfiguration == null) {
			return null;
		}

		Map<String, String> map = new TreeMap<>();

		if (sdkConfiguration.getAvailableSDKVersions() == null) {
			map.put("availableSDKVersions", null);
		}
		else {
			map.put(
				"availableSDKVersions",
				String.valueOf(sdkConfiguration.getAvailableSDKVersions()));
		}

		if (sdkConfiguration.getSelectedSDKVersion() == null) {
			map.put("selectedSDKVersion", null);
		}
		else {
			map.put(
				"selectedSDKVersion",
				String.valueOf(sdkConfiguration.getSelectedSDKVersion()));
		}

		return map;
	}

	public static class SDKConfigurationJSONParser
		extends BaseJSONParser<SDKConfiguration> {

		@Override
		protected SDKConfiguration createDTO() {
			return new SDKConfiguration();
		}

		@Override
		protected SDKConfiguration[] createDTOArray(int size) {
			return new SDKConfiguration[size];
		}

		@Override
		protected boolean parseMaps(String jsonParserFieldName) {
			if (Objects.equals(jsonParserFieldName, "availableSDKVersions")) {
				return false;
			}
			else if (Objects.equals(
						jsonParserFieldName, "selectedSDKVersion")) {

				return false;
			}

			return false;
		}

		@Override
		protected void setField(
			SDKConfiguration sdkConfiguration, String jsonParserFieldName,
			Object jsonParserFieldValue) {

			if (Objects.equals(jsonParserFieldName, "availableSDKVersions")) {
				if (jsonParserFieldValue != null) {
					sdkConfiguration.setAvailableSDKVersions(
						toStrings((Object[])jsonParserFieldValue));
				}
			}
			else if (Objects.equals(
						jsonParserFieldName, "selectedSDKVersion")) {

				if (jsonParserFieldValue != null) {
					sdkConfiguration.setSelectedSDKVersion(
						(String)jsonParserFieldValue);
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
// LIFERAY-REST-BUILDER-HASH:-983016374