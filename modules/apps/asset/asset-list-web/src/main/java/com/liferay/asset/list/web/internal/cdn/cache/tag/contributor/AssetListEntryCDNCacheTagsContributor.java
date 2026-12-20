/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.asset.list.web.internal.cdn.cache.tag.contributor;

import com.liferay.asset.list.model.AssetListEntry;
import com.liferay.cdn.cache.tag.contributor.BaseCDNCacheTagsContributor;
import com.liferay.cdn.cache.tag.contributor.CDNCacheTagsContributor;

import org.osgi.service.component.annotations.Component;

/**
 * @author Lourdes Fernández Besada
 */
@Component(service = CDNCacheTagsContributor.class)
public class AssetListEntryCDNCacheTagsContributor
	extends BaseCDNCacheTagsContributor<AssetListEntry> {

	@Override
	public Class<AssetListEntry> getModelClass() {
		return AssetListEntry.class;
	}

}