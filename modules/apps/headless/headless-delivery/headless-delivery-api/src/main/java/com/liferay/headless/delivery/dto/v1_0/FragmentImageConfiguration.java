/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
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
	description = "Represents the Adaptive Media fragment image configuration for different viewports.",
	value = "FragmentImageConfiguration"
)
@io.swagger.v3.oas.annotations.media.Schema(
	description = "Represents the Adaptive Media fragment image configuration for different viewports."
)
@JsonFilter("Liferay.Vulcan")
@XmlRootElement(name = "FragmentImageConfiguration")
public class FragmentImageConfiguration implements Serializable {

	public static FragmentImageConfiguration toDTO(String json) {
		return ObjectMapperUtil.readValue(
			FragmentImageConfiguration.class, json);
	}

	public static FragmentImageConfiguration unsafeToDTO(String json) {
		return ObjectMapperUtil.unsafeReadValue(
			FragmentImageConfiguration.class, json);
	}

	@io.swagger.v3.oas.annotations.media.Schema(
		description = "The desktop configuration of the fragment image."
	)
	public String getDesktop() {
		if (_desktopSupplier != null) {
			desktop = _desktopSupplier.get();

			_desktopSupplier = null;
		}

		return desktop;
	}

	public void setDesktop(String desktop) {
		this.desktop = desktop;

		_desktopSupplier = null;
	}

	@JsonIgnore
	public void setDesktop(
		UnsafeSupplier<String, Exception> desktopUnsafeSupplier) {

		_desktopSupplier = () -> {
			try {
				return desktopUnsafeSupplier.get();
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
		description = "The desktop configuration of the fragment image."
	)
	@JsonProperty(access = JsonProperty.Access.READ_WRITE)
	protected String desktop;

	@JsonIgnore
	private Supplier<String> _desktopSupplier;

	@io.swagger.v3.oas.annotations.media.Schema(
		description = "The landscape mobile configuration of the fragment image."
	)
	public String getLandscapeMobile() {
		if (_landscapeMobileSupplier != null) {
			landscapeMobile = _landscapeMobileSupplier.get();

			_landscapeMobileSupplier = null;
		}

		return landscapeMobile;
	}

	public void setLandscapeMobile(String landscapeMobile) {
		this.landscapeMobile = landscapeMobile;

		_landscapeMobileSupplier = null;
	}

	@JsonIgnore
	public void setLandscapeMobile(
		UnsafeSupplier<String, Exception> landscapeMobileUnsafeSupplier) {

		_landscapeMobileSupplier = () -> {
			try {
				return landscapeMobileUnsafeSupplier.get();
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
		description = "The landscape mobile configuration of the fragment image."
	)
	@JsonProperty(access = JsonProperty.Access.READ_WRITE)
	protected String landscapeMobile;

	@JsonIgnore
	private Supplier<String> _landscapeMobileSupplier;

	@io.swagger.v3.oas.annotations.media.Schema(
		description = "The portrait mobile configuration of the fragment image."
	)
	public String getPortraitMobile() {
		if (_portraitMobileSupplier != null) {
			portraitMobile = _portraitMobileSupplier.get();

			_portraitMobileSupplier = null;
		}

		return portraitMobile;
	}

	public void setPortraitMobile(String portraitMobile) {
		this.portraitMobile = portraitMobile;

		_portraitMobileSupplier = null;
	}

	@JsonIgnore
	public void setPortraitMobile(
		UnsafeSupplier<String, Exception> portraitMobileUnsafeSupplier) {

		_portraitMobileSupplier = () -> {
			try {
				return portraitMobileUnsafeSupplier.get();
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
		description = "The portrait mobile configuration of the fragment image."
	)
	@JsonProperty(access = JsonProperty.Access.READ_WRITE)
	protected String portraitMobile;

	@JsonIgnore
	private Supplier<String> _portraitMobileSupplier;

	@io.swagger.v3.oas.annotations.media.Schema(
		description = "The tablet configuration of the fragment image."
	)
	public String getTablet() {
		if (_tabletSupplier != null) {
			tablet = _tabletSupplier.get();

			_tabletSupplier = null;
		}

		return tablet;
	}

	public void setTablet(String tablet) {
		this.tablet = tablet;

		_tabletSupplier = null;
	}

	@JsonIgnore
	public void setTablet(
		UnsafeSupplier<String, Exception> tabletUnsafeSupplier) {

		_tabletSupplier = () -> {
			try {
				return tabletUnsafeSupplier.get();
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
		description = "The tablet configuration of the fragment image."
	)
	@JsonProperty(access = JsonProperty.Access.READ_WRITE)
	protected String tablet;

	@JsonIgnore
	private Supplier<String> _tabletSupplier;

	@Override
	public boolean equals(Object object) {
		if (this == object) {
			return true;
		}

		if (!(object instanceof FragmentImageConfiguration)) {
			return false;
		}

		FragmentImageConfiguration fragmentImageConfiguration =
			(FragmentImageConfiguration)object;

		return Objects.equals(
			toString(), fragmentImageConfiguration.toString());
	}

	@Override
	public int hashCode() {
		String string = toString();

		return string.hashCode();
	}

	public String toString() {
		StringBundler sb = new StringBundler();

		sb.append("{");

		String desktop = getDesktop();

		if (desktop != null) {
			if (sb.length() > 1) {
				sb.append(", ");
			}

			sb.append("\"desktop\": ");

			sb.append("\"");

			sb.append(_escape(desktop));

			sb.append("\"");
		}

		String landscapeMobile = getLandscapeMobile();

		if (landscapeMobile != null) {
			if (sb.length() > 1) {
				sb.append(", ");
			}

			sb.append("\"landscapeMobile\": ");

			sb.append("\"");

			sb.append(_escape(landscapeMobile));

			sb.append("\"");
		}

		String portraitMobile = getPortraitMobile();

		if (portraitMobile != null) {
			if (sb.length() > 1) {
				sb.append(", ");
			}

			sb.append("\"portraitMobile\": ");

			sb.append("\"");

			sb.append(_escape(portraitMobile));

			sb.append("\"");
		}

		String tablet = getTablet();

		if (tablet != null) {
			if (sb.length() > 1) {
				sb.append(", ");
			}

			sb.append("\"tablet\": ");

			sb.append("\"");

			sb.append(_escape(tablet));

			sb.append("\"");
		}

		sb.append("}");

		return sb.toString();
	}

	@io.swagger.v3.oas.annotations.media.Schema(
		accessMode = io.swagger.v3.oas.annotations.media.Schema.AccessMode.READ_ONLY,
		defaultValue = "com.liferay.headless.delivery.dto.v1_0.FragmentImageConfiguration",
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
// LIFERAY-REST-BUILDER-HASH:-432940704