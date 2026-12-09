/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.search.filter;

/**
 * @author André de Oliveira
 */
public class DateRangeFilter implements Filter {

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

	public String getFormat() {
		return _format;
	}

	public String getFrom() {
		return _from;
	}

	@Override
	public int getSortOrder() {
		return 25;
	}

	public String getTimeZoneId() {
		return _timeZoneId;
	}

	public String getTo() {
		return _to;
	}

	@Override
	public Boolean isCached() {
		return true;
	}

	public boolean isIncludeLower() {
		return _includeLower;
	}

	public boolean isIncludeUpper() {
		return _includeUpper;
	}

	@Override
	public void setCached(Boolean cached) {
	}

	@Override
	public void setExecutionOption(String executionOption) {
	}

	public static class Builder implements DateRangeFilterBuilder {

		@Override
		public DateRangeFilter build() {
			return new DateRangeFilter(this);
		}

		@Override
		public void setFieldName(String fieldName) {
			_fieldName = fieldName;
		}

		@Override
		public void setFormat(String format) {
			_format = format;
		}

		@Override
		public void setFrom(String from) {
			_from = from;
		}

		@Override
		public void setIncludeLower(boolean includeLower) {
			_includeLower = includeLower;
		}

		@Override
		public void setIncludeUpper(boolean includeUpper) {
			_includeUpper = includeUpper;
		}

		@Override
		public void setTimeZoneId(String timeZoneId) {
			_timeZoneId = timeZoneId;
		}

		@Override
		public void setTo(String to) {
			_to = to;
		}

		private String _fieldName;
		private String _format;
		private String _from;
		private boolean _includeLower;
		private boolean _includeUpper;
		private String _timeZoneId;
		private String _to;

	}

	private DateRangeFilter(Builder builder) {
		_fieldName = builder._fieldName;
		_format = builder._format;
		_from = builder._from;
		_includeLower = builder._includeLower;
		_includeUpper = builder._includeUpper;
		_timeZoneId = builder._timeZoneId;
		_to = builder._to;
	}

	private final String _fieldName;
	private final String _format;
	private final String _from;
	private final boolean _includeLower;
	private final boolean _includeUpper;
	private final String _timeZoneId;
	private final String _to;

}