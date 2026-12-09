/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.product.navigation.personal.menu.web.internal.configuration;

import com.liferay.osgi.util.configuration.ConfigurationTrackerMap;
import com.liferay.portal.configuration.metatype.bnd.util.ConfigurableUtil;
import com.liferay.portal.configuration.module.configuration.ScopedConfigurationTrackerMapFactory;
import com.liferay.portal.kernel.model.CompanyConstants;
import com.liferay.portal.kernel.util.GetterUtil;
import com.liferay.product.navigation.personal.menu.configuration.PersonalMenuConfiguration;
import com.liferay.product.navigation.personal.menu.configuration.PersonalMenuConfigurationRegistry;

import java.util.Dictionary;

import org.osgi.framework.BundleContext;
import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Deactivate;

/**
 * @author Samuel Trong Tran
 */
@Component(service = PersonalMenuConfigurationRegistry.class)
public class PersonalMenuConfigurationRegistryImpl
	implements PersonalMenuConfigurationRegistry {

	@Override
	public PersonalMenuConfiguration getCompanyPersonalMenuConfiguration(
		long companyId) {

		return _configurationTrackerMap.getService(companyId);
	}

	@Activate
	protected void activate(BundleContext bundleContext) {
		_configurationTrackerMap =
			ScopedConfigurationTrackerMapFactory.openScopedSingleValueMap(
				bundleContext, PersonalMenuConfiguration.class,
				(dictionary, emitter) -> {
					long companyId = GetterUtil.getLong(
						dictionary.get("companyId"));

					if (companyId != CompanyConstants.SYSTEM) {
						emitter.emit(companyId);
					}
				},
				this::_createConfigurable);
	}

	@Deactivate
	protected void deactivate() {
		_configurationTrackerMap.close();
	}

	private PersonalMenuConfiguration _createConfigurable(
		Dictionary<String, ?> dictionary) {

		return ConfigurableUtil.createConfigurable(
			PersonalMenuConfiguration.class, dictionary);
	}

	private ConfigurationTrackerMap<Long, PersonalMenuConfiguration>
		_configurationTrackerMap;

}