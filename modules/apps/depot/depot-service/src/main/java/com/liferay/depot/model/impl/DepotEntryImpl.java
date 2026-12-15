/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.depot.model.impl;

import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.service.GroupLocalServiceUtil;

/**
 * @author Brian Wing Shun Chan
 */
public class DepotEntryImpl extends DepotEntryBaseImpl {

	@Override
	public Group getGroup() throws PortalException {
		if (_group != null) {
			return _group;
		}

		return GroupLocalServiceUtil.getGroup(getGroupId());
	}

	@Override
	public void setGroup(Group group) {
		_group = group;
	}

	private transient Group _group;

}