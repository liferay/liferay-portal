/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.analytics.cms.rest.internal.resource.v1_0.util;

import com.liferay.portal.kernel.util.DateFormatFactoryUtil;
import com.liferay.portal.test.rule.LiferayUnitTestRule;

import java.text.DateFormat;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

/**
 * @author Nilton Vieira
 */
public class DateRangeUtilTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Test
	public void testGetPreviousStartDate() {
		_assertPreviousStartDate("1799-12-31", "2200-01-01", "2000-01-01");
		_assertPreviousStartDate("2023-12-02", "2024-01-31", "2024-01-01");
		_assertPreviousStartDate("2024-01-31", "2024-03-31", "2024-03-01");
		_assertPreviousStartDate("2024-03-01", "2024-03-01", "2024-03-31");
		_assertPreviousStartDate("2024-03-31", "2024-03-31", "2024-03-31");
	}

	private void _assertPreviousStartDate(
		String expectedPreviousStartDate, String rangeEnd, String rangeStart) {

		DateFormat dateFormat = DateFormatFactoryUtil.getSimpleDateFormat(
			"yyyy-MM-dd");

		Assert.assertEquals(
			expectedPreviousStartDate,
			dateFormat.format(
				DateRangeUtil.getPreviousStartDate(
					rangeEnd, null, rangeStart)));
	}

}