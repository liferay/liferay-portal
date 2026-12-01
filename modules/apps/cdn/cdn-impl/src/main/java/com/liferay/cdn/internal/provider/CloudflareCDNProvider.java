/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.cdn.internal.provider;

import com.liferay.cdn.configuration.CDNConfiguration;
import com.liferay.cdn.provider.CDNProvider;
import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.json.JSONUtil;
import com.liferay.portal.kernel.servlet.HttpHeaders;
import com.liferay.portal.kernel.util.ContentTypes;
import com.liferay.portal.kernel.util.Http;
import com.liferay.portal.kernel.util.Validator;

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
	public int purgeAll(CDNConfiguration cdnConfiguration, String credential)
		throws Exception {

		return _purge(
			cdnConfiguration, credential,
			JSONUtil.put("purge_everything", true));
	}

	@Override
	public int purgeByCacheTags(
			Collection<String> cacheTags, CDNConfiguration cdnConfiguration,
			String credential, boolean softPurge)
		throws Exception {

		return _purge(
			cdnConfiguration, credential,
			JSONUtil.put("tags", JSONUtil.putAll(cacheTags.toArray())));
	}

	private int _purge(
			CDNConfiguration cdnConfiguration, String credential,
			JSONObject jsonObject)
		throws Exception {

		String endpoint = cdnConfiguration.endpoint();

		if (Validator.isNull(endpoint)) {
			endpoint = "https://api.cloudflare.com";
		}

		Http.Options options = new Http.Options();

		options.addHeader(HttpHeaders.AUTHORIZATION, "Bearer " + credential);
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
	private Http _http;

}