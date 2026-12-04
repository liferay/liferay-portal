/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.cdn.internal.model.listener;

import com.liferay.cdn.internal.manager.CDNPurgeCacheTagsContributor;
import com.liferay.cdn.manager.CDNPurgeManager;
import com.liferay.portal.kernel.model.BaseModel;
import com.liferay.portal.kernel.model.BaseModelListener;
import com.liferay.portal.kernel.model.GroupedModel;
import com.liferay.portal.kernel.model.ShardedModel;

import org.osgi.service.component.annotations.Reference;

/**
 * @author Gianmarco Brunialti Masera
 */
public abstract class BaseCDNModelListener<T extends BaseModel<T>>
	extends BaseModelListener<T> implements CDNPurgeCacheTagsContributor<T> {

	@Override
	public long getCompanyId(T model) {
		ShardedModel shardedModel = (ShardedModel)model;

		return shardedModel.getCompanyId();
	}

	@Override
	public long getGroupId(T model) {
		GroupedModel groupedModel = (GroupedModel)model;

		return groupedModel.getGroupId();
	}

	@Override
	public void onAfterCreate(T model) {
		cdnPurgeManager.purge(model, null);
	}

	@Override
	public void onAfterRemove(T model) {
		cdnPurgeManager.purge(null, model);
	}

	@Override
	public void onAfterUpdate(T originalModel, T model) {
		cdnPurgeManager.purge(model, originalModel);
	}

	@Reference
	protected CDNPurgeManager cdnPurgeManager;

}