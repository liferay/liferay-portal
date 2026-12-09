/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.search.significance;

/**
 * @author Michael C. Han
 * @author André de Oliveira
 */
public class MutualInformationSignificanceHeuristic
	implements SignificanceHeuristic {

	public MutualInformationSignificanceHeuristic(
		boolean backgroundIsSuperset, boolean includeNegatives) {

		_backgroundIsSuperset = backgroundIsSuperset;
		_includeNegatives = includeNegatives;
	}

	public boolean isBackgroundIsSuperset() {
		return _backgroundIsSuperset;
	}

	public boolean isIncludeNegatives() {
		return _includeNegatives;
	}

	private final boolean _backgroundIsSuperset;
	private final boolean _includeNegatives;

}