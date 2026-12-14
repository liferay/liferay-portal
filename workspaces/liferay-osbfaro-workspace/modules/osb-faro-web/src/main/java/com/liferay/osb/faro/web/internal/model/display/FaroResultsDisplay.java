/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.osb.faro.web.internal.model.display;

import com.liferay.osb.faro.engine.client.model.Results;
import com.liferay.petra.function.transform.TransformUtil;

import java.util.Collections;
import java.util.List;
import java.util.function.Function;

/**
 * @author Shinn Lok
 */
public class FaroResultsDisplay<T> {

	public FaroResultsDisplay() {
		this(false, Collections.emptyList(), 0);
	}

	public FaroResultsDisplay(List<?> items, int total) {
		this(false, items, total);
	}

	public FaroResultsDisplay(Results<?> results) {
		this(false, results.getItems(), results.getTotal());
	}

	public FaroResultsDisplay(Results<T> results, Function<T, ?> function) {
		this(results, function, false);
	}

	public FaroResultsDisplay(
		Results<T> results, Function<T, ?> function, boolean disableSearch) {

		this(
			disableSearch,
			TransformUtil.transform(
				results.getItems(), item -> function.apply(item)),
			results.getTotal());
	}

	public List<?> getItems() {
		return _items;
	}

	public int getTotal() {
		return _total;
	}

	private FaroResultsDisplay(
		boolean disableSearch, List<?> items, int total) {

		_disableSearch = disableSearch;
		_items = items;
		_total = total;
	}

	private final boolean _disableSearch;
	private final List<?> _items;
	private final int _total;

}