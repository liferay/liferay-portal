/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.document.library.internal.configuration;

import com.liferay.petra.lang.HashUtil;
import com.liferay.portal.kernel.model.GroupConstants;

/**
 * @author Shuyang Zhou
 */
public class DLConfigurationScopeKey {

	public DLConfigurationScopeKey(long companyId) {
		this(companyId, GroupConstants.DEFAULT_PARENT_GROUP_ID);
	}

	public DLConfigurationScopeKey(long companyId, long groupId) {
		_companyId = companyId;
		_groupId = groupId;
	}

	@Override
	public boolean equals(Object object) {
		if (!(object instanceof
				DLConfigurationScopeKey dlConfigurationScopeKey)) {

			return false;
		}

		if ((_companyId == dlConfigurationScopeKey._companyId) &&
			(_groupId == dlConfigurationScopeKey._groupId)) {

			return true;
		}

		return false;
	}

	public long getGroupId() {
		return _groupId;
	}

	@Override
	public int hashCode() {
		int hash = HashUtil.hash(0, _companyId);

		return HashUtil.hash(hash, _groupId);
	}

	private final long _companyId;
	private final long _groupId;

}