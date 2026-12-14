/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.segments.field;

import com.liferay.portal.kernel.util.CollatorUtil;
import com.liferay.portal.kernel.util.LocaleThreadLocal;

import java.io.Serializable;

import java.text.Collator;

import java.util.Collections;
import java.util.List;

/**
 * Represents a segments criteria field.
 *
 * @author Eduardo García
 */
public final class Field implements Comparable<Field>, Serializable {

	public Field() {
		this(null, null, null, null, null, null, null);
	}

	public Field(String name, String label, String type) {
		this(name, label, type, Collections.emptyList(), null);
	}

	public Field(
		String name, String label, String type, List<Option> options,
		SelectEntity selectEntity) {

		this(null, name, label, type, options, selectEntity);
	}

	public Field(
		String icon, String name, String label, String type,
		List<Option> options, SelectEntity selectEntity) {

		this(
			CollatorUtil.getInstance(LocaleThreadLocal.getThemeDisplayLocale()),
			icon, label, name, options, selectEntity, type);
	}

	@Override
	public int compareTo(Field field) {
		return _collator.compare(_label, field._label);
	}

	public String getIcon() {
		return _icon;
	}

	public String getLabel() {
		return _label;
	}

	public String getName() {
		return _name;
	}

	public List<Option> getOptions() {
		return _options;
	}

	public SelectEntity getSelectEntity() {
		return _selectEntity;
	}

	public String getType() {
		return _type;
	}

	public static final class Option implements Serializable {

		public Option() {
			this(null, null);
		}

		public Option(String label, String value) {
			_label = label;
			_value = value;
		}

		public String getLabel() {
			return _label;
		}

		public String getValue() {
			return _value;
		}

		private final String _label;
		private final String _value;

	}

	public static final class SelectEntity implements Serializable {

		public SelectEntity() {
			this(null, null, null, false);
		}

		public SelectEntity(
			String id, String title, String uri, boolean multiple) {

			_id = id;
			_title = title;
			_uri = uri;
			_multiple = multiple;
		}

		public String getId() {
			return _id;
		}

		public String getTitle() {
			return _title;
		}

		public String getUri() {
			return _uri;
		}

		public boolean isMultiple() {
			return _multiple;
		}

		private final String _id;
		private final boolean _multiple;
		private final String _title;
		private final String _uri;

	}

	private Field(
		Collator collator, String icon, String label, String name,
		List<Option> options, SelectEntity selectEntity, String type) {

		_collator = collator;
		_icon = icon;
		_label = label;
		_name = name;
		_options = options;
		_selectEntity = selectEntity;
		_type = type;
	}

	private final Collator _collator;
	private final String _icon;
	private final String _label;
	private final String _name;
	private final List<Option> _options;
	private final SelectEntity _selectEntity;
	private final String _type;

}