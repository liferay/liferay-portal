/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.search.filter;

import com.liferay.petra.string.StringBundler;

import java.util.Collections;
import java.util.List;

/**
 * @author Marco Leo
 * @author André de Oliveira
 */
public class TermsSetFilter implements Filter {

	@Override
	public <T> T accept(FilterVisitor<T> filterVisitor) {
		return filterVisitor.visit(this);
	}

	@Override
	public String getExecutionOption() {
		return null;
	}

	public String getFieldName() {
		return _fieldName;
	}

	public String getMinimumShouldMatchField() {
		return _minimumShouldMatchField;
	}

	@Override
	public int getSortOrder() {
		return 4;
	}

	public List<String> getValues() {
		return Collections.unmodifiableList(_values);
	}

	@Override
	public Boolean isCached() {
		return true;
	}

	@Override
	public void setCached(Boolean cached) {
	}

	@Override
	public void setExecutionOption(String executionOption) {
	}

	@Override
	public String toString() {
		return StringBundler.concat(
			"{(", _fieldName, "=", _values, "), (minimum_should_match_field=",
			_minimumShouldMatchField, ")}");
	}

	public static class Builder implements TermsSetFilterBuilder {

		@Override
		public TermsSetFilter build() {
			return new TermsSetFilter(this);
		}

		@Override
		public void setFieldName(String fieldName) {
			_fieldName = fieldName;
		}

		@Override
		public void setMinimumShouldMatchField(String minimumShouldMatchField) {
			_minimumShouldMatchField = minimumShouldMatchField;
		}

		@Override
		public void setValues(List<String> values) {
			_values = values;
		}

		private String _fieldName;
		private String _minimumShouldMatchField;
		private List<String> _values;

	}

	private TermsSetFilter(Builder builder) {
		_fieldName = builder._fieldName;
		_minimumShouldMatchField = builder._minimumShouldMatchField;
		_values = builder._values;
	}

	private final String _fieldName;
	private final String _minimumShouldMatchField;
	private final List<String> _values;

}