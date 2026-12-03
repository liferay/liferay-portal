/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.blogs.web.internal.info.item.provider;

import com.liferay.blogs.model.BlogsEntry;
import com.liferay.cdn.info.item.provider.InfoItemCDNCacheTagProvider;

import org.osgi.service.component.annotations.Component;

/**
 * @author Lourdes Fernández Besada
 */
@Component(service = InfoItemCDNCacheTagProvider.class)
public class BlogsEntryInfoItemCDNCacheTagProvider
	implements InfoItemCDNCacheTagProvider<BlogsEntry> {

	@Override
	public String getCacheTagPrefix() {
		return "blogs-entry";
	}

}