/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.upgrade.internal.executor;

import com.liferay.portal.kernel.model.Release;
import com.liferay.portal.kernel.util.Validator;
import com.liferay.portal.upgrade.internal.registry.UpgradeInfo;

import java.util.Collections;
import java.util.List;

/**
 * @author Luis Ortiz
 */
public class UpgradePlan {

	public UpgradePlan(
		String bundleSymbolicName, Release release, boolean schemaBundle,
		List<UpgradeInfo> upgradeInfos) {

		_bundleSymbolicName = bundleSymbolicName;
		_schemaBundle = schemaBundle;
		_upgradeInfos = Collections.unmodifiableList(upgradeInfos);

		if (release != null) {
			if (Validator.isNotNull(release.getSchemaVersion())) {
				_schemaVersion = release.getSchemaVersion();
			}
			else {
				_schemaVersion = null;
			}

			_state = release.getState();
		}
		else {
			_schemaVersion = null;
			_state = null;
		}
	}

	public String getBundleSymbolicName() {
		return _bundleSymbolicName;
	}

	public String getSchemaVersion() {
		return _schemaVersion;
	}

	public Integer getState() {
		return _state;
	}

	public String getTargetSchemaVersion() {
		if (_upgradeInfos.isEmpty()) {
			return _schemaVersion;
		}

		UpgradeInfo upgradeInfo = _upgradeInfos.get(_upgradeInfos.size() - 1);

		return upgradeInfo.getToSchemaVersionString();
	}

	public List<UpgradeInfo> getUpgradeInfos() {
		return _upgradeInfos;
	}

	public boolean isInitialRelease() {
		if (_upgradeInfos.isEmpty()) {
			return false;
		}

		UpgradeInfo upgradeInfo = _upgradeInfos.get(0);

		String fromSchemaVersionString =
			upgradeInfo.getFromSchemaVersionString();

		return fromSchemaVersionString.equals("0.0.0");
	}

	public boolean isUpdateIndexes() {
		if (!_schemaBundle || _upgradeInfos.isEmpty()) {
			return false;
		}

		if (_upgradeInfos.size() != 1) {
			return true;
		}

		return !isInitialRelease();
	}

	private final String _bundleSymbolicName;
	private final boolean _schemaBundle;
	private final String _schemaVersion;
	private final Integer _state;
	private final List<UpgradeInfo> _upgradeInfos;

}