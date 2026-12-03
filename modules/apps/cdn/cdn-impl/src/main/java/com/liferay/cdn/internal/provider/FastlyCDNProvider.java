/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.cdn.internal.provider;

import com.liferay.cdn.configuration.CDNConfiguration;
import com.liferay.cdn.provider.CDNProvider;
import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.util.Http;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.kernel.util.Validator;
import com.liferay.portal.security.key.secret.SecretResolverUtil;

import java.util.Collection;
import java.util.Locale;

import org.osgi.service.component.annotations.Component;

/**
 * @author Gianmarco Brunialti Masera
 */
@Component(property = "cdn.provider.key=fastly", service = CDNProvider.class)
public class FastlyCDNProvider extends BaseCDNProvider {

	@Override
	public String getCDNCacheControlHeaderName() {
		return "Surrogate-Control";
	}

	@Override
	public int getCacheTagHeaderMaxBytes() {
		return 16 * 1024;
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
		return 256;
	}

	@Override
	public String getName(Locale locale) {
		return "Fastly";
	}

	@Override
	public int purgeAll(long companyId) throws Exception {
		return purge(_getOptions(companyId, "/purge_all"));
	}

	@Override
	public int purgeByCacheTags(
			Collection<String> cacheTags, long companyId, boolean softPurge)
		throws Exception {

		Http.Options options = _getOptions(companyId, "/purge");

		options.addHeader(
			getCacheTagHeaderName(),
			StringUtil.merge(cacheTags, getCacheTagHeaderSeparator()));

		if (softPurge) {
			options.addHeader("Fastly-Soft-Purge", "1");
		}

		return purge(options);
	}

	private Http.Options _getOptions(long companyId, String path)
		throws Exception {

		Http.Options options = new Http.Options();

		CDNConfiguration cdnConfiguration = getCDNConfiguration(companyId);

		options.addHeader(
			"Fastly-Key",
			SecretResolverUtil.resolve(companyId, cdnConfiguration.apiKey()));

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

}