/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.cdn.provider;

import com.liferay.petra.string.StringPool;

import java.util.Collection;
import java.util.Locale;

/**
 * @author Gianmarco Brunialti Masera
 */
public interface CDNProvider {

	public default String getCDNCacheControlHeaderName() {
		return "CDN-Cache-Control";
	}

	public default int getCacheTagHeaderMaxBytes() {
		return 16 * 1024;
	}

	public default String getCacheTagHeaderName() {
		return "Cache-Tag";
	}

	public default String getCacheTagHeaderSeparator() {
		return StringPool.COMMA;
	}

	public String getKey();

	public default int getMaxCacheTagsPerRequest() {
		return 256;
	}

	public String getName(Locale locale);

	public int purgeAll(long companyId) throws Exception;

	public int purgeByCacheTags(
			Collection<String> cacheTags, long companyId, boolean softPurge)
		throws Exception;

}