/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.search.internal.suggestions;

import com.liferay.portal.search.suggestions.Suggestion;
import com.liferay.portal.search.suggestions.SuggestionBuilder;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

/**
 * @author Petteri Karttunen
 */
public class SuggestionImpl implements Suggestion {

	@Override
	public Object getAttribute(String name) {
		if (_attributes == null) {
			return null;
		}

		return _attributes.get(name);
	}

	@Override
	public Map<String, Object> getAttributes() {
		if (_attributes == null) {
			return Collections.emptyMap();
		}

		return _attributes;
	}

	@Override
	public float getScore() {
		return _score;
	}

	@Override
	public String getText() {
		return _text;
	}

	protected static class Builder implements SuggestionBuilder {

		public Builder() {
		}

		public Builder(Suggestion suggestion) {
			_attributes = suggestion.getAttributes();
			_score = suggestion.getScore();
			_text = suggestion.getText();
		}

		public Builder attribute(String name, Object value) {
			if (_attributes == null) {
				_attributes = new HashMap<>();
			}

			_attributes.put(name, value);

			return this;
		}

		@Override
		public Suggestion build() {
			return new SuggestionImpl(this);
		}

		@Override
		public Builder score(float score) {
			_score = score;

			return this;
		}

		@Override
		public Builder text(String text) {
			_text = text;

			return this;
		}

		private Map<String, Object> _attributes;
		private float _score;
		private String _text;

	}

	private SuggestionImpl(Builder builder) {
		_attributes = builder._attributes;
		_score = builder._score;
		_text = builder._text;
	}

	private final Map<String, Object> _attributes;
	private final float _score;
	private final String _text;

}