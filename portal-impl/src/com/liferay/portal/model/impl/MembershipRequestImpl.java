/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.model.impl;

import com.liferay.portal.kernel.model.MembershipRequestConstants;

/**
 * @author Jorge Ferrer
 */
public class MembershipRequestImpl extends MembershipRequestBaseImpl {

	@Override
	public void setStatusId(long statusId) {
		if (statusId != getStatusId()) {
			if (statusId == MembershipRequestConstants.STATUS_PENDING) {
				setAnsweredMembershipRequestId(0);
			}
			else {
				setAnsweredMembershipRequestId(getMembershipRequestId());
			}
		}

		super.setStatusId(statusId);
	}

}