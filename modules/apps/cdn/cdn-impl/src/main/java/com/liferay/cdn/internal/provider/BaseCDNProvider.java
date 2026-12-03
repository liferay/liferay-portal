/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.cdn.internal.provider;

import com.liferay.cdn.configuration.CDNConfiguration;
import com.liferay.cdn.provider.CDNProvider;
import com.liferay.portal.configuration.module.configuration.ConfigurationProvider;
import com.liferay.portal.kernel.util.Http;

import org.osgi.service.component.annotations.Reference;

/**
 * @author Lourdes Fernández Besada
 */
public abstract class BaseCDNProvider implements CDNProvider {

	protected CDNConfiguration getCDNConfiguration(long companyId)
		throws Exception {

		return configurationProvider.getCompanyConfiguration(
			CDNConfiguration.class, companyId);
	}

	protected int purge(Http.Options options) throws Exception {
		http.URLtoString(options);

		Http.Response response = options.getResponse();

		return response.getResponseCode();
	}

	@Reference
	protected ConfigurationProvider configurationProvider;

	@Reference
	protected Http http;

}