/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.cdn.cache.tag.contributor;

import com.liferay.cdn.cache.tag.CDNCacheTagBuilder;
import com.liferay.cdn.manager.CDNPurgeMode;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.model.BaseModel;

/**
 * @author Gianmarco Brunialti Masera
 */
public interface CDNCacheTagsContributor<T extends BaseModel<T>> {

	public void contribute(
			CDNCacheTagBuilder cdnCacheTagBuilder, T model, T originalModel)
		throws PortalException;

	public default CDNPurgeMode getCDNPurgeMode(T model, T originalModel) {
		return CDNPurgeMode.SOFT;
	}

	public long getCompanyId(T model);

	public long getGroupId(T model);

	public Class<T> getModelClass();

}