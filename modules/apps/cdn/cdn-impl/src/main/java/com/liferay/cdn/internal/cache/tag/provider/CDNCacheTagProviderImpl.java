/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.cdn.internal.cache.tag.provider;

import com.liferay.cdn.cache.tag.provider.CDNCacheTagProvider;
import com.liferay.cdn.configuration.CDNConfiguration;
import com.liferay.cdn.internal.cache.tag.CDNCacheTagBuilderImpl;
import com.liferay.info.item.InfoItemServiceRegistry;
import com.liferay.info.search.InfoSearchClassMapperRegistry;
import com.liferay.portal.configuration.module.configuration.ConfigurationProvider;
import com.liferay.portal.kernel.log.Log;
import com.liferay.portal.kernel.log.LogFactoryUtil;
import com.liferay.portal.kernel.module.configuration.ConfigurationException;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Gianmarco Brunialti Masera
 */
@Component(service = CDNCacheTagProvider.class)
public class CDNCacheTagProviderImpl implements CDNCacheTagProvider {

	@Override
	public String get(String className, long classPK, long companyId) {
		CDNConfiguration cdnConfiguration = null;

		try {
			cdnConfiguration = _configurationProvider.getCompanyConfiguration(
				CDNConfiguration.class, companyId);
		}
		catch (ConfigurationException configurationException) {
			_log.error(configurationException);

			return null;
		}

		CDNCacheTagBuilderImpl cdnCacheTagBuilderImpl =
			new CDNCacheTagBuilderImpl(
				_classedModelCDNCacheTagProviderRegistry::
					getClassedModelCDNCacheTagProvider,
				_infoItemServiceRegistry, _infoSearchClassMapperRegistry,
				cdnConfiguration.namespace());

		return cdnCacheTagBuilderImpl.get(className, classPK);
	}

	private static final Log _log = LogFactoryUtil.getLog(
		CDNCacheTagProviderImpl.class);

	@Reference
	private ClassedModelCDNCacheTagProviderRegistry
		_classedModelCDNCacheTagProviderRegistry;

	@Reference
	private ConfigurationProvider _configurationProvider;

	@Reference
	private InfoItemServiceRegistry _infoItemServiceRegistry;

	@Reference
	private InfoSearchClassMapperRegistry _infoSearchClassMapperRegistry;

}