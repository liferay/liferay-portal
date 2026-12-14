/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.osb.faro.web.internal.model.display.contacts;

import com.liferay.osb.faro.engine.client.model.SegmentActivation;

import java.util.Date;

/**
 * @author Shinn Lok
 */
@SuppressWarnings({"FieldCanBeLocal", "UnusedDeclaration"})
public class IndividualSegmentActivationDisplay {

	public IndividualSegmentActivationDisplay() {
		this(null, null, null, null, null);
	}

	public IndividualSegmentActivationDisplay(
		SegmentActivation segmentActivation) {

		this(
			segmentActivation.getCronExpression(),
			String.valueOf(segmentActivation.getFrequencyType()),
			segmentActivation.getScheduleEndDate(),
			segmentActivation.getScheduleStartDate(),
			String.valueOf(segmentActivation.getScheduleType()));
	}

	public String getCronExpression() {
		return _cronExpression;
	}

	public String getFrequencyType() {
		return _frequencyType;
	}

	public Date getScheduleEndDate() {
		if (_scheduleEndDate == null) {
			return null;
		}

		return new Date(_scheduleEndDate.getTime());
	}

	public Date getScheduleStartDate() {
		if (_scheduleStartDate == null) {
			return null;
		}

		return new Date(_scheduleStartDate.getTime());
	}

	public String getScheduleType() {
		return _scheduleType;
	}

	private IndividualSegmentActivationDisplay(
		String cronExpression, String frequencyType, Date scheduleEndDate,
		Date scheduleStartDate, String scheduleType) {

		_cronExpression = cronExpression;
		_frequencyType = frequencyType;
		_scheduleEndDate = scheduleEndDate;
		_scheduleStartDate = scheduleStartDate;
		_scheduleType = scheduleType;
	}

	private final String _cronExpression;
	private final String _frequencyType;
	private final Date _scheduleEndDate;
	private final Date _scheduleStartDate;
	private final String _scheduleType;

}