/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.bulk.rest.dto.v1_0;

import com.fasterxml.jackson.annotation.JsonFilter;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;

import com.liferay.petra.function.UnsafeSupplier;
import com.liferay.petra.string.StringBundler;
import com.liferay.portal.kernel.json.JSONFactoryUtil;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.vulcan.graphql.annotation.GraphQLField;
import com.liferay.portal.vulcan.graphql.annotation.GraphQLName;
import com.liferay.portal.vulcan.util.ObjectMapperUtil;

import jakarta.annotation.Generated;

import jakarta.xml.bind.annotation.XmlRootElement;

import java.io.Serializable;

import java.util.Arrays;
import java.util.Collection;
import java.util.Iterator;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Supplier;

/**
 * @author Alejandro Tardín
 * @generated
 */
@Generated("")
@GraphQLName("ApplyDefaultValuesObjectBulkSelectionAction")
@JsonFilter("Liferay.Vulcan")
@XmlRootElement(name = "ApplyDefaultValuesObjectBulkSelectionAction")
public class ApplyDefaultValuesObjectBulkSelectionAction
	extends BulkAction implements Serializable {

	public static ApplyDefaultValuesObjectBulkSelectionAction toDTO(
		String json) {

		return ObjectMapperUtil.readValue(
			ApplyDefaultValuesObjectBulkSelectionAction.class, json);
	}

	public static ApplyDefaultValuesObjectBulkSelectionAction unsafeToDTO(
		String json) {

		return ObjectMapperUtil.unsafeReadValue(
			ApplyDefaultValuesObjectBulkSelectionAction.class, json);
	}

	@io.swagger.v3.oas.annotations.media.Schema
	public Boolean getOverrideAll() {
		if (_overrideAllSupplier != null) {
			overrideAll = _overrideAllSupplier.get();

			_overrideAllSupplier = null;
		}

		return overrideAll;
	}

	public void setOverrideAll(Boolean overrideAll) {
		this.overrideAll = overrideAll;

		_overrideAllSupplier = null;
	}

	@JsonIgnore
	public void setOverrideAll(
		UnsafeSupplier<Boolean, Exception> overrideAllUnsafeSupplier) {

		_overrideAllSupplier = () -> {
			try {
				return overrideAllUnsafeSupplier.get();
			}
			catch (RuntimeException runtimeException) {
				throw runtimeException;
			}
			catch (Exception exception) {
				throw new RuntimeException(exception);
			}
		};
	}

	@GraphQLField
	@JsonProperty(access = JsonProperty.Access.READ_WRITE)
	protected Boolean overrideAll;

	@JsonIgnore
	private Supplier<Boolean> _overrideAllSupplier;

	@io.swagger.v3.oas.annotations.media.Schema
	public String getPreviousDefaultValues() {
		if (_previousDefaultValuesSupplier != null) {
			previousDefaultValues = _previousDefaultValuesSupplier.get();

			_previousDefaultValuesSupplier = null;
		}

		return previousDefaultValues;
	}

	public void setPreviousDefaultValues(String previousDefaultValues) {
		this.previousDefaultValues = previousDefaultValues;

		_previousDefaultValuesSupplier = null;
	}

	@JsonIgnore
	public void setPreviousDefaultValues(
		UnsafeSupplier<String, Exception> previousDefaultValuesUnsafeSupplier) {

		_previousDefaultValuesSupplier = () -> {
			try {
				return previousDefaultValuesUnsafeSupplier.get();
			}
			catch (RuntimeException runtimeException) {
				throw runtimeException;
			}
			catch (Exception exception) {
				throw new RuntimeException(exception);
			}
		};
	}

	@GraphQLField
	@JsonProperty(access = JsonProperty.Access.READ_WRITE)
	protected String previousDefaultValues;

	@JsonIgnore
	private Supplier<String> _previousDefaultValuesSupplier;

	@Override
	public boolean equals(Object object) {
		if (this == object) {
			return true;
		}

		if (!(object instanceof ApplyDefaultValuesObjectBulkSelectionAction)) {
			return false;
		}

		ApplyDefaultValuesObjectBulkSelectionAction
			applyDefaultValuesObjectBulkSelectionAction =
				(ApplyDefaultValuesObjectBulkSelectionAction)object;

		return Objects.equals(
			toString(), applyDefaultValuesObjectBulkSelectionAction.toString());
	}

	@Override
	public int hashCode() {
		String string = toString();

		return string.hashCode();
	}

	public String toString() {
		StringBundler sb = new StringBundler();

		sb.append("{");

		Boolean overrideAll = getOverrideAll();

		if (overrideAll != null) {
			if (sb.length() > 1) {
				sb.append(", ");
			}

			sb.append("\"overrideAll\": ");

			sb.append(overrideAll);
		}

		String previousDefaultValues = getPreviousDefaultValues();

		if (previousDefaultValues != null) {
			if (sb.length() > 1) {
				sb.append(", ");
			}

			sb.append("\"previousDefaultValues\": ");

			sb.append("\"");

			sb.append(_escape(previousDefaultValues));

			sb.append("\"");
		}

		BulkActionItem[] bulkActionItems = getBulkActionItems();

		if (bulkActionItems != null) {
			if (sb.length() > 1) {
				sb.append(", ");
			}

			sb.append("\"bulkActionItems\": ");

			sb.append("[");

			for (int i = 0; i < bulkActionItems.length; i++) {
				sb.append(String.valueOf(bulkActionItems[i]));

				if ((i + 1) < bulkActionItems.length) {
					sb.append(", ");
				}
			}

			sb.append("]");
		}

		SelectionScope selectionScope = getSelectionScope();

		if (selectionScope != null) {
			if (sb.length() > 1) {
				sb.append(", ");
			}

			sb.append("\"selectionScope\": ");

			sb.append(String.valueOf(selectionScope));
		}

		Type type = getType();

		if (type != null) {
			if (sb.length() > 1) {
				sb.append(", ");
			}

			sb.append("\"type\": ");

			sb.append("\"");
			sb.append(type);
			sb.append("\"");
		}

		sb.append("}");

		return sb.toString();
	}

	@io.swagger.v3.oas.annotations.media.Schema(
		accessMode = io.swagger.v3.oas.annotations.media.Schema.AccessMode.READ_ONLY,
		defaultValue = "com.liferay.bulk.rest.dto.v1_0.ApplyDefaultValuesObjectBulkSelectionAction",
		name = "x-class-name"
	)
	public String xClassName;

	private static String _escape(Object object) {
		return StringUtil.replace(
			String.valueOf(object), _JSON_ESCAPE_STRINGS[0],
			_JSON_ESCAPE_STRINGS[1]);
	}

	private static boolean _isArray(Object value) {
		if (value == null) {
			return false;
		}

		Class<?> clazz = value.getClass();

		return clazz.isArray();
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
			sb.append(_escape(entry.getKey()));
			sb.append("\": ");

			Object value = entry.getValue();

			if (_isArray(value)) {
				sb.append("[");

				Object[] valueArray = (Object[])value;

				for (int i = 0; i < valueArray.length; i++) {
					if (valueArray[i] instanceof Map) {
						sb.append(_toJSON((Map<String, ?>)valueArray[i]));
					}
					else if (valueArray[i] instanceof String) {
						sb.append("\"");
						sb.append(valueArray[i]);
						sb.append("\"");
					}
					else {
						sb.append(valueArray[i]);
					}

					if ((i + 1) < valueArray.length) {
						sb.append(", ");
					}
				}

				sb.append("]");
			}
			else if (value instanceof Map) {
				sb.append(_toJSON((Map<String, ?>)value));
			}
			else if (value instanceof String) {
				sb.append("\"");
				sb.append(_escape(value));
				sb.append("\"");
			}
			else {
				sb.append(value);
			}

			if (iterator.hasNext()) {
				sb.append(", ");
			}
		}

		sb.append("}");

		return sb.toString();
	}

	private static String _toJSON(Object value) {
		if (value instanceof Collection) {
			return String.valueOf(
				JSONFactoryUtil.createJSONArray((Collection<?>)value));
		}
		else if (value instanceof Map) {
			return String.valueOf(
				JSONFactoryUtil.createJSONObject((Map<?, ?>)value));
		}
		else if (value instanceof Object[]) {
			return String.valueOf(
				JSONFactoryUtil.createJSONArray(
					Arrays.asList((Object[])value)));
		}
		else if (value instanceof String) {
			return StringBundler.concat("\"", _escape(value), "\"");
		}

		return String.valueOf(value);
	}

	private static final String[][] _JSON_ESCAPE_STRINGS = {
		{"\\", "\"", "\b", "\f", "\n", "\r", "\t"},
		{"\\\\", "\\\"", "\\b", "\\f", "\\n", "\\r", "\\t"}
	};

	private Map<String, Serializable> _extendedProperties;

}
// LIFERAY-REST-BUILDER-HASH:628679399