/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.search.highlight;

import com.liferay.portal.search.query.Query;

/**
 * @author Michael C. Han
 * @author André de Oliveira
 */
public class FieldConfig {

	public char[] getBoundaryChars() {
		return _boundaryChars;
	}

	public Integer getBoundaryMaxScan() {
		return _boundaryMaxScan;
	}

	public String getBoundaryScannerLocale() {
		return _boundaryScannerLocale;
	}

	public String getBoundaryScannerType() {
		return _boundaryScannerType;
	}

	/**
	 * @deprecated As of Cavanaugh (7.4.x), replaced by {@link
	 *             #getFieldName()}
	 */
	@Deprecated
	public String getField() {
		return _fieldName;
	}

	public String getFieldName() {
		return _fieldName;
	}

	public Boolean getForceSource() {
		return _forceSource;
	}

	public Integer getFragmentOffset() {
		return _fragmentOffset;
	}

	public Integer getFragmentSize() {
		return _fragmentSize;
	}

	public String getFragmenter() {
		return _fragmenter;
	}

	public Boolean getHighlightFilter() {
		return _highlightFilter;
	}

	public Query getHighlightQuery() {
		return _highlightQuery;
	}

	public String getHighlighterType() {
		return _highlighterType;
	}

	public String[] getMatchedFields() {
		return _matchedFields;
	}

	public Integer getNoMatchSize() {
		return _noMatchSize;
	}

	public Integer getNumFragments() {
		return _numFragments;
	}

	public String getOrder() {
		return _order;
	}

	public Integer getPhraseLimit() {
		return _phraseLimit;
	}

	public String[] getPostTags() {
		return _postTags;
	}

	public String[] getPreTags() {
		return _preTags;
	}

	public Boolean getRequireFieldMatch() {
		return _requireFieldMatch;
	}

	public static class Builder implements FieldConfigBuilder {

		public Builder(String fieldName) {
			_fieldName = fieldName;
		}

		@Override
		public Builder boundaryChars(char... boundaryChars) {
			_boundaryChars = boundaryChars;

			return this;
		}

		@Override
		public Builder boundaryMaxScan(Integer boundaryMaxScan) {
			_boundaryMaxScan = boundaryMaxScan;

			return this;
		}

		@Override
		public Builder boundaryScannerLocale(String boundaryScannerLocale) {
			_boundaryScannerLocale = boundaryScannerLocale;

			return this;
		}

		@Override
		public Builder boundaryScannerType(String boundaryScannerType) {
			_boundaryScannerType = boundaryScannerType;

			return this;
		}

		@Override
		public FieldConfig build() {
			return new FieldConfig(this);
		}

		/**
		 * @deprecated As of Cavanaugh (7.4.x), replaced by {@link
		 *             #Builder(String)}
		 */
		@Deprecated
		@Override
		public Builder field(String field) {
			_fieldName = field;

			return this;
		}

		@Override
		public Builder forceSource(Boolean forceSource) {
			_forceSource = forceSource;

			return this;
		}

		@Override
		public Builder fragmentOffset(Integer fragmentOffset) {
			_fragmentOffset = fragmentOffset;

			return this;
		}

		@Override
		public Builder fragmentSize(Integer fragmentSize) {
			_fragmentSize = fragmentSize;

			return this;
		}

		@Override
		public Builder fragmenter(String fragmenter) {
			_fragmenter = fragmenter;

			return this;
		}

		@Override
		public Builder highlightFilter(Boolean highlightFilter) {
			_highlightFilter = highlightFilter;

			return this;
		}

		@Override
		public Builder highlightQuery(Query highlightQuery) {
			_highlightQuery = highlightQuery;

			return this;
		}

		@Override
		public Builder highlighterType(String highlighterType) {
			_highlighterType = highlighterType;

			return this;
		}

		@Override
		public Builder matchedFields(String... matchedFields) {
			_matchedFields = matchedFields;

			return this;
		}

		@Override
		public Builder noMatchSize(Integer noMatchSize) {
			_noMatchSize = noMatchSize;

			return this;
		}

		@Override
		public Builder numFragments(Integer numFragments) {
			_numFragments = numFragments;

			return this;
		}

		@Override
		public Builder order(String order) {
			_order = order;

			return this;
		}

		@Override
		public Builder phraseLimit(Integer phraseLimit) {
			_phraseLimit = phraseLimit;

			return this;
		}

		@Override
		public Builder postTags(String... postTags) {
			_postTags = postTags;

			return this;
		}

		@Override
		public Builder preTags(String... preTags) {
			_preTags = preTags;

			return this;
		}

		@Override
		public Builder requireFieldMatch(Boolean requireFieldMatch) {
			_requireFieldMatch = requireFieldMatch;

			return this;
		}

		private char[] _boundaryChars = {};
		private Integer _boundaryMaxScan;
		private String _boundaryScannerLocale;
		private String _boundaryScannerType;
		private String _fieldName;
		private Boolean _forceSource;
		private Integer _fragmentOffset;
		private Integer _fragmentSize;
		private String _fragmenter;
		private Boolean _highlightFilter;
		private Query _highlightQuery;
		private String _highlighterType;
		private String[] _matchedFields = {};
		private Integer _noMatchSize;
		private Integer _numFragments;
		private String _order;
		private Integer _phraseLimit;
		private String[] _postTags = {};
		private String[] _preTags = {};
		private Boolean _requireFieldMatch;

	}

	private FieldConfig(Builder builder) {
		_boundaryChars = builder._boundaryChars;
		_boundaryMaxScan = builder._boundaryMaxScan;
		_boundaryScannerLocale = builder._boundaryScannerLocale;
		_boundaryScannerType = builder._boundaryScannerType;
		_fieldName = builder._fieldName;
		_forceSource = builder._forceSource;
		_fragmentOffset = builder._fragmentOffset;
		_fragmentSize = builder._fragmentSize;
		_fragmenter = builder._fragmenter;
		_highlightFilter = builder._highlightFilter;
		_highlightQuery = builder._highlightQuery;
		_highlighterType = builder._highlighterType;
		_matchedFields = builder._matchedFields;
		_noMatchSize = builder._noMatchSize;
		_numFragments = builder._numFragments;
		_order = builder._order;
		_phraseLimit = builder._phraseLimit;
		_postTags = builder._postTags;
		_preTags = builder._preTags;
		_requireFieldMatch = builder._requireFieldMatch;
	}

	private final char[] _boundaryChars;
	private final Integer _boundaryMaxScan;
	private final String _boundaryScannerLocale;
	private final String _boundaryScannerType;
	private final String _fieldName;
	private final Boolean _forceSource;
	private final Integer _fragmentOffset;
	private final Integer _fragmentSize;
	private final String _fragmenter;
	private final Boolean _highlightFilter;
	private final Query _highlightQuery;
	private final String _highlighterType;
	private final String[] _matchedFields;
	private final Integer _noMatchSize;
	private final Integer _numFragments;
	private final String _order;
	private final Integer _phraseLimit;
	private final String[] _postTags;
	private final String[] _preTags;
	private final Boolean _requireFieldMatch;

}