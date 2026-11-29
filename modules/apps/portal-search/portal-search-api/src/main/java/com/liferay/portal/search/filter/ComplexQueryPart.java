/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.search.filter;

import com.liferay.portal.search.query.Query;

/**
 * @author André de Oliveira
 */
public class ComplexQueryPart {

	public Float getBoost() {
		return _boost;
	}

	public String getField() {
		return _field;
	}

	public String getName() {
		return _name;
	}

	public String getOccur() {
		return _occur;
	}

	public String getParent() {
		return _parent;
	}

	public Query getQuery() {
		return _query;
	}

	public String getType() {
		return _type;
	}

	public String getValue() {
		return _value;
	}

	public boolean isAdditive() {
		return _additive;
	}

	public boolean isDisabled() {
		return _disabled;
	}

	public boolean isRootClause() {
		return _rootClause;
	}

	public static class Builder implements ComplexQueryPartBuilder {

		@Override
		public ComplexQueryPartBuilder additive(boolean additive) {
			_additive = additive;

			return this;
		}

		@Override
		public ComplexQueryPartBuilder boost(Float boost) {
			_boost = boost;

			return this;
		}

		@Override
		public ComplexQueryPart build() {
			return new ComplexQueryPart(this);
		}

		@Override
		public ComplexQueryPartBuilder disabled(boolean disabled) {
			_disabled = disabled;

			return this;
		}

		@Override
		public Builder field(String field) {
			_field = field;

			return this;
		}

		@Override
		public ComplexQueryPartBuilder name(String name) {
			_name = name;

			return this;
		}

		@Override
		public ComplexQueryPartBuilder occur(String occur) {
			_occur = occur;

			return this;
		}

		@Override
		public ComplexQueryPartBuilder parent(String parent) {
			_parent = parent;

			return this;
		}

		@Override
		public ComplexQueryPartBuilder query(Query query) {
			_query = query;

			return this;
		}

		@Override
		public Builder rootClause(boolean rootClause) {
			_rootClause = rootClause;

			return this;
		}

		@Override
		public Builder type(String type) {
			_type = type;

			return this;
		}

		@Override
		public Builder value(String value) {
			_value = value;

			return this;
		}

		private boolean _additive;
		private Float _boost;
		private boolean _disabled;
		private String _field;
		private String _name;
		private String _occur;
		private String _parent;
		private Query _query;
		private boolean _rootClause;
		private String _type;
		private String _value;

	}

	private ComplexQueryPart(Builder builder) {
		_additive = builder._additive;
		_boost = builder._boost;
		_disabled = builder._disabled;
		_field = builder._field;
		_name = builder._name;
		_occur = builder._occur;
		_parent = builder._parent;
		_query = builder._query;
		_rootClause = builder._rootClause;
		_type = builder._type;
		_value = builder._value;
	}

	private final boolean _additive;
	private final Float _boost;
	private final boolean _disabled;
	private final String _field;
	private final String _name;
	private final String _occur;
	private final String _parent;
	private final Query _query;
	private final boolean _rootClause;
	private final String _type;
	private final String _value;

}