/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.cdn.internal.manager;

import com.liferay.cdn.internal.cache.tag.CDNCacheTagBuilder;
import com.liferay.portal.kernel.exception.PortalException;

/**
 * @author Gianmarco Brunialti Masera
 */
public interface CDNPurgeCacheTagsContributor<T> {

	public void contribute(
			CDNCacheTagBuilder cdnCacheTagBuilder, T originalModel, T model)
		throws PortalException;

	public long getCompanyId(T model);

	public long getGroupId(T model);

	public default boolean isHardPurge(T originalModel, T model) {
		return false;
	}

}