/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.cdn.template;

import com.liferay.cdn.configuration.CDNConfiguration;

import java.util.Collection;
import java.util.Locale;

/**
 * @author Gianmarco Brunialti Masera
 */
public interface CDNTemplate {

	public String getCDNCacheControlHeaderName();

	public int getCacheTagHeaderMaxBytes();

	public String getCacheTagHeaderName();

	public String getCacheTagHeaderSeparator();

	public String getKey();

	public int getMaxCacheTagsPerRequest();

	public String getName(Locale locale);

	public int purgeAll(
			CDNConfiguration cdnConfiguration, String credential, boolean soft)
		throws Exception;

	public int purgeCacheTags(
			Collection<String> cacheTags, CDNConfiguration cdnConfiguration,
			String credential, boolean soft)
		throws Exception;

}