/**
 * SPDX-FileCopyrightText: (c) 2023 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.monitoring.internal.statistics.service.data.sample.processor;

import com.liferay.portal.kernel.monitoring.DataSampleProcessor;
import com.liferay.portal.kernel.monitoring.MethodSignature;
import com.liferay.portal.kernel.util.HashMapDictionaryBuilder;
import com.liferay.portal.monitoring.internal.statistics.jmx.ServiceManager;
import com.liferay.portal.monitoring.internal.statistics.service.ServerStatisticsHelper;
import com.liferay.portal.monitoring.internal.statistics.service.ServiceRequestDataSample;
import com.liferay.portal.monitoring.internal.statistics.service.ServiceStatistics;

import javax.management.DynamicMBean;
import javax.management.NotCompliantMBeanException;

import org.osgi.framework.BundleContext;
import org.osgi.framework.ServiceRegistration;
import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Deactivate;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Renan Vasconcelos
 */
@Component(
	enabled = false, property = "namespace=com.liferay.monitoring.Service",
	service = DataSampleProcessor.class
)
public class ServiceRequestDataSampleProcessor
	implements DataSampleProcessor<ServiceRequestDataSample> {

	@Override
	public void processDataSample(
		ServiceRequestDataSample serviceRequestDataSample) {

		MethodSignature methodSignature =
			serviceRequestDataSample.getMethodSignature();

		String className = methodSignature.getClassName();

		ServiceStatistics serviceStatistics =
			_serverStatisticsHelper.getServiceStatistics(className);

		if (serviceStatistics == null) {
			serviceStatistics = new ServiceStatistics(className);

			_serverStatisticsHelper.setServiceStatistics(
				className, serviceStatistics);
		}

		serviceStatistics.processDataSample(serviceRequestDataSample);
	}

	@Activate
	protected void activate(BundleContext bundleContext)
		throws NotCompliantMBeanException {

		_serviceRegistration = bundleContext.registerService(
			DynamicMBean.class, new ServiceManager(_serverStatisticsHelper),
			HashMapDictionaryBuilder.<String, Object>put(
				"jmx.objectname",
				"com.liferay.portal.monitoring:" +
					"classification=service_statistic,name=ServiceManager"
			).put(
				"jmx.objectname.cache.key", "ServiceManager"
			).build());
	}

	@Deactivate
	protected void deactivate() {
		_serviceRegistration.unregister();
	}

	@Reference
	private ServerStatisticsHelper _serverStatisticsHelper;

	private ServiceRegistration<DynamicMBean> _serviceRegistration;

}