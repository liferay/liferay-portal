/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.document.library.web.internal.info.item.provider;

import com.liferay.cdn.info.item.provider.InfoItemCDNCacheTagProvider;
import com.liferay.portal.kernel.repository.model.FileEntry;

import org.osgi.service.component.annotations.Component;

/**
 * @author Lourdes Fernández Besada
 */
@Component(service = InfoItemCDNCacheTagProvider.class)
public class FileEntryInfoItemCDNCacheTagProvider
	implements InfoItemCDNCacheTagProvider<FileEntry> {

	@Override
	public String getCacheTagPrefix() {
		return "file-entry";
	}

}