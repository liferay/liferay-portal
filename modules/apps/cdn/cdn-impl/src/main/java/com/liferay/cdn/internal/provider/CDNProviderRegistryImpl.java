/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.cdn.internal.provider;

import com.liferay.cdn.configuration.CDNConfiguration;
import com.liferay.cdn.provider.CDNProvider;
import com.liferay.cdn.provider.CDNProviderRegistry;
import com.liferay.osgi.service.tracker.collections.map.ServiceReferenceMapperFactory;
import com.liferay.osgi.service.tracker.collections.map.ServiceTrackerMap;
import com.liferay.osgi.service.tracker.collections.map.ServiceTrackerMapFactory;
import com.liferay.portal.configuration.module.configuration.ConfigurationProvider;
import com.liferay.portal.kernel.feature.flag.FeatureFlagManagerUtil;
import com.liferay.portal.kernel.log.Log;
import com.liferay.portal.kernel.log.LogFactoryUtil;
import com.liferay.portal.kernel.module.configuration.ConfigurationException;

import org.osgi.framework.BundleContext;
import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Deactivate;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Gianmarco Brunialti Masera
 */
@Component(service = CDNProviderRegistry.class)
public class CDNProviderRegistryImpl implements CDNProviderRegistry {

	@Override
	public CDNProvider fetchCDNProvider(long companyId) {
		if (!FeatureFlagManagerUtil.isEnabled(companyId, "LPD-107638")) {
			return null;
		}

		try {
			CDNConfiguration cdnConfiguration =
				_configurationProvider.getCompanyConfiguration(
					CDNConfiguration.class, companyId);

			if (!cdnConfiguration.enabled()) {
				return null;
			}

			return _serviceTrackerMap.getService(
				cdnConfiguration.providerKey());
		}
		catch (ConfigurationException configurationException) {
			_log.error(configurationException);

			return null;
		}
	}

	@Activate
	protected void activate(BundleContext bundleContext) {
		_serviceTrackerMap = ServiceTrackerMapFactory.openSingleValueMap(
			bundleContext, CDNProvider.class, null,
			ServiceReferenceMapperFactory.createFromFunction(
				bundleContext, CDNProvider::getKey));
	}

	@Deactivate
	protected void deactivate() {
		_serviceTrackerMap.close();
	}

	private static final Log _log = LogFactoryUtil.getLog(
		CDNProviderRegistryImpl.class);

	@Reference
	private ConfigurationProvider _configurationProvider;

	private ServiceTrackerMap<String, CDNProvider> _serviceTrackerMap;

}