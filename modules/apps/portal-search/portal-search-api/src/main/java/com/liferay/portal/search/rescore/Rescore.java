/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.search.rescore;

import com.liferay.portal.search.query.Query;

/**
 * @author Bryan Engler
 */
public class Rescore {

	public Query getQuery() {
		return _query;
	}

	public Float getQueryWeight() {
		return _queryWeight;
	}

	public Float getRescoreQueryWeight() {
		return _rescoreQueryWeight;
	}

	public ScoreMode getScoreMode() {
		return _scoreMode;
	}

	public Integer getWindowSize() {
		return _windowSize;
	}

	public static class Builder implements RescoreBuilder {

		public Builder(Query query) {
			_query = query;
		}

		@Override
		public Rescore build() {
			return new Rescore(this);
		}

		/**
		 * @deprecated As of Cavanaugh (7.4.x), replaced by {@link
		 *             RescoreBuilderFactory#builder(Query)}
		 */
		@Deprecated
		@Override
		public RescoreBuilder query(Query query) {
			_query = query;

			return this;
		}

		@Override
		public RescoreBuilder queryWeight(Float queryWeight) {
			_queryWeight = queryWeight;

			return this;
		}

		@Override
		public RescoreBuilder rescoreQueryWeight(Float rescoreQueryWeight) {
			_rescoreQueryWeight = rescoreQueryWeight;

			return this;
		}

		@Override
		public RescoreBuilder scoreMode(ScoreMode scoreMode) {
			_scoreMode = scoreMode;

			return this;
		}

		@Override
		public RescoreBuilder windowSize(Integer windowSize) {
			_windowSize = windowSize;

			return this;
		}

		private Query _query;
		private Float _queryWeight;
		private Float _rescoreQueryWeight;
		private ScoreMode _scoreMode;
		private Integer _windowSize;

	}

	public enum ScoreMode {

		AVG, MAX, MIN, MULTIPLY, TOTAL

	}

	private Rescore(Builder builder) {
		_query = builder._query;
		_queryWeight = builder._queryWeight;
		_rescoreQueryWeight = builder._rescoreQueryWeight;
		_scoreMode = builder._scoreMode;
		_windowSize = builder._windowSize;
	}

	private final Query _query;
	private final Float _queryWeight;
	private final Float _rescoreQueryWeight;
	private final ScoreMode _scoreMode;
	private final Integer _windowSize;

}