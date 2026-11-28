/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.roles.admin.web.internal.util;

import com.liferay.depot.model.DepotEntry;
import com.liferay.portal.kernel.model.Company;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.Organization;
import com.liferay.portal.kernel.model.UserPersonalSite;
import com.liferay.portal.kernel.util.PortalUtil;

/**
 * @author Shuyang Zhou
 */
public class GroupTypeUtil {

	public static long[] getClassNameIds() {
		return new long[] {
			PortalUtil.getClassNameId(Company.class),
			PortalUtil.getClassNameId(DepotEntry.class),
			PortalUtil.getClassNameId(Group.class),
			PortalUtil.getClassNameId(Organization.class),
			PortalUtil.getClassNameId(UserPersonalSite.class)
		};
	}

}