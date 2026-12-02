/**
 * SPDX-FileCopyrightText: (c) 2024 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.mail.messaging.internal;

import com.liferay.mail.settings.configuration.MailSettingSystemConfiguration;
import com.liferay.portal.configuration.metatype.bnd.util.ConfigurableUtil;
import com.liferay.portal.kernel.messaging.BaseDestination;
import com.liferay.portal.kernel.messaging.Destination;
import com.liferay.portal.kernel.messaging.DestinationConfiguration;
import com.liferay.portal.kernel.messaging.DestinationFactory;
import com.liferay.portal.kernel.messaging.DestinationNames;
import com.liferay.portal.kernel.util.HashMapDictionaryBuilder;

import java.util.Map;

import org.osgi.framework.BundleContext;
import org.osgi.framework.ServiceRegistration;
import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Deactivate;
import org.osgi.service.component.annotations.Modified;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Dante Wang
 */
@Component(
	configurationPid = "com.liferay.mail.settings.configuration.MailSettingSystemConfiguration",
	service = {}
)
public class MailMessagingConfigurator {

	@Activate
	protected void activate(
		BundleContext bundleContext, Map<String, Object> properties) {

		MailSettingSystemConfiguration mailSettingSystemConfiguration =
			ConfigurableUtil.createConfigurable(
				MailSettingSystemConfiguration.class, properties);

		DestinationConfiguration destinationConfiguration =
			DestinationConfiguration.createParallelDestinationConfiguration(
				DestinationNames.MAIL);

		destinationConfiguration.setWorkersCoreSize(
			mailSettingSystemConfiguration.workersCoreSize());
		destinationConfiguration.setWorkersMaxSize(
			mailSettingSystemConfiguration.workersMaxSize());

		_destination = _destinationFactory.createDestination(
			destinationConfiguration);

		_serviceRegistration = bundleContext.registerService(
			Destination.class, _destination,
			HashMapDictionaryBuilder.put(
				"destination.name", _destination.getName()
			).build());
	}

	@Deactivate
	protected void deactivate() {
		_serviceRegistration.unregister();
	}

	@Modified
	protected void modified(Map<String, Object> properties) {
		MailSettingSystemConfiguration mailSettingSystemConfiguration =
			ConfigurableUtil.createConfigurable(
				MailSettingSystemConfiguration.class, properties);

		BaseDestination baseDestination = (BaseDestination)_destination;

		baseDestination.setWorkersSize(
			mailSettingSystemConfiguration.workersCoreSize(),
			mailSettingSystemConfiguration.workersMaxSize());
	}

	private Destination _destination;

	@Reference
	private DestinationFactory _destinationFactory;

	private ServiceRegistration<Destination> _serviceRegistration;

}