/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.cdn.manager;

import com.liferay.portal.kernel.model.BaseModel;

import java.util.Collection;

import org.osgi.annotation.versioning.ProviderType;

/**
 * @author Gianmarco Brunialti Masera
 */
@ProviderType
public interface CDNPurgeManager {

	public boolean isEnabled(long companyId);

	public void purge(BaseModel<?> baseModel, BaseModel<?> originalBaseModel);

	public void purge(
		BaseModel<?> baseModel, CDNPurgeMode cdnPurgeMode,
		BaseModel<?> originalBaseModel);

	public void purgeAll(long companyId);

	public void purgeByCacheTags(Collection<String> cacheTags, long companyId);

}