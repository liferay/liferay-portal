/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.content.marketing.platform.web.internal.frontend.data.set.filter;

import com.liferay.frontend.data.set.filter.BaseDateTimeRangeFDSFilter;
import com.liferay.frontend.data.set.filter.DateTimeFDSFilterItem;

/**
 * @author Jhosseph Gonzalez
 */
public class WorkflowTaskDueDateTimeRangeFDSFilter
	extends BaseDateTimeRangeFDSFilter {

	@Override
	public String getId() {
		return "dueDate";
	}

	@Override
	public String getLabel() {
		return "due-date";
	}

	@Override
	public DateTimeFDSFilterItem getMaxDateTimeFDSFilterItem() {
		return new DateTimeFDSFilterItem(0, 0, 0, 0, 0);
	}

	@Override
	public DateTimeFDSFilterItem getMinDateTimeFDSFilterItem() {
		return new DateTimeFDSFilterItem(0, 0, 0, 0, 0);
	}

}