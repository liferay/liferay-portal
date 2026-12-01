/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.cdn.internal.template;

import com.liferay.cdn.configuration.CDNConfiguration;
import com.liferay.cdn.template.CDNTemplate;
import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.util.Http;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.kernel.util.Validator;

import java.util.Collection;
import java.util.Locale;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Gianmarco Brunialti Masera
 */
@Component(service = CDNTemplate.class)
public class FastlyCDNTemplate implements CDNTemplate {

	@Override
	public String getCDNCacheControlHeaderName() {
		return "Surrogate-Control";
	}

	@Override
	public int getCacheTagHeaderMaxBytes() {
		return _CACHE_TAG_HEADER_MAX_BYTES;
	}

	@Override
	public String getCacheTagHeaderName() {
		return "Surrogate-Key";
	}

	@Override
	public String getCacheTagHeaderSeparator() {
		return StringPool.SPACE;
	}

	@Override
	public String getKey() {
		return "fastly";
	}

	@Override
	public int getMaxCacheTagsPerRequest() {
		return _MAX_CACHE_TAGS_PER_REQUEST;
	}

	@Override
	public String getName(Locale locale) {
		return "Fastly";
	}

	@Override
	public int purgeAll(
			CDNConfiguration cdnConfiguration, String credential, boolean soft)
		throws Exception {

		return _purge(_getOptions(cdnConfiguration, credential, "/purge_all"));
	}

	@Override
	public int purgeCacheTags(
			Collection<String> cacheTags, CDNConfiguration cdnConfiguration,
			String credential, boolean soft)
		throws Exception {

		Http.Options options = _getOptions(
			cdnConfiguration, credential, "/purge");

		options.addHeader(
			getCacheTagHeaderName(),
			StringUtil.merge(cacheTags, getCacheTagHeaderSeparator()));

		if (soft) {
			options.addHeader("Fastly-Soft-Purge", "1");
		}

		return _purge(options);
	}

	private Http.Options _getOptions(
		CDNConfiguration cdnConfiguration, String credential, String path) {

		Http.Options options = new Http.Options();

		options.addHeader("Fastly-Key", credential);

		String endpoint = cdnConfiguration.endpoint();

		if (Validator.isNull(endpoint)) {
			endpoint = "https://api.fastly.com";
		}

		options.setLocation(
			StringBundler.concat(
				endpoint, "/service/", cdnConfiguration.serviceId(), path));
		options.setPost(true);

		return options;
	}

	private int _purge(Http.Options options) throws Exception {
		_http.URLtoString(options);

		Http.Response response = options.getResponse();

		return response.getResponseCode();
	}

	private static final int _CACHE_TAG_HEADER_MAX_BYTES = 16384;

	private static final int _MAX_CACHE_TAGS_PER_REQUEST = 256;

	@Reference
	private Http _http;

}