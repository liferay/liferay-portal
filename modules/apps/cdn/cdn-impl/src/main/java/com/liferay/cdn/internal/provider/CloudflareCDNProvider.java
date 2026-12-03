/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.cdn.internal.provider;

import com.liferay.cdn.configuration.CDNConfiguration;
import com.liferay.cdn.provider.CDNProvider;
import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.configuration.module.configuration.ConfigurationProvider;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.json.JSONUtil;
import com.liferay.portal.kernel.servlet.HttpHeaders;
import com.liferay.portal.kernel.util.ContentTypes;
import com.liferay.portal.kernel.util.Http;
import com.liferay.portal.kernel.util.Validator;
import com.liferay.portal.security.key.secret.SecretResolverUtil;

import java.util.Collection;
import java.util.Locale;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Gianmarco Brunialti Masera
 */
@Component(
	property = "cdn.provider.key=cloudflare", service = CDNProvider.class
)
public class CloudflareCDNProvider implements CDNProvider {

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
		return "cloudflare";
	}

	@Override
	public int getMaxCacheTagsPerRequest() {
		return 100;
	}

	@Override
	public String getName(Locale locale) {
		return "Cloudflare";
	}

	@Override
	public int purgeAll(long companyId) throws Exception {
		return _purge(companyId, JSONUtil.put("purge_everything", true));
	}

	@Override
	public int purgeByCacheTags(
			Collection<String> cacheTags, long companyId, boolean softPurge)
		throws Exception {

		return _purge(
			companyId,
			JSONUtil.put("tags", JSONUtil.putAll(cacheTags.toArray())));
	}

	private int _purge(long companyId, JSONObject jsonObject) throws Exception {
		CDNConfiguration cdnConfiguration =
			_configurationProvider.getCompanyConfiguration(
				CDNConfiguration.class, companyId);

		String apiKey = SecretResolverUtil.resolve(
			companyId, cdnConfiguration.apiKey());

		String endpoint = cdnConfiguration.endpoint();

		if (Validator.isNull(endpoint)) {
			endpoint = "https://api.cloudflare.com";
		}

		Http.Options options = new Http.Options();

		options.addHeader(HttpHeaders.AUTHORIZATION, "Bearer " + apiKey);
		options.setBody(
			jsonObject.toString(), ContentTypes.APPLICATION_JSON,
			StringPool.UTF8);
		options.setLocation(
			StringBundler.concat(
				endpoint, "/client/v4/zones/", cdnConfiguration.serviceId(),
				"/purge_cache"));
		options.setPost(true);

		_http.URLtoString(options);

		Http.Response response = options.getResponse();

		return response.getResponseCode();
	}

	@Reference
	private ConfigurationProvider _configurationProvider;

	@Reference
	private Http _http;

}