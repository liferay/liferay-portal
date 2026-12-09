/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.search.query.function.score;

/**
 * @author Michael C. Han
 * @author Wade Cao
 * @author André de Oliveira
 */
public class FieldValueFactorScoreFunction extends ScoreFunction {

	public FieldValueFactorScoreFunction(String field) {
		_field = field;
	}

	@Override
	public <T> T accept(ScoreFunctionTranslator<T> scoreFunctionTranslator) {
		return scoreFunctionTranslator.translate(this);
	}

	public Float getFactor() {
		return _factor;
	}

	public String getField() {
		return _field;
	}

	public Double getMissing() {
		return _missing;
	}

	public Modifier getModifier() {
		return _modifier;
	}

	public void setFactor(Float factor) {
		_factor = factor;
	}

	public void setMissing(Double missing) {
		_missing = missing;
	}

	public void setModifier(Modifier modifier) {
		_modifier = modifier;
	}

	public enum Modifier {

		LN, LN1P, LN2P, LOG, LOG1P, LOG2P, NONE, RECIPROCAL, SQRT, SQUARE

	}

	private Float _factor;
	private final String _field;
	private Double _missing;
	private Modifier _modifier;

}