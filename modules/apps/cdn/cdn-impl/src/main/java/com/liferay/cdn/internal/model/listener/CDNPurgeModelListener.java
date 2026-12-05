/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.cdn.internal.model.listener;

import com.liferay.cdn.manager.CDNPurgeManager;
import com.liferay.portal.kernel.model.BaseModel;
import com.liferay.portal.kernel.model.BaseModelListener;

/**
 * @author Gianmarco Brunialti Masera
 */
public class CDNPurgeModelListener<T extends BaseModel<T>>
	extends BaseModelListener<T> {

	public CDNPurgeModelListener(
		CDNPurgeManager cdnPurgeManager, Class<T> modelClass) {

		_cdnPurgeManager = cdnPurgeManager;
		_modelClass = modelClass;
	}

	@Override
	public Class<?> getModelClass() {
		return _modelClass;
	}

	@Override
	public void onAfterCreate(T model) {
		_cdnPurgeManager.purge(model, null);
	}

	@Override
	public void onAfterRemove(T model) {
		_cdnPurgeManager.purge(null, model);
	}

	@Override
	public void onAfterUpdate(T originalModel, T model) {
		_cdnPurgeManager.purge(model, originalModel);
	}

	private final CDNPurgeManager _cdnPurgeManager;
	private final Class<T> _modelClass;

}