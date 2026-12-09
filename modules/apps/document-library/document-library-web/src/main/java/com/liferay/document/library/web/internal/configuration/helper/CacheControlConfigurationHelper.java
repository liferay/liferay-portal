/**
 * SPDX-FileCopyrightText: (c) 2023 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.document.library.web.internal.configuration.helper;

import com.liferay.document.library.web.internal.configuration.CacheControlConfiguration;
import com.liferay.osgi.util.configuration.ConfigurationTrackerMap;
import com.liferay.portal.configuration.metatype.bnd.util.ConfigurableUtil;
import com.liferay.portal.configuration.module.configuration.ScopedConfigurationTrackerMapFactory;
import com.liferay.portal.kernel.model.CompanyConstants;
import com.liferay.portal.kernel.util.GetterUtil;

import org.osgi.framework.BundleContext;

/**
 * @author Adolfo Pérez
 */
public class CacheControlConfigurationHelper {

	public CacheControlConfigurationHelper(BundleContext bundleContext) {
		_configurationTrackerMap =
			ScopedConfigurationTrackerMapFactory.openScopedSingleValueMap(
				bundleContext, CacheControlConfiguration.class,
				(dictionary, emitter) -> {
					long companyId = GetterUtil.getLong(
						dictionary.get("companyId"));

					if (companyId != CompanyConstants.SYSTEM) {
						emitter.emit(companyId);
					}
				},
				dictionary -> ConfigurableUtil.createConfigurable(
					CacheControlConfiguration.class, dictionary));
	}

	public void destroy() {
		_configurationTrackerMap.close();
	}

	public CacheControlConfiguration getCompanyCacheControlConfiguration(
		long companyId) {

		return _configurationTrackerMap.getService(companyId);
	}

	private final ConfigurationTrackerMap<Long, CacheControlConfiguration>
		_configurationTrackerMap;

}