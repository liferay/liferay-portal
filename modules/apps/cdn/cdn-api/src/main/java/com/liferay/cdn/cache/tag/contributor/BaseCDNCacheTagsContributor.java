/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.cdn.cache.tag.contributor;

import com.liferay.cdn.cache.tag.CDNCacheTagBuilder;
import com.liferay.cdn.manager.CDNPurgeMode;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.model.BaseModel;
import com.liferay.portal.kernel.model.GroupedModel;
import com.liferay.portal.kernel.model.ShardedModel;
import com.liferay.portal.kernel.security.auth.CompanyThreadLocal;

/**
 * @author Gianmarco Brunialti Masera
 */
public abstract class BaseCDNCacheTagsContributor<T extends BaseModel<T>>
	implements CDNCacheTagsContributor<T> {

	@Override
	public void contribute(
			CDNCacheTagBuilder cdnCacheTagBuilder, T model, T originalModel)
		throws PortalException {

		if (originalModel == null) {
			return;
		}

		T currentModel = (model != null) ? model : originalModel;

		cdnCacheTagBuilder.add(
			getClassName(currentModel), getClassPK(currentModel));
	}

	@Override
	public CDNPurgeMode getCDNPurgeMode(T model, T originalModel) {
		if (!isPublished(model) && !isPublished(originalModel)) {
			return CDNPurgeMode.SKIP;
		}

		return CDNCacheTagsContributor.super.getCDNPurgeMode(
			model, originalModel);
	}

	@Override
	public long getCompanyId(T model) {
		if (model instanceof ShardedModel) {
			ShardedModel shardedModel = (ShardedModel)model;

			return shardedModel.getCompanyId();
		}

		return CompanyThreadLocal.getCompanyId();
	}

	@Override
	public long getGroupId(T model) {
		if (model instanceof GroupedModel) {
			GroupedModel groupedModel = (GroupedModel)model;

			return groupedModel.getGroupId();
		}

		return 0;
	}

	protected String getClassName(T model) throws PortalException {
		return model.getModelClassName();
	}

	protected long getClassPK(T model) {
		return (Long)model.getPrimaryKeyObj();
	}

	protected boolean isPublished(T model) {
		return true;
	}

}