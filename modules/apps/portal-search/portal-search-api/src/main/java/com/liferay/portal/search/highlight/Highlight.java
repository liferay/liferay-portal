/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.search.highlight;

import com.liferay.portal.search.query.Query;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;

/**
 * @author Michael C. Han
 * @author André de Oliveira
 */
public class Highlight {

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

	public String getEncoder() {
		return _encoder;
	}

	public List<FieldConfig> getFieldConfigs() {
		return Collections.unmodifiableList(_fieldConfigs);
	}

	public Boolean getForceSource() {
		return _forceSource;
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

	public Integer getNoMatchSize() {
		return _noMatchSize;
	}

	public Integer getNumOfFragments() {
		return _numOfFragments;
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

	public String getTagsSchema() {
		return _tagsSchema;
	}

	public Boolean getUseExplicitFieldOrder() {
		return _useExplicitFieldOrder;
	}

	public static class Builder implements HighlightBuilder {

		@Override
		public Builder addFieldConfig(FieldConfig fieldConfig) {
			_fieldConfigs.add(fieldConfig);

			return this;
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
		public Highlight build() {
			return new Highlight(this);
		}

		@Override
		public Builder encoder(String encoder) {
			_encoder = encoder;

			return this;
		}

		@Override
		public Builder fieldConfigs(Collection<FieldConfig> fieldConfigs) {
			_fieldConfigs.clear();

			_fieldConfigs.addAll(fieldConfigs);

			return this;
		}

		@Override
		public Builder forceSource(Boolean forceSource) {
			_forceSource = forceSource;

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
		public Builder noMatchSize(Integer noMatchSize) {
			_noMatchSize = noMatchSize;

			return this;
		}

		@Override
		public Builder numOfFragments(Integer numOfFragments) {
			_numOfFragments = numOfFragments;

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

		@Override
		public Builder tagsSchema(String tagsSchema) {
			_tagsSchema = tagsSchema;

			return this;
		}

		@Override
		public Builder useExplicitFieldOrder(Boolean useExplicitFieldOrder) {
			_useExplicitFieldOrder = useExplicitFieldOrder;

			return this;
		}

		private char[] _boundaryChars = {};
		private Integer _boundaryMaxScan;
		private String _boundaryScannerLocale;
		private String _boundaryScannerType;
		private String _encoder;
		private final List<FieldConfig> _fieldConfigs = new ArrayList<>();
		private Boolean _forceSource;
		private Integer _fragmentSize;
		private String _fragmenter;
		private Boolean _highlightFilter;
		private Query _highlightQuery;
		private String _highlighterType;
		private Integer _noMatchSize;
		private Integer _numOfFragments;
		private String _order;
		private Integer _phraseLimit;
		private String[] _postTags = {};
		private String[] _preTags = {};
		private Boolean _requireFieldMatch;
		private String _tagsSchema;
		private Boolean _useExplicitFieldOrder;

	}

	private Highlight(Builder builder) {
		_boundaryChars = builder._boundaryChars;
		_boundaryMaxScan = builder._boundaryMaxScan;
		_boundaryScannerLocale = builder._boundaryScannerLocale;
		_boundaryScannerType = builder._boundaryScannerType;
		_encoder = builder._encoder;
		_fieldConfigs = new ArrayList<>(builder._fieldConfigs);
		_forceSource = builder._forceSource;
		_fragmentSize = builder._fragmentSize;
		_fragmenter = builder._fragmenter;
		_highlightFilter = builder._highlightFilter;
		_highlightQuery = builder._highlightQuery;
		_highlighterType = builder._highlighterType;
		_noMatchSize = builder._noMatchSize;
		_numOfFragments = builder._numOfFragments;
		_order = builder._order;
		_phraseLimit = builder._phraseLimit;
		_postTags = builder._postTags;
		_preTags = builder._preTags;
		_requireFieldMatch = builder._requireFieldMatch;
		_tagsSchema = builder._tagsSchema;
		_useExplicitFieldOrder = builder._useExplicitFieldOrder;
	}

	private final char[] _boundaryChars;
	private final Integer _boundaryMaxScan;
	private final String _boundaryScannerLocale;
	private final String _boundaryScannerType;
	private final String _encoder;
	private final List<FieldConfig> _fieldConfigs;
	private final Boolean _forceSource;
	private final Integer _fragmentSize;
	private final String _fragmenter;
	private final Boolean _highlightFilter;
	private final Query _highlightQuery;
	private final String _highlighterType;
	private final Integer _noMatchSize;
	private final Integer _numOfFragments;
	private final String _order;
	private final Integer _phraseLimit;
	private final String[] _postTags;
	private final String[] _preTags;
	private final Boolean _requireFieldMatch;
	private final String _tagsSchema;
	private final Boolean _useExplicitFieldOrder;

}