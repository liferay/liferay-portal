/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.security.service.access.policy.model.impl;

import com.liferay.osgi.service.tracker.collections.map.ServiceTrackerMap;
import com.liferay.osgi.service.tracker.collections.map.ServiceTrackerMapFactory;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.configuration.module.configuration.ConfigurationProviderUtil;
import com.liferay.portal.kernel.module.configuration.ConfigurationException;
import com.liferay.portal.kernel.settings.CompanyServiceSettingsLocator;
import com.liferay.portal.kernel.util.ListUtil;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.security.service.access.policy.configuration.SAPConfiguration;
import com.liferay.portal.security.service.access.policy.constants.SAPConstants;

import java.util.List;
import java.util.Objects;

import org.osgi.framework.Bundle;
import org.osgi.framework.FrameworkUtil;
import org.osgi.framework.ServiceReference;
import org.osgi.util.tracker.ServiceTrackerCustomizer;

/**
 * @author Brian Wing Shun Chan
 */
public class SAPEntryImpl extends SAPEntryBaseImpl {

	@Override
	public List<String> getAllowedServiceSignaturesList() {
		String[] allowedServiceSignatures = StringUtil.split(
			getAllowedServiceSignatures(), StringPool.NEW_LINE);

		return ListUtil.fromArray(allowedServiceSignatures);
	}

	@Override
	public boolean isSystem() throws ConfigurationException {
		SAPConfiguration sapConfiguration =
			ConfigurationProviderUtil.getConfiguration(
				SAPConfiguration.class,
				new CompanyServiceSettingsLocator(
					getCompanyId(), SAPConstants.SERVICE_NAME));

		if (Objects.equals(
				getName(), sapConfiguration.systemDefaultSAPEntryName()) ||
			Objects.equals(
				getName(), sapConfiguration.systemUserPasswordSAPEntryName()) ||
			SAPSystemEntriesHolder._serviceTrackerMap.containsKey(getName())) {

			return true;
		}

		return false;
	}

	private static class SAPSystemEntriesHolder {

		private static final ServiceTrackerMap
			<String, List<ServiceReference<Object>>> _serviceTrackerMap;

		static {
			Bundle bundle = FrameworkUtil.getBundle(SAPEntryImpl.class);

			_serviceTrackerMap = ServiceTrackerMapFactory.openMultiValueMap(
				bundle.getBundleContext(), null, "sap.system.entry",
				new ServiceTrackerCustomizer
					<Object, ServiceReference<Object>>() {

					@Override
					public ServiceReference<Object> addingService(
						ServiceReference<Object> serviceReference) {

						return serviceReference;
					}

					@Override
					public void modifiedService(
						ServiceReference<Object> serviceReference,
						ServiceReference<Object> trackedServiceReference) {
					}

					@Override
					public void removedService(
						ServiceReference<Object> serviceReference,
						ServiceReference<Object> trackedServiceReference) {
					}

				});
		}

	}

}