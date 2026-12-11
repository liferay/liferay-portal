/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.cdn.cache.tag.provider;

/**
 * @author Lourdes Fernández Besada
 */
public interface ClassedModelCDNCacheTagProvider {

	public default String get(long classPK, String namespace) {
		return namespace + getPrefix() + classPK;
	}

	public String getPrefix();

}