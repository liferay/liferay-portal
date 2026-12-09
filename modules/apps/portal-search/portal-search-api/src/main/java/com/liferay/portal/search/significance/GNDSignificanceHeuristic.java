/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.search.significance;

/**
 * @author Michael C. Han
 * @author André de Oliveira
 */
public class GNDSignificanceHeuristic implements SignificanceHeuristic {

	public GNDSignificanceHeuristic(boolean backgroundIsSuperset) {
		_backgroundIsSuperset = backgroundIsSuperset;
	}

	public boolean isBackgroundIsSuperset() {
		return _backgroundIsSuperset;
	}

	private final boolean _backgroundIsSuperset;

}