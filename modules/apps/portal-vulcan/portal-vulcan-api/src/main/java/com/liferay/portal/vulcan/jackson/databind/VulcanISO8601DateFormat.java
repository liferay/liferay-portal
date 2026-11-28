/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.vulcan.jackson.databind;

import com.fasterxml.jackson.databind.util.ISO8601DateFormat;

import com.liferay.portal.kernel.util.Time;

import java.text.FieldPosition;

import java.time.LocalDateTime;
import java.time.ZoneOffset;

import java.util.Date;

/**
 * @author Shuyang Zhou
 */
public class VulcanISO8601DateFormat extends ISO8601DateFormat {

	@Override
	public StringBuffer format(
		Date date, StringBuffer stringBuffer, FieldPosition fieldPosition) {

		LocalDateTime localDateTime = LocalDateTime.ofEpochSecond(
			Math.floorDiv(date.getTime(), Time.SECOND), 0, ZoneOffset.UTC);

		int year = localDateTime.getYear();

		if ((year < 1583) || (year > 9999)) {
			return super.format(date, stringBuffer, fieldPosition);
		}

		stringBuffer.append(year);

		_append('-', stringBuffer, localDateTime.getMonthValue());
		_append('-', stringBuffer, localDateTime.getDayOfMonth());
		_append('T', stringBuffer, localDateTime.getHour());
		_append(':', stringBuffer, localDateTime.getMinute());
		_append(':', stringBuffer, localDateTime.getSecond());

		stringBuffer.append('Z');

		return stringBuffer;
	}

	private void _append(char separator, StringBuffer stringBuffer, int value) {
		stringBuffer.append(separator);

		if (value < 10) {
			stringBuffer.append('0');
		}

		stringBuffer.append(value);
	}

}