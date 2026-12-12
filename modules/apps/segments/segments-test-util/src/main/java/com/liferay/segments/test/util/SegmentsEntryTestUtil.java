/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.segments.test.util;

import com.liferay.portal.kernel.test.util.TransactionTestUtil;
import com.liferay.portal.kernel.util.PortalUtil;
import com.liferay.segments.service.persistence.SegmentsEntryUtil;

/**
 * @author Shuyang Zhou
 */
public class SegmentsEntryTestUtil {

	public static int getSegmentsEntriesCount(long groupId) throws Exception {
		return TransactionTestUtil.invoke(
			SegmentsEntryUtil.getPersistence(),
			segmentsEntryPersistence -> segmentsEntryPersistence.countByGroupId(
				PortalUtil.getCurrentAndAncestorSiteGroupIds(groupId)));
	}

}