/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.analytics.cms.rest.internal.resource.v1_0.util;

import com.liferay.analytics.cms.rest.internal.resource.v1_0.TimeRange;
import com.liferay.portal.kernel.util.DateFormatFactoryUtil;
import com.liferay.portal.kernel.util.Validator;

import jakarta.validation.ValidationException;

import java.text.DateFormat;
import java.text.ParseException;

import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;

import java.util.Calendar;
import java.util.Date;

/**
 * @author Eudaldo Alonso
 */
public class DateRangeUtil {

	public static Date getEndDate(String rangeEnd) {
		Calendar calendar = Calendar.getInstance();

		calendar.setTime(_parseRangeEnd(rangeEnd));

		calendar.set(Calendar.HOUR_OF_DAY, 23);
		calendar.set(Calendar.MILLISECOND, 59);
		calendar.set(Calendar.MINUTE, 59);
		calendar.set(Calendar.SECOND, 59);

		return calendar.getTime();
	}

	public static Date getPreviousStartDate(
		String rangeEnd, Integer rangeKey, String rangeStart) {

		Calendar calendar = Calendar.getInstance();

		if (Validator.isNotNull(rangeEnd) && Validator.isNotNull(rangeStart)) {
			calendar.setTime(getStartDate(rangeEnd, null, rangeStart));

			long delta = ChronoUnit.DAYS.between(
				_toLocalDate(_parseRangeStart(rangeStart)),
				_toLocalDate(_parseRangeEnd(rangeEnd)));

			calendar.add(Calendar.DAY_OF_MONTH, -(int)Math.abs(delta));
		}
		else if (rangeKey != null) {
			_validateRangeKey(rangeKey);

			calendar.add(Calendar.DAY_OF_MONTH, -(rangeKey * 2));
		}
		else {
			return null;
		}

		calendar.set(Calendar.HOUR_OF_DAY, 0);
		calendar.set(Calendar.MILLISECOND, 0);
		calendar.set(Calendar.MINUTE, 0);
		calendar.set(Calendar.SECOND, 0);

		return calendar.getTime();
	}

	public static Date getStartDate(
		String rangeEnd, Integer rangeKey, String rangeStart) {

		Calendar calendar = Calendar.getInstance();

		if (Validator.isNotNull(rangeEnd) && Validator.isNotNull(rangeStart)) {
			calendar.setTime(_parseRangeStart(rangeStart));
		}
		else if (rangeKey != null) {
			_validateRangeKey(rangeKey);

			calendar.add(Calendar.DAY_OF_MONTH, -rangeKey);
		}
		else {
			return null;
		}

		calendar.set(Calendar.HOUR_OF_DAY, 0);
		calendar.set(Calendar.MILLISECOND, 0);
		calendar.set(Calendar.MINUTE, 0);
		calendar.set(Calendar.SECOND, 0);

		return calendar.getTime();
	}

	private static DateFormat _getDateFormat() {
		return DateFormatFactoryUtil.getSimpleDateFormat("yyyy-MM-dd");
	}

	private static Date _parseRangeEnd(String rangeEnd) {
		try {
			DateFormat dateFormat = _getDateFormat();

			return dateFormat.parse(rangeEnd);
		}
		catch (ParseException parseException) {
			throw new ValidationException(
				"Invalid range end: " + rangeEnd, parseException);
		}
	}

	private static Date _parseRangeStart(String rangeStart) {
		try {
			DateFormat dateFormat = _getDateFormat();

			return dateFormat.parse(rangeStart);
		}
		catch (ParseException parseException) {
			throw new ValidationException(
				"Invalid range start: " + rangeStart, parseException);
		}
	}

	private static LocalDate _toLocalDate(Date date) {
		return LocalDate.ofInstant(date.toInstant(), ZoneId.systemDefault());
	}

	private static void _validateRangeKey(int rangeKey) {
		for (TimeRange timeRange : TimeRange.values()) {
			if (timeRange.getRangeKey() == rangeKey) {
				return;
			}
		}

		throw new ValidationException("Invalid range key: " + rangeKey);
	}

}