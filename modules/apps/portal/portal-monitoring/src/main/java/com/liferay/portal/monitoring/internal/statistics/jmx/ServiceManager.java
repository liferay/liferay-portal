/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.monitoring.internal.statistics.jmx;

import com.liferay.portal.monitoring.internal.statistics.service.ServiceStatistics;

import java.util.Map;

import javax.management.NotCompliantMBeanException;
import javax.management.StandardMBean;

/**
 * @author Michael C. Han
 */
public class ServiceManager
	extends StandardMBean implements ServiceManagerMBean {

	public ServiceManager(Map<String, ServiceStatistics> serviceStatistics)
		throws NotCompliantMBeanException {

		super(ServiceManagerMBean.class);

		_serviceStatistics = serviceStatistics;
	}

	@Override
	public long getErrorCount(
		String className, String methodName, String[] parameterTypes) {

		ServiceStatistics serviceStatistics = _serviceStatistics.get(className);

		if (serviceStatistics == null) {
			return -1;
		}

		return serviceStatistics.getErrorCount(methodName, parameterTypes);
	}

	@Override
	public long getMaxTime(
		String className, String methodName, String[] parameterTypes) {

		ServiceStatistics serviceStatistics = _serviceStatistics.get(className);

		if (serviceStatistics == null) {
			return -1;
		}

		return serviceStatistics.getMaxTime(methodName, parameterTypes);
	}

	@Override
	public long getMinTime(
		String className, String methodName, String[] parameterTypes) {

		ServiceStatistics serviceStatistics = _serviceStatistics.get(className);

		if (serviceStatistics == null) {
			return -1;
		}

		return serviceStatistics.getMinTime(methodName, parameterTypes);
	}

	@Override
	public long getRequestCount(
		String className, String methodName, String[] parameterTypes) {

		ServiceStatistics serviceStatistics = _serviceStatistics.get(className);

		if (serviceStatistics == null) {
			return -1;
		}

		return serviceStatistics.getRequestCount(methodName, parameterTypes);
	}

	private final Map<String, ServiceStatistics> _serviceStatistics;

}