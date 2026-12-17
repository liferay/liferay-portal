/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.vulcan.internal.configuration.persistence.listener;

import com.liferay.portal.configuration.metatype.annotations.ExtendedObjectClassDefinition;
import com.liferay.portal.configuration.persistence.listener.ConfigurationModelListener;
import com.liferay.portal.kernel.util.GetterUtil;
import com.liferay.portal.vulcan.internal.configuration.VulcanCompanyConfiguration;

import java.util.Dictionary;

import org.osgi.service.cm.ConfigurationAdmin;
import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Carlos Correa
 */
@Component(
	property = "model.class.name=com.liferay.portal.vulcan.internal.configuration.VulcanCompanyConfiguration",
	service = ConfigurationModelListener.class
)
public class VulcanCompanyConfigurationModelListener
	extends BaseConfigurationModelListener {

	@Activate
	protected void activate() {
		init(_configurationAdmin);
	}

	@Override
	protected String getFilterString(
		Dictionary<String, Object> dictionary, String path) {

		Object companyId = dictionary.get(
			ExtendedObjectClassDefinition.Scope.COMPANY.getPropertyKey());

		if (companyId == null) {
			return null;
		}

		return String.format(
			"(&(path=%s)(service.factoryPid=%s)(%s=%d))", path,
			VulcanCompanyConfiguration.class.getName(),
			ExtendedObjectClassDefinition.Scope.COMPANY.getPropertyKey(),
			GetterUtil.getLong(companyId));
	}

	@Reference
	private ConfigurationAdmin _configurationAdmin;

}