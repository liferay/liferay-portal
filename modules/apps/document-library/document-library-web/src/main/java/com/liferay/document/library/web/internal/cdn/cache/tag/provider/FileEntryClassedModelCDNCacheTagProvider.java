/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.document.library.web.internal.cdn.cache.tag.provider;

import com.liferay.cdn.cache.tag.provider.ClassedModelCDNCacheTagProvider;

import org.osgi.service.component.annotations.Component;

/**
 * @author Lourdes Fernández Besada
 */
@Component(
	property = {
		"model.class.name=com.liferay.document.library.kernel.model.DLFileEntry",
		"model.class.name=com.liferay.portal.kernel.repository.model.FileEntry"
	},
	service = ClassedModelCDNCacheTagProvider.class
)
public class FileEntryClassedModelCDNCacheTagProvider
	implements ClassedModelCDNCacheTagProvider {

	@Override
	public String getPrefix() {
		return "file-entry";
	}

}