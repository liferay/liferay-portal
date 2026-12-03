/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.cdn.internal.provider;

import com.liferay.cdn.configuration.CDNConfiguration;
import com.liferay.cdn.provider.CDNProvider;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.configuration.module.configuration.ConfigurationProvider;
import com.liferay.portal.kernel.json.JSONUtil;
import com.liferay.portal.kernel.language.Language;
import com.liferay.portal.kernel.servlet.HttpHeaders;
import com.liferay.portal.kernel.util.ContentTypes;
import com.liferay.portal.kernel.util.Http;
import com.liferay.portal.kernel.util.Validator;
import com.liferay.portal.security.key.secret.SecretResolverUtil;

import java.util.Collection;
import java.util.Collections;
import java.util.Locale;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Gianmarco Brunialti Masera
 */
@Component(property = "cdn.provider.key=custom", service = CDNProvider.class)
public class CustomCDNProvider implements CDNProvider {

	@Override
	public String getCDNCacheControlHeaderName() {
		return "CDN-Cache-Control";
	}

	@Override
	public int getCacheTagHeaderMaxBytes() {
		return 16 * 1024;
	}

	@Override
	public String getCacheTagHeaderName() {
		return "Cache-Tag";
	}

	@Override
	public String getCacheTagHeaderSeparator() {
		return StringPool.COMMA;
	}

	@Override
	public String getKey() {
		return "custom";
	}

	@Override
	public int getMaxCacheTagsPerRequest() {
		return 256;
	}

	@Override
	public String getName(Locale locale) {
		return _language.get(locale, "custom");
	}

	@Override
	public int purgeAll(long companyId) throws Exception {
		return _purge(Collections.emptyList(), companyId, true, false);
	}

	@Override
	public int purgeByCacheTags(
			Collection<String> cacheTags, long companyId, boolean softPurge)
		throws Exception {

		return _purge(cacheTags, companyId, false, softPurge);
	}

	private int _purge(
			Collection<String> cacheTags, long companyId, boolean purgeAll,
			boolean softPurge)
		throws Exception {

		CDNConfiguration cdnConfiguration =
			_configurationProvider.getCompanyConfiguration(
				CDNConfiguration.class, companyId);

		String apiKey = SecretResolverUtil.resolve(
			companyId, cdnConfiguration.apiKey());

		Http.Options options = new Http.Options();

		if (Validator.isNotNull(apiKey)) {
			options.addHeader(HttpHeaders.AUTHORIZATION, "Bearer " + apiKey);
		}

		options.setBody(
			JSONUtil.put(
				"purgeAll", purgeAll
			).put(
				"soft", softPurge
			).put(
				"tags", JSONUtil.putAll(cacheTags.toArray())
			).toString(),
			ContentTypes.APPLICATION_JSON, StringPool.UTF8);
		options.setLocation(cdnConfiguration.endpoint());
		options.setPost(true);

		_http.URLtoString(options);

		Http.Response response = options.getResponse();

		return response.getResponseCode();
	}

	@Reference
	private ConfigurationProvider _configurationProvider;

	@Reference
	private Http _http;

	@Reference
	private Language _language;

}