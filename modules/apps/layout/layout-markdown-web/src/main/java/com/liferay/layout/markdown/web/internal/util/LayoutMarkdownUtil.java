/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.layout.markdown.web.internal.util;

import com.liferay.portal.kernel.feature.flag.FeatureFlagManagerUtil;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.model.LayoutConstants;
import com.liferay.staging.StagingGroupHelper;

import java.util.Objects;

/**
 * @author Sandro Chinea Lorenzo
 */
public class LayoutMarkdownUtil {

	public static boolean isSupported(
		Layout layout, StagingGroupHelper stagingGroupHelper) {

		if (!FeatureFlagManagerUtil.isEnabled(
				layout.getCompanyId(), "LPD-100037") ||
			layout.isDraftLayout() ||
			!Objects.equals(layout.getType(), LayoutConstants.TYPE_CONTENT)) {

			return false;
		}

		Group group = layout.getGroup();

		if (group.isLayoutPrototype() || group.isLayoutSetPrototype() ||
			layout.isPrivateLayout() || stagingGroupHelper.isLiveGroup(group)) {

			return false;
		}

		return true;
	}

}