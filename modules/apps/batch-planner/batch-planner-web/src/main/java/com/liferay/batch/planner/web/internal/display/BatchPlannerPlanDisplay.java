/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.batch.planner.web.internal.display;

import com.liferay.batch.planner.constants.BatchPlannerPlanConstants;

import java.util.Date;

/**
 * @author Matija Petanjek
 */
public class BatchPlannerPlanDisplay {

	public String getAction() {
		return _action;
	}

	public long getBatchPlannerPlanId() {
		return _batchPlannerPlanId;
	}

	public Date getCreateDate() {
		return _createDate;
	}

	public int getFailedItemsCount() {
		return _failedItemsCount;
	}

	public String getInternalClassNameKey() {
		return _internalClassNameKey;
	}

	public Date getModifiedDate() {
		return _modifiedDate;
	}

	public int getProcessedItemsCount() {
		return _processedItemsCount;
	}

	public int getStatus() {
		return _status;
	}

	public String getTitle() {
		return _title;
	}

	public int getTotalItemsCount() {
		return _totalItemsCount;
	}

	public long getUserId() {
		return _userId;
	}

	public boolean isExport() {
		return _export;
	}

	public boolean isStatusCompleted() {
		if (_status == BatchPlannerPlanConstants.STATUS_COMPLETED) {
			return true;
		}

		return false;
	}

	public boolean isStatusFailed() {
		if (_status == BatchPlannerPlanConstants.STATUS_FAILED) {
			return true;
		}

		return false;
	}

	public static class Builder {

		public Builder(
			long batchPlannerPlanId, Date createDate, boolean export,
			int status, String title) {

			_batchPlannerPlanId = batchPlannerPlanId;
			_createDate = createDate;
			_export = export;
			_status = status;
			_title = title;
		}

		public Builder action(String action) {
			_action = action;

			return this;
		}

		public BatchPlannerPlanDisplay build() {
			return new BatchPlannerPlanDisplay(this);
		}

		public Builder failedItemsCount(int failedItemsCount) {
			_failedItemsCount = failedItemsCount;

			return this;
		}

		public Builder internalClassNameKey(String internalClassNameKey) {
			_internalClassNameKey = internalClassNameKey;

			return this;
		}

		public Builder modifiedDate(Date modifiedDate) {
			_modifiedDate = modifiedDate;

			return this;
		}

		public Builder processedItemsCount(int processedItemsCount) {
			_processedItemsCount = processedItemsCount;

			return this;
		}

		public Builder totalItemsCount(int totalItemsCount) {
			_totalItemsCount = totalItemsCount;

			return this;
		}

		public Builder userId(long userId) {
			_userId = userId;

			return this;
		}

		private String _action;
		private final long _batchPlannerPlanId;
		private final Date _createDate;
		private final boolean _export;
		private int _failedItemsCount;
		private String _internalClassNameKey;
		private Date _modifiedDate;
		private int _processedItemsCount;
		private final int _status;
		private final String _title;
		private int _totalItemsCount;
		private long _userId;

	}

	private BatchPlannerPlanDisplay(Builder builder) {
		_action = builder._action;
		_batchPlannerPlanId = builder._batchPlannerPlanId;
		_createDate = builder._createDate;
		_export = builder._export;
		_failedItemsCount = builder._failedItemsCount;
		_internalClassNameKey = builder._internalClassNameKey;
		_modifiedDate = builder._modifiedDate;
		_processedItemsCount = builder._processedItemsCount;
		_status = builder._status;
		_title = builder._title;
		_totalItemsCount = builder._totalItemsCount;
		_userId = builder._userId;
	}

	private final String _action;
	private final long _batchPlannerPlanId;
	private final Date _createDate;
	private final boolean _export;
	private final int _failedItemsCount;
	private final String _internalClassNameKey;
	private final Date _modifiedDate;
	private final int _processedItemsCount;
	private final int _status;
	private final String _title;
	private final int _totalItemsCount;
	private final long _userId;

}