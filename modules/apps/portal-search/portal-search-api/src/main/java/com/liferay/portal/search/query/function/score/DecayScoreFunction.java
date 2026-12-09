/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.search.query.function.score;

import com.liferay.portal.search.query.MultiValueMode;

/**
 * @author Michael C. Han
 * @author Wade Cao
 * @author André de Oliveira
 */
public abstract class DecayScoreFunction extends ScoreFunction {

	public DecayScoreFunction(
		String field, Object origin, Object scale, Object offset) {

		this(field, origin, scale, offset, null);
	}

	public DecayScoreFunction(
		String field, Object origin, Object scale, Object offset,
		Double decay) {

		_field = field;
		_origin = origin;
		_scale = scale;
		_offset = offset;
		_decay = decay;
	}

	public Double getDecay() {
		return _decay;
	}

	public String getField() {
		return _field;
	}

	public MultiValueMode getMultiValueMode() {
		return _multiValueMode;
	}

	public Object getOffset() {
		return _offset;
	}

	public Object getOrigin() {
		return _origin;
	}

	public Object getScale() {
		return _scale;
	}

	public void setMultiValueMode(MultiValueMode multiValueMode) {
		_multiValueMode = multiValueMode;
	}

	private final Double _decay;
	private final String _field;
	private MultiValueMode _multiValueMode;
	private final Object _offset;
	private final Object _origin;
	private final Object _scale;

}