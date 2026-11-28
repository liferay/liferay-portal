/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.vulcan.jackson.databind;

import com.fasterxml.jackson.databind.util.ISO8601DateFormat;

import com.liferay.portal.test.rule.LiferayUnitTestRule;

import java.text.DateFormat;

import java.time.Instant;

import java.util.Date;
import java.util.Random;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

/**
 * @author Shuyang Zhou
 */
public class VulcanISO8601DateFormatTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Test
	public void testClone() {
		DateFormat dateFormat = new VulcanISO8601DateFormat();

		Assert.assertSame(dateFormat, dateFormat.clone());
	}

	@Test
	public void testFormat() {
		_assertFormat();
	}

	private void _assertFormat() {
		_assertFormat(-1);
		_assertFormat(0);
		_assertFormat(Long.MAX_VALUE);
		_assertFormat(Long.MIN_VALUE);
		_assertFormat(_toTime("+10000-01-01T00:00:00.000Z"));
		_assertFormat(_toTime("+10000-06-15T08:30:00.000Z"));
		_assertFormat(_toTime("-0500-03-01T00:00:00.000Z"));
		_assertFormat(_toTime("0001-01-01T00:00:00.000Z"));
		_assertFormat(_toTime("0999-06-15T08:30:00.000Z"));
		_assertFormat(_toTime("1582-10-04T23:59:59.999Z"));
		_assertFormat(_toTime("1582-10-15T00:00:00.000Z"));
		_assertFormat(_toTime("1582-12-31T23:59:59.999Z"));
		_assertFormat(_toTime("1583-01-01T00:00:00.000Z"));
		_assertFormat(_toTime("2023-12-31T23:59:59.999Z"));
		_assertFormat(_toTime("2024-02-29T12:34:56.789Z"));
		_assertFormat(_toTime("9999-06-15T08:30:00.000Z"));
		_assertFormat(_toTime("9999-12-31T23:59:59.999Z"));

		long maxTime = _toTime("+12000-01-01T00:00:00.000Z");
		long minTime = _toTime("-2000-01-01T00:00:00.000Z");
		Random random = new Random(1127);

		for (int i = 0; i < 5000; i++) {
			_assertFormat(
				minTime + Math.floorMod(random.nextLong(), maxTime - minTime));
		}
	}

	private void _assertFormat(long time) {
		Date date = new Date(time);
		DateFormat vulcanISO8601DateFormat = new VulcanISO8601DateFormat();

		Assert.assertEquals(
			String.valueOf(time), _iso8601DateFormat.format(date),
			vulcanISO8601DateFormat.format(date));
	}

	private long _toTime(String text) {
		Instant instant = Instant.parse(text);

		return instant.toEpochMilli();
	}

	private final DateFormat _iso8601DateFormat = new ISO8601DateFormat();

}