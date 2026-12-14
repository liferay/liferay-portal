/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.osb.faro.web.internal.model.display.contacts;

import com.liferay.osb.faro.engine.client.model.Interest;

/**
 * @author Shinn Lok
 */
@SuppressWarnings({"FieldCanBeLocal", "UnusedDeclaration"})
public class InterestDisplay {

	public InterestDisplay() {
		this(null, 0, 0, 0);
	}

	@SuppressWarnings("unchecked")
	public InterestDisplay(Interest interest) {
		this(
			interest.getName(), interest.getViews(),
			interest.getRelatedPagesCount(), interest.getScore());
	}

	private InterestDisplay(
		String name, int pagesViewCount, int relatedPagesCount, double score) {

		_name = name;
		_pagesViewCount = pagesViewCount;
		_relatedPagesCount = relatedPagesCount;
		_score = score;
	}

	private final String _name;
	private final int _pagesViewCount;
	private final int _relatedPagesCount;
	private final double _score;

}