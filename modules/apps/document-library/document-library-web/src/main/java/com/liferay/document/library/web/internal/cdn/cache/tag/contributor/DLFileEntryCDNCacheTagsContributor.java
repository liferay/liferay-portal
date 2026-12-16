/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.document.library.web.internal.cdn.cache.tag.contributor;

import com.liferay.cdn.cache.tag.contributor.BaseCDNCacheTagsContributor;
import com.liferay.cdn.cache.tag.contributor.CDNCacheTagsContributor;
import com.liferay.document.library.kernel.model.DLFileEntry;

import org.osgi.service.component.annotations.Component;

/**
 * @author Lourdes Fernández Besada
 */
@Component(service = CDNCacheTagsContributor.class)
public class DLFileEntryCDNCacheTagsContributor
	extends BaseCDNCacheTagsContributor<DLFileEntry> {

	@Override
	public Class<DLFileEntry> getModelClass() {
		return DLFileEntry.class;
	}

}