/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.osb.faro.web.internal.model.display.contacts;

import java.util.List;

/**
 * @author Marcos Martins
 */
@SuppressWarnings({"FieldCanBeLocal", "UnusedDeclaration"})
public class ProjectUsageMetricDisplay {

	public ProjectUsageMetricDisplay() {
		this(
			null, null, false, null, null, false, null, null, null, null, null);
	}

	public ProjectUsageMetricDisplay(
		String corpProjectName, String corpProjectUuid, boolean dataPlatform,
		String lastAccessDateString, String lastAnniversaryDateString,
		boolean offline, String productEntryId, String productName,
		String salesforceAccountId, List<UsageMetric> usageMetrics,
		String weDeployKey) {

		_corpProjectName = corpProjectName;
		_corpProjectUuid = corpProjectUuid;
		_dataPlatform = dataPlatform;
		_lastAccessDateString = lastAccessDateString;
		_lastAnniversaryDateString = lastAnniversaryDateString;
		_offline = offline;
		_productEntryId = productEntryId;
		_productName = productName;
		_salesforceAccountId = salesforceAccountId;
		_usageMetrics = usageMetrics;
		_weDeployKey = weDeployKey;
	}

	public String getCorpProjectName() {
		return _corpProjectName;
	}

	public String getCorpProjectUuid() {
		return _corpProjectUuid;
	}

	public String getLastAccessDateString() {
		return _lastAccessDateString;
	}

	public String getLastAnniversaryDateString() {
		return _lastAnniversaryDateString;
	}

	public boolean getOffline() {
		return isOffline();
	}

	public String getProductEntryId() {
		return _productEntryId;
	}

	public String getProductName() {
		return _productName;
	}

	public String getSalesforceAccountId() {
		return _salesforceAccountId;
	}

	public List<UsageMetric> getUsageMetrics() {
		return _usageMetrics;
	}

	public String getWeDeployKey() {
		return _weDeployKey;
	}

	public boolean isDataPlatform() {
		return _dataPlatform;
	}

	public boolean isOffline() {
		return _offline;
	}

	private final String _corpProjectName;
	private final String _corpProjectUuid;
	private final boolean _dataPlatform;
	private final String _lastAccessDateString;
	private final String _lastAnniversaryDateString;
	private final boolean _offline;
	private final String _productEntryId;
	private final String _productName;
	private final String _salesforceAccountId;
	private final List<UsageMetric> _usageMetrics;
	private final String _weDeployKey;

}