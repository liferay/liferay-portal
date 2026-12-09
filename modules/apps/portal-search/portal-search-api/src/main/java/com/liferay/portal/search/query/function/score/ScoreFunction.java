/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.search.query.function.score;

import org.osgi.annotation.versioning.ProviderType;

/**
 * @author Michael C. Han
 * @author Wade Cao
 * @author André de Oliveira
 */
@ProviderType
public abstract class ScoreFunction {

	public abstract <T> T accept(
		ScoreFunctionTranslator<T> scoreFunctionTranslator);

	public Float getWeight() {
		return _weight;
	}

	public void setWeight(Float weight) {
		_weight = weight;
	}

	private Float _weight;

}