/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.osb.faro.web.internal.model.display.contacts;

import com.liferay.osb.faro.engine.client.model.ActivityAggregation;

import java.util.List;

/**
 * @author Matthew Kong
 */
@SuppressWarnings({"FieldCanBeLocal", "UnusedDeclaration"})
public class ActivityHistoryDisplay {

	public ActivityHistoryDisplay() {
		_activityAggregations = null;
		_change = 0;
		_count = 0;
		_previousCount = 0;
	}

	public ActivityHistoryDisplay(
		List<ActivityAggregation> activityAggregations,
		List<ActivityAggregation> previousActivityAggregations) {

		_activityAggregations = activityAggregations;

		long count = 0;

		for (ActivityAggregation activityAggregation : activityAggregations) {
			count += activityAggregation.getTotalElements();
		}

		long previousCount = 0;

		for (ActivityAggregation previousActivityAggregation :
				previousActivityAggregations) {

			previousCount += previousActivityAggregation.getTotalElements();
		}

		_change = (double)(count - previousCount) / previousCount;
		_count = count;
		_previousCount = previousCount;
	}

	private final List<ActivityAggregation> _activityAggregations;
	private final double _change;
	private final long _count;
	private final long _previousCount;

}