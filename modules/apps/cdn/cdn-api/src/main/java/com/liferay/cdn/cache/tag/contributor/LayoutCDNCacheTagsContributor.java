/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.cdn.cache.tag.contributor;

import com.liferay.cdn.cache.tag.CDNCacheTagBuilder;

/**
 * @author Lourdes Fernández Besada
 */
public interface LayoutCDNCacheTagsContributor {

	public void contribute(
		CDNCacheTagBuilder cdnCacheTagBuilder, long companyId, long[] plids);

	public default boolean isShareable(long companyId, long[] plids) {
		return true;
	}

}