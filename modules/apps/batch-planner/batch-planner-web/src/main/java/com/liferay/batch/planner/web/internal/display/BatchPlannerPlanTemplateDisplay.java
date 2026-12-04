/**
 * SPDX-FileCopyrightText: (c) 2023 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.batch.planner.web.internal.display;

import java.util.Date;

/**
 * @author Carlos Correa
 */
public class BatchPlannerPlanTemplateDisplay {

	public BatchPlannerPlanTemplateDisplay(
		String action, long batchPlannerPlanId, Date createDate, boolean export,
		String externalType, String internalClassNameKey, String title,
		String userName) {

		_action = action;
		_batchPlannerPlanId = batchPlannerPlanId;
		_createDate = createDate;
		_export = export;
		_externalType = externalType;
		_internalClassNameKey = internalClassNameKey;
		_title = title;
		_userName = userName;
	}

	public String getAction() {
		return _action;
	}

	public long getBatchPlannerPlanId() {
		return _batchPlannerPlanId;
	}

	public Date getCreateDate() {
		return _createDate;
	}

	public String getExternalType() {
		return _externalType;
	}

	public String getInternalClassNameKey() {
		return _internalClassNameKey;
	}

	public String getTitle() {
		return _title;
	}

	public String getUserName() {
		return _userName;
	}

	public boolean isExport() {
		return _export;
	}

	private final String _action;
	private final long _batchPlannerPlanId;
	private final Date _createDate;
	private final boolean _export;
	private final String _externalType;
	private final String _internalClassNameKey;
	private final String _title;
	private final String _userName;

}