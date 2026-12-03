/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.object.web.internal.info.item.provider;

import com.liferay.cdn.info.item.provider.InfoItemCDNCacheTagProvider;
import com.liferay.object.model.ObjectEntry;

/**
 * @author Lourdes Fernández Besada
 */
public class ObjectEntryInfoItemCDNCacheTagProvider
	implements InfoItemCDNCacheTagProvider<ObjectEntry> {

	@Override
	public String getCacheTagPrefix() {
		return "object-entry";
	}

}