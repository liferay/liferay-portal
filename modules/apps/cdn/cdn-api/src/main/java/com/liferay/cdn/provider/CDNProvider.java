/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.cdn.provider;

import java.util.Collection;
import java.util.Locale;

/**
 * @author Gianmarco Brunialti Masera
 */
public interface CDNProvider {

	public String getCDNCacheControlHeaderName();

	public int getCacheTagHeaderMaxBytes();

	public String getCacheTagHeaderName();

	public String getCacheTagHeaderSeparator();

	public String getKey();

	public int getMaxCacheTagsPerRequest();

	public String getName(Locale locale);

	public int purgeAll(long companyId) throws Exception;

	public int purgeByCacheTags(
			Collection<String> cacheTags, long companyId, boolean softPurge)
		throws Exception;

}