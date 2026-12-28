/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.analytics.settings.rest.internal.resource.v1_0;

import com.liferay.analytics.settings.configuration.AnalyticsConfiguration;
import com.liferay.analytics.settings.rest.dto.v1_0.SDKConfiguration;
import com.liferay.analytics.settings.rest.manager.AnalyticsSettingsManager;
import com.liferay.analytics.settings.rest.resource.v1_0.SDKConfigurationResource;
import com.liferay.portal.kernel.util.HashMapBuilder;

import jakarta.validation.ValidationException;

import java.util.Objects;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;
import org.osgi.service.component.annotations.ServiceScope;

/**
 * @author Adriano Interaminense
 */
@Component(
	properties = "OSGI-INF/liferay/rest/v1_0/sdk-configuration.properties",
	scope = ServiceScope.PROTOTYPE, service = SDKConfigurationResource.class
)
public class SDKConfigurationResourceImpl
	extends BaseSDKConfigurationResourceImpl {

	@Override
	public SDKConfiguration getSDKConfiguration() throws Exception {
		AnalyticsConfiguration analyticsConfiguration =
			_analyticsSettingsManager.getAnalyticsConfiguration(
				contextCompany.getCompanyId());

		return new SDKConfiguration() {
			{
				setAvailableSDKVersions(
					_analyticsSettingsManager::getSDKVersions);
				setSelectedSDKVersion(analyticsConfiguration::sdkVersion);
			}
		};
	}

	@Override
	public void putSDKConfiguration(SDKConfiguration sdkConfiguration)
		throws Exception {

		String selectedSDKVersion = sdkConfiguration.getSelectedSDKVersion();

		if (!Objects.equals(selectedSDKVersion, "latest") &&
			(_analyticsSettingsManager.getSDKHash(selectedSDKVersion) ==
				null)) {

			throw new ValidationException("Invalid SDK version");
		}

		_analyticsSettingsManager.updateCompanyConfiguration(
			contextCompany.getCompanyId(),
			HashMapBuilder.<String, Object>put(
				"sdkVersion", selectedSDKVersion
			).build());
	}

	@Reference
	private AnalyticsSettingsManager _analyticsSettingsManager;

}