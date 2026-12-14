/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.kernel.scheduler;

import com.liferay.portal.kernel.util.Validator;

import java.util.Date;

/**
 * @author Tina Tian
 */
public class TriggerConfiguration {

	public static TriggerConfiguration createTriggerConfiguration(
		int interval, TimeUnit timeUnit) {

		if (interval <= 0) {
			throw new IllegalArgumentException(
				"Interval is either equal or less than 0");
		}

		if (timeUnit == null) {
			throw new IllegalArgumentException("Time unit is null");
		}

		return new TriggerConfiguration(null, interval, timeUnit);
	}

	public static TriggerConfiguration createTriggerConfiguration(
		String cronExpression) {

		if (Validator.isNull(cronExpression)) {
			throw new IllegalArgumentException(
				"Cron expression is null or empty");
		}

		return new TriggerConfiguration(cronExpression, 0, null);
	}

	public String getCronExpression() {
		return _cronExpression;
	}

	public int getInterval() {
		return _interval;
	}

	public Date getStartDate() {
		return _startDate;
	}

	public TimeUnit getTimeUnit() {
		return _timeUnit;
	}

	public void setStartDate(Date startDate) {
		_startDate = startDate;
	}

	private TriggerConfiguration(
		String cronExpression, int interval, TimeUnit timeUnit) {

		_cronExpression = cronExpression;
		_interval = interval;
		_timeUnit = timeUnit;
	}

	private final String _cronExpression;
	private final int _interval;
	private Date _startDate;
	private final TimeUnit _timeUnit;

}