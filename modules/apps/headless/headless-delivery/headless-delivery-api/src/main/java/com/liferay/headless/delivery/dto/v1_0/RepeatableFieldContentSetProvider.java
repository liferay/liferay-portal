/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.headless.delivery.dto.v1_0;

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
 * @author Javier Gamarra
 * @generated
 */
@Generated("")
@GraphQLName(
	description = "Represents a content set provider that returns the values of a repeatable field or fieldset of an item.",
	value = "RepeatableFieldContentSetProvider"
)
@io.swagger.v3.oas.annotations.media.Schema(
	description = "Represents a content set provider that returns the values of a repeatable field or fieldset of an item."
)
@JsonFilter("Liferay.Vulcan")
@XmlRootElement(name = "RepeatableFieldContentSetProvider")
public class RepeatableFieldContentSetProvider
	extends ContentSetProvider implements Serializable {

	public static RepeatableFieldContentSetProvider toDTO(String json) {
		return ObjectMapperUtil.readValue(
			RepeatableFieldContentSetProvider.class, json);
	}

	public static RepeatableFieldContentSetProvider unsafeToDTO(String json) {
		return ObjectMapperUtil.unsafeReadValue(
			RepeatableFieldContentSetProvider.class, json);
	}

	@io.swagger.v3.oas.annotations.media.Schema(
		description = "The name of the repeatable field or fieldset."
	)
	public String getFieldName() {
		if (_fieldNameSupplier != null) {
			fieldName = _fieldNameSupplier.get();

			_fieldNameSupplier = null;
		}

		return fieldName;
	}

	public void setFieldName(String fieldName) {
		this.fieldName = fieldName;

		_fieldNameSupplier = null;
	}

	@JsonIgnore
	public void setFieldName(
		UnsafeSupplier<String, Exception> fieldNameUnsafeSupplier) {

		_fieldNameSupplier = () -> {
			try {
				return fieldNameUnsafeSupplier.get();
			}
			catch (RuntimeException runtimeException) {
				throw runtimeException;
			}
			catch (Exception exception) {
				throw new RuntimeException(exception);
			}
		};
	}

	@GraphQLField(description = "The name of the repeatable field or fieldset.")
	@JsonProperty(access = JsonProperty.Access.READ_ONLY)
	protected String fieldName;

	@JsonIgnore
	private Supplier<String> _fieldNameSupplier;

	@io.swagger.v3.oas.annotations.media.Schema(
		description = "The subtype of the item that contains the repeatable field or fieldset."
	)
	public String getSourceItemSubtype() {
		if (_sourceItemSubtypeSupplier != null) {
			sourceItemSubtype = _sourceItemSubtypeSupplier.get();

			_sourceItemSubtypeSupplier = null;
		}

		return sourceItemSubtype;
	}

	public void setSourceItemSubtype(String sourceItemSubtype) {
		this.sourceItemSubtype = sourceItemSubtype;

		_sourceItemSubtypeSupplier = null;
	}

	@JsonIgnore
	public void setSourceItemSubtype(
		UnsafeSupplier<String, Exception> sourceItemSubtypeUnsafeSupplier) {

		_sourceItemSubtypeSupplier = () -> {
			try {
				return sourceItemSubtypeUnsafeSupplier.get();
			}
			catch (RuntimeException runtimeException) {
				throw runtimeException;
			}
			catch (Exception exception) {
				throw new RuntimeException(exception);
			}
		};
	}

	@GraphQLField(
		description = "The subtype of the item that contains the repeatable field or fieldset."
	)
	@JsonProperty(access = JsonProperty.Access.READ_ONLY)
	protected String sourceItemSubtype;

	@JsonIgnore
	private Supplier<String> _sourceItemSubtypeSupplier;

	@io.swagger.v3.oas.annotations.media.Schema(
		description = "The class name of the item that contains the repeatable field or fieldset."
	)
	public String getSourceItemType() {
		if (_sourceItemTypeSupplier != null) {
			sourceItemType = _sourceItemTypeSupplier.get();

			_sourceItemTypeSupplier = null;
		}

		return sourceItemType;
	}

	public void setSourceItemType(String sourceItemType) {
		this.sourceItemType = sourceItemType;

		_sourceItemTypeSupplier = null;
	}

	@JsonIgnore
	public void setSourceItemType(
		UnsafeSupplier<String, Exception> sourceItemTypeUnsafeSupplier) {

		_sourceItemTypeSupplier = () -> {
			try {
				return sourceItemTypeUnsafeSupplier.get();
			}
			catch (RuntimeException runtimeException) {
				throw runtimeException;
			}
			catch (Exception exception) {
				throw new RuntimeException(exception);
			}
		};
	}

	@GraphQLField(
		description = "The class name of the item that contains the repeatable field or fieldset."
	)
	@JsonProperty(access = JsonProperty.Access.READ_ONLY)
	protected String sourceItemType;

	@JsonIgnore
	private Supplier<String> _sourceItemTypeSupplier;

	@Override
	public boolean equals(Object object) {
		if (this == object) {
			return true;
		}

		if (!(object instanceof RepeatableFieldContentSetProvider)) {
			return false;
		}

		RepeatableFieldContentSetProvider repeatableFieldContentSetProvider =
			(RepeatableFieldContentSetProvider)object;

		return Objects.equals(
			toString(), repeatableFieldContentSetProvider.toString());
	}

	@Override
	public int hashCode() {
		String string = toString();

		return string.hashCode();
	}

	public String toString() {
		StringBundler sb = new StringBundler();

		sb.append("{");

		String fieldName = getFieldName();

		if (fieldName != null) {
			if (sb.length() > 1) {
				sb.append(", ");
			}

			sb.append("\"fieldName\": ");

			sb.append("\"");

			sb.append(_escape(fieldName));

			sb.append("\"");
		}

		String sourceItemSubtype = getSourceItemSubtype();

		if (sourceItemSubtype != null) {
			if (sb.length() > 1) {
				sb.append(", ");
			}

			sb.append("\"sourceItemSubtype\": ");

			sb.append("\"");

			sb.append(_escape(sourceItemSubtype));

			sb.append("\"");
		}

		String sourceItemType = getSourceItemType();

		if (sourceItemType != null) {
			if (sb.length() > 1) {
				sb.append(", ");
			}

			sb.append("\"sourceItemType\": ");

			sb.append("\"");

			sb.append(_escape(sourceItemType));

			sb.append("\"");
		}

		String key = getKey();

		if (key != null) {
			if (sb.length() > 1) {
				sb.append(", ");
			}

			sb.append("\"key\": ");

			sb.append("\"");

			sb.append(_escape(key));

			sb.append("\"");
		}

		String title = getTitle();

		if (title != null) {
			if (sb.length() > 1) {
				sb.append(", ");
			}

			sb.append("\"title\": ");

			sb.append("\"");

			sb.append(_escape(title));

			sb.append("\"");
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
		defaultValue = "com.liferay.headless.delivery.dto.v1_0.RepeatableFieldContentSetProvider",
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
// LIFERAY-REST-BUILDER-HASH:1011762258